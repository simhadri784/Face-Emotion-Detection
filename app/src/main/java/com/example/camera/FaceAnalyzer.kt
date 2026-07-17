package com.example.camera

import android.graphics.PointF
import android.graphics.Rect
import androidx.annotation.OptIn
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.face.FaceDetection
import com.google.mlkit.vision.face.FaceDetectorOptions
import com.google.mlkit.vision.face.FaceLandmark

data class FaceDetectionState(
    val isFaceDetected: Boolean = false,
    val boundingBox: Rect? = null,
    val imageWidth: Int = 0,
    val imageHeight: Int = 0,
    val smilingProbability: Float = -1f,
    val leftEyeOpenProbability: Float = -1f,
    val rightEyeOpenProbability: Float = -1f,
    val landmarks: List<PointF> = emptyList(),
    val fps: Int = 30,
    val lastUpdateTime: Long = 0L
)

class FaceAnalyzer(
    private val onStateUpdated: (FaceDetectionState) -> Unit
) : ImageAnalysis.Analyzer {

    private val options = FaceDetectorOptions.Builder()
        .setPerformanceMode(FaceDetectorOptions.PERFORMANCE_MODE_FAST)
        .setLandmarkMode(FaceDetectorOptions.LANDMARK_MODE_ALL)
        .setClassificationMode(FaceDetectorOptions.CLASSIFICATION_MODE_ALL)
        .build()

    private val detector = FaceDetection.getClient(options)

    private var frameCount = 0
    private var lastFpsTimestamp = System.currentTimeMillis()
    private var currentFps = 30

    @OptIn(ExperimentalGetImage::class)
    override fun analyze(imageProxy: ImageProxy) {
        val mediaImage = imageProxy.image
        if (mediaImage != null) {
            // Calculate FPS
            frameCount++
            val now = System.currentTimeMillis()
            if (now - lastFpsTimestamp >= 1000) {
                currentFps = frameCount
                frameCount = 0
                lastFpsTimestamp = now
            }

            val rotationDegrees = imageProxy.imageInfo.rotationDegrees
            // For drawing coordinates correctly, we need the raw width and height of the buffer.
            // If the rotation is 90 or 270, the drawing dimensions are swapped.
            val width = if (rotationDegrees == 90 || rotationDegrees == 270) mediaImage.height else mediaImage.width
            val height = if (rotationDegrees == 90 || rotationDegrees == 270) mediaImage.width else mediaImage.height

            val image = InputImage.fromMediaImage(mediaImage, rotationDegrees)

            detector.process(image)
                .addOnSuccessListener { faces ->
                    if (faces.isNotEmpty()) {
                        val face = faces[0]
                        
                        // Extract standard landmarks
                        val landmarkPoints = mutableListOf<PointF>()
                        val standardLandmarks = listOf(
                            FaceLandmark.LEFT_EYE,
                            FaceLandmark.RIGHT_EYE,
                            FaceLandmark.NOSE_BASE,
                            FaceLandmark.MOUTH_LEFT,
                            FaceLandmark.MOUTH_RIGHT,
                            FaceLandmark.MOUTH_BOTTOM,
                            FaceLandmark.LEFT_CHEEK,
                            FaceLandmark.RIGHT_CHEEK,
                            FaceLandmark.LEFT_EAR,
                            FaceLandmark.RIGHT_EAR
                        )

                        for (landmarkType in standardLandmarks) {
                            face.getLandmark(landmarkType)?.let { landmark ->
                                landmarkPoints.add(PointF(landmark.position.x, landmark.position.y))
                            }
                        }

                        onStateUpdated(
                            FaceDetectionState(
                                isFaceDetected = true,
                                boundingBox = face.boundingBox,
                                imageWidth = width,
                                imageHeight = height,
                                smilingProbability = face.smilingProbability ?: -1f,
                                leftEyeOpenProbability = face.leftEyeOpenProbability ?: -1f,
                                rightEyeOpenProbability = face.rightEyeOpenProbability ?: -1f,
                                landmarks = landmarkPoints,
                                fps = currentFps,
                                lastUpdateTime = now
                            )
                        )
                    } else {
                        onStateUpdated(
                            FaceDetectionState(
                                isFaceDetected = false,
                                fps = currentFps,
                                lastUpdateTime = now
                            )
                        )
                    }
                }
                .addOnFailureListener {
                    onStateUpdated(
                        FaceDetectionState(
                            isFaceDetected = false,
                            fps = currentFps,
                            lastUpdateTime = now
                        )
                    )
                }
                .addOnCompleteListener {
                    imageProxy.close()
                }
        } else {
            imageProxy.close()
        }
    }
}
