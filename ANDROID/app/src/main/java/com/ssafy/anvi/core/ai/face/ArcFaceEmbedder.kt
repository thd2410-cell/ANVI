package com.ssafy.anvi.core.ai.face

import android.content.Context
import android.graphics.Bitmap
import android.util.Log
import org.tensorflow.lite.In
terpreter
import java.io.FileInputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.MappedByteBuffer
import java.nio.channels.FileChannel
import kotlin.math.sqrt

class ArcFaceEmbedder(context: Context) {

    private val interpreter: Interpreter
    private val isNchw: Boolean
    private val inputSize = FaceVerificationConfig.EMBED_INPUT_SIZE
    private val outputDim = FaceVerificationConfig.EMBED_DIM

    init {
        val model = loadModelFile(context, FaceVerificationConfig.EMBEDDER_ASSET)
        val options = Interpreter.Options().apply { setNumThreads(4) }
        interpreter = Interpreter(model, options)

        // 변환 시 레이아웃이 NCHW 또는 NHWC 일 수 있어 런타임에 자동 판별.
        val inShape = interpreter.getInputTensor(0).shape()
        val outShape = interpreter.getOutputTensor(0).shape()
        isNchw = inShape.size == 4 && inShape[1] == 3
        Log.i(
            TAG,
            "ArcFace 로드 — input=${inShape.toList()}  output=${outShape.toList()}  layout=${if (isNchw) "NCHW" else "NHWC"}"
        )
    }

    private fun loadModelFile(context: Context, assetName: String): MappedByteBuffer {
        val afd = context.assets.openFd(assetName)
        FileInputStream(afd.fileDescriptor).use { stream ->
            return stream.channel.map(
                FileChannel.MapMode.READ_ONLY,
                afd.startOffset,
                afd.declaredLength,
            )
        }
    }

    fun embed(aligned112: Bitmap): FloatArray {
        val bytes = inputSize * inputSize * 3 * 4
        val input = ByteBuffer.allocateDirect(bytes).order(ByteOrder.nativeOrder())

        val resized = if (aligned112.width == inputSize && aligned112.height == inputSize) {
            aligned112
        } else {
            Bitmap.createScaledBitmap(aligned112, inputSize, inputSize, true)
        }
        val pixels = IntArray(inputSize * inputSize)
        resized.getPixels(pixels, 0, inputSize, 0, 0, inputSize, inputSize)

        // 정규화: (pixel - 127.5) / 128.0, RGB
        if (isNchw) {
            // NCHW: 채널별로 나눠 적재 (R 전체 → G 전체 → B 전체)
            putChannel(input, pixels, shift = 16) // R
            putChannel(input, pixels, shift = 8)  // G
            putChannel(input, pixels, shift = 0)  // B
        } else {
            // NHWC: 픽셀당 R,G,B 인터리브
            for (p in pixels) {
                input.putFloat((((p shr 16) and 0xFF) - 127.5f) / 128f)
                input.putFloat((((p shr 8) and 0xFF) - 127.5f) / 128f)
                input.putFloat(((p and 0xFF) - 127.5f) / 128f)
            }
        }
        input.rewind()

        val output = Array(1) { FloatArray(outputDim) }
        interpreter.run(input, output)
        return l2Normalize(output[0])
    }

    private fun putChannel(buf: ByteBuffer, pixels: IntArray, shift: Int) {
        for (p in pixels) {
            val v = ((p shr shift) and 0xFF).toFloat()
            buf.putFloat((v - 127.5f) / 128f)
        }
    }

    fun close() {
        interpreter.close()
    }

    private fun l2Normalize(v: FloatArray): FloatArray {
        var sumSq = 0f
        for (x in v) sumSq += x * x
        val norm = sqrt(sumSq.coerceAtLeast(1e-10f))
        return FloatArray(v.size) { v[it] / norm }
    }

    companion object {
        private const val TAG = "ArcFaceEmbedder"
    }
}

fun cosine(a: FloatArray, b: FloatArray): Float {
    if (a.size != b.size) return 0f
    var sum = 0f
    for (i in a.indices) sum += a[i] * b[i]
    return sum
}
