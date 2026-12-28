# Setting up Google, Facebook and phone sign-in

The app has the sign-in code, but no keys in the repository. Each developer adds the keys to their own `local.properties`, and for phone sign-in the Firebase project's `google-services.json` (section 4). Until then, the Google and Facebook buttons say "sign-in isn't set up in this build", the `prod` build leaves out the mobile number button, and nothing crashes.

For Google and Facebook you need three values:

| `local.properties` key | Where it comes from |
|---|---|
| `catchu.googleWebClientId` | Google Cloud: the **Web application** OAuth client |
| `catchu.facebookAppId` | Meta for Developers: App settings → Basic → App ID |
| `catchu.facebookClientToken` | Meta for Developers: App settings → Advanced → Security → Client token |

```properties
# local.properties (never committed: it is in .gitignore)
catchu.googleWebClientId=123456789012-abc123.apps.googleusercontent.com
catchu.facebookAppId=1234567890123456
catchu.facebookClientToken=0123456789abcdef0123456789abcdef
```

Rebuild after changing them. None of these values is a secret in the strict sense, because they end up inside the APK. But the repository is public, so keep them out of it anyway.

## 1. Get this machine's package names and fingerprints

```bash
./gradlew :app:signingKeys
```

The task lists every build variant with its package name, the SHA-1 and SHA-256 of its signing certificate, and the Facebook key hash. It also says which keys are still missing from `local.properties`. Build a debug APK once first if it reports that the debug keystore does not exist yet.

| Variant | Package name | Signed with |
|---|---|---|
| `mockDebug` | `com.catchu.app.mock.debug` | This machine's debug keystore (`~/.android/debug.keystore`) |
| `prodDebug` | `com.catchu.app.debug` | This machine's debug keystore |
| `mockRelease`, `prodRelease` | `com.catchu.app.mock`, `com.catchu.app` | Nothing yet: release signing comes on Day 20 |

Every machine has its own debug keystore, so every developer registers their own fingerprints. Google and Facebook both accept several.

## 2. Google

In the [Google Cloud console](https://console.cloud.google.com/), in one project:

1. **Google Auth Platform → Branding and Audience:** set up the consent screen (app name, support email). While the app is in *Testing*, only the test users listed under *Audience* can sign in.
2. **Clients → Create client → Web application.** Copy its client ID into `catchu.googleWebClientId`. The app asks Google for an ID token meant for this client, so that the CatchU server can verify it (Day 26).
3. **Clients → Create client → Android**, once for each package name you run, usually `com.catchu.app.mock.debug` and `com.catchu.app.debug`. Enter the package name and the SHA-1 from step 1. The app never uses these client IDs. They only tell Google that an app with this package name and signature belongs to the project.

**If sign-in fails with "Developer console is not set up correctly",** the package name and SHA-1 of the build you are running are not registered in the same project as the web client. Compare them with `./gradlew :app:signingKeys`. Changes can take a few minutes to apply.

## 3. Facebook

In [Meta for Developers](https://developers.facebook.com/apps/):

1. **Create an app** with the use case *Authenticate and request data from users with Facebook Login*.
2. **Use cases → Facebook Login → Customize:** add the `email` and `user_friends` permissions. (`public_profile` is always included.)
3. **App settings → Basic:** copy the App ID into `catchu.facebookAppId`. Then **+ Add platform → Android**, and enter:
   - **Package name:** the package of the build you test, such as `com.catchu.app.mock.debug`.
   - **Class name:** `com.catchu.app.MainActivity`.
   - **Key hashes:** the *Facebook key hash* from step 1, one per developer machine. Facebook checks the app's signature against this list.
4. **App settings → Advanced → Security:** copy the client token into `catchu.facebookClientToken`.

While the app is in *Development* mode, only people with a role in the app (administrators, developers, testers) can sign in. Making it *Live* needs a privacy policy URL. `user_friends` also needs App Review before people outside those roles can grant it. Even then it lists only friends who also use CatchU and granted it too.

**If sign-in fails with "Invalid key hash",** the message shows the hash Facebook received. Add it under Key hashes. It is usually the debug keystore of another machine.

## 4. Phone numbers (Firebase)

Firebase Authentication texts the code and checks it. The CatchU server only checks Firebase's answer, and never sees the code. In the [Firebase console](https://console.firebase.google.com/):

1. **Create a project**, or add Firebase to the Google Cloud project that holds the Google sign-in clients. One project for both is simpler.
2. **Project settings → General → Add app → Android**, once for `com.catchu.app.debug` and once for `com.catchu.app`. Give each the SHA-1 **and** the SHA-256 from step 1. Firebase uses them to tell that a request comes from this app; without them every user gets a reCAPTCHA check first.
3. **Download `google-services.json`** and save it as `app/src/prod/google-services.json`. It is in `.gitignore`. Not in `app/`: there it would also apply to the `mock` build, whose package Firebase does not know, so the build stops and asks you to move it. `./gradlew :app:signingKeys` says whether the file is found.
4. **Authentication → Sign-in method → Phone:** enable it.
5. **Authentication → Settings → SMS region policy:** allow India, and any other country people sign in from. By default no region is allowed, and Firebase refuses every SMS.
6. **Optional, Authentication → Sign-in method → Phone → Phone numbers for testing:** up to 10 numbers, each with a fixed code. No SMS goes out, and they also work on an emulator.
7. **On the server,** set `CATCHU_FIREBASE_PROJECT_ID` to the `project_id` in `google-services.json` (CatchU-Backend, `docs/social-sign-in.md`). Without it the server answers that phone sign-in is not set up.

Rebuild after adding the file: the mobile number button appears in `prod`.

Firebase bills every SMS it sends: see [Firebase pricing](https://firebase.google.com/pricing), and check whether the project needs the pay-as-you-go Blaze plan for SMS to India. Test numbers cost nothing.

Firebase keeps each number in the project's user list (Authentication → Users). The privacy policy has to say so before phone sign-in ships. Deleting a CatchU account does not delete that Firebase user yet.

**If sending fails with "This app is not authorized to use Firebase Authentication",** the package name, SHA-1 or SHA-256 of the build you are running is missing from the Firebase project. **If no SMS arrives,** check the SMS region policy first.

## Release builds and Google Play

Release signing comes on Day 20. Once the app is on Google Play, Play App Signing re-signs it with Google's key, so the fingerprints of the key you upload with are not the ones users' devices see. Copy the SHA-1 of the *app signing key* from Play Console (Test and release → App integrity → App signing). Then:

- add an Android OAuth client for `com.catchu.app` with that SHA-1, and
- add its Facebook key hash. To turn the SHA-1 into one, run: `echo <SHA-1 without colons> | xxd -r -p | openssl base64`.

## What the app does with the tokens

- **Google:** Credential Manager with the *Sign in with Google* button flow, which always shows the account picker ([`GoogleSignIn.kt`](../../app/src/main/java/com/catchu/app/feature/auth/social/GoogleSignIn.kt)). The ID token goes to `POST /v1/auth/google`.
- **Facebook:** Facebook Login SDK, through the Facebook app if it is installed, otherwise a browser tab ([`FacebookSignIn.kt`](../../app/src/main/java/com/catchu/app/feature/auth/social/FacebookSignIn.kt)). The access token goes to `POST /v1/auth/facebook`. App event logging and advertising ID collection are turned off in the manifest, and the SDK's advertising ID permissions are removed.
- **Phone:** Firebase phone sign-in ([`FirebasePhoneVerifier.kt`](../../app/src/prod/java/com/catchu/app/feature/auth/phone/FirebasePhoneVerifier.kt)). Firebase may confirm the number without a code, at once or by reading the SMS, and may first open a reCAPTCHA check in the browser. The app signs in to Firebase only to get an ID token and signs out of it at once. The token goes to `POST /v1/auth/phone`. If only that last step fails, trying again sends the same token, because Firebase takes each code once.
- **Sign out** also forgets the Google and Facebook account, so the next person picks their own.
- In `mock`, the fake backend accepts any Google or Facebook token, so once the keys are set, real accounts sign in to the demo account. Phone sign-in sends no SMS there: `FakePhoneVerifier` stands in for Firebase, and the code is always `123456`. In `prod`, the server verifies every token with Google, Facebook or Firebase.
