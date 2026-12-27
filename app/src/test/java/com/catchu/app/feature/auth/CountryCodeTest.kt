package com.catchu.app.feature.auth

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CountryCodeTest {
    @Test
    fun `an Indian mobile number has ten digits and starts with 6 to 9`() {
        assertTrue(CountryCode.India.isValid("9876543210"))
        assertTrue(CountryCode.India.isValid("6000000000"))
        assertFalse(CountryCode.India.isValid("1234567890"))
        assertFalse(CountryCode.India.isValid("987654321"))
        assertFalse(CountryCode.India.isValid("98765432101"))
        assertFalse(CountryCode.India.isValid(""))
    }

    @Test
    fun `each country checks its own length and first digit`() {
        assertTrue(CountryCode.UnitedArabEmirates.isValid("501234567"))
        assertFalse(CountryCode.UnitedArabEmirates.isValid("9876543210"))
        assertTrue(CountryCode.UnitedStates.isValid("5551234567"))
        assertTrue(CountryCode.Singapore.isValid("81234567"))
        assertFalse(CountryCode.Singapore.isValid("61234567"))
    }

    @Test
    fun `numbers go to the server in E164`() {
        assertEquals("+919876543210", CountryCode.India.toE164("9876543210"))
        assertEquals("+971501234567", CountryCode.UnitedArabEmirates.toE164("501234567"))
    }

    @Test
    fun `numbers are shown with the dial code apart, and Indian ones in two groups`() {
        assertEquals("+91 98765 43210", formatPhoneNumber("+919876543210"))
        assertEquals("+971 501234567", formatPhoneNumber("+971501234567"))
        assertEquals("+1 5551234567", formatPhoneNumber("+15551234567"))
    }

    @Test
    fun `a number from another country is shown as it is`() {
        assertEquals("+33612345678", formatPhoneNumber("+33612345678"))
    }
}
