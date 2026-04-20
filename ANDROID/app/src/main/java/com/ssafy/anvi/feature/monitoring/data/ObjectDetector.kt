package com.ssafy.anvi.feature.monitoring.data

import android.content.Context
import android.graphics.Bitmap
import android.util.Log
import org.tensorflow.lite.Interpreter
import java.io.FileInputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.MappedByteBuffer
import java.nio.channels.FileChannel

data class DetectionResult(
    val xmin: Float,
    val ymin: Float,
    val xmax: Float,
    val ymax: Float,
    val score: Float,
    val classId: Int,
    val className: String
)

/**
 * YOLOv8 LiteRT(TFLite) 추론을 담당하는 안드로이드 순수 엔진 클래스
 * 멘토 제공 .litert 배포 파일 전용
 */
class ObjectDetector(
    private val context: Context,
    private val modelPath: String = "yolo26n_int8.tflite", 
) {
    private var interpreter: Interpreter? = null
    var onDetections: ((List<DetectionResult>) -> Unit)? = null

    init {
        setup()
    }

    private fun loadModelFile(context: Context, modelPath: String): MappedByteBuffer {
        val fileDescriptor = context.assets.openFd(modelPath)
        val inputStream = FileInputStream(fileDescriptor.fileDescriptor)
        return inputStream.channel.map(
            FileChannel.MapMode.READ_ONLY, 
            fileDescriptor.startOffset, 
            fileDescriptor.declaredLength
        )
    }

    private fun setup() {
        try {
            val model: MappedByteBuffer = loadModelFile(context, modelPath)
            val options = Interpreter.Options().apply {
                setNumThreads(4)
            }
            interpreter = Interpreter(model, options)

            // 모델의 입출력 텐서 정보 로그 출력
            interpreter?.let {
                val inputTensor = it.getInputTensor(0)
                val outputTensor = it.getOutputTensor(0)
                Log.e("ObjectDetector", "!!! Input Tensor: name=${inputTensor.name()}, shape=${inputTensor.shape().contentToString()}, dataType=${inputTensor.dataType()}")
                Log.e("ObjectDetector", "!!! Output Tensor: name=${outputTensor.name()}, shape=${outputTensor.shape().contentToString()}, dataType=${outputTensor.dataType()}")
            }
            
            Log.e("ObjectDetector", "!!! YOLO engine setup successful")
        } catch (e: Exception) {
            Log.e("ObjectDetector", "YOLO engine setup failed: ${e.message}")
        }
    }

    fun detect(bitmap: Bitmap, rotationDegrees: Int) {
        if (interpreter == null) return

        // 0. 카메라 기본 회전값 보정 (세로 모드일 때 이미지가 누워있는 현상 해결)
        val matrix = android.graphics.Matrix().apply {
            postRotate(rotationDegrees.toFloat())
        }
        val rotatedBitmap = Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)

        // 1. 순수 안드로이드 리사이징
        val resizedBitmap = Bitmap.createScaledBitmap(rotatedBitmap, 640, 640, true)
        
        // 2. 640x640x3 크기에 맞는 FLOAT32 바이트 버퍼 생성 (Float는 4바이트)
        val byteBuffer = ByteBuffer.allocateDirect(1 * 640 * 640 * 3 * 4)
        byteBuffer.order(ByteOrder.nativeOrder())

        val intValues = IntArray(640 * 640)
        resizedBitmap.getPixels(intValues, 0, 640, 0, 0, 640, 640)

        // 3. 비트맵 픽셀을 FLOAT 정규화(0.0 ~ 1.0)하여 주입
        for (pixel in intValues) {
            val r = ((pixel shr 16) and 0xFF) / 255.0f
            val g = ((pixel shr 8) and 0xFF) / 255.0f
            val b = (pixel and 0xFF) / 255.0f

            byteBuffer.putFloat(r)
            byteBuffer.putFloat(g)
            byteBuffer.putFloat(b)
        }

        // 4. [1, 300, 6] 크기의 Output 버퍼 정의 후 run 실행
        // (배치 1, 박스 최대 300개, 데이터 6개 [x, y, w, h, class1_score, class2_score... 또는 x1,y1,x2,y2,conf,class])
        val outputBuffer = Array(1) { Array(300) { FloatArray(6) } }
        
        interpreter?.run(byteBuffer, outputBuffer)

        // 5. 결과 파싱 및 콜백 전달
        val detections = outputBuffer[0]
        val results = mutableListOf<DetectionResult>()
        
        val cocoClasses = arrayOf(
            "person", "bicycle", "car", "motorcycle", "airplane", "bus", "train", "truck", "boat", "traffic light",
            "fire hydrant", "stop sign", "parking meter", "bench", "bird", "cat", "dog", "horse", "sheep", "cow",
            "elephant", "bear", "zebra", "giraffe", "backpack", "umbrella", "handbag", "tie", "suitcase", "frisbee",
            "skis", "snowboard", "sports ball", "kite", "baseball bat", "baseball glove", "skateboard", "surfboard",
            "tennis racket", "bottle", "wine glass", "cup", "fork", "knife", "spoon", "bowl", "banana", "apple",
            "sandwich", "orange", "broccoli", "carrot", "hot dog", "pizza", "donut", "cake", "chair", "couch",
            "potted plant", "bed", "dining table", "toilet", "tv", "laptop", "mouse", "remote", "keyboard", "cell phone",
            "microwave", "oven", "toaster", "sink", "refrigerator", "book", "clock", "vase", "scissors", "teddy bear",
            "hair drier", "toothbrush"
        )

        for (i in 0 until 300) {
            val boxData = detections[i]
            val score = boxData[4]
            
            // 신뢰도(Confidence) 커트라인 (예: 40% 이상만 취급)
            if (score > 0.4f) {
                val clsId = boxData[5].toInt()
                val clsName = if (clsId in cocoClasses.indices) cocoClasses[clsId] else "Unknown"

                results.add(
                    DetectionResult(
                        xmin = boxData[0], // YOLOv8: xmin
                        ymin = boxData[1], // YOLOv8: ymin
                        xmax = boxData[2], // YOLOv8: xmax
                        ymax = boxData[3], // YOLOv8: ymax
                        score = score,
                        classId = clsId,
                        className = clsName
                    )
                )
            }
        }
        
        // 탐지 결과 UI로 전달
        onDetections?.invoke(results)
    }

    fun close() {
        interpreter?.close()
        interpreter = null
    }
}
