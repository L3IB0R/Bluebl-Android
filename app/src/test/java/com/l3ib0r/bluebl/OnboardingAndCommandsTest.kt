package com.l3ib0r.bluebl

import com.l3ib0r.bluebl.data.AppConfig
import com.l3ib0r.bluebl.data.Command
import com.l3ib0r.bluebl.data.CommandCategory
import com.l3ib0r.bluebl.data.Commands
import com.l3ib0r.bluebl.data.ConfigRepository
import com.l3ib0r.bluebl.data.Emotes
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.nio.file.Files
import kotlin.random.Random

class OnboardingAndCommandsTest {

    @Test
    fun freshInstallNeedsOnboardingAndLegacyConfigDoesNot() {
        val dir = Files.createTempDirectory("bluebl_onboarding_fresh").toFile()
        try {
            val repo = ConfigRepository(dir)
            val fresh = repo.loadConfig()
            assertFalse("Una instalación nueva debe ver la bienvenida", fresh.onboarded)
            assertTrue(fresh.nick.isNotBlank())

            repo.saveConfig(fresh.copy(nick = "luna-7k", onboarded = true))
            val reloaded = repo.loadConfig()
            assertTrue(reloaded.onboarded)
            assertEquals("luna-7k", reloaded.nick)
        } finally {
            dir.deleteRecursively()
        }

        val legacyDir = Files.createTempDirectory("bluebl_onboarding_legacy").toFile()
        try {
            File(legacyDir, "config").writeText("nick=tecno\n")
            val legacy = ConfigRepository(legacyDir).loadConfig()
            assertTrue("Quien ya usaba BlueBl no repite bienvenida", legacy.onboarded)
            assertEquals("tecno", legacy.nick)
        } finally {
            legacyDir.deleteRecursively()
        }
    }

    @Test
    fun suggestedNickUsesModelAndShortSuffix() {
        val a = AppConfig.suggestNick("TECNO Spark 30", Random(1))
        val b = AppConfig.suggestNick("TECNO Spark 30", Random(1))
        assertEquals(a, b)
        assertTrue(a, a.startsWith("tecno-spark-"))
        assertEquals("tecno-spark".length + 3, a.length)

        val blank = AppConfig.suggestNick(null, Random(2))
        assertTrue(blank, blank.startsWith("bluebl-"))
        assertEquals("bluebl".length + 3, blank.length)

        val weird = AppConfig.suggestNick("  Moto   G(2025)!!! ", Random(3))
        assertTrue(weird, weird.startsWith("moto-g-2025-"))

        val longModel = AppConfig.suggestNick("Samsung Galaxy S24 Ultra Enterprise Edition", Random(4))
        assertTrue(longModel, longModel.length <= 15)
        assertTrue(longModel, longModel.matches(Regex("[a-z0-9-]+")))
    }

    @Test
    fun commandCatalogDrivesHelpAndSuggestions() {
        val catalog = Commands.catalog
        assertEquals(catalog.size, catalog.map { it.command }.toSet().size)
        assertEquals(catalog.size, catalog.map { it.usage }.toSet().size)

        val help = Commands.helpEntries()
        assertEquals(catalog.size, help.size)
        catalog.forEachIndexed { index, spec ->
            val parsed = Commands.parse(spec.command)
            assertNotNull(parsed)
            assertFalse("Comando sin parser: ${spec.command}", parsed is Command.Unknown)
            assertEquals(spec.usage to spec.description, help[index])
            assertTrue(spec.title.isNotBlank())
            assertTrue(spec.description.isNotBlank())
        }

        assertEquals(catalog.mapNotNull { it.slashSuggestion }, Commands.slashSuggestions)
        assertTrue(Commands.slashSuggestions.isNotEmpty())
        assertTrue(Commands.slashSuggestions.all { it.startsWith("/") })

        CommandCategory.entries.forEach { cat ->
            assertTrue("Categoría sin comandos: ${cat.title}", Commands.specsFor(cat).isNotEmpty())
        }
    }

    @Test
    fun textEmotesCatalogAndInsertion() {
        val all = Emotes.all
        assertTrue(all.isNotEmpty())
        assertEquals(all.size, all.toSet().size)
        assertTrue(Emotes.groups.all { it.title.isNotBlank() && it.emotes.isNotEmpty() })
        assertTrue("Falta uwu", "uwu" in all)
        assertTrue("Falta owo", "owo" in all)
        assertTrue("Falta :)", ":)" in all)
        all.forEach { emote ->
            assertTrue("Emote vacío", emote.isNotBlank())
            assertFalse("Los emotes son texto, no emojis gráficos: $emote", emote.any { it.code > 0x1F000 })
        }

        assertEquals("uwu", Emotes.insert("", "uwu"))
        assertEquals("hola uwu", Emotes.insert("hola", "uwu"))
        assertEquals("hola uwu", Emotes.insert("hola ", "uwu"))
        assertEquals(":)", Emotes.insert("", ":)"))
    }
}
