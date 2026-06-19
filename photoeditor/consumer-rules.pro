# Keep public API surface for consumers using ProGuard/R8.
-keep class com.photocutter.editor.api.** { *; }
-keep class com.photocutter.editor.ImageEditor { *; }
-keep class com.photocutter.editor.ImageEditorConfig { *; }
-keep class com.photocutter.editor.ImageEditorResult { *; }
-keep class com.photocutter.editor.ImageEditorResult$* { *; }
-keep class com.photocutter.editor.CropAspectRatio { *; }
-keep class com.photocutter.editor.ImageEditorActivity { *; }
-keep class com.photocutter.editor.view.ImageEditorView { *; }
-keep class com.photocutter.editor.contract.** { *; }
