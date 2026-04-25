package com.example.myapplication.sudoku

import kotlin.math.roundToInt

data class BoundingBox(val left: Int, val top: Int, val right: Int, val bottom: Int) {
    val width: Int get() = right - left
    val height: Int get() = bottom - top
}

data class OcrToken(val digit: Int, val boundingBox: BoundingBox)

object GridParser {
    fun parse(tokens: List<OcrToken>): Array<IntArray>? {
        val cxList = tokens.map { (it.boundingBox.left + it.boundingBox.right) / 2f }
        val cyList = tokens.map { (it.boundingBox.top + it.boundingBox.bottom) / 2f }

        val minCx = cxList.min()
        val maxCx = cxList.max()
        val minCy = cyList.min()
        val maxCy = cyList.max()

        val cellWidth = if (maxCx - minCx > 0f) {
            (maxCx - minCx) / 8f
        } else {
            val medW = tokens.map { it.boundingBox.width.toFloat() }.sorted().let { it[it.size / 2] }
            medW
        }
        val cellHeight = if (maxCy - minCy > 0f) {
            (maxCy - minCy) / 8f
        } else {
            val medH = tokens.map { it.boundingBox.height.toFloat() }.sorted().let { it[it.size / 2] }
            medH
        }

        if (cellWidth <= 0f || cellHeight <= 0f) return null

        val grid = Array(9) { IntArray(9) }
        for (i in tokens.indices) {
            val col = ((cxList[i] - minCx) / cellWidth).roundToInt().coerceIn(0, 8)
            val row = ((cyList[i] - minCy) / cellHeight).roundToInt().coerceIn(0, 8)
            if (grid[row][col] == 0) {
                grid[row][col] = tokens[i].digit
            }
        }

        return if (validate(grid)) grid else null
    }

    fun validate(grid: Array<IntArray>): Boolean {
        for (row in 0..8) {
            val seen = mutableSetOf<Int>()
            for (col in 0..8) {
                val v = grid[row][col]
                if (v != 0 && !seen.add(v)) return false
            }
        }
        for (col in 0..8) {
            val seen = mutableSetOf<Int>()
            for (row in 0..8) {
                val v = grid[row][col]
                if (v != 0 && !seen.add(v)) return false
            }
        }
        for (boxRow in 0..2) {
            for (boxCol in 0..2) {
                val seen = mutableSetOf<Int>()
                for (r in 0..2) {
                    for (c in 0..2) {
                        val v = grid[boxRow * 3 + r][boxCol * 3 + c]
                        if (v != 0 && !seen.add(v)) return false
                    }
                }
            }
        }
        return true
    }
}
