# PhotoCutter Image Editor

Production-ready Android library for **image selection** and **editing**, built with Kotlin, Jetpack Compose, and Material 3.

Supports **Android API 30+** with the modern Photo Picker on Android 13+ and document picker fallback on older devices.

## Features

- **Image selection** — Android Photo Picker (API 33+) with backward-compatible document picker
- **Built-in editor** — zoom, pan, rotate (90° + free gesture), crop (Free, 1:1, 4:3, 16:9, Custom), flip, undo/redo, reset
- **Jetpack Compose UI** — Material 3, dark mode, tablet & landscape support
- **View-based API** — embed `ImageEditorView` in XML layouts
- **MVVM architecture** — StateFlow, Coroutines, lifecycle-aware ViewModel
- **Performance** — bitmap sampling, background transforms, OOM-safe loading
- **Extensible** — plugin registry for future tools (draw, text, filters, etc.)
- **DI-ready** — factory provider for Hilt/Koin integration

## Quick Start

**Full step-by-step guide for other projects:** [INTEGRATION.md](INTEGRATION.md)

### 1. Add the dependency

**Gradle (project dependency during development):**

```kotlin
// settings.gradle.kts
include(":photoeditor")

// app/build.gradle.kts
dependencies {
    implementation(project(":photoeditor"))
}
```

**Maven Central (after publishing):**

```kotlin
dependencies {
    implementation("com.photocutter:photoeditor:1.0.0")
}
```

**JitPack:**

```kotlin
// settings.gradle.kts
maven { url = uri("https://jitpack.io") }

// app/build.gradle.kts
dependencies {
    implementation("com.github.YOUR_ORG.PhotoCutter:photoeditor:1.0.0")
}
```

### 2. Launch the editor

```kotlin
ImageEditor.launch(
    context = this, // ComponentActivity required
    config = ImageEditorConfig(
        enableCrop = true,
        enableRotate = true,
        enableFlip = true,
        enableZoom = true
    )
) { result ->
    when (result) {
        is ImageEditorResult.Success -> {
            val sourceUri = result.sourceUri   // original gallery URI
            val editedUri = result.uri         // saved edited output URI
        }
        is ImageEditorResult.Error -> { /* handle error */ }
        is ImageEditorResult.Cancelled -> { /* user dismissed */ }
    }
}
```

### 3. Activity Result API (Fragments / Compose)

```kotlin
val editorLauncher = registerForActivityResult(
    contract = ImageEditor.createContract(
        ImageEditorConfig(enableCrop = true)
    )
) { result -> /* handle result */ }

editorLauncher.launch(Unit)
```

### 4. Edit a known URI (skip picker)

```kotlin
ImageEditor.launchWithUri(
    context = this,
    sourceUri = existingUri,
    config = ImageEditorConfig()
) { result -> /* ... */ }
```

### 5. XML / View integration

```xml
<com.photocutter.editor.view.ImageEditorView
    android:id="@+id/imageEditor"
    android:layout_width="match_parent"
    android:layout_height="match_parent" />
```

```kotlin
imageEditor.setSourceUri(uri, ImageEditorConfig())
imageEditor.setOnResultListener { result ->
    when (result) {
        is ImageEditorResult.Success -> { /* use result.uri */ }
        else -> { /* ... */ }
    }
}
```

## Configuration

| Property | Default | Description |
|----------|---------|-------------|
| `enableCrop` | `true` | Crop tool with aspect ratios |
| `enableRotate` | `true` | 90° rotation + free gesture rotation |
| `enableFlip` | `true` | Horizontal / vertical flip |
| `enableZoom` | `true` | Pinch zoom and pan |
| `maxOutputDimension` | `4096` | Max output image dimension |
| `outputFormat` | `JPEG` | JPEG, PNG, or WEBP |
| `defaultCropAspectRatio` | `FREE` | Initial crop ratio |
| `theme` | `SYSTEM` | SYSTEM, LIGHT, or DARK |

## Architecture

```
photoeditor/
├── api/           Public contracts
├── picker/        Photo Picker + legacy fallback
├── viewmodel/     MVVM + StateFlow
├── ui/compose/    Compose editor screens
├── view/          XML-compatible ImageEditorView
├── internal/      Bitmap processing, launcher
├── model/         EditState, EditHistory, tool plugins
└── di/            DI factory providers
```

## Sample App

Run the included sample module:

```bash
./gradlew :sample:installDebug
```

## Testing

```bash
./gradlew :photoeditor:test
```

## Publishing

See [PUBLISHING.md](PUBLISHING.md) for Maven Central and JitPack instructions.

## Requirements

- Android Gradle Plugin 8.7+
- Kotlin 2.0+
- minSdk 30
- compileSdk 35

## License

Apache License 2.0
