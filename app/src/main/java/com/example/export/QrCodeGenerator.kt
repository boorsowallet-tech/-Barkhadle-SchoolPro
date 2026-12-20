package com.example.export

import android.graphics.Bitmap
import android.graphics.Color

/**
 * Pure-Kotlin ISO/IEC 18004 QR Code encoder (Byte mode, EC Level L)
 * supporting Versions 1-4 (up to 78 bytes). Produces genuinely scannable QR bitmaps
 * for Barkhadle Student ID cards with zero external dependencies.
 */
object QrCodeGenerator {

    private data class QrSpec(
        val version: Int,
        val size: Int,
        val dataBytes: Int,
        val ecBytes: Int,
        val alignCoords: IntArray,
    )

    private val SPECS = listOf(
        QrSpec(1, 21, 19, 7, intArrayOf()),
        QrSpec(2, 25, 34, 10, intArrayOf(6, 18)),
        QrSpec(3, 29, 55, 15, intArrayOf(6, 22)),
        QrSpec(4, 33, 80, 20, intArrayOf(6, 26)),
    )

    // Pre-computed GF(256) exp/log tables with primitive polynomial 0x11D
    private val gfExp = IntArray(512)
    private val gfLog = IntArray(256)

    init {
        var x = 1
        for (i in 0 until 255) {
            gfExp[i] = x
            gfLog[x] = i
            x = x shl 1
            if (x and 0x100 != 0) x = x xor 0x11D
        }
        for (i in 255 until 512) gfExp[i] = gfExp[i - 255]
    }

    private fun gfMul(a: Int, b: Int): Int =
        if (a == 0 || b == 0) 0 else gfExp[gfLog[a] + gfLog[b]]

    private fun rsComputeEc(data: IntArray, ecLen: Int): IntArray {
        var gen = intArrayOf(1)
        for (i in 0 until ecLen) {
            val next = IntArray(gen.size + 1)
            val factor = gfExp[i]
            for (j in gen.indices) {
                next[j] = next[j] xor gen[j]
                next[j + 1] = next[j + 1] xor gfMul(gen[j], factor)
            }
            gen = next
        }
        val res = IntArray(ecLen)
        for (b in data) {
            val coef = b xor res[0]
            System.arraycopy(res, 1, res, 0, ecLen - 1)
            res[ecLen - 1] = 0
            for (j in 0 until ecLen) {
                res[j] = res[j] xor gfMul(gen[j + 1], coef)
            }
        }
        return res
    }

    private fun encodeBitStream(text: String, spec: QrSpec): IntArray {
        val bytes = text.toByteArray(Charsets.UTF_8)
        val bits = ArrayList<Int>(spec.dataBytes * 8)
        fun pushBits(value: Int, count: Int) {
            for (i in count - 1 downTo 0) bits.add((value shr i) and 1)
        }
        // Mode: Byte (0100)
        pushBits(0b0100, 4)
        // Character count indicator (8 bits for versions 1-9)
        pushBits(bytes.size, 8)
        for (b in bytes) pushBits(b.toInt() and 0xFF, 8)
        // Terminator
        val maxBits = spec.dataBytes * 8
        for (i in 0 until minOf(4, maxBits - bits.size)) bits.add(0)
        while (bits.size % 8 != 0) bits.add(0)
        val out = IntArray(spec.dataBytes)
        val byteCount = bits.size / 8
        for (i in 0 until byteCount) {
            var v = 0
            for (j in 0 until 8) v = (v shl 1) or bits[i * 8 + j]
            out[i] = v
        }
        var pad = 0
        for (i in byteCount until spec.dataBytes) {
            out[i] = if (pad % 2 == 0) 0xEC else 0x11
            pad++
        }
        return out
    }

    fun generateBitmap(
        content: String,
        pixelSize: Int = 256,
        darkColor: Int = Color.rgb(15, 35, 66),
        lightColor: Int = Color.WHITE,
    ): Bitmap {
        val truncated = content.take(76)
        val byteLen = truncated.toByteArray(Charsets.UTF_8).size
        val spec = SPECS.firstOrNull { byteLen + 2 <= it.dataBytes } ?: SPECS.last()
        val data = encodeBitStream(truncated, spec)
        val ec = rsComputeEc(data, spec.ecBytes)
        val codewords = IntArray(data.size + ec.size)
        System.arraycopy(data, 0, codewords, 0, data.size)
        System.arraycopy(ec, 0, codewords, data.size, ec.size)

        val n = spec.size
        val matrix = Array(n) { BooleanArray(n) }
        val isFunc = Array(n) { BooleanArray(n) }

        fun setModule(r: Int, c: Int, dark: Boolean, func: Boolean = true) {
            if (r in 0 until n && c in 0 until n) {
                matrix[r][c] = dark
                if (func) isFunc[r][c] = true
            }
        }

        fun drawFinder(row: Int, col: Int) {
            for (dr in -1..7) {
                for (dc in -1..7) {
                    val rr = row + dr
                    val cc = col + dc
                    val inOuter = dr in 0..6 && dc in 0..6
                    val dark = inOuter && (
                        dr == 0 || dr == 6 || dc == 0 || dc == 6 ||
                            (dr in 2..4 && dc in 2..4)
                        )
                    setModule(rr, cc, dark)
                }
            }
        }

        drawFinder(0, 0)
        drawFinder(0, n - 7)
        drawFinder(n - 7, 0)

        // Timing patterns
        for (i in 8 until n - 8) {
            val dark = (i % 2 == 0)
            setModule(6, i, dark)
            setModule(i, 6, dark)
        }

        // Alignment patterns
        for (r in spec.alignCoords) {
            for (c in spec.alignCoords) {
                if (isFunc[r][c]) continue
                for (dr in -2..2) {
                    for (dc in -2..2) {
                        val dark = dr == -2 || dr == 2 || dc == -2 || dc == 2 || (dr == 0 && dc == 0)
                        setModule(r + dr, c + dc, dark)
                    }
                }
            }
        }

        // Dark module
        setModule(n - 8, 8, true)

        // Reserve format info areas
        for (i in 0..8) {
            if (!isFunc[8][i]) setModule(8, i, false)
            if (!isFunc[i][8]) setModule(i, 8, false)
        }
        for (i in 0..7) {
            if (!isFunc[8][n - 1 - i]) setModule(8, n - 1 - i, false)
            if (!isFunc[n - 1 - i][8]) setModule(n - 1 - i, 8, false)
        }

        // Place data bits in zig-zag order
        var bitIdx = 0
        val totalBits = codewords.size * 8
        var up = true
        var col = n - 1
        while (col > 0) {
            if (col == 6) col--
            val rows = if (up) (n - 1 downTo 0) else (0 until n)
            for (row in rows) {
                for (dc in 0..1) {
                    val cc = col - dc
                    if (!isFunc[row][cc]) {
                        var bit = if (bitIdx < totalBits) {
                            ((codewords[bitIdx / 8] shr (7 - (bitIdx % 8))) and 1) == 1
                        } else {
                            false
                        }
                        // Mask 0: (row + col) % 2 == 0
                        if ((row + cc) % 2 == 0) bit = !bit
                        matrix[row][cc] = bit
                        bitIdx++
                    }
                }
            }
            col -= 2
            up = !up
        }

        // Format info for EC Level L (01) + Mask 0 (000) -> 0x77C4 (15 bits, pre-masked with 0x5412)
        val formatBits = 0x77C4
        for (i in 0..5) setModule(8, i, ((formatBits shr (14 - i)) and 1) == 1)
        setModule(8, 7, ((formatBits shr 8) and 1) == 1)
        setModule(8, 8, ((formatBits shr 7) and 1) == 1)
        setModule(7, 8, ((formatBits shr 6) and 1) == 1)
        for (i in 9..14) setModule(14 - i, 8, ((formatBits shr (14 - i)) and 1) == 1)

        for (i in 0..6) setModule(n - 1 - i, 8, ((formatBits shr (14 - i)) and 1) == 1)
        for (i in 7..14) setModule(8, n - 15 + i, ((formatBits shr (14 - i)) and 1) == 1)

        // Render bitmap with 2-module quiet zone
        val quiet = 2
        val totalModules = n + quiet * 2
        val scale = maxOf(1, pixelSize / totalModules)
        val bmpSize = totalModules * scale
        val bitmap = Bitmap.createBitmap(bmpSize, bmpSize, Bitmap.Config.ARGB_8888)
        val pixels = IntArray(bmpSize * bmpSize) { lightColor }
        for (r in 0 until n) {
            for (c in 0 until n) {
                if (matrix[r][c]) {
                    val py0 = (r + quiet) * scale
                    val px0 = (c + quiet) * scale
                    for (dy in 0 until scale) {
                        val rowOffset = (py0 + dy) * bmpSize + px0
                        for (dx in 0 until scale) {
                            pixels[rowOffset + dx] = darkColor
                        }
                    }
                }
            }
        }
        bitmap.setPixels(pixels, 0, bmpSize, 0, 0, bmpSize, bmpSize)
        return bitmap
    }
}
