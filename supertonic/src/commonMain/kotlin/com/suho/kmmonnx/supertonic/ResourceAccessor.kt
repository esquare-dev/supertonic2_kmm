package com.suho.kmmonnx.supertonic

interface ResourceAccessor {
    suspend fun readBytes(path: String): ByteArray
    fun getUri(path: String): String
}
