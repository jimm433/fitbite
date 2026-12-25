package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BarcodeFoodTest {
    @Test fun codes() {
        assertTrue(BarcodeFood.isProductCode("4710088412345"))
        assertTrue(BarcodeFood.isProductCode("12345670"))
        assertFalse(BarcodeFood.isProductCode("https://x"))
        assertFalse(BarcodeFood.isProductCode("12345"))
    }

    @Test fun mapsNutrients() {
        val f = BarcodeFood.toFood("4710088412345", " 原味洋芋片 ", "某品牌", 540.0, null, 6.0, 34.0, 52.0, 1.0, null, 0.5, 34.0)!!
        assertEquals("B4710088412345", f.id)
        assertEquals("原味洋芋片", f.nameZh)
        assertEquals(500.0, f.sodiumMg!!, 0.001)
        assertEquals(34.0, f.servingG!!, 0.0)
        assertEquals("份", f.servingUnit)
    }

    @Test fun kilojoulesAndMissing() {
        val f = BarcodeFood.toFood("12345670", null, null, null, 418.4, null, null, null, null, null, null, null)!!
        assertEquals(100.0, f.kcalPer100g, 0.001)
        assertEquals("包裝食品 12345670", f.nameZh)
        assertNull(f.servingG)
        assertNull(BarcodeFood.toFood("12345670", "x", null, null, null, null, null, null, null, null, null, null))
    }

    @Test fun servingText() {
        assertEquals(30.0, BarcodeFood.parseServingGrams("30 g")!!, 0.0)
        assertEquals(45.0, BarcodeFood.parseServingGrams("1 包 (45g)")!!, 0.0)
        assertEquals(250.0, BarcodeFood.parseServingGrams("250 ml")!!, 0.0)
        assertNull(BarcodeFood.parseServingGrams("1 piece"))
    }
}
