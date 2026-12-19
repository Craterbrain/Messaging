package com.android.messaging.ui.conversation.composer.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** PlaitOS: the text the attach sheet puts into a message for a location and for a note. */
class AttachSheetTextTest {

    @Test
    fun locationIsCoordinatesAccuracyAndAnOpenStreetMapLink() {
        assertEquals(
            "📍 My location (±12 m)\nhttps://www.openstreetmap.org/?mlat=40.71280&mlon=-74.00600#map=17/40.71280/-74.00600",
            locationText(latitude = 40.7128, longitude = -74.006, accuracyMeters = 12.4f),
        )
    }

    @Test
    fun unknownAccuracyIsLeftOut() {
        assertTrue(locationText(1.0, 2.0, accuracyMeters = null).startsWith("📍 My location\n"))
        assertTrue(locationText(1.0, 2.0, accuracyMeters = 0f).startsWith("📍 My location\n"))
    }

    @Test
    fun coordinatesUseADotWhateverTheLocale() {
        val previous = java.util.Locale.getDefault()
        try {
            java.util.Locale.setDefault(java.util.Locale.GERMANY)
            assertTrue(locationText(52.52, 13.405, null).contains("mlat=52.52000&mlon=13.40500"))
        } finally {
            java.util.Locale.setDefault(previous)
        }
    }

    @Test
    fun noteIsTrimmedWithNormalLineEndings() {
        assertEquals("Buy milk\nand eggs", noteText("  Buy milk\r\nand eggs \n\n"))
    }

    @Test
    fun longNoteIsCutAtAWordAndMarked() {
        val long = List(600) { "word" }.joinToString(" ")
        val text = noteText(long)
        assertTrue(text.length <= MAX_NOTE_CHARS + 1)
        assertTrue(text.endsWith("word…"))
    }
}
