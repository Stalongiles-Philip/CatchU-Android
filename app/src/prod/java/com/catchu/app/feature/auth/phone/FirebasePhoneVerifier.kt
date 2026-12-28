package com.catchu.app.feature.auth.phone

import android.app.Activity
import android.content.Context
import android.util.Log
import com.catchu.app.core.common.CurrentActivity
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseException
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.FirebaseTooManyRequestsException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.PhoneAuthCredential
import com.google.firebase.auth.PhoneAuthOptions
import com.google.firebase.auth.PhoneAuthProvider
import dagger.hilt.android.qualifiers.ApplicationContext
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.time.Duration.Companion.minutes
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.transform
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeoutOrNull

private const val TAG = "FirebasePhoneVerifier"

/** How long Firebase waits for the phone to read the SMS by itself. */
private const val AUTO_RETRIEVAL_SECONDS = 60L

/** How soon the code screen offers another code. Firebase sets no rule; this matches the code screen's design. */
private const val RESEND_AFTER_SECONDS = 30

/** Long enough for a reCAPTCHA check, which the user may have to solve. */
private val SEND_TIMEOUT = 2.minutes

/**
 * Phone sign-in through Firebase Authentication. Firebase texts the code, checks it and gives an ID token, which the
 * backend trades for a CatchU session. The app keeps no Firebase session: it signs out of Firebase once it has the
 * token.
 *
 * Needs app/src/prod/google-services.json, which app/build.gradle.kts turns into BuildConfig.PHONE_SIGN_IN: without it
 * the sign-in screen has no phone button, and this answers [PhoneFailure.Unavailable].
 */
@Singleton
class FirebasePhoneVerifier @Inject constructor(
    @ApplicationContext private val context: Context,
    private val currentActivity: CurrentActivity
) : PhoneVerifier {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val auth: FirebaseAuth by lazy { FirebaseAuth.getInstance() }

    /** What Firebase needs to check the last code, or to send another one to the same number. */
    private data class SentCode(
        val phoneNumber: String,
        val verificationId: String,
        val resendToken: PhoneAuthProvider.ForceResendingToken
    )

    private data class AutoProof(val phoneNumber: String, val proof: PhoneProof)

    private var lastCode: SentCode? = null
    private val autoProof = MutableStateFlow<AutoProof?>(null)

    override suspend fun sendCode(phoneNumber: String): SendCodeResult {
        val activity = currentActivity.value
        return when {
            FirebaseApp.getApps(context).isEmpty() -> SendCodeResult.Failed(PhoneFailure.Unavailable)
            // Only while no activity is on screen, which the sign-in screens never are.
            activity == null -> SendCodeResult.Failed(PhoneFailure.Failed)
            else -> send(activity, phoneNumber)
        }
    }

    private suspend fun send(activity: Activity, phoneNumber: String): SendCodeResult {
        autoProof.value = null
        val answer = CompletableDeferred<SendCodeResult>()
        val callbacks = Callbacks(phoneNumber, answer)
        val resendToken = lastCode?.takeIf { it.phoneNumber == phoneNumber }?.resendToken
        return withTimeoutOrNull(SEND_TIMEOUT) {
            coroutineScope {
                // Firebase drops the callbacks when the activity stops, for example while its reCAPTCHA page is open.
                // Asking again from the resumed activity picks up the same request: no second SMS goes out.
                val reattach = launch { currentActivity.resumes.collect { start(it, phoneNumber, callbacks, null) } }
                start(activity, phoneNumber, callbacks, resendToken)
                answer.await().also { reattach.cancel() }
            }
        } ?: SendCodeResult.Failed(PhoneFailure.Failed)
    }

    override suspend fun verifyCode(phoneNumber: String, code: String): VerifyCodeResult {
        val sent = lastCode?.takeIf { it.phoneNumber == phoneNumber }
            ?: return VerifyCodeResult.Failed(PhoneFailure.CodeExpired)
        return signIn(PhoneAuthProvider.getCredential(sent.verificationId, code))
    }

    override fun autoVerified(phoneNumber: String): Flow<PhoneProof> = autoProof
        .filterNotNull()
        .filter { it.phoneNumber == phoneNumber }
        // Each proof is handed out once.
        .transform { if (autoProof.compareAndSet(it, null)) emit(it.proof) }

    private fun start(
        activity: Activity,
        phoneNumber: String,
        callbacks: Callbacks,
        resendToken: PhoneAuthProvider.ForceResendingToken?
    ) {
        val options = PhoneAuthOptions.newBuilder(auth)
            .setPhoneNumber(phoneNumber)
            .setTimeout(AUTO_RETRIEVAL_SECONDS, TimeUnit.SECONDS)
            .setActivity(activity)
            .setCallbacks(callbacks)
        resendToken?.let(options::setForceResendingToken)
        PhoneAuthProvider.verifyPhoneNumber(options.build())
    }

    /** Signs in to Firebase only to get the ID token, then signs out again. */
    private suspend fun signIn(credential: PhoneAuthCredential): VerifyCodeResult = try {
        // Just issued, so there is no need to refresh it.
        val token = auth.signInWithCredential(credential).await().user?.getIdToken(false)?.await()?.token
        token?.let { VerifyCodeResult.Verified(PhoneProof(it)) } ?: VerifyCodeResult.Failed(PhoneFailure.Failed)
    } catch (e: FirebaseException) {
        VerifyCodeResult.Failed(e.toVerifyFailure())
    } finally {
        auth.signOut()
    }

    private inner class Callbacks(
        private val phoneNumber: String,
        private val answer: CompletableDeferred<SendCodeResult>
    ) : PhoneAuthProvider.OnVerificationStateChangedCallbacks() {
        override fun onCodeSent(verificationId: String, token: PhoneAuthProvider.ForceResendingToken) {
            lastCode = SentCode(phoneNumber, verificationId, token)
            answer.complete(SendCodeResult.CodeSent(RESEND_AFTER_SECONDS))
        }

        /** The phone confirmed the number by itself: at once, or by reading the SMS after the code went out. */
        override fun onVerificationCompleted(credential: PhoneAuthCredential) {
            scope.launch {
                val result = signIn(credential)
                when {
                    !answer.isCompleted -> answer.complete(result.toSendCodeResult())
                    result is VerifyCodeResult.Verified -> autoProof.value = AutoProof(phoneNumber, result.proof)
                }
            }
        }

        override fun onVerificationFailed(e: FirebaseException) {
            answer.complete(SendCodeResult.Failed(e.toSendFailure()))
        }
    }
}

private fun VerifyCodeResult.toSendCodeResult(): SendCodeResult = when (this) {
    is VerifyCodeResult.Verified -> SendCodeResult.Verified(proof)
    is VerifyCodeResult.Failed -> SendCodeResult.Failed(reason)
}

/** Firebase's error codes, as its exceptions name them. */
private const val INVALID_PHONE_NUMBER = "ERROR_INVALID_PHONE_NUMBER"
private const val SESSION_EXPIRED = "ERROR_SESSION_EXPIRED"
private const val INVALID_VERIFICATION_ID = "ERROR_INVALID_VERIFICATION_ID"
private const val OPERATION_NOT_ALLOWED = "ERROR_OPERATION_NOT_ALLOWED"
private const val APP_NOT_AUTHORIZED = "ERROR_APP_NOT_AUTHORIZED"

private fun FirebaseException.toSendFailure(): PhoneFailure = when {
    this is FirebaseAuthInvalidCredentialsException && errorCode == INVALID_PHONE_NUMBER -> PhoneFailure.InvalidNumber
    else -> toCommonFailure("send a code")
}

private fun FirebaseException.toVerifyFailure(): PhoneFailure = when {
    // Both mean that only a new code helps.
    this is FirebaseAuthInvalidCredentialsException && errorCode in setOf(SESSION_EXPIRED, INVALID_VERIFICATION_ID) ->
        PhoneFailure.CodeExpired
    this is FirebaseAuthInvalidCredentialsException -> PhoneFailure.InvalidCode
    else -> toCommonFailure("check the code")
}

private fun FirebaseException.toCommonFailure(step: String): PhoneFailure = when {
    this is FirebaseTooManyRequestsException -> PhoneFailure.TooManyRequests
    this is FirebaseNetworkException -> PhoneFailure.Offline
    // Set up wrong: the Phone provider is off, or this build's package or signature is not in the Firebase project.
    this is FirebaseAuthException && errorCode in setOf(OPERATION_NOT_ALLOWED, APP_NOT_AUTHORIZED) ->
        PhoneFailure.Unavailable.also { log(step) }
    else -> PhoneFailure.Failed.also { log(step) }
}

/** The class and code only: Firebase's messages can contain the number. */
private fun FirebaseException.log(step: String) {
    Log.w(TAG, "Firebase could not $step: ${javaClass.simpleName} ${(this as? FirebaseAuthException)?.errorCode}")
}
