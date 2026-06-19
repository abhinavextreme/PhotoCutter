package com.photocutter.sample

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import com.photocutter.editor.ImageEditorConfig
import com.photocutter.editor.ImageEditorResult
import com.photocutter.editor.util.ImageEditorPermissions
import com.photocutter.editor.view.ImageEditorView

/**
 * Demonstrates the View-based [ImageEditorView] API with XML layouts.
 */
class XmlEditorActivity : AppCompatActivity() {

    private lateinit var editorView: ImageEditorView

    private val documentPicker = registerForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri == null) {
            finish()
            return@registerForActivityResult
        }
        ImageEditorPermissions.persistReadPermission(this, uri)
        editorView.setSourceUri(
            uri,
            ImageEditorConfig(
                enableCrop = true,
                enableRotate = true,
                enableFlip = true,
                enableZoom = true
            )
        )
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_xml_editor)
        editorView = findViewById(R.id.imageEditor)

        editorView.setOnResultListener { result ->
            when (result) {
                is ImageEditorResult.Success -> {
                    startActivity(
                        Intent(this, EditorResultActivity::class.java).apply {
                            putExtra(EditorResultActivity.EXTRA_SOURCE_URI, result.sourceUri)
                            putExtra(EditorResultActivity.EXTRA_EDITED_URI, result.uri)
                        }
                    )
                    finish()
                }
                is ImageEditorResult.Cancelled -> finish()
                is ImageEditorResult.Error -> {
                    Toast.makeText(this, result.message, Toast.LENGTH_LONG).show()
                }
            }
        }

        if (savedInstanceState == null) {
            documentPicker.launch(arrayOf("image/*"))
        }
    }
}
