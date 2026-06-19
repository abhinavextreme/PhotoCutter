# Integration Guide — Use PhotoCutter in Any Android Project

This guide matches the **working sample app** (`:sample` module) so you get the same pick → edit → preview output in your own app.

---

## Option A — Copy the library module (recommended for local use)

### Step 1: Copy files into your project

Copy the entire `photoeditor/` folder from this repo into your Android project root:

```
YourApp/
├── app/
├── photoeditor/          ← copy this folder
├── settings.gradle.kts
└── gradle/
    └── libs.versions.toml   ← merge catalog entries (see Step 2)
```

### Step 2: Register the module

**`settings.gradle.kts`**

```kotlin
include(":app")
include(":photoeditor")
```

### Step 3: Add Gradle catalog entries (if you use `libs.versions.toml`)

Merge the `[versions]`, `[libraries]`, and `[plugins]` sections from this repo’s  
`gradle/libs.versions.toml` into yours, **or** ensure your root `build.gradle.kts` applies:

```kotlin
plugins {
    alias(libs.plugins.android.library) apply false
    alias(libs.plugins.kotlin.android) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.kotlin.serialization) apply false
}
```

Minimum host requirements:

| Setting | Value |
|---------|--------|
| `minSdk` | **30** or higher |
| `compileSdk` | **35** |
| Java | **17** |
| Kotlin | **2.0+** |

### Step 4: Depend on the library

**`app/build.gradle.kts`**

```kotlin
dependencies {
    implementation(project(":photoeditor"))

    // If your app uses Compose (recommended for result preview):
    implementation(platform(libs.compose.bom))
    implementation(libs.compose.material3)
    implementation(libs.compose.foundation)
    implementation(libs.androidx.activity.compose)
}
```

Enable Compose in your app if it uses Compose UI:

```kotlin
android {
    buildFeatures {
        compose = true
    }
}
```

### Step 5: No extra permissions required

The library merges:

- Photo/document picker `<queries>` (Android 11+)
- `FileProvider` at `${applicationId}.photocutter.fileprovider` for saved output

You do **not** need `READ_EXTERNAL_STORAGE` for the picker flow.

---

## Option B — Published dependency (Maven / JitPack)

After publishing (see [PUBLISHING.md](PUBLISHING.md)):

```kotlin
dependencies {
    implementation("com.photocutter:photoeditor:1.0.0")
}
```

---

## Integration patterns (same as sample app)

### 1. Compose app — pick, edit, show result (exact sample behavior)

Use a **`ComponentActivity`** (`AppCompatActivity` also works).

```kotlin
class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            var sourceUri by remember { mutableStateOf<Uri?>(null) }
            var editedUri by remember { mutableStateOf<Uri?>(null) }

            Column {
                Button(onClick = {
                    ImageEditor.launch(
                        context = this@MainActivity,
                        config = ImageEditorConfig(
                            enableCrop = true,
                            enableRotate = true,
                            enableFlip = true,
                            enableZoom = true
                        )
                    ) { result ->
                        when (result) {
                            is ImageEditorResult.Success -> {
                                sourceUri = result.sourceUri   // original
                                editedUri = result.uri         // saved edit
                            }
                            is ImageEditorResult.Cancelled -> { /* user closed */ }
                            is ImageEditorResult.Error -> { /* show result.message */ }
                        }
                    }
                }) {
                    Text("Pick & Edit Photo")
                }

                // Show previews (copy UriImagePreview from sample or use Coil/Glide)
                UriImagePreview(label = "Original", uri = sourceUri)
                UriImagePreview(label = "Edited", uri = editedUri)
            }
        }
    }
}
```

**Result URIs:**

| Field | Meaning |
|-------|---------|
| `result.sourceUri` | URI from gallery/picker |
| `result.uri` | Edited image saved to app cache (content URI via FileProvider) |

Read the edited image anywhere in your app:

```kotlin
contentResolver.openInputStream(result.uri)?.use { input ->
    val bitmap = BitmapFactory.decodeStream(input)
    imageView.setImageBitmap(bitmap)
}
```

---

### 2. Compose — Activity Result API (lifecycle-safe)

```kotlin
val editorLauncher = rememberLauncherForActivityResult(
    contract = ImageEditor.createContract(
        ImageEditorConfig(enableCrop = true, enableRotate = true)
    )
) { result ->
    if (result is ImageEditorResult.Success) {
        editedUri = result.uri
    }
}

Button(onClick = { editorLauncher.launch(Unit) }) {
    Text("Edit photo")
}
```

---

### 3. Fragment

```kotlin
private val editorLauncher = ImageEditor.registerForResult(
    fragment = this,
    config = ImageEditorConfig()
) { result ->
    when (result) {
        is ImageEditorResult.Success -> showEditedImage(result.uri)
        else -> { /* handle */ }
    }
}

fun openEditor() {
    editorLauncher.launch(Unit)
}
```

---

### 4. XML / ViewBinding — embed editor in layout

**`res/layout/activity_edit.xml`**

```xml
<com.photocutter.editor.view.ImageEditorView
    android:id="@+id/imageEditor"
    android:layout_width="match_parent"
    android:layout_height="match_parent" />
```

**Activity**

```kotlin
class EditActivity : AppCompatActivity() {

    private val picker = registerForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri == null) { finish(); return@registerForActivityResult }
        ImageEditorPermissions.persistReadPermission(this, uri)
        findViewById<ImageEditorView>(R.id.imageEditor).setSourceUri(
            uri,
            ImageEditorConfig(enableCrop = true, enableRotate = true)
        )
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_edit)

        findViewById<ImageEditorView>(R.id.imageEditor).setOnResultListener { result ->
            when (result) {
                is ImageEditorResult.Success -> {
                    // Show edited image
                    showResultScreen(result.sourceUri, result.uri)
                    finish()
                }
                is ImageEditorResult.Cancelled -> finish()
                is ImageEditorResult.Error -> Toast.makeText(this, result.message, Toast.LENGTH_LONG).show()
            }
        }

        picker.launch(arrayOf("image/*"))
    }
}
```

`ImageEditorView` **must** be inside an `Activity` (not Application context).

---

### 5. Skip picker — edit an existing URI

```kotlin
ImageEditor.launchWithUri(
    context = this,
    sourceUri = existingUri,
    config = ImageEditorConfig()
) { result ->
    if (result is ImageEditorResult.Success) {
        useEditedImage(result.uri)
    }
}
```

Call `ImageEditorPermissions.persistReadPermission(context, existingUri)` first if the URI came from `OpenDocument`.

---

## Show the edited photo (copy from sample)

Copy these files from the sample module into your app for the same preview UI:

- `sample/.../ui/UriImagePreview.kt` — loads any URI into a Compose `Image`

Or use **Coil**:

```kotlin
AsyncImage(
    model = editedUri,
    contentDescription = "Edited photo",
    modifier = Modifier.fillMaxWidth().height(220.dp),
    contentScale = ContentScale.Fit
)
```

Or **Glide** in XML:

```kotlin
Glide.with(this).load(result.uri).into(imageView)
```

---

## Configuration reference

```kotlin
ImageEditorConfig(
    enableCrop = true,
    enableRotate = true,
    enableFlip = true,
    enableZoom = true,
    maxOutputDimension = 4096,           // max width/height of output
    outputFormat = ImageEditorConfig.OutputFormat.JPEG,  // JPEG | PNG | WEBP
    defaultCropAspectRatio = CropAspectRatio.FREE,       // FREE | SQUARE | RATIO_4_3 | RATIO_16_9 | CUSTOM
    customCropAspectRatio = 1.5f,        // only when CUSTOM
    theme = ImageEditorConfig.EditorTheme.SYSTEM         // SYSTEM | LIGHT | DARK
)
```

---

## Checklist — “exact working output” like the sample

- [ ] `photoeditor` module included and `implementation(project(":photoeditor"))` added  
- [ ] App `minSdk >= 30`  
- [ ] Launch from **`ComponentActivity`** / **`AppCompatActivity`**  
- [ ] Handle `ImageEditorResult.Success` and read **`result.uri`**  
- [ ] Display with `contentResolver`, Coil, Glide, or `UriImagePreview`  
- [ ] For XML flow: call **`ImageEditorPermissions.persistReadPermission`** after picking  
- [ ] Rebuild app after adding the module (`Build → Rebuild Project`)

---

## Troubleshooting

| Problem | Fix |
|---------|-----|
| “No gallery or file picker” | Update to latest library; emulators use document picker fallback automatically |
| “Unable to open image” | Ensure `persistReadPermission` after pick; use `ImageEditorView` inside an Activity |
| `ImageEditor.launch requires ComponentActivity` | Use `ImageEditor.createContract()` + `registerForActivityResult` from Fragments |
| Blank preview for edited URI | `result.uri` is a FileProvider URI — load via `contentResolver` or Coil/Glide, not file path |
| ProGuard / R8 | Consumer rules are bundled; no extra config needed |

---

## Minimal one-file reference

See the working sample:

- **Compose flow:** `sample/.../MainActivity.kt`  
- **XML flow:** `sample/.../XmlEditorActivity.kt` + `EditorResultActivity.kt`  
- **Preview composable:** `sample/.../ui/UriImagePreview.kt`

Run the sample locally to verify:

```bash
./gradlew :sample:installDebug
```
