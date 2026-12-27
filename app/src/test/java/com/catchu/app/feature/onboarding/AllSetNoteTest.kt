package com.catchu.app.feature.onboarding

import com.catchu.app.R
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AllSetNoteTest {
    @Test
    fun `says nothing when everything is allowed`() {
        assertNull(allSetNote(contactsAllowed = true, locationAllowed = true))
    }

    @Test
    fun `names what is still off`() {
        val contactsOff = allSetNote(contactsAllowed = false, locationAllowed = true)
        val locationOff = allSetNote(contactsAllowed = true, locationAllowed = false)
        val bothOff = allSetNote(contactsAllowed = false, locationAllowed = false)

        assertEquals(R.string.onboarding_all_set_contacts_off, contactsOff)
        assertEquals(R.string.onboarding_all_set_location_off, locationOff)
        assertEquals(R.string.onboarding_all_set_both_off, bothOff)
    }
}
