package com.example.myapplication.viewmodel

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class SudokuUiStateTest {

    private fun makeGrid(fill: Int = 0) = Array(9) { IntArray(9) { fill } }

    // ---- CameraReady ----

    @Test
    fun `CameraReady は同一インスタンスを常に返すシングルトン`() {
        assertSame(SudokuUiState.CameraReady, SudokuUiState.CameraReady)
    }

    @Test
    fun `CameraReady は自身と等しい`() {
        assertEquals(SudokuUiState.CameraReady, SudokuUiState.CameraReady)
    }

    // ---- Processing ----

    @Test
    fun `Processing は同一インスタンスを常に返すシングルトン`() {
        assertSame(SudokuUiState.Processing, SudokuUiState.Processing)
    }

    @Test
    fun `Processing は自身と等しい`() {
        assertEquals(SudokuUiState.Processing, SudokuUiState.Processing)
    }

    // ---- SolveError ----

    @Test
    fun `SolveError はメッセージを保持する`() {
        val msg = "テストエラー"
        assertEquals(msg, SudokuUiState.SolveError(msg).message)
    }

    @Test
    fun `SolveError は同じメッセージで等しい`() {
        assertEquals(SudokuUiState.SolveError("A"), SudokuUiState.SolveError("A"))
    }

    @Test
    fun `SolveError は異なるメッセージで不等`() {
        assertNotEquals(SudokuUiState.SolveError("A"), SudokuUiState.SolveError("B"))
    }

    // ---- Solved.equals() の全分岐 ----

    @Test
    fun `Solved equals - 同一参照は true`() {
        val s = SudokuUiState.Solved(makeGrid(1), makeGrid(2))
        @Suppress("SelfEquals")
        assertTrue(s == s)                    // if (this === other) return true
    }

    @Test
    fun `Solved equals - Solved 以外の型は false`() {
        val s = SudokuUiState.Solved(makeGrid(), makeGrid())
        assertFalse(s.equals(SudokuUiState.Processing))   // if (other !is Solved) return false
        assertFalse(s.equals(null))
        assertFalse(s.equals("string"))
    }

    @Test
    fun `Solved equals - 同じ内容の別インスタンスは true`() {
        // makeGrid() は毎回新しいインスタンスを返すので、参照は異なるが内容は等しい
        assertTrue(
            SudokuUiState.Solved(makeGrid(1), makeGrid(2)) ==
            SudokuUiState.Solved(makeGrid(1), makeGrid(2))
        )
    }

    @Test
    fun `Solved equals - original が異なると false`() {
        val solved = makeGrid(9)
        val a = SudokuUiState.Solved(makeGrid(1), solved)
        val b = SudokuUiState.Solved(makeGrid(2), solved)
        assertFalse(a == b)
    }

    @Test
    fun `Solved equals - solved が異なると false`() {
        val original = makeGrid(1)
        val a = SudokuUiState.Solved(original, makeGrid(9))
        val b = SudokuUiState.Solved(original, makeGrid(8))
        assertFalse(a == b)
    }

    // ---- Solved.hashCode() ----

    @Test
    fun `Solved hashCode - 同じ内容は同じハッシュ値`() {
        assertEquals(
            SudokuUiState.Solved(makeGrid(1), makeGrid(2)).hashCode(),
            SudokuUiState.Solved(makeGrid(1), makeGrid(2)).hashCode()
        )
    }

    @Test
    fun `Solved hashCode - 異なる内容は（通常）異なるハッシュ値`() {
        val a = SudokuUiState.Solved(makeGrid(1), makeGrid(2))
        val b = SudokuUiState.Solved(makeGrid(3), makeGrid(4))
        // ハッシュ衝突の可能性は低いため単純な不等チェック
        assertNotEquals(a.hashCode(), b.hashCode())
    }
}
