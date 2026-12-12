package com.viral4k.studio

import android.app.Activity
import android.content.ContentValues
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.os.Environment
import android.os.Handler
import android.os.Looper
import android.provider.MediaStore
import android.graphics.Color
import android.view.Gravity
import android.widget.*
import androidx.media3.common.MediaItem
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.Brightness
import androidx.media3.effect.Contrast
import androidx.media3.effect.Presentation
import androidx.media3.transformer.*
import java.io.File
import java.io.FileInputStream

@UnstableApi
class MainActivity : Activity() {

    private var selectedVideo: Uri? = null
    private lateinit var status: TextView
    private lateinit var progress: ProgressBar
    private lateinit var editButton: Button
    private var transformer: Transformer? = null
    private val handler = Handler(Looper.getMainLooper())
    private val holder = ProgressHolder()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(24, 30, 24, 24)
            setBackgroundColor(Color.rgb(12, 14, 25))
        }

        val title = TextView(this).apply {
            text = "Viral4K AI Studio"
            textSize = 27f
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
        }
        layout.addView(title)

        val subtitle = TextView(this).apply {
            text = "Cinematic Video Enhancer"
            setTextColor(Color.LTGRAY)
            textSize = 15f
            gravity = Gravity.CENTER
        }
        layout.addView(subtitle)

        status = TextView(this).apply {
            text = "Select your video"
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            textSize = 16f
        }
        layout.addView(status)

        progress = ProgressBar(this, null,
            android.R.attr.progressBarStyleHorizontal).apply {
            max = 100
        }
        layout.addView(progress)

        val selectButton = Button(this).apply {
            text = "SELECT VIDEO"
            setOnClickListener {
                val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
                    type = "video/*"
                    addCategory(Intent.CATEGORY_OPENABLE)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                startActivityForResult(intent, 100)
            }
        }
        layout.addView(selectButton)

        editButton = Button(this).apply {
            text = "CINEMATIC + 4K EXPORT"
            isEnabled = false
            setOnClickListener { startEditing() }
        }
        layout.addView(editButton)

        val note = TextView(this).apply {
            text = "Original audio will be removed"
            setTextColor(Color.LTGRAY)
            gravity = Gravity.CENTER
        }
        layout.addView(note)

        setContentView(layout)
    }

    @Deprecated("Legacy picker callback")
    override fun onActivityResult(
        requestCode: Int,
        resultCode: Int,
        data: Intent?
    ) {
        super.onActivityResult(requestCode, resultCode, data)

        if (requestCode == 100 && resultCode == RESULT_OK) {
            selectedVideo = data?.data
            status.text = "Video selected successfully"
            editButton.isEnabled = true
        }
    }

    private fun startEditing() {
        val input = selectedVideo ?: return
        val folder = getExternalFilesDir(
            Environment.DIRECTORY_MOVIES
        ) ?: filesDir

        val output = File(
            folder,
            "Viral4K_${System.currentTimeMillis()}.mp4"
        )

        editButton.isEnabled = false
        status.text = "Processing video..."

        val effects = listOf(
            Presentation.createForHeight(2160),
            Brightness(0.025f),
            Contrast(0.12f)
        )

        val item = EditedMediaItem.Builder(
            MediaItem.fromUri(input)
        )
            .setRemoveAudio(true)
            .setEffects(Effects(emptyList(), effects))
            .build()

        val listener = object : Transformer.Listener {

            override fun onCompleted(
                composition: Composition,
                exportResult: ExportResult
            ) {
                handler.removeCallbacks(progressTask)
                progress.progress = 100
                saveVideo(output)
                status.text = "Export completed!"
                editButton.isEnabled = true
                Toast.makeText(
                    this@MainActivity,
                    "Video saved!",
                    Toast.LENGTH_LONG
                ).show()
            }

            override fun onError(
                composition: Composition,
                exportResult: ExportResult,
                exportException: ExportException
            ) {
                handler.removeCallbacks(progressTask)
                status.text = "Export failed: ${exportException.errorCodeName}"
                editButton.isEnabled = true
            }
        }

        transformer = Transformer.Builder(this)
            .addListener(listener)
            .build()

        try {
            transformer?.start(item, output.absolutePath)
            handler.post(progressTask)
        } catch (e: Exception) {
            status.text = "Error: ${e.message}"
            editButton.isEnabled = true
        }
    }

    private val progressTask = object : Runnable {
        override fun run() {
            val current = transformer ?: return
            if (current.getProgress(holder) ==
                Transformer.PROGRESS_STATE_AVAILABLE
            ) {
                progress.progress = holder.progress
                status.text = "Processing ${holder.progress}%"
            }
            handler.postDelayed(this, 500)
        }
    }

    private fun saveVideo(file: File) {
        try {
            val values = ContentValues().apply {
                put(MediaStore.Video.Media.DISPLAY_NAME, file.name)
                put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
                put(
                    MediaStore.Video.Media.RELATIVE_PATH,
                    "Movies/Viral4K"
                )
                put(MediaStore.Video.Media.IS_PENDING, 1)
            }

            val uri = contentResolver.insert(
                MediaStore.Video.Media.EXTERNAL_CONTENT_URI,
                values
            )

            if (uri != null) {
                contentResolver.openOutputStream(uri)?.use {
                    FileInputStream(file).use { input ->
                        input.copyTo(it)
                    }
                }

                val done = ContentValues().apply {
                    put(MediaStore.Video.Media.IS_PENDING, 0)
                }
                contentResolver.update(uri, done, null, null)
            }
            file.delete()
        } catch (e: Exception) {
            status.text = "Saved in app storage"
        }
    }

    override fun onDestroy() {
        handler.removeCallbacks(progressTask)
        super.onDestroy()
    }
}
