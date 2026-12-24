package com.simplecraft.nuvia

import org.junit.Assert.*
import org.junit.Test

class OcrSelectionTest {
    private fun shape(x: Float, y: Float, width: Float, height: Float = .06f) =
        OcrQuad.rectangle(OcrRegion(x, y, x + width, y + height))

    @Test fun accentedLatinSymbolsUseRecognizedCharacterBoxes() {
        val symbols = "café".mapIndexed { i, c -> OcrSymbol(c.toString(), shape(.1f + .06f * i, .1f, .06f)) }
        val doc = OcrDocument(listOf(OcrLine(0, "café", null, listOf(OcrWord("café", shape(.1f, .1f, .24f), symbols)))))
        assertEquals("é", doc.selected(OcrRange(3, 4, 0)))
    }

    @Test fun aWordCanExtendIntoAnotherLineAndHandlesCanCross() {
        val document = OcrDocument(listOf(
            OcrLine(0, "First,  next.", null, listOf(
                OcrWord("First,", shape(.1f, .1f, .22f)), OcrWord("next.", shape(.42f, .1f, .18f)))),
            OcrLine(0, "Then finish.", null, listOf(
                OcrWord("Then", shape(.1f, .22f, .16f)), OcrWord("finish.", shape(.29f, .22f, .22f)))),
            OcrLine(1, "Other column", null, listOf(OcrWord("Other column", shape(.68f, .1f, .29f))))
        ))
        val word = requireNotNull(document.hit(.48f, .13f, 1000f, 1200f, 9f))
        assertEquals("next.", document.selected(word))
        val end = requireNotNull(document.boundaryAt(.48f, .25f, 1000f, 1200f, 40f, word.block))
        assertEquals("next.\nThen finish.", document.selected(moveOcrHandle(word, word.first, end)))
        val crossed = moveOcrHandle(word, word.first, 0)
        assertEquals("First,", document.selected(crossed))
        assertEquals(crossed, moveOcrHandle(crossed, word.first, word.first))
        assertNull(document.boundaryAt(.83f, .13f, 1000f, 1200f, 40f, word.block))
        assertNull(document.hit(.79f, .75f, 1000f, 1200f, 9f))
        assertEquals("First,  next.\nThen finish.\n\nOther column", document.selected(requireNotNull(document.all())))
    }

    @Test fun exactSymbolsEnableInteriorSelectionAndComplexTextStaysIntact() {
        val s = shape(.1f, .1f, .24f)
        val symbols = "CODE".mapIndexed { i, c -> OcrSymbol(c.toString(), shape(.1f + .06f * i, .1f, .06f)) }
        val document = OcrDocument(listOf(OcrLine(0, "CODE e\u0301 👩‍💻", null, listOf(
            OcrWord("CODE", s, symbols),
            OcrWord("e\u0301", shape(.4f, .1f, .08f), listOf(OcrSymbol("e", s), OcrSymbol("\u0301", s))),
            OcrWord("👩‍💻", shape(.5f, .1f, .13f))
        ))))
        assertEquals(6, document.atoms.size)
        assertEquals("OD", document.selected(OcrRange(1, 3, 0)))
        assertEquals("CODE", document.selected(requireNotNull(document.hit(.13f, .13f, 900f, 1000f, 6f))))
        assertEquals("e\u0301 👩‍💻", document.selected(OcrRange(4, 6, 0)))
        val ambiguous = OcrDocument(listOf(OcrLine(0, "CODE", null,
            listOf(OcrWord("CODE", s, "CODE".map { OcrSymbol(it.toString(), s) })))))
        assertEquals(1, ambiguous.atoms.size)
    }

    @Test fun angledPolygonsDoNotHitTheirEmptyBoundingBoxCorners() {
        val quad = requireNotNull(OcrQuad.fromCorners(listOf(
            OcrPoint(.1f, .2f), OcrPoint(.6f, .4f), OcrPoint(.57f, .46f), OcrPoint(.07f, .26f))))
        assertEquals(0f, quad.distanceSquared(.34f, .33f, 900f, 1000f), .01f)
        assertTrue(quad.distanceSquared(.58f, .22f, 900f, 1000f) > 100f)
        assertTrue(quad.pastMidpoint(.55f, .42f))
        assertFalse(quad.pastMidpoint(.14f, .25f))
    }

    @Test fun menuPrefersAboveThenBelowAndStaysInsideWindowInsets() {
        val area = OcrRegion(16f, 44f, 300f, 450f)
        assertEquals(OcrPoint(16f, 122f), placeOcrMenu(area, OcrRegion(2f, 190f, 70f, 220f), 180, 48, 20f))
        assertEquals(OcrPoint(120f, 113f), placeOcrMenu(area, OcrRegion(260f, 62f, 295f, 93f), 180, 48, 20f))
        val tight = placeOcrMenu(area, OcrRegion(10f, 80f, 295f, 405f), 220, 325, 20f)
        assertTrue(tight.x in 16f..80f && tight.y in 44f..125f)
    }
}
