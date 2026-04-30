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
    private val classNames: Array<String> = COCO_CLASSES,
) {
    private var interpreter: Interpreter? = null
    var onDetections: ((List<DetectionResult>) -> Unit)? = null

    init {
        setup()
    }

    companion object {
        /** YOLOv8 기본 80 클래스 — 기존 monitoring 모듈 호환용. */
        val COCO_CLASSES = arrayOf(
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

        /**
         * ANVI 부정행위 탐지 모델의 8 클래스. 인덱스 = YOLO 모델 출력 classId.
         * docs/class_schema.md 와 동기화 필수.
         */
        val ANVI_CLASSES = arrayOf(
            "book", "cell_phone", "earphone", "examinee",
            "extra_person", "laptop", "mask", "smartwatch"
        )

        /**
         * 부정행위 의심 클래스 ID 집합 (ANVI_CLASSES 기준).
         * examinee(3): 응시자 본인이라 정상.
         * mask(6): 정책에 따라 허용/금지가 갈려 일단 위반 그룹에서 제외.
         */
        val ANVI_CHEATING_CLASS_IDS = setOf(0, 1, 2, 4, 5, 7)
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

    /**
     * 비동기 콜백 스타일 추론 — 기존 monitoring 모듈(CameraPreview 등) 호환용.
     * 내부적으로 detectBlocking을 호출하고 결과를 onDetections에 전달.
     */
    fun detect(bitmap: Bitmap, rotationDegrees: Int) {
        val results = detectBlocking(bitmap, rotationDegrees)
        onDetections?.invoke(results)
    }

    /**
     * 동기 추론. 환경 촬영 결과 분석처럼 12장을 순차 처리할 때 사용.
     *
     * @param rotationDegrees 카메라 센서 방향 보정값 (이미 회전된 비트맵엔 0)
     * @return 좌표가 [0~1] 정규화된 검출 결과 (signal 0.25 이상)
     */
    fun detectBlocking(bitmap: Bitmap, rotationDegrees: Int): List<DetectionResult> {
        if (interpreter == null) return emptyList()

        // 기기 센서 방향에 맞춰 프레임 회전 각도 보정 (가로/세로 모드 대응)
        val matrix = android.graphics.Matrix().apply {
            postRotate(rotationDegrees.toFloat())
        }
        val rotatedBitmap = Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
        
        // 비율을 유지하는 정사각형 Letterbox 패딩 생성 (비율 찌그러짐 방지)
        val targetSize = 640
        val scale = minOf(targetSize.toFloat() / rotatedBitmap.width, targetSize.toFloat() / rotatedBitmap.height)
        val scaledWidth = (rotatedBitmap.width * scale).toInt()
        val scaledHeight = (rotatedBitmap.height * scale).toInt()

        val scaledBitmap = Bitmap.createScaledBitmap(rotatedBitmap, scaledWidth, scaledHeight, true)
        val paddedBitmap = Bitmap.createBitmap(targetSize, targetSize, Bitmap.Config.ARGB_8888)

        val canvas = android.graphics.Canvas(paddedBitmap)
        canvas.drawColor(android.graphics.Color.BLACK) // 빈 공간 검은색 패딩
        
        val leftPadding = (targetSize - scaledWidth) / 2f
        val topPadding = (targetSize - scaledHeight) / 2f
        canvas.drawBitmap(scaledBitmap, leftPadding, topPadding, null)
        
        // 입력 텐서 규격(640x640x3)에 맞는 FLOAT32 메모리 버퍼 할당
        val byteBuffer = ByteBuffer.allocateDirect(1 * 640 * 640 * 3 * 4)
        byteBuffer.order(ByteOrder.nativeOrder())

        val intValues = IntArray(640 * 640)
        paddedBitmap.getPixels(intValues, 0, 640, 0, 0, 640, 640)

        // 각 픽셀의 RGB 값을 추출하여 [0.0 ~ 1.0] 범위로 정규화 (Normalization)
        for (pixel in intValues) {
            val r = ((pixel shr 16) and 0xFF) / 255.0f
            val g = ((pixel shr 8) and 0xFF) / 255.0f
            val b = (pixel and 0xFF) / 255.0f

            byteBuffer.putFloat(r)
            byteBuffer.putFloat(g)
            byteBuffer.putFloat(b)
        }

        // 출력 텐서 버퍼 할당 후 엔진 추론(Inference) 실행
        // [배치 크기 1, 최대 박스 300개, 좌표 및 확률 데이터 6개]
        val outputBuffer = Array(1) { Array(300) { FloatArray(6) } }
        
        interpreter?.run(byteBuffer, outputBuffer)

        // NMS(Non-Maximum Suppression) 이후의 최종 결과 파싱
        val detections = outputBuffer[0]
        val results = mutableListOf<DetectionResult>()

        for (i in 0 until 300) {
            val boxData = detections[i]
            val score = boxData[4]

            // 신뢰도(Confidence) 커트라인 완화 (모바일 양자화 모델은 0.25 추천)
            if (score >= 0.25f) {
                val clsId = boxData[5].toInt()
                val clsName = if (clsId in classNames.indices) classNames[clsId] else "Unknown"

                // 결과 좌표 [0.0 ~ 1.0]는 패딩된(640x640) 기준이므로 원본 비율에 맞게 좌표 복원(Unpad)
                val paddedXMin = boxData[0] * targetSize
                val paddedYMin = boxData[1] * targetSize
                val paddedXMax = boxData[2] * targetSize
                val paddedYMax = boxData[3] * targetSize

                val originalXMin = ((paddedXMin - leftPadding) / scale) / rotatedBitmap.width
                val originalYMin = ((paddedYMin - topPadding) / scale) / rotatedBitmap.height
                val originalXMax = ((paddedXMax - leftPadding) / scale) / rotatedBitmap.width
                val originalYMax = ((paddedYMax - topPadding) / scale) / rotatedBitmap.height

                results.add(
                    DetectionResult(
                        xmin = originalXMin.coerceIn(0f, 1f),
                        ymin = originalYMin.coerceIn(0f, 1f),
                        xmax = originalXMax.coerceIn(0f, 1f),
                        ymax = originalYMax.coerceIn(0f, 1f),
                        score = score,
                        classId = clsId,
                        className = clsName
                    )
                )
            }
        }

        return results
    }

    fun close() {
        interpreter?.close()
        interpreter = null
    }
}
