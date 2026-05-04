package com.ssafy.anvi.core.ai.face

import android.content.Context
import android.graphics.Bitmap
import org.tensorflow.lite.Interpreter
import java.io.FileInputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.MappedByteBuffer
import java.nio.channels.FileChannel
import kotlin.math.sqrt

class MobileFaceNetEmbedder(context: Context) {

    private val interpreter: Interpreter

    init {
        val model = loadModelFile(context, FaceVerificationConfig.EMBEDDER_ASSET)
        val options = Interpreter.Options().apply { setNumThreads(4) }
        interpreter = Interpreter(model, options)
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

    // syaringan357 의 MobileFaceNet.tflite 는 입력 shape (2,112,112,3), 출력 (2,192).
    // 같은 이미지를 두 슬롯에 복제해 넣고 output[0]만 사용한다.
    fun embed(aligned112: Bitmap): FloatArray {
        val size = FaceVerificationConfig.EMBED_INPUT_SIZE
        val dim = FaceVerificationConfig.EMBED_DIM
        val pixelsPerImage = size * size * 3
        val bytesPerImage = pixelsPerImage * 4

        val input = ByteBuffer
            .allocateDirect(2 * bytesPerImage)
            .order(ByteOrder.nativeOrder())

        val pixels = IntArray(size * size)
        aligned112.getPixels(pixels, 0, size, 0, 0, size, size)
        repeat(2) {
            for (p in pixels) {
                val r = ((p shr 16) and 0xFF).toFloat()
                val g = ((p shr 8) and 0xFF).toFloat()
                val b = (p and 0xFF).toFloat()
                input.putFloat((r - 127.5f) / 128f)
                input.putFloat((g - 127.5f) / 128f)
                input.putFloat((b - 127.5f) / 128f)
            }
        }
        input.rewind()

        val output = Array(2) { FloatArray(dim) }
        interpreter.run(input, output)
        return l2Normalize(output[0])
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
}

fun cosine(a: FloatArray, b: FloatArray): Float {
    if (a.size != b.size) return 0f
    var sum = 0f
    for (i in a.indices) sum += a[i] * b[i]
    return sum
}
