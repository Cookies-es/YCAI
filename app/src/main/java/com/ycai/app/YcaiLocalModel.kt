package com.ycai.app

import android.content.Context
import ai.onnxruntime.OnnxTensor
import ai.onnxruntime.OrtEnvironment
import ai.onnxruntime.OrtSession
import java.io.ByteArrayOutputStream
import java.io.File
import java.nio.LongBuffer
import kotlin.math.exp
import kotlin.random.Random

/**
 * Runs YCAI's exported ONNX checkpoint locally on Android.
 * The ONNX export uses a fixed 64-token sequence because PyTorch's legacy
 * Transformer exporter can bake sequence dimensions into attention Reshape nodes.
 */
class YcaiLocalModel(context: Context) : AutoCloseable {
    private val environment = OrtEnvironment.getEnvironment()
    private val session: OrtSession

    init {
        val modelFile = File(context.cacheDir, "ycai-small.onnx")
        // Always refresh the cached file so an app update cannot keep an older model.
        context.assets.open("ycai-small.onnx").use { input ->
            modelFile.outputStream().use { output -> input.copyTo(output) }
        }
        session = environment.createSession(modelFile.absolutePath, OrtSession.SessionOptions())
    }

    fun generate(prompt: String, maxNewTokens: Int = 96): String {
        // Match ByteTokenizer.encode(..., add_bos=True) used during training.
        val input = (listOf(BOS_ID) + prompt.toByteArray(Charsets.UTF_8)
            .map { it.toInt() and 0xff }).toMutableList()
        val generated = ByteArrayOutputStream()
        repeat(maxNewTokens.coerceIn(1, 160)) {
            val contextIds = input.takeLast(MAX_CONTEXT).map { it.toLong() }.toLongArray()

            // Keep the ONNX input at the exact exported shape [1, MAX_CONTEXT].
            // Right-side padding is safe here: the causal mask prevents padded
            // future positions from affecting the logits at the last real token.
            val paddedIds = LongArray(MAX_CONTEXT)
            contextIds.copyInto(paddedIds, destinationOffset = 0)
            val tensor = OnnxTensor.createTensor(
                environment, LongBuffer.wrap(paddedIds), longArrayOf(1, MAX_CONTEXT.toLong())
            )
            val result = try {
                session.run(mapOf("input_ids" to tensor))
            } finally {
                tensor.close()
            }
            try {
                val logitsTensor = result[0] as OnnxTensor
                val logits = logitsTensor.floatBuffer
                val offset = (contextIds.size - 1) * VOCAB_SIZE
                val next = sample(logits, offset)
                if (next == EOS_ID) return generated.toString("UTF-8")
                if (next in 0..255) generated.write(next)
                input.add(next)
            } finally {
                result.close()
            }
        }
        return generated.toString("UTF-8")
    }

    private fun sample(logits: java.nio.FloatBuffer, offset: Int): Int {
        val candidates = (0 until VOCAB_SIZE)
            .filter { it <= 255 || it == EOS_ID }
            .map { it to (logits.get(offset + it) / TEMPERATURE) }
            .sortedByDescending { it.second }
            .take(TOP_K)
        val max = candidates.first().second
        val weights = candidates.map { exp((it.second - max).toDouble()) }
        val total = weights.sum()
        var pick = Random.nextDouble() * total
        for (index in candidates.indices) {
            pick -= weights[index]
            if (pick <= 0.0) return candidates[index].first
        }
        return candidates.first().first
    }

    override fun close() {
        session.close()
    }

    companion object {
        private const val MAX_CONTEXT = 64
        private const val VOCAB_SIZE = 260
        private const val BOS_ID = 257
        private const val EOS_ID = 258
        private const val TOP_K = 12
        private const val TEMPERATURE = 0.85f
    }
}
