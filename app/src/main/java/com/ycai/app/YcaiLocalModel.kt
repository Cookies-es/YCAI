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
 * Runs the original YCAI checkpoint locally on the Android device.
 * No network, server, remote API, or third-party model is used.
 */
class YcaiLocalModel(context: Context) : AutoCloseable {
    private val environment = OrtEnvironment.getEnvironment()
    private val session: OrtSession

    init {
        val modelFile = File(context.cacheDir, "ycai-small.onnx")
        if (!modelFile.exists()) {
            context.assets.open("ycai-small.onnx").use { input ->
                modelFile.outputStream().use { output -> input.copyTo(output) }
            }
        }
        session = environment.createSession(modelFile.absolutePath, OrtSession.SessionOptions())
    }

    fun generate(prompt: String, maxNewTokens: Int = 96): String {
        val input = prompt.toByteArray(Charsets.UTF_8).map { it.toInt() and 0xff }.toMutableList()
        if (input.isEmpty()) input.add(BOS_ID)
        val generated = ByteArrayOutputStream()
        repeat(maxNewTokens.coerceIn(1, 160)) {
            val contextIds = input.takeLast(MAX_CONTEXT).map { it.toLong() }.toLongArray()
            val tensor = OnnxTensor.createTensor(
                environment, LongBuffer.wrap(contextIds), longArrayOf(1, contextIds.size.toLong())
            )
            val result = try {
                session.run(mapOf("input_ids" to tensor))
            } finally {
                tensor.close()
            }
            val logitsTensor = result[0] as OnnxTensor
            val logits = logitsTensor.floatBuffer
            val vocabSize = VOCAB_SIZE
            val offset = contextIds.size * vocabSize - vocabSize
            val next = sample(logits, offset, vocabSize)
            result.close()
            if (next == EOS_ID) return generated.toString("UTF-8")
            if (next in 0..255) {
                generated.write(next)
                input.add(next)
            } else {
                input.add(next)
            }
        }
        return generated.toString("UTF-8")
    }

    private fun sample(logits: java.nio.FloatBuffer, offset: Int, vocabSize: Int): Int {
        val candidates = (0 until vocabSize)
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
