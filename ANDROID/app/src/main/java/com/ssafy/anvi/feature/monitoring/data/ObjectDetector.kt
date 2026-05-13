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
 * YOLO26n LiteRT(TFLite) 추론을 담당하는 안드로이드 순수 엔진 클래스.
 *
 * ANVI 부정행위 탐지 파인튜닝 모델 전용 (yolo26n_fp16.tflite, 7 클래스).
 *
 * **모델 변경 (extra_person 병합)**: 사람 형체는 모두 examinee 로 통합 분류한다.
 * "응시자 외 다른 사람" 은 examinee count >= 2 로 판정 (CameraPreview 의 count debouncing 참고).
 *
 * **양자화 모드 (FP16)**: INT8 캘리브레이션 데이터셋이 학습 도메인(웹캠 위주)에 묶여
 * 모바일 카메라 활성화 분포가 캘리브레이션 범위를 벗어나며 박스 정확도가 떨어지는 문제 발생.
 * FP16 은 calibration 불필요 + 거의 무손실. 다른 모드 변경 시 파일명·modelPath 동시 갱신 필요.
 */
class ObjectDetector(
    private val context: Context,
    private val modelPath: String = "yolo26n_fp16.tflite",
    private val classNames: Array<String> = ANVI_CLASSES,
) {
    private var interpreter: Interpreter? = null
    var onDetections: ((List<DetectionResult>) -> Unit)? = null

    init {
        setup()
    }

    companion object {
        /**
         * ANVI 부정행위 탐지 모델의 7 클래스. 인덱스 = YOLO 모델 출력 classId.
         * extra_person 은 examinee 로 병합됨 — 사람 형체는 모두 examinee 로 분류된다.
         */
        val ANVI_CLASSES = arrayOf(
            "book", "cell_phone", "earphone", "examinee",
            "laptop", "mask", "smartwatch"
        )

        /**
         * 부정행위 의심 클래스 ID 집합 (ANVI_CLASSES 기준).
         * 정책: 단순 소지/존재만으로도 부정 — VLM 은 "사용 중 여부" 가 아니라
         *       YOLO 탐지가 진짜인지(오탐 검증) 만 판정.
         *
         * examinee(3): 응시자 본인 — 클래스 ID 기반 트리거 제외. count 기반으로 별도 처리:
         *              0개 = 응시자 이탈, 2개 이상 = 다른 사람 (CameraPreview 참고).
         * laptop(4): 온라인 코딩 시험에서 필수 도구 — 정상.
         */
        val ANVI_CHEATING_CLASS_IDS = setOf(0, 1, 2, 5, 6)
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
