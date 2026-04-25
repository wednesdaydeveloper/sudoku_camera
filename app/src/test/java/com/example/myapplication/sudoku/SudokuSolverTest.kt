package com.example.myapplication.sudoku

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.FixMethodOrder
import org.junit.Test
import org.junit.runners.MethodSorters

@FixMethodOrder(MethodSorters.JVM)
class SudokuSolverTest {

    // SudokuGridView のプレビューと同じ問題・解答
    private val puzzle = arrayOf(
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

    private val solution = arrayOf(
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

    @Test
    fun `solve - 解ける問題は正しい解答を返す`() {
        val result = SudokuSolver.solve(puzzle)
        assertNotNull(result)
        for (row in 0..8) assertArrayEquals(solution[row], result!![row])
    }

    @Test
    fun `solve - 入力グリッドをディープコピーするため元データを変更しない`() {
        val copy = puzzle.map { it.copyOf() }.toTypedArray()
        SudokuSolver.solve(copy)
        for (row in 0..8) assertArrayEquals(puzzle[row], copy[row])
    }

    @Test
    fun `solve - 全空グリッドは有効な解を返す`() {
        val result = SudokuSolver.solve(Array(9) { IntArray(9) })
        assertNotNull(result)
        assertTrue(GridParser.validate(result!!))
        for (row in result) row.forEach { assertTrue(it in 1..9) }
    }

    @Test
    fun `solve - 完成済みグリッドをそのまま返す`() {
        val result = SudokuSolver.solve(solution)
        assertNotNull(result)
        for (row in 0..8) assertArrayEquals(solution[row], result!![row])
    }

    // isValid の行チェック分岐
    @Test
    fun `solve - 同じ行に重複があると null を返す`() {
        val g = Array(9) { IntArray(9) }
        g[0][0] = 1; g[0][1] = 1
        assertNull(SudokuSolver.solve(g))
    }

    // isValid の列チェック分岐
    @Test
    fun `solve - 同じ列に重複があると null を返す`() {
        val g = Array(9) { IntArray(9) }
        g[0][0] = 2; g[1][0] = 2
        assertNull(SudokuSolver.solve(g))
    }

    // isValid のボックスチェック分岐
    @Test
    fun `solve - 同じ3x3ボックスに重複があると null を返す`() {
        val g = Array(9) { IntArray(9) }
        g[0][0] = 3; g[1][1] = 3  // 左上ボックス内で重複
        assertNull(SudokuSolver.solve(g))
    }
}
