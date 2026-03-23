package com.suho.kmmonnx.supertonic

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

class VoiceStyle(
    val styleTtl: FloatArray,
    val styleDp: FloatArray,
) {
    companion object {
        private val voiceStyleJsonParser = Json {
            ignoreUnknownKeys = true
            isLenient = true
        }

        /**
         * Voice style JSON을 [kotlinx.serialization]으로 파싱한 뒤 [VoiceStyle]로 변환합니다.
         */
        fun fromJson(json: String): VoiceStyle {
            val dto = voiceStyleJsonParser.decodeFromString<VoiceStyleJson>(json)
            return VoiceStyle(
                styleTtl = dto.styleTtl.data.flatten3dToFloatArray(),
                styleDp = dto.styleDp.data.flatten3dToFloatArray(),
            )
        }

        /**
         * 이전 구현(정규식 기반). 참고·비교·폴백용으로 유지합니다.
         */
        fun fromJsonWithRegexFallback(json: String): VoiceStyle {
            val ttlFloats = extractDataFloatsWithRegex(json, "style_ttl")
            val dpFloats = extractDataFloatsWithRegex(json, "style_dp")
            return VoiceStyle(styleTtl = ttlFloats, styleDp = dpFloats)
        }

        private val NUMBER_REGEX = Regex("""-?\d+\.?\d*(?:[eE][+-]?\d+)?""")

        private fun extractDataFloatsWithRegex(json: String, sectionName: String): FloatArray {
            val sectionStart = json.indexOf("\"$sectionName\"")
            if (sectionStart == -1) error("Section '$sectionName' not found in voice style JSON")

            val dataKeyIdx = json.indexOf("\"data\"", sectionStart)
            if (dataKeyIdx == -1) error("'data' key not found in section '$sectionName'")

            val arrayStart = json.indexOf('[', dataKeyIdx + 6)
            if (arrayStart == -1) error("Array start not found for '$sectionName' data")

            var depth = 0
            var end = arrayStart
            for (i in arrayStart until json.length) {
                when (json[i]) {
                    '[' -> depth++
                    ']' -> {
                        depth--
                        if (depth == 0) {
                            end = i + 1
                            break
                        }
                    }
                }
            }

            val dataSection = json.substring(arrayStart, end)
            val floats = mutableListOf<Float>()
            for (match in NUMBER_REGEX.findAll(dataSection)) {
                floats.add(match.value.toFloat())
            }
            return floats.toFloatArray()
        }
    }
}

@Serializable
internal data class VoiceStyleJson(
    @SerialName("style_ttl")
    val styleTtl: VoiceStyleTensorJson,
    @SerialName("style_dp")
    val styleDp: VoiceStyleTensorJson,
    val metadata: VoiceStyleMetadataJson,
)

@Serializable
internal data class VoiceStyleTensorJson(
    val data: List<List<List<Float>>>,
    val dims: List<Int>,
    val type: String,
)

@Serializable
internal data class VoiceStyleMetadataJson(
    @SerialName("source_file")
    val sourceFile: String,
    @SerialName("source_sample_rate")
    val sourceSampleRate: Int,
    @SerialName("target_sample_rate")
    val targetSampleRate: Int,
    @SerialName("extracted_at")
    val extractedAt: String,
)

private fun List<List<List<Float>>>.flatten3dToFloatArray(): FloatArray {
    var size = 0
    for (plane in this) {
        for (row in plane) {
            size += row.size
        }
    }
    val out = FloatArray(size)
    var i = 0
    for (plane in this) {
        for (row in plane) {
            for (value in row) {
                out[i++] = value
            }
        }
    }
    return out
}
