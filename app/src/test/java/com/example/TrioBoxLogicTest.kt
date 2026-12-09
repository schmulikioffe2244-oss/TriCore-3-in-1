package com.example

import com.example.game.ObstacleCatalog
import com.example.game.RandomLevelGenerator
import com.example.shopping.OfflineNutritionScanner
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TrioBoxLogicTest {

    @Test
    fun catalogHasOver100UniqueElements() {
        assertTrue(ObstacleCatalog.allElements.size >= 100)
        assertEquals(108, ObstacleCatalog.allElements.size)
        val uniqueIds = ObstacleCatalog.allElements.map { it.id }.toSet()
        assertEquals(108, uniqueIds.size)
    }

    @Test
    fun randomGeneratorStartsEasyAndDiversifies() {
        val round1 = RandomLevelGenerator.generate(gamesPlayed = 0, seedOffset = 1L)
        assertTrue(round1.elements.isEmpty())

        val round2 = RandomLevelGenerator.generate(gamesPlayed = 1, seedOffset = 1L)
        assertEquals(2, round2.elements.size)

        val round60A = RandomLevelGenerator.generate(gamesPlayed = 60, seedOffset = 11L)
        val round60B = RandomLevelGenerator.generate(gamesPlayed = 60, seedOffset = 99L)
        assertTrue(round60A.elements.size >= 5)
        assertTrue(round60A.elements != round60B.elements)
    }

    @Test
    fun offlineNutritionParserExtractsGermanLabel() {
        val sampleOcr = """
            Zutaten: Vollmilch, Zucker, Kakao (3,5%), Emulgator Lecithine.
            Durchschnittliche Nährwerte pro 100g:
            Brennwert: 365 kJ / 87 kcal
            Fett: 3,2 g
            davon gesättigte Fettsäuren: 2,0 g
            Kohlenhydrate: 11,4 g
            davon Zucker: 10,8 g
            Eiweiß: 3,1 g
            Salz: 0,12 g
        """.trimIndent()

        val parsed = OfflineNutritionScanner.parseNutritionText(sampleOcr)
        assertTrue(parsed.ingredientsText.contains("Vollmilch"))
        assertEquals(87f, parsed.caloriesPer100g, 0.1f)
        assertEquals(10.8f, parsed.sugarPer100g, 0.1f)
        assertEquals(3.1f, parsed.proteinPer100g, 0.1f)
        assertEquals(0.12f, parsed.saltPer100g, 0.01f)
    }
}
