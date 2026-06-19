package com.photocutter.sample

import android.net.Uri
import android.os.Bundle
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
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.photocutter.editor.ui.theme.PhotoCutterTheme
import com.photocutter.sample.ui.UriImagePreview

/**
 * Shows the original and edited image after the XML editor flow completes.
 */
class EditorResultActivity : ComponentActivity() {

    companion object {
        const val EXTRA_SOURCE_URI = "extra_source_uri"
        const val EXTRA_EDITED_URI = "extra_edited_uri"
    }

    @OptIn(ExperimentalMaterial3Api::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val sourceUri = intent.getParcelableExtra(EXTRA_SOURCE_URI, Uri::class.java)
        val editedUri = intent.getParcelableExtra(EXTRA_EDITED_URI, Uri::class.java)

        setContent {
            PhotoCutterTheme {
                Scaffold(
                    topBar = {
                        TopAppBar(title = { Text("Edit Result") })
                    }
                ) { padding ->
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(padding)
                            .padding(16.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Text(
                            text = "Your edited photo is ready.",
                            style = MaterialTheme.typography.titleMedium
                        )

                        UriImagePreview(
                            label = getString(R.string.original_photo),
                            uri = sourceUri,
                            heightDp = 200
                        )

                        UriImagePreview(
                            label = getString(R.string.edited_photo),
                            uri = editedUri,
                            heightDp = 240
                        )

                        editedUri?.let { uri ->
                            Text(
                                text = getString(R.string.output_uri, uri.toString()),
                                style = MaterialTheme.typography.bodySmall
                            )
                        }

                        Button(
                            onClick = { finish() },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(getString(R.string.done))
                        }
                    }
                }
            }
        }
    }
}
