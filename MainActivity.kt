
package com.deepakdabi.smartcctv

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import android.os.Environment
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.video.FileOutputOptions
import androidx.camera.video.Quality
import androidx.camera.video.QualitySelector
import androidx.camera.video.Recorder
import androidx.camera.video.Recording
import androidx.camera.video.VideoCapture
import androidx.camera.video.VideoRecordEvent
import androidx.camera.view.PreviewView
import androidx.core.content.ContextCompat
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : ComponentActivity() {

    private lateinit var preview: PreviewView
    private lateinit var status: TextView
    private lateinit var onOff: Button
    private lateinit var record: Button

    private var provider: ProcessCameraProvider? = null
    private var capture: VideoCapture<Recorder>? = null
    private var recording: Recording? = null
    private var cameraOn = false
    private var lens = CameraSelector.LENS_FACING_BACK

    private val permission = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) startCamera()
        else show("Camera permission जरूरी है")
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(20, 30, 20, 20)
            setBackgroundColor(0xFF080D17.toInt())
        }

        val heading = TextView(this).apply {
            text = "DEEPAK DABI SMART CCTV PRO"
            textSize = 21f
            setTextColor(0xFF41D9FF.toInt())
        }

        status = TextView(this).apply {
            text = "CCTV OFFLINE"
            textSize = 16f
            setTextColor(0xFFFFFFFF.toInt())
            setPadding(0, 15, 0, 15)
        }

        preview = PreviewView(this).apply {
            scaleType = PreviewView.ScaleType.FILL_CENTER
        }

        onOff = Button(this).apply {
            text = "CAMERA ON"
            setOnClickListener {
                if (cameraOn) stopCamera() else requestCamera()
            }
        }

        record = Button(this).apply {
            text = "START RECORDING"
            isEnabled = false
            setOnClickListener {
                if (recording == null) startRecording()
                else stopRecording()
            }
        }

        val switch = Button(this).apply {
            text = "FRONT / BACK CAMERA"
            setOnClickListener {
                lens = if (lens == CameraSelector.LENS_FACING_BACK)
                    CameraSelector.LENS_FACING_FRONT
                else CameraSelector.LENS_FACING_BACK

                if (cameraOn) startCamera()
            }
        }

        layout.addView(heading)
        layout.addView(status)
        layout.addView(
            preview,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                0, 1f
            )
        )
        layout.addView(onOff)
        layout.addView(record)
        layout.addView(switch)

        setContentView(layout)
    }

    private fun requestCamera() {
        if (ContextCompat.checkSelfPermission(
                this, Manifest.permission.CAMERA
            ) == PackageManager.PERMISSION_GRANTED
        ) startCamera()
        else permission.launch(Manifest.permission.CAMERA)
    }

    private fun startCamera() {
        val future = ProcessCameraProvider.getInstance(this)

        future.addListener({
            try {
                val cameraProvider = future.get()
                provider = cameraProvider

                val previewUseCase = Preview.Builder().build()
                previewUseCase.setSurfaceProvider(
                    preview.surfaceProvider
                )

                val recorder = Recorder.Builder()
                    .setQualitySelector(
                        QualitySelector.from(Quality.HD)
                    )
                    .build()

                capture = VideoCapture.withOutput(recorder)

                val selector = CameraSelector.Builder()
                    .requireLensFacing(lens)
                    .build()

                cameraProvider.unbindAll()

                cameraProvider.bindToLifecycle(
                    this,
                    selector,
                    previewUseCase,
                    capture
                )

                cameraOn = true
                onOff.text = "CAMERA OFF"
                record.isEnabled = true
                status.text = "● LIVE CCTV"

            } catch (e: Exception) {
                show("Camera error: ${e.message}")
            }
        }, ContextCompat.getMainExecutor(this))
    }

    private fun stopCamera() {
        stopRecording()
        provider?.unbindAll()
        cameraOn = false
        onOff.text = "CAMERA ON"
        record.isEnabled = false
        status.text = "CCTV OFFLINE"
    }

    private fun startRecording() {
        val video = capture ?: return

        val folder = File(
            getExternalFilesDir(Environment.DIRECTORY_MOVIES),
            "DEEPAK_DABI_CCTV"
        )

        if (!folder.exists()) folder.mkdirs()

        val time = SimpleDateFormat(
            "yyyyMMdd_HHmmss",
            Locale.US
        ).format(Date())

        val file = File(folder, "CCTV_$time.mp4")

        val options = FileOutputOptions.Builder(file).build()

        recording = video.output
            .prepareRecording(this, options)
            .start(ContextCompat.getMainExecutor(this)) { event ->

                when (event) {
                    is VideoRecordEvent.Start -> {
                        record.text = "STOP RECORDING"
                        status.text = "● RECORDING LIVE"
                    }

                    is VideoRecordEvent.Finalize -> {
                        recording = null
                        record.text = "START RECORDING"

                        if (!event.hasError()) {
                            status.text = "VIDEO SAVED"
                            show("CCTV Video Saved")
                        } else {
                            show("Recording error")
                        }
                    }
                }
            }
    }

    private fun stopRecording() {
        recording?.stop()
        recording = null
        record.text = "START RECORDING"
    }

    private fun show(message: String) {
        Toast.makeText(
            this, message, Toast.LENGTH_LONG
        ).show()
        status.text = message
    }

    override fun onDestroy() {
        stopRecording()
        provider?.unbindAll()
        super.onDestroy()
    }
}
