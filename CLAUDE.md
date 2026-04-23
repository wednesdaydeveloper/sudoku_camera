# CLAUDE.md

このファイルは、リポジトリ内のコードを扱う際に Claude Code (claude.ai/code) へのガイダンスを提供します。

## プロジェクト概要

数独をカメラで撮影して解くAndroidアプリ（sudoku_camera）。処理の流れ: カメラ撮影 → ML Kit OCR → グリッド解析 → バックトラッキングソルバー → 結果表示。

- **minSdk / targetSdk**: 36
- **言語**: Kotlin、Jetpack Compose
- **ビルドシステム**: Gradle（バージョンカタログ `gradle/libs.versions.toml` 使用）

## ビルド・テストコマンド

```bash
# デバッグAPKのビルド
./gradlew assembleDebug

# 接続中のデバイスにインストール
./gradlew installDebug

# ユニットテストの実行
./gradlew test

# 特定のユニットテストクラスを実行
./gradlew test --tests "com.example.myapplication.ExampleUnitTest"

# インストルメンテッドテストの実行（デバイスまたはエミュレータが必要）
./gradlew connectedAndroidTest
```

## アーキテクチャ

### ステートマシン（ナビゲーションライブラリなし）

`SudokuViewModel` は単一の `StateFlow<SudokuUiState>` を公開する。`MainActivity` はその状態に応じて表示画面を切り替える:

```
CameraReady → (撮影) → Processing → Solved
                                   ↘ SolveError
```

`onRetry()` で状態を `CameraReady` にリセット。バックスタックやナビゲーションコンポーネントは使用しない。

### `SudokuViewModel.onCaptureImage` の処理パイプライン

1. `ImageProxy.imageInfo.rotationDegrees` に合わせてビットマップを回転
2. `OcrProcessor.process(bitmap)` — 画像を最大1024pxにスケール後、ML Kit でテキスト認識し、`List<OcrToken>`（数字＋元画像座標系のバウンディングボックス）を返す
3. トークンが17個未満なら拒否（数独が一意に解けるための最低ヒント数）
4. `GridParser.parse(tokens)` — バウンディングボックスの中心座標を絶対ピクセルではなく相対座標で9×9グリッド位置にマッピング。行・列・ボックスの重複チェックを行い、失敗時は `null` を返す
5. `SudokuSolver.solve(grid)` — 標準的なバックトラッキング。解けない場合は `null` を返す

### 主要クラス

| クラス | 役割 |
|---|---|
| `SudokuViewModel` | パイプライン全体を制御し、`viewModelScope` でコルーチンを管理 |
| `CameraManager` | CameraXのセットアップ（プレビュー＋`ImageCapture`）。ViewModelではなく`CameraScreen`内の`remember`で生成 |
| `OcrProcessor` | シングルトン。ML Kitの認識器を`suspendCoroutine`でラップ |
| `GridParser` | 純粋関数。トークン→グリッドのマッピング。`validate()`を単独でも公開 |
| `SudokuSolver` | 純粋関数。インプレース解法の前に入力をディープコピー |
| `SudokuGridView` | Canvasベースのコンポーザブル。元のヒントは`onSurface`色、解答数字は`primary`色（紫）で表示 |

### スレッディング

重い処理はすべて `withContext` で `Dispatchers.Default` 上で実行。`OcrProcessor` 内のML Kitコールバックは、CameraXの要件によりメインエグゼキュータ上でコルーチンを再開する。
