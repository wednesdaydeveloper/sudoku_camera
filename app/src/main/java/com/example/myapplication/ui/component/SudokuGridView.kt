package com.example.myapplication.ui.component

import android.graphics.Paint
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.myapplication.ui.theme.MyApplicationTheme

@Composable
fun SudokuGridView(
    original: Array<IntArray>,
    solved: Array<IntArray>,
    modifier: Modifier = Modifier
) {
    val clueColor = MaterialTheme.colorScheme.onSurface
    val solvedColor = MaterialTheme.colorScheme.primary
    val gridColor = MaterialTheme.colorScheme.outline

    val cluePaint = remember(clueColor) {
        Paint().apply {
            textAlign = Paint.Align.CENTER
            isAntiAlias = true
            color = clueColor.toArgb()
            isFakeBoldText = true
        }
    }
    val solvedPaint = remember(solvedColor) {
        Paint().apply {
            textAlign = Paint.Align.CENTER
            isAntiAlias = true
            color = solvedColor.toArgb()
        }
    }

    Canvas(modifier = modifier.aspectRatio(1f)) {
        val cellSize = size.width / 9f
        cluePaint.textSize = cellSize * 0.6f
        solvedPaint.textSize = cellSize * 0.55f
        drawGrid(cellSize, gridColor)
        drawDigits(original, solved, cellSize, cluePaint, solvedPaint)
    }
}

private fun DrawScope.drawGrid(cellSize: Float, gridColor: Color) {
    for (i in 0..9) {
        val isBox = i % 3 == 0
        val strokeWidth = if (isBox) 4.dp.toPx() else 1.dp.toPx()
        val pos = i * cellSize
        drawLine(gridColor, Offset(pos, 0f), Offset(pos, size.height), strokeWidth)
        drawLine(gridColor, Offset(0f, pos), Offset(size.width, pos), strokeWidth)
    }
}

private fun DrawScope.drawDigits(
    original: Array<IntArray>,
    solved: Array<IntArray>,
    cellSize: Float,
    cluePaint: Paint,
    solvedPaint: Paint
) {
    val fm = cluePaint.fontMetrics
    val textOffset = (fm.ascent + fm.descent) / 2f

    drawIntoCanvas { canvas ->
        for (row in 0..8) {
            for (col in 0..8) {
                val cx = col * cellSize + cellSize / 2f
                val cy = row * cellSize + cellSize / 2f - textOffset
                if (original[row][col] != 0) {
                    canvas.nativeCanvas.drawText(original[row][col].toString(), cx, cy, cluePaint)
                } else if (solved[row][col] != 0) {
                    canvas.nativeCanvas.drawText(solved[row][col].toString(), cx, cy, solvedPaint)
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
internal fun SudokuGridViewPreview() {
    val original = arrayOf(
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
    val solved = arrayOf(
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
    MyApplicationTheme {
        Surface {
            SudokuGridView(original = original, solved = solved, modifier = Modifier.padding(8.dp))
        }
    }
}
