package com.example.myapplication.ui.screen

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.myapplication.ui.component.SudokuGridView
import com.example.myapplication.ui.theme.MyApplicationTheme
import com.example.myapplication.viewmodel.SudokuUiState

@Composable
fun ResultScreen(
    state: SudokuUiState.Solved,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxSize().padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text("解答完了", style = MaterialTheme.typography.headlineMedium)
        Spacer(Modifier.height(4.dp))
        Text(
            "紫色の数字が解答です",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(16.dp))
        SudokuGridView(
            original = state.original,
            solved = state.solved,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp)
        )
        Spacer(Modifier.height(24.dp))
        Button(onClick = onRetry) {
            Text("もう一度撮影する")
        }
    }
}

private val sampleOriginal = arrayOf(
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

private val sampleSolved = arrayOf(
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

@Preview(showBackground = true, showSystemUi = true)
@Composable
internal fun ResultScreenPreview() {
    MyApplicationTheme {
        Surface {
            ResultScreen(
                state = SudokuUiState.Solved(sampleOriginal, sampleSolved),
                onRetry = {}
            )
        }
    }
}
