package com.simplecraft.nuvia

import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

internal data class OcrPoint(val x: Float, val y: Float)

/** Clockwise recognizer corners in oriented, normalized photo coordinates. */
internal class OcrQuad(val corners: List<OcrPoint>) {
    val bounds = OcrRegion(corners.minOf { it.x }, corners.minOf { it.y },
        corners.maxOf { it.x }, corners.maxOf { it.y })
    val leading get() = corners[3]
    val trailing get() = corners[2]

    // Work in viewport pixels so hit slop is consistent at every fit and zoom level.
    fun distanceSquared(x: Float, y: Float, width: Float, height: Float): Float {
        var positive = false
        var negative = false
        var nearest = Float.POSITIVE_INFINITY
        for (i in corners.indices) {
            val a = corners[i]
            val b = corners[(i + 1) % corners.size]
            val dx = (b.x - a.x) * width
            val dy = (b.y - a.y) * height
            val px = (x - a.x) * width
            val py = (y - a.y) * height
            val cross = dx * py - dy * px
            positive = positive || cross > 0
            negative = negative || cross < 0
            val squared = dx * dx + dy * dy
            if (squared <= 0) continue
            val projection = ((px * dx + py * dy) / squared).coerceIn(0f, 1f)
            val ex = px - projection * dx
            val ey = py - projection * dy
            nearest = min(nearest, ex * ex + ey * ey)
        }
        return if (!positive || !negative) 0f else nearest
    }

    fun pastMidpoint(x: Float, y: Float, width: Float = 1f, height: Float = 1f): Boolean {
        val dx = ((corners[1].x - corners[0].x) + (trailing.x - leading.x)) / 2f
        val dy = ((corners[1].y - corners[0].y) + (trailing.y - leading.y)) / 2f
        return (x - (bounds.left + bounds.right) / 2f) * dx * width * width +
            (y - (bounds.top + bounds.bottom) / 2f) * dy * height * height >= 0f
    }

    fun alongBaseline(point: OcrRegion): Float =
        (point.left + point.right) * (trailing.x - leading.x) +
            (point.top + point.bottom) * (trailing.y - leading.y)

    companion object {
        fun rectangle(region: OcrRegion) = OcrQuad(listOf(
            OcrPoint(region.left, region.top), OcrPoint(region.right, region.top),
            OcrPoint(region.right, region.bottom), OcrPoint(region.left, region.bottom)))

        fun fromCorners(corners: List<OcrPoint>): OcrQuad? {
            if (corners.size != 4 || corners.any { !it.x.isFinite() || !it.y.isFinite() }) return null
            var twiceArea = 0f
            for (i in corners.indices) {
                val a = corners[i]
                val b = corners[(i + 1) % corners.size]
                twiceArea += a.x * b.y - b.x * a.y
            }
            return if (abs(twiceArea) > 0.0000001f) OcrQuad(corners) else null
        }
    }
}

internal data class OcrSymbol(val text: String, val shape: OcrQuad?)
internal data class OcrWord(val text: String, val shape: OcrQuad?, val symbols: List<OcrSymbol> = emptyList())
internal data class OcrAtom(val start: Int, val end: Int, val shape: OcrQuad, val rtl: Boolean)
internal data class OcrWordSpan(val first: Int, val end: Int, val shape: OcrQuad)
internal data class OcrRange(val first: Int, val end: Int, val block: Int?, val wholeDocument: Boolean = false)

/** Offsets reference the recognizer's text, including the original spaces and punctuation. */
internal class OcrDocument(lines: List<OcrLine>) {
    private val mutableAtoms = ArrayList<OcrAtom>()
    private val mutableWords = ArrayList<OcrWordSpan>()
    private val byBlock = mutableMapOf<Int, IntRange>()
    val atoms: List<OcrAtom> get() = mutableAtoms
    val words: List<OcrWordSpan> get() = mutableWords
    val text: String = buildString {
        var lastBlock: Int? = null
        for (line in lines) {
            if (lastBlock != null) append(if (line.block == lastBlock) "\n" else "\n\n")
            val start = length
            append(line.text)
            lastBlock = line.block
            if (atoms.size >= MAX_ATOMS) continue
            val first = atoms.size
            indexLine(line, start)
            if (first < atoms.size) byBlock[line.block] = (byBlock[line.block]?.first ?: first) until atoms.size
        }
    }

    private fun indexLine(line: OcrLine, start: Int) {
        var end = 0
        val matches = ArrayList<Pair<Int, OcrWord>>()
        for (word in line.words) {
            if (word.text.isEmpty()) continue
            val at = line.text.indexOf(word.text, startIndex = end)
            if (at < 0 || !boundary(line.text, at) || !boundary(line.text, at + word.text.length)) {
                matches.clear()
                break
            }
            matches.add(at to word)
            end = at + word.text.length
        }
        if (matches.none { it.second.shape != null }) {
            val fallback = line.shape ?: line.region?.let(OcrQuad::rectangle) ?: return
            if (line.text.isNotBlank()) addWord(start, OcrWord(line.text, fallback))
        } else {
            matches.forEach { (offset, word) ->
                if (atoms.size < MAX_ATOMS) addWord(start + offset, word)
            }
        }
    }

    private fun addWord(start: Int, word: OcrWord) {
        val shape = word.shape ?: return
        val first = atoms.size
        val rtl = directionIsRtl(word.text)
        val symbols = word.symbols
        // A grapheme may span multiple Unicode code points. Only split a word when the
        // SDK supplied exact, individually located Latin letters or printable ASCII characters.
        val exact = symbols.isNotEmpty() && symbols.size + first <= MAX_ATOMS &&
            symbols.all { it.shape != null && it.text.length == 1 && (it.text[0] in '!'..'~' || (it.text[0] in 'À'..'ɏ' && it.text[0].isLetter())) } &&
            symbols.joinToString("") { it.text } == word.text &&
            (1 until symbols.size).all { i ->
                shape.alongBaseline(requireNotNull(symbols[i - 1].shape).bounds) <
                    shape.alongBaseline(requireNotNull(symbols[i].shape).bounds)
            }
        if (exact) {
            symbols.forEachIndexed { index, symbol ->
                mutableAtoms.add(OcrAtom(start + index, start + index + 1, requireNotNull(symbol.shape), rtl))
            }
        } else {
            mutableAtoms.add(OcrAtom(start, start + word.text.length, shape, rtl))
        }
        mutableWords.add(OcrWordSpan(first, atoms.size, shape))
    }

    fun hit(x: Float, y: Float, width: Float, height: Float, slop: Float): OcrRange? {
        var best: OcrWordSpan? = null
        var distance = slop * slop
        for (word in words) {
            val next = word.shape.distanceSquared(x, y, width, height)
            if (next < distance) {
                distance = next
                best = word
                if (distance == 0f) break
            }
        }
        return best?.let { word ->
            OcrRange(word.first, word.end, byBlock.entries.firstOrNull { word.first in it.value }?.key)
        }
    }

    fun boundaryAt(x: Float, y: Float, width: Float, height: Float, slop: Float, block: Int?): Int? {
        val candidates = if (block == null) atoms.indices else byBlock[block] ?: return null
        var boundary: Int? = null
        var distance = slop * slop
        for (index in candidates) {
            val atom = atoms[index]
            val next = atom.shape.distanceSquared(x, y, width, height)
            if (next < distance) {
                distance = next
                boundary = if (atom.shape.pastMidpoint(x, y, width, height) != atom.rtl) index + 1 else index
                if (distance == 0f) break
            }
        }
        return boundary
    }

    fun all(): OcrRange? = atoms.takeIf { it.isNotEmpty() }?.let { OcrRange(0, it.size, null, wholeDocument = true) }

    fun selected(range: OcrRange): String = if (range.wholeDocument) text
        else text.substring(atoms[range.first].start, atoms[range.end - 1].end)

    private fun directionIsRtl(text: String): Boolean {
        for (char in text) when (Character.getDirectionality(char)) {
            Character.DIRECTIONALITY_LEFT_TO_RIGHT -> return false
            Character.DIRECTIONALITY_RIGHT_TO_LEFT, Character.DIRECTIONALITY_RIGHT_TO_LEFT_ARABIC -> return true
        }
        return false
    }

    private fun boundary(text: String, index: Int): Boolean {
        if (index == 0 || index == text.length) return true
        val next = text.codePointAt(index)
        val previous = text.codePointBefore(index)
        val type = Character.getType(next)
        return !text[index].isLowSurrogate() && next != 0x200d && previous != 0x200d &&
            next !in 0x1f3fb..0x1f3ff && next !in 0xfe00..0xfe0f && next !in 0xe0100..0xe01ef &&
            type != Character.NON_SPACING_MARK.toInt() && type != Character.COMBINING_SPACING_MARK.toInt() &&
            type != Character.ENCLOSING_MARK.toInt() &&
            !(next in 0x1f1e6..0x1f1ff && previous in 0x1f1e6..0x1f1ff)
    }

    private companion object { const val MAX_ATOMS = 8192 }
}

internal fun moveOcrHandle(previous: OcrRange, fixed: Int, moving: Int): OcrRange =
    if (fixed == moving) previous else OcrRange(min(fixed, moving), max(fixed, moving), previous.block)

internal fun placeOcrMenu(area: OcrRegion, selection: OcrRegion, width: Int, height: Int, gap: Float): OcrPoint {
    val maxX = max(area.left, area.right - width)
    val maxY = max(area.top, area.bottom - height)
    val centered = ((selection.left + selection.right - width) / 2f).coerceIn(area.left, maxX)
    val above = selection.top - gap - height
    val below = selection.bottom + gap
    if (above >= area.top) return OcrPoint(centered, above.coerceAtMost(maxY))
    if (below <= maxY) return OcrPoint(centered, below)
    val y = ((selection.top + selection.bottom - height) / 2f).coerceIn(area.top, maxY)
    val right = selection.right + gap
    val left = selection.left - gap - width
    if (right <= maxX) return OcrPoint(right, y)
    if (left >= area.left) return OcrPoint(left, y)
    return OcrPoint(centered, if (selection.top - area.top >= area.bottom - selection.bottom) area.top else maxY)
}
