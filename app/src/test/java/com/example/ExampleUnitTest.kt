package com.example

import com.example.model.ConsoleCatalog
import com.example.util.TitleNormalizer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {
    @Test
    fun titleNormalizer_cleansDumpTagsAndMatchesLibretroNoIntro() {
        val raw = "0434 - New Super Mario Bros (U)(Psyfer)[!].nds"
        val display = TitleNormalizer.displayTitleFromFileName(raw)
        assertEquals("New Super Mario Bros", display)

        val candidates = listOf(
            "Mario Kart DS (USA).png",
            "New Super Mario Bros. (Europe).png",
            "New Super Mario Bros. (USA).png",
            "Super Mario 64 DS (USA).png"
        )
        val best = TitleNormalizer.bestFuzzyMatch(display, candidates)
        assertEquals("New Super Mario Bros. (USA).png", best)
    }

    @Test
    fun consoleCatalog_mapsShortSlugsAndFiltersBios() {
        val nds = ConsoleCatalog.findByFolderOrRommSlug("nds")
        assertNotNull(nds)
        assertEquals("Nintendo - Nintendo DS", nds?.libretroSystemName)
        assertEquals(18, nds?.raConsoleId)
        assertTrue(nds?.isDualScreenNative == true)

        val ps2 = ConsoleCatalog.findByFolderOrRommSlug("playstation-2")
        assertEquals("ps2", ps2?.slug)

        assertTrue(ConsoleCatalog.isKnownBiosOrNonGameFile("scph5501.bin"))
        assertTrue(ConsoleCatalog.isKnownBiosOrNonGameFile("Pokemon_Platinum.sav"))
        assertFalse(ConsoleCatalog.isKnownBiosOrNonGameFile("Chrono Trigger (USA).nds"))
    }
}

