package com.suho.kmmonnx.supertonic

import com.suho.kmmonnx.onnxruntime.OnnxInput
import com.suho.kmmonnx.onnxruntime.OnnxSession
import com.suho.kmmonnx.onnxruntime.createOnnxSessionFromPath
import kotlin.math.PI
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.ln
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

class SupertonicTTS private constructor(
    private val modelSource: ModelSource,
    private val textProcessor: TextProcessor,
    private val textEncoderSession: OnnxSession,
    private val durationPredictorSession: OnnxSession,
    private val vectorEstimatorSession: OnnxSession,
    private val vocoderSession: OnnxSession,
) : AutoCloseable {

    val sampleRate = 44100
    private val baseChunkSize = 512
    private val chunkCompressFactor = 6
    private val latentDim = 24

    companion object {
        suspend fun create(
            modelSource: ModelSource,
            onProgress: ((String) -> Unit)? = null,
        ): SupertonicTTS {
            return when (modelSource) {
                is ModelSource.Bundled -> createFromResources(modelSource, onProgress)
                is ModelSource.Directory -> createFromDirectory(modelSource, onProgress)
            }
        }

        private suspend fun createFromResources(
            source: ModelSource.Bundled,
            onProgress: ((String) -> Unit)?,
        ): SupertonicTTS {
            val resources = source.resources

            onProgress?.invoke("Loading unicode indexer...")
            val indexerJson = resources.readBytes("files/onnx/unicode_indexer.json").decodeToString()
            val textProcessor = TextProcessor.fromJson(indexerJson)

            onProgress?.invoke("Loading duration predictor...")
            val dpSession = createSessionFromResource(resources, "files/onnx/duration_predictor.onnx")

            onProgress?.invoke("Loading text encoder...")
            val teSession = createSessionFromResource(resources, "files/onnx/text_encoder.onnx")

            onProgress?.invoke("Loading vector estimator...")
            val veSession = createSessionFromResource(resources, "files/onnx/vector_estimator.onnx")

            onProgress?.invoke("Loading vocoder...")
            val vocSession = createSessionFromResource(resources, "files/onnx/vocoder.onnx")

            onProgress?.invoke("Ready!")
            return SupertonicTTS(source, textProcessor, teSession, dpSession, veSession, vocSession)
        }

        private suspend fun createFromDirectory(
            source: ModelSource.Directory,
            onProgress: ((String) -> Unit)?,
        ): SupertonicTTS {
            val dir = source.path.trimEnd('/')

            onProgress?.invoke("Loading unicode indexer...")
            val indexerJson = readTextFile("$dir/onnx/unicode_indexer.json")
            val textProcessor = TextProcessor.fromJson(indexerJson)

            onProgress?.invoke("Loading duration predictor...")
            val dpSession = createOnnxSessionFromPath("$dir/onnx/duration_predictor.onnx")

            onProgress?.invoke("Loading text encoder...")
            val teSession = createOnnxSessionFromPath("$dir/onnx/text_encoder.onnx")

            onProgress?.invoke("Loading vector estimator...")
            val veSession = createOnnxSessionFromPath("$dir/onnx/vector_estimator.onnx")

            onProgress?.invoke("Loading vocoder...")
            val vocSession = createOnnxSessionFromPath("$dir/onnx/vocoder.onnx")

            onProgress?.invoke("Ready!")
            return SupertonicTTS(source, textProcessor, teSession, dpSession, veSession, vocSession)
        }
    }

    suspend fun loadVoiceStyle(name: String): VoiceStyle {
        val json = when (val src = modelSource) {
            is ModelSource.Bundled -> src.resources.readBytes("files/voice_styles/$name.json").decodeToString()
            is ModelSource.Directory -> readTextFile("${src.path.trimEnd('/')}/voice_styles/$name.json")
        }
        return VoiceStyle.fromJson(json)
    }

    suspend fun synthesize(
        text: String,
        voiceStyle: VoiceStyle,
        lang: String = "en",
        totalSteps: Int = 5,
        speed: Float = 1.05f,
    ): FloatArray {
        val (textIds, textMask) = textProcessor.processText(text, lang)
        val textLen = textIds.size.toLong()

        val dpResult = durationPredictorSession.run(
            mapOf(
                "text_ids" to OnnxInput.LongInput(textIds, longArrayOf(1, textLen)),
                "style_dp" to OnnxInput.FloatInput(voiceStyle.styleDp, longArrayOf(1, 8, 16)),
                "text_mask" to OnnxInput.FloatInput(textMask, longArrayOf(1, 1, textLen)),
            )
        )
        val durationArr = dpResult["duration"]!!.data
        val duration = durationArr[0] / speed

        val teResult = textEncoderSession.run(
            mapOf(
                "text_ids" to OnnxInput.LongInput(textIds, longArrayOf(1, textLen)),
                "style_ttl" to OnnxInput.FloatInput(voiceStyle.styleTtl, longArrayOf(1, 50, 256)),
                "text_mask" to OnnxInput.FloatInput(textMask, longArrayOf(1, 1, textLen)),
            )
        )
        val textEmb = teResult["text_emb"]!!

        val wavLenMax = duration * sampleRate
        val chunkSize = baseChunkSize * chunkCompressFactor
        val latentLen = ceil(wavLenMax / chunkSize).toInt().coerceAtLeast(1)
        val latentDimTotal = latentDim * chunkCompressFactor

        val wavLength = (duration * sampleRate).toLong()
        val latentLength = ((wavLength + chunkSize - 1) / chunkSize).toInt().coerceAtLeast(1)

        var xt = randomNormal(latentDimTotal * latentLen)
        val latentMask = FloatArray(latentLen) { i ->
            if (i < latentLength) 1.0f else 0.0f
        }

        for (c in 0 until latentDimTotal) {
            for (l in 0 until latentLen) {
                xt[c * latentLen + l] *= latentMask[l]
            }
        }

        val totalStepArr = floatArrayOf(totalSteps.toFloat())
        for (step in 0 until totalSteps) {
            val veResult = vectorEstimatorSession.run(
                mapOf(
                    "noisy_latent" to OnnxInput.FloatInput(xt, longArrayOf(1, latentDimTotal.toLong(), latentLen.toLong())),
                    "text_emb" to OnnxInput.FloatInput(textEmb.data, textEmb.shape),
                    "style_ttl" to OnnxInput.FloatInput(voiceStyle.styleTtl, longArrayOf(1, 50, 256)),
                    "latent_mask" to OnnxInput.FloatInput(latentMask, longArrayOf(1, 1, latentLen.toLong())),
                    "text_mask" to OnnxInput.FloatInput(textMask, longArrayOf(1, 1, textLen)),
                    "current_step" to OnnxInput.FloatInput(floatArrayOf(step.toFloat()), longArrayOf(1)),
                    "total_step" to OnnxInput.FloatInput(totalStepArr, longArrayOf(1)),
                )
            )
            xt = veResult["denoised_latent"]!!.data
        }

        val vocResult = vocoderSession.run(
            mapOf(
                "latent" to OnnxInput.FloatInput(xt, longArrayOf(1, latentDimTotal.toLong(), latentLen.toLong())),
            )
        )

        return vocResult["wav_tts"]!!.data
    }

    private fun randomNormal(size: Int): FloatArray {
        val result = FloatArray(size)
        val random = Random.Default
        var i = 0
        while (i < size - 1) {
            val u1 = random.nextFloat().coerceAtLeast(Float.MIN_VALUE)
            val u2 = random.nextFloat()
            val mag = sqrt(-2.0f * ln(u1))
            result[i] = mag * cos(2.0f * PI.toFloat() * u2)
            result[i + 1] = mag * sin(2.0f * PI.toFloat() * u2)
            i += 2
        }
        if (i < size) {
            val u1 = random.nextFloat().coerceAtLeast(Float.MIN_VALUE)
            val u2 = random.nextFloat()
            result[i] = sqrt(-2.0f * ln(u1)) * cos(2.0f * PI.toFloat() * u2)
        }
        return result
    }

    override fun close() {
        textEncoderSession.close()
        durationPredictorSession.close()
        vectorEstimatorSession.close()
        vocoderSession.close()
    }
}
