package com.photocutter.sample

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.photocutter.editor.ImageEditor
import com.photocutter.editor.ImageEditorConfig
import com.photocutter.editor.ImageEditorResult
import com.photocutter.editor.ui.theme.PhotoCutterTheme
import com.photocutter.sample.ui.UriImagePreview

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            PhotoCutterTheme {
                var resultMessage by remember { mutableStateOf(getString(R.string.result_placeholder)) }
                var sourceUri by remember { mutableStateOf<Uri?>(null) }
                var editedUri by remember { mutableStateOf<Uri?>(null) }

                Scaffold { padding ->
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(padding)
                            .padding(24.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Text(
                            text = "PhotoCutter Sample",
                            style = MaterialTheme.typography.headlineMedium
                        )

                        Button(
                            onClick = {
                                ImageEditor.launch(
                                    context = this@MainActivity,
                                    config = ImageEditorConfig(
                                        enableCrop = true,
                                        enableRotate = true,
                                        enableFlip = true,
                                        enableZoom = true,
                                        defaultCropAspectRatio = com.photocutter.editor.CropAspectRatio.FREE
                                    )
                                ) { result ->
                                    when (result) {
                                        is ImageEditorResult.Success -> {
                                            sourceUri = result.sourceUri
                                            editedUri = result.uri
                                            resultMessage = getString(R.string.edit_success)
                                            Toast.makeText(
                                                this@MainActivity,
                                                R.string.image_saved,
                                                Toast.LENGTH_SHORT
                                            ).show()
                                        }
                                        is ImageEditorResult.Cancelled -> {
                                            resultMessage = getString(R.string.edit_cancelled)
                                        }
                                        is ImageEditorResult.Error -> {
                                            resultMessage = getString(R.string.edit_error, result.message)
                                            sourceUri = null
                                            editedUri = null
                                        }
                                    }
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(getString(R.string.launch_compose))
                        }

                        Button(
                            onClick = {
                                startActivity(Intent(this@MainActivity, XmlEditorActivity::class.java))
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(getString(R.string.launch_xml))
                        }

                        Text(
                            text = resultMessage,
                            modifier = Modifier.fillMaxWidth(),
                            style = MaterialTheme.typography.bodyMedium
                        )

                        if (sourceUri != null || editedUri != null) {
                            Text(
                                text = getString(R.string.result_preview_title),
                                style = MaterialTheme.typography.titleMedium
                            )

                            UriImagePreview(
                                label = getString(R.string.original_photo),
                                uri = sourceUri,
                                heightDp = 180
                            )

                            UriImagePreview(
                                label = getString(R.string.edited_photo),
                                uri = editedUri,
                                heightDp = 220
                            )
                        }
                    }
                }
            }
        }
    }
}
