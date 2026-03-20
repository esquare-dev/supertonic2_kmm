package com.suho.kmmonnx.supertonic

class VoiceStyle(
    val styleTtl: FloatArray,
    val styleDp: FloatArray,
) {
    companion object {
        private val NUMBER_REGEX = Regex("""-?\d+\.?\d*(?:[eE][+-]?\d+)?""")

        fun fromJson(json: String): VoiceStyle {
            val ttlFloats = extractDataFloats(json, "style_ttl")
            val dpFloats = extractDataFloats(json, "style_dp")
            return VoiceStyle(styleTtl = ttlFloats, styleDp = dpFloats)
        }

        private fun extractDataFloats(json: String, sectionName: String): FloatArray {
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
