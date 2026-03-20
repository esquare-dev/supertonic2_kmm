package com.suho.kmmonnx

interface Platform {
    val name: String
}

expect fun getPlatform(): Platform