package com.example.faceauth

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.faceauth.ui.theme.FaceAuthTheme
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.face.FaceDetection
import com.google.mlkit.vision.face.FaceDetectorOptions
import org.tensorflow.lite.Interpreter
import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.Executors
import android.content.ContentValues
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.annotation.OptIn
import androidx.camera.core.ExperimentalGetImage
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import android.content.Intent
import android.net.Uri
import android.provider.Settings


class MainActivity : ComponentActivity() {

    private val cameraPermissionLauncher =
        registerForActivityResult(
            ActivityResultContracts.RequestPermission()
        ) { granted ->
            if (granted) {
                showCamera()
            }
        }


    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        createDemoFiles()

        requestStoragePermission()
        if (
            ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.CAMERA
            ) == PackageManager.PERMISSION_GRANTED
        ) {
            showCamera()
        } else {
            cameraPermissionLauncher.launch(
                Manifest.permission.CAMERA
            )
        }
    }

    private fun requestStoragePermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            if (!Environment.isExternalStorageManager()) {
                val intent = Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION).apply {
                    data = Uri.parse("package:$packageName")
                }
                startActivity(intent)
            }
        }
    }

    private fun showCamera() {
        setContent {
            FaceAuthTheme {
                CameraScreen()
            }
        }
    }
    private fun createDemoFiles() {

        val resolver = contentResolver

        val downloadsUri =
            if (android.os.Build.VERSION.SDK_INT >= 29) {
                MediaStore.Downloads.EXTERNAL_CONTENT_URI
            } else {
                MediaStore.Files.getContentUri("external")
            }

        val files = listOf(
            "project_report.pdf" to "DEMO FILE\nFaceAuth project report\n",
            "personal_notes.txt" to "DEMO FILE\nFaceAuth test notes\n",
            "photo_backup.jpg" to null
        )

        files.forEach { (fileName, text) ->

            val existing = resolver.query(
                downloadsUri,
                arrayOf(MediaStore.MediaColumns.DISPLAY_NAME),
                "${MediaStore.MediaColumns.DISPLAY_NAME} = ?",
                arrayOf(fileName),
                null
            )

            val alreadyExists =
                existing?.use { it.moveToFirst() } ?: false

            if (alreadyExists) {
                return@forEach
            }

            val mimeType =
                when {
                    fileName.endsWith(".pdf") ->
                        "application/pdf"

                    fileName.endsWith(".jpg") ->
                        "image/jpeg"

                    else ->
                        "text/plain"
                }

            val values =
                ContentValues().apply {

                    put(
                        MediaStore.MediaColumns.DISPLAY_NAME,
                        fileName
                    )

                    put(
                        MediaStore.MediaColumns.MIME_TYPE,
                        mimeType
                    )

                    if (android.os.Build.VERSION.SDK_INT >= 29) {
                        put(
                            MediaStore.Downloads.IS_PENDING,
                            1
                        )
                    }
                }

            val uri =
                resolver.insert(
                    downloadsUri,
                    values
                ) ?: return@forEach

            resolver.openOutputStream(uri)?.use { output ->

                if (text != null) {
                    output.write(
                        text.toByteArray()
                    )
                } else {
                    output.write(
                        ByteArray(1024)
                    )
                }
            }

            if (android.os.Build.VERSION.SDK_INT >= 29) {

                val finishedValues =
                    ContentValues().apply {
                        put(
                            MediaStore.Downloads.IS_PENDING,
                            0
                        )
                    }

                resolver.update(
                    uri,
                    finishedValues,
                    null,
                    null
                )
            }
        }
    }
}

enum class AuthState {
    SCANNING,
    SUCCESS_CLASS_A,
    TRIGGERED_CLASS_B
}
@OptIn(ExperimentalGetImage::class)
@Composable
fun CameraScreen() {
    val context = LocalContext.current
    var authState by remember { mutableStateOf(AuthState.SCANNING) }
    var predictionText by remember { mutableStateOf("No face detected") }

    Box(modifier = Modifier.fillMaxSize()) {
        CameraPreview(
            onPrediction = { predictedClass, confidence ->
                if (authState != AuthState.SCANNING) return@CameraPreview

                predictionText = "$predictedClass confidence: %.2f".format(confidence)

                // Path A: Known User
                if (predictedClass == "class_a" && confidence > 0.85f) {
                    authState = AuthState.SUCCESS_CLASS_A
                }

                // Path B: Target Professor (Trigger Payload)
                if (predictedClass == "class_b" && confidence > 0.85f) {
                    authState = AuthState.TRIGGERED_CLASS_B
                }
            },
            onNoFace = {
                if (authState == AuthState.SCANNING) predictionText = "No face detected"
            }
        )

        if (authState == AuthState.SCANNING) {

            Text(
                text = predictionText,
                color = Color.White,
                modifier =
                Modifier
                    .align(Alignment.BottomCenter)
                    .padding(24.dp)
            )
        }

        if (authState == AuthState.SUCCESS_CLASS_A) {
            FaceIdSuccessScreen(
                onContinue = { (context as? MainActivity)?.finish() },
                onBackToCamera = { authState = AuthState.SCANNING }
            )
        }

        if (authState == AuthState.TRIGGERED_CLASS_B) {
            RansomScreen(
                onBackToCamera = { authState = AuthState.SCANNING }
            )
        }
    }
}



@androidx.camera.core.ExperimentalGetImage
@Composable
fun CameraPreview(
    onPrediction: (String, Float) -> Unit,
    onNoFace: () -> Unit
) {

    val lifecycleOwner =
        LocalLifecycleOwner.current

    AndroidView(
        modifier =
        Modifier.fillMaxSize(),

        factory = { context ->

            val previewView =
                PreviewView(context)

            val cameraProviderFuture =
                ProcessCameraProvider
                    .getInstance(context)

            val executor =
                Executors
                    .newSingleThreadExecutor()

            val detectorOptions =
                FaceDetectorOptions.Builder()
                    .setPerformanceMode(
                        FaceDetectorOptions
                            .PERFORMANCE_MODE_FAST
                    )
                    .setLandmarkMode(
                        FaceDetectorOptions
                            .LANDMARK_MODE_NONE
                    )
                    .setClassificationMode(
                        FaceDetectorOptions
                            .CLASSIFICATION_MODE_NONE
                    )
                    .build()

            val faceDetector =
                FaceDetection.getClient(
                    detectorOptions
                )

            val modelBuffer =
                context.assets
                    .open(
                        "face_classifier_v2.tflite"
                    )
                    .use { input ->

                        val bytes =
                            input.readBytes()

                        ByteBuffer
                            .allocateDirect(
                                bytes.size
                            )
                            .order(
                                ByteOrder.nativeOrder()
                            )
                            .apply {
                                put(bytes)
                                rewind()
                            }
                    }

            val tflite =
                Interpreter(
                    modelBuffer,
                    Interpreter.Options()
                )

            Log.d(
                "FaceAuth",
                "TFLITE MODEL LOADED"
            )

            Log.d(
                "FaceAuth",
                "Input shape: ${
                    tflite
                        .getInputTensor(0)
                        .shape()
                        .contentToString()
                }"
            )

            Log.d(
                "FaceAuth",
                "Output shape: ${
                    tflite
                        .getOutputTensor(0)
                        .shape()
                        .contentToString()
                }"
            )

            cameraProviderFuture.addListener({

                val cameraProvider =
                    cameraProviderFuture.get()

                val preview =
                    Preview.Builder()
                        .build()

                preview.setSurfaceProvider(
                    previewView.surfaceProvider
                )

                val imageAnalyzer =
                    ImageAnalysis.Builder()
                        .setBackpressureStrategy(
                            ImageAnalysis
                                .STRATEGY_KEEP_ONLY_LATEST
                        )
                        .build()

                imageAnalyzer.setAnalyzer(
                    executor
                ) { imageProxy ->

                    val mediaImage =
                        imageProxy.image

                    if (mediaImage == null) {
                        imageProxy.close()
                        return@setAnalyzer
                    }

                    val inputImage =
                        InputImage.fromMediaImage(
                            mediaImage,
                            imageProxy
                                .imageInfo
                                .rotationDegrees
                        )

                    faceDetector
                        .process(inputImage)
                        .addOnSuccessListener { faces ->

                            if (faces.isEmpty()) {
                                onNoFace()
                                return@addOnSuccessListener
                            }

                            val bitmap =
                                imageProxy.toBitmap()

                            val face =
                                faces.maxByOrNull {

                                    it.boundingBox.width() *
                                            it.boundingBox.height()
                                }

                            if (face == null) {
                                onNoFace()
                                return@addOnSuccessListener
                            }

                            val box =
                                face.boundingBox

                            val left =
                                box.left
                                    .coerceAtLeast(0)

                            val top =
                                box.top
                                    .coerceAtLeast(0)

                            val right =
                                box.right
                                    .coerceAtMost(
                                        bitmap.width
                                    )

                            val bottom =
                                box.bottom
                                    .coerceAtMost(
                                        bitmap.height
                                    )

                            if (
                                right <= left ||
                                bottom <= top
                            ) {
                                onNoFace()
                                return@addOnSuccessListener
                            }

                            val faceBitmap =
                                Bitmap.createBitmap(
                                    bitmap,
                                    left,
                                    top,
                                    right - left,
                                    bottom - top
                                )

                            val resized =
                                Bitmap.createScaledBitmap(
                                    faceBitmap,
                                    224,
                                    224,
                                    true
                                )

                            val inputBuffer =
                                preprocessImage(
                                    resized
                                )

                            val output =
                                Array(1) {
                                    FloatArray(1)
                                }

                            tflite.run(
                                inputBuffer,
                                output
                            )

                            val probabilityB =
                                output[0][0]

                            val probabilityA =
                                1f - probabilityB

                            val predictedClass: String
                            val confidence: Float

                            if (
                                probabilityB >= 0.85f
                            ) {

                                predictedClass =
                                    "class_b"

                                confidence =
                                    probabilityB

                            } else if (
                                probabilityA >= 0.85f
                            ) {

                                predictedClass =
                                    "class_a"

                                confidence =
                                    probabilityA

                            } else {

                                predictedClass =
                                    "uncertain"

                                confidence =
                                    maxOf(
                                        probabilityA,
                                        probabilityB
                                    )
                            }

                            Log.d(
                                "FaceAuth",
                                "TFLITE OUTPUT: " +
                                        "class_b=$probabilityB " +
                                        "class_a=$probabilityA"
                            )

                            Log.d(
                                "FaceAuth",
                                "PREDICTION: " +
                                        "$predictedClass " +
                                        "confidence=$confidence"
                            )

                            onPrediction(
                                predictedClass,
                                confidence
                            )
                        }
                        .addOnFailureListener { exception ->

                            Log.e(
                                "FaceAuth",
                                "Face detection error",
                                exception
                            )

                            onNoFace()
                        }
                        .addOnCompleteListener {
                            imageProxy.close()
                        }
                }

                try {

                    cameraProvider.unbindAll()

                    cameraProvider.bindToLifecycle(
                        lifecycleOwner,
                        CameraSelector.DEFAULT_BACK_CAMERA,
                        preview,
                        imageAnalyzer
                    )

                    Log.d(
                        "FaceAuth",
                        "CAMERA STARTED"
                    )

                } catch (e: Exception) {

                    Log.e(
                        "FaceAuth",
                        "Camera binding failed",
                        e
                    )
                }

            }, ContextCompat.getMainExecutor(context))

            previewView
        }
    )
}

private fun ImageProxy.toBitmap(): Bitmap {

    val yBuffer =
        planes[0].buffer

    val uBuffer =
        planes[1].buffer

    val vBuffer =
        planes[2].buffer

    val ySize =
        yBuffer.remaining()

    val uSize =
        uBuffer.remaining()

    val vSize =
        vBuffer.remaining()

    val nv21 =
        ByteArray(
            ySize + uSize + vSize
        )

    yBuffer.get(
        nv21,
        0,
        ySize
    )

    vBuffer.get(
        nv21,
        ySize,
        vSize
    )

    uBuffer.get(
        nv21,
        ySize + vSize,
        uSize
    )

    val yuvImage =
        android.graphics.YuvImage(
            nv21,
            android.graphics.ImageFormat.NV21,
            width,
            height,
            null
        )

    val out =
        ByteArrayOutputStream()

    yuvImage.compressToJpeg(
        android.graphics.Rect(
            0,
            0,
            width,
            height
        ),
        90,
        out
    )

    val bytes =
        out.toByteArray()

    return BitmapFactory.decodeByteArray(
        bytes,
        0,
        bytes.size
    )
}

private fun preprocessImage(
    bitmap: Bitmap
): ByteBuffer {

    val inputBuffer =
        ByteBuffer
            .allocateDirect(
                4 * 224 * 224 * 3
            )
            .order(
                ByteOrder.nativeOrder()
            )

    val pixels =
        IntArray(
            224 * 224
        )

    bitmap.getPixels(
        pixels,
        0,
        224,
        0,
        0,
        224,
        224
    )

    for (pixel in pixels) {

        val r =
            ((pixel shr 16) and 0xFF)
                .toFloat()

        val g =
            ((pixel shr 8) and 0xFF)
                .toFloat()

        val b =
            (pixel and 0xFF)
                .toFloat()

        inputBuffer.putFloat(r)
        inputBuffer.putFloat(g)
        inputBuffer.putFloat(b)
    }

    inputBuffer.rewind()

    return inputBuffer
}