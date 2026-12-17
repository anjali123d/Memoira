package com.example

import com.example.data.model.DiaryThemePalette
import com.example.data.model.MediaType
import com.example.data.model.MoodOption
import com.example.data.model.PaperStyle
import com.example.data.model.RecoveryMethod
import com.example.data.model.StickerType
import com.example.data.security.CryptoSecurityHelper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class DiaryModelsUnitTest {

    @Test
    fun defaultPastelPalette_matchesRequiredHexColors() {
        val def = DiaryThemePalette.DefaultPastel
        assertEquals("#F6DCE5", def.softPinkHex)
        assertEquals("#E8DFF5", def.lavenderHex)
        assertEquals("#FFF8EF", def.creamHex)
        assertEquals("#F8E4D5", def.peachHex)
        assertEquals("#8B7168", def.softBrownHex)
        assertEquals("#51434A", def.darkTextHex)
    }

    @Test
    fun recoveryKeyGenerator_createsFormattedUniqueKeys() {
        val k1 = CryptoSecurityHelper.generateRecoveryKey()
        val k2 = CryptoSecurityHelper.generateRecoveryKey()
        assertEquals(18, k1.length)
        assertEquals("MLD-", k1.take(4))
        assertNotEquals(k1, k2)
    }

    @Test
    fun enumParsing_handlesValidAndFallbackValues() {
        assertEquals(PaperStyle.DOTTED, PaperStyle.fromString("dotted"))
        assertEquals(PaperStyle.LINED, PaperStyle.fromString("unknown"))
        assertEquals(MediaType.VIDEO, MediaType.fromString("VIDEO"))
        assertEquals(MoodOption.DREAMY, MoodOption.fromString("Dreamy"))
        assertEquals(StickerType.LAVENDER, StickerType.fromString("lavender"))
        assertEquals(RecoveryMethod.KEY, RecoveryMethod.fromString("key"))
    }
}
