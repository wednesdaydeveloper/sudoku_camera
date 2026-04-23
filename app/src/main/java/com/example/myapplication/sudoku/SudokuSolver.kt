package com.example.myapplication.sudoku

object SudokuSolver {
    fun solve(grid: Array<IntArray>): Array<IntArray>? {
        val board = grid.map { it.copyOf() }.toTypedArray()
        return if (solveInPlace(board)) board else null
    }

    private fun solveInPlace(board: Array<IntArray>): Boolean {
        for (row in 0..8) {
            for (col in 0..8) {
                if (board[row][col] == 0) {
                    for (digit in 1..9) {
                        if (isValid(board, row, col, digit)) {
                            board[row][col] = digit
                            if (solveInPlace(board)) return true
                            board[row][col] = 0
                        }
                    }
                    return false
                }
            }
        }
        return true
    }

    private fun isValid(board: Array<IntArray>, row: Int, col: Int, digit: Int): Boolean {
        for (i in 0..8) {
            if (board[row][i] == digit) return false
            if (board[i][col] == digit) return false
        }
        val boxRow = (row / 3) * 3
        val boxCol = (col / 3) * 3
        for (r in boxRow until boxRow + 3) {
            for (c in boxCol until boxCol + 3) {
                if (board[r][c] == digit) return false
            }
        }
        return true
    }
}
