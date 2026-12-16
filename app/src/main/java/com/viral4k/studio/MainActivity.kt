package com.viral4k.studio

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import androidx.media3.common.MediaItem
import androidx.media3.transformer.Composition
import androidx.media3.transformer.EditedMediaItem
import androidx.media3.transformer.Effects
import androidx.media3.transformer.ExportException
import androidx.media3.transformer.ExportResult
import androidx.media3.transformer.Transformer
import androidx.media3.effect.Presentation

class MainActivity : ComponentActivity() {

    private lateinit var status: TextView

    private val videoPicker =
        registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
            uri?.let {
                exportVideo(it)
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(32, 48, 32, 32)
        }

        val title = TextView(this).apply {
            text = "Viral4K AI Studio"
            textSize = 26f
        }

        status = TextView(this).apply {
            text = "Select a video to begin editing"
            textSize = 16f
        }

        val button = Button(this).apply {
            text = "Select Video"
            setOnClickListener {
                videoPicker.launch(arrayOf("video/*"))
            }
        }

        layout.addView(title)
        layout.addView(status)
        layout.addView(button)

        setContentView(layout)
    }

    private fun exportVideo(uri: Uri) {
        try {
            status.text = "Processing video..."

            val outputFile = java.io.File(
                getExternalFilesDir(null),
                "Viral4K_Output.mp4"
            )

            val mediaItem = MediaItem.fromUri(uri)

            val editedItem = EditedMediaItem.Builder(mediaItem)
                .setEffects(
                    Effects(
                        emptyList(),
                        listOf(Presentation.createForHeight(2160))
                    )
                )
                .setRemoveAudio(true)
                .build()

            val transformer = Transformer.Builder(this)
                .addListener(object : Transformer.Listener {
                    override fun onCompleted(
                        composition: Composition,
                        exportResult: ExportResult
                    ) {
                        status.text = "Video export completed!"
                        Toast.makeText(
                            this@MainActivity,
                            "Saved: ${outputFile.absolutePath}",
                            Toast.LENGTH_LONG
                        ).show()
                    }

                    override fun onError(
                        composition: Composition,
                        exportResult: ExportResult,
                        exportException: ExportException
                    ) {
                        status.text = "Export failed: ${exportException.message}"
                    }
                })
                .build()

            transformer.start(editedItem, outputFile.absolutePath)

        } catch (e: Exception) {
            status.text = "Error: ${e.message}"
        }
    }
}
