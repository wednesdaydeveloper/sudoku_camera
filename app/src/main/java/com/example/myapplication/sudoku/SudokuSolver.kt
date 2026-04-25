package com.example.myapplication.sudoku

object SudokuSolver {
    fun solve(grid: Array<IntArray>): Array<IntArray>? {
        val board = grid.map { it.copyOf() }.toTypedArray()
        val rowUsed = IntArray(9)
        val colUsed = IntArray(9)
        val boxUsed = IntArray(9)

        for (r in 0..8) {
            for (c in 0..8) {
                val d = board[r][c]
                if (d == 0) continue
                val bit = 1 shl (d - 1)
                val b = (r / 3) * 3 + c / 3
                if (rowUsed[r] and bit != 0 || colUsed[c] and bit != 0 || boxUsed[b] and bit != 0) return null
                rowUsed[r] = rowUsed[r] or bit
                colUsed[c] = colUsed[c] or bit
                boxUsed[b] = boxUsed[b] or bit
            }
        }

        val empties = (0..80).filter { board[it / 9][it % 9] == 0 }.toIntArray()
        return if (backtrack(board, empties, 0, rowUsed, colUsed, boxUsed)) board else null
    }

    private fun backtrack(
        board: Array<IntArray>,
        empties: IntArray,
        idx: Int,
        rowUsed: IntArray,
        colUsed: IntArray,
        boxUsed: IntArray
    ): Boolean {
        if (idx == empties.size) return true
        val pos = empties[idx]
        val r = pos / 9
        val c = pos % 9
        val b = (r / 3) * 3 + c / 3
        var available = (rowUsed[r] or colUsed[c] or boxUsed[b]).inv() and 0x1FF
        while (available != 0) {
            val bit = available and -available
            board[r][c] = bit.countTrailingZeroBits() + 1
            rowUsed[r] = rowUsed[r] or bit
            colUsed[c] = colUsed[c] or bit
            boxUsed[b] = boxUsed[b] or bit
            if (backtrack(board, empties, idx + 1, rowUsed, colUsed, boxUsed)) return true
            board[r][c] = 0
            rowUsed[r] = rowUsed[r] xor bit
            colUsed[c] = colUsed[c] xor bit
            boxUsed[b] = boxUsed[b] xor bit
            available = available and (available - 1)
        }
        return false
    }
}
