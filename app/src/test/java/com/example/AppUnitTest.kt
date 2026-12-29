package com.example

import com.example.ui.screens.computeFocusOverlayBrightness
import com.example.ui.screens.parseLapDurationToMillis
import com.example.util.TranslationHelper
import com.example.util.UpdateCheckerHelper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AppUnitTest {

    @Test
    fun updateChecker_comparesSemanticVersionsCorrectly() {
        assertTrue(UpdateCheckerHelper.isNewerVersion("0.0.10", "0.0.9"))
        assertTrue(UpdateCheckerHelper.isNewerVersion("v0.1.0", "0.0.9"))
        assertTrue(UpdateCheckerHelper.isNewerVersion("1.0.0", "0.9.9"))
        assertFalse(UpdateCheckerHelper.isNewerVersion("0.0.9", "0.0.9"))
        assertFalse(UpdateCheckerHelper.isNewerVersion("v0.0.8", "0.0.9"))
        assertFalse(UpdateCheckerHelper.isNewerVersion("invalid", "0.0.9"))
    }

    @Test
    fun updateChecker_validatesHttpsGithubUrlsOnly() {
        assertTrue(UpdateCheckerHelper.isSafeReleaseUrl("https://github.com/alierdemsenol/Baslayalim/releases/tag/v0.0.10"))
        assertTrue(UpdateCheckerHelper.isSafeReleaseUrl("https://objects.githubusercontent.com/some/app.apk"))
        assertFalse(UpdateCheckerHelper.isSafeReleaseUrl("http://github.com/alierdemsenol/Baslayalim/releases"))
        assertFalse(UpdateCheckerHelper.isSafeReleaseUrl("https://evil.example.com/github.com/app.apk"))
        assertFalse(UpdateCheckerHelper.isSafeReleaseUrl("javascript:alert(1)"))
    }

    @Test
    fun parseLapDurationToMillis_supportsMmSsAndHhMmSsAndRejectsInvalid() {
        assertEquals(95_000L, parseLapDurationToMillis("01:35"))
        assertEquals(3_723_000L, parseLapDurationToMillis("01:02:03"))
        assertEquals(12_500L, parseLapDurationToMillis("00:12.5"))
        assertNull(parseLapDurationToMillis(""))
        assertNull(parseLapDurationToMillis("12"))
        assertNull(parseLapDurationToMillis("01:75"))
        assertNull(parseLapDurationToMillis("-01:10"))
    }

    @Test
    fun computeFocusOverlayBrightness_respectsBatterySaverSensorAndAutoBrightness() {
        assertEquals(
            0.02f,
            computeFocusOverlayBrightness(lux = 800f, hasLightSensor = true, isBatterySaver = true, isAutoBrightnessEnabled = true),
            0.0001f
        )
        assertEquals(
            0.05f,
            computeFocusOverlayBrightness(lux = 800f, hasLightSensor = false, isBatterySaver = false, isAutoBrightnessEnabled = true),
            0.0001f
        )
        assertEquals(
            0.05f,
            computeFocusOverlayBrightness(lux = 800f, hasLightSensor = true, isBatterySaver = false, isAutoBrightnessEnabled = false),
            0.0001f
        )
        assertEquals(
            0.40f,
            computeFocusOverlayBrightness(lux = 800f, hasLightSensor = true, isBatterySaver = false, isAutoBrightnessEnabled = true),
            0.0001f
        )
    }

    @Test
    fun localizeSubject_mapsLegacyKarisikToKarmaInTurkish() {
        assertEquals("Karma", TranslationHelper.localizeSubject("Karışık", "TR"))
        assertEquals("Karma", TranslationHelper.localizeSubject("KARISIK", "TR"))
        assertEquals("Mixed", TranslationHelper.localizeSubject("Karma", "EN"))
    }
}

