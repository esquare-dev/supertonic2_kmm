package com.suho.kmmonnx.supertonic

sealed interface ModelSource {
    class Bundled(val resources: ResourceAccessor) : ModelSource
    class Directory(val path: String) : ModelSource
}
