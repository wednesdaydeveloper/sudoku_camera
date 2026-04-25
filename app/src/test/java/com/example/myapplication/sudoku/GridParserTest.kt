package com.example.myapplication.sudoku

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GridParserTest {

    // 各セルを 100×100px として (col*100, row*100, col*100+80, row*100+80) で配置
    private fun token(digit: Int, col: Int, row: Int) = OcrToken(
        digit,
        BoundingBox(col * 100, row * 100, col * 100 + 80, row * 100 + 80)
    )

    private fun rawToken(digit: Int, left: Int, top: Int, right: Int, bottom: Int) =
        OcrToken(digit, BoundingBox(left, top, right, bottom))

    private val sampleGrid = arrayOf(
        intArrayOf(5, 3, 0, 0, 7, 0, 0, 0, 0),
        intArrayOf(6, 0, 0, 1, 9, 5, 0, 0, 0),
        intArrayOf(0, 9, 8, 0, 0, 0, 0, 6, 0),
        intArrayOf(8, 0, 0, 0, 6, 0, 0, 0, 3),
        intArrayOf(4, 0, 0, 8, 0, 3, 0, 0, 1),
        intArrayOf(7, 0, 0, 0, 2, 0, 0, 0, 6),
        intArrayOf(0, 6, 0, 0, 0, 0, 2, 8, 0),
        intArrayOf(0, 0, 0, 4, 1, 9, 0, 0, 5),
        intArrayOf(0, 0, 0, 0, 8, 0, 0, 7, 9)
    )

    // ---- parse() ----

    @Test
    fun `parse - 正しいトークン列からグリッドを復元できる`() {
        val tokens = buildList {
            for (row in 0..8) for (col in 0..8) {
                if (sampleGrid[row][col] != 0) add(token(sampleGrid[row][col], col, row))
            }
        }
        val result = GridParser.parse(tokens)
        assertNotNull(result)
        for (row in 0..8) for (col in 0..8) {
            assertEquals("[$row][$col]", sampleGrid[row][col], result!![row][col])
        }
    }

    @Test
    fun `parse - 同じ位置に複数トークンがある場合は先勝ち`() {
        val tokens = listOf(
            token(5, 0, 0),
            token(3, 0, 0)   // 同じ位置 → 無視される
        )
        val result = GridParser.parse(tokens)
        assertNotNull(result)
        assertEquals(5, result!![0][0])
    }

    @Test
    fun `parse - 行重複でバリデーション失敗すると null を返す`() {
        // row 0 に同じ数字 5 が 2 つ → validate 失敗
        val tokens = listOf(
            rawToken(5, 0, 0, 80, 80),
            rawToken(5, 200, 0, 280, 80)
        )
        assertNull(GridParser.parse(tokens))
    }

    @Test
    fun `parse - 全トークンのX座標が同じ場合はバウンディングボックス幅でcellWidthを算出`() {
        // centerX が全て同じ → (maxCx - minCx) = 0 → 中央値幅フォールバック
        val tokens = (0..8).map { row ->
            rawToken(row + 1, 0, row * 100, 80, row * 100 + 80)
        }
        val result = GridParser.parse(tokens)
        assertNotNull(result)
    }

    @Test
    fun `parse - 全トークンのY座標が同じ場合はバウンディングボックス高でcellHeightを算出`() {
        // centerY が全て同じ → (maxCy - minCy) = 0 → 中央値高フォールバック
        val tokens = (0..8).map { col ->
            rawToken(col + 1, col * 100, 0, col * 100 + 80, 80)
        }
        val result = GridParser.parse(tokens)
        assertNotNull(result)
    }

    @Test
    fun `parse - ゼロサイズのバウンディングボックスだとcellSizeが0になりnullを返す`() {
        // width=0, height=0 のトークン1個 → cellWidth=0 → null
        val tokens = listOf(rawToken(5, 10, 10, 10, 10))
        assertNull(GridParser.parse(tokens))
    }

    // ---- validate() ----

    @Test
    fun `validate - 全空グリッドは true を返す`() {
        assertTrue(GridParser.validate(Array(9) { IntArray(9) }))
    }

    @Test
    fun `validate - 完成済みの有効なグリッドは true を返す`() {
        val full = arrayOf(
            intArrayOf(5, 3, 4, 6, 7, 8, 9, 1, 2),
            intArrayOf(6, 7, 2, 1, 9, 5, 3, 4, 8),
            intArrayOf(1, 9, 8, 3, 4, 2, 5, 6, 7),
            intArrayOf(8, 5, 9, 7, 6, 1, 4, 2, 3),
            intArrayOf(4, 2, 6, 8, 5, 3, 7, 9, 1),
            intArrayOf(7, 1, 3, 9, 2, 4, 8, 5, 6),
            intArrayOf(9, 6, 1, 5, 3, 7, 2, 8, 4),
            intArrayOf(2, 8, 7, 4, 1, 9, 6, 3, 5),
            intArrayOf(3, 4, 5, 2, 8, 6, 1, 7, 9)
        )
        assertTrue(GridParser.validate(full))
    }

    @Test
    fun `validate - 行に重複があると false を返す`() {
        val g = Array(9) { IntArray(9) }
        g[2][0] = 5; g[2][4] = 5
        assertFalse(GridParser.validate(g))
    }

    @Test
    fun `validate - 列に重複があると false を返す`() {
        val g = Array(9) { IntArray(9) }
        g[0][3] = 7; g[5][3] = 7
        assertFalse(GridParser.validate(g))
    }

    @Test
    fun `validate - 3x3ボックスに重複があると false を返す`() {
        val g = Array(9) { IntArray(9) }
        // 右下ボックス (rows 6-8, cols 6-8)
        g[6][6] = 4; g[8][8] = 4
        assertFalse(GridParser.validate(g))
    }
}
