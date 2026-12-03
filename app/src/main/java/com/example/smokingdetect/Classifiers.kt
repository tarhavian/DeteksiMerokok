package com.example.smokingdetect

import android.content.Context
import android.graphics.Bitmap
import android.os.SystemClock
import org.tensorflow.lite.Interpreter
import java.io.FileInputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.channels.FileChannel
import kotlin.random.Random

private const val S = ModelConfig.INPUT_SIZE

/** Resize langsung ke 224x224 (squash, tanpa crop), sama seperti saat training. */
fun Bitmap.toModelInput(): Bitmap =
    if (width == S && height == S) this else Bitmap.createScaledBitmap(this, S, S, true)

class TfliteClassifier(context: Context, override val modelId: String) : SmokingClassifier {
    private val interpreter: Interpreter
    private val input: ByteBuffer = ByteBuffer.allocateDirect(4 * S * S * 3).order(ByteOrder.nativeOrder())
    private val pixels = IntArray(S * S)

    init {
        val afd = context.assets.openFd("${ModelConfig.MODEL_DIR}/$modelId.tflite")
        val buffer = FileInputStream(afd.fileDescriptor).channel
            .map(FileChannel.MapMode.READ_ONLY, afd.startOffset, afd.declaredLength)
        interpreter = Interpreter(buffer, Interpreter.Options().setNumThreads(4))
    }

    @Synchronized
    override fun classify(bitmap: Bitmap, still: Boolean): Prediction {
        val t0 = SystemClock.elapsedRealtime()
        bitmap.toModelInput().getPixels(pixels, 0, S, 0, 0, S, S)
        input.rewind()
        for (p in pixels) {
            input.putFloat(((p shr 16) and 0xFF).toFloat())
            input.putFloat(((p shr 8) and 0xFF).toFloat())
            input.putFloat((p and 0xFF).toFloat())
        }
        input.rewind()
        val out = Array(1) { FloatArray(ModelConfig.NUM_CLASSES) }
        interpreter.run(input, out)
        return Prediction(out[0][ModelConfig.IDX_SMOKING], SystemClock.elapsedRealtime() - t0)
    }

    @Synchronized
    override fun close() = interpreter.close()
}

/** Pengganti sementara selama file .tflite asli belum ada. */
class FakeClassifier(override val modelId: String) : SmokingClassifier {
    private val rnd = Random(42)
    private var p = 0.5f

    @Synchronized
    override fun classify(bitmap: Bitmap, still: Boolean): Prediction {
        val t0 = SystemClock.elapsedRealtime()
        Thread.sleep(60)
        val prob = if (still) hashProb(bitmap) else {
            p = (p + (rnd.nextFloat() - 0.5f) * 0.3f).coerceIn(0.02f, 0.98f)
            p
        }
        return Prediction(prob, SystemClock.elapsedRealtime() - t0)
    }

    private fun hashProb(b: Bitmap): Float {
        var h = 17
        for (i in 0 until 8) for (j in 0 until 8) {
            h = 31 * h + b.getPixel(i * (b.width - 1) / 7, j * (b.height - 1) / 7)
        }
        val frac = ((h % 1000) + 1000) % 1000 / 1000f
        return 0.1f + 0.85f * frac
    }

    override fun close() {}
}

class ClassifierProvider(private val context: Context) {
    private var current: SmokingClassifier? = null

    private fun hasModel(id: String): Boolean =
        runCatching { context.assets.open("${ModelConfig.MODEL_DIR}/$id.tflite").close() }.isSuccess

    fun isDemo(id: String): Boolean = !hasModel(id)

    @Synchronized
    fun get(id: String): SmokingClassifier {
        current?.let { if (it.modelId == id) return it else it.close() }
        val c = if (hasModel(id)) {
            runCatching { TfliteClassifier(context, id) }.getOrElse { FakeClassifier(id) }
        } else FakeClassifier(id)
        current = c
        return c
    }
}
