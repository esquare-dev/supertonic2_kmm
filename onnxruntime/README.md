# onnxruntime

Kotlin Multiplatform용 ONNX Runtime 래퍼 모듈입니다. 각 플랫폼의 공식 ONNX Runtime 바인딩을 통일된 Kotlin API로 제공합니다.

## Third-Party

이 모듈은 [Microsoft ONNX Runtime](https://onnxruntime.ai/)을 사용합니다.

- **ONNX Runtime**: https://github.com/microsoft/onnxruntime
- **License**: MIT License

## 지원 플랫폼

| 플랫폼 | 바인딩 |
|--------|--------|
| Android | `com.microsoft.onnxruntime:onnxruntime-android:1.21.0` |
| JVM | `com.microsoft.onnxruntime:onnxruntime:1.21.0` |
| iOS | `onnxruntime-objc ~> 1.21.0` (CocoaPods) |
| JS (Browser) | `onnxruntime-web@1.21.0` (npm) |
| WasmJS (Browser) | `onnxruntime-web@1.21.0` (npm) |

## API

### OnnxSession

```kotlin
interface OnnxSession : AutoCloseable {
    val inputNames: Set<String>
    val outputNames: Set<String>
    suspend fun run(inputs: Map<String, OnnxInput>): Map<String, OnnxTensor>
}
```

### OnnxInput

```kotlin
sealed class OnnxInput(val shape: LongArray) {
    class FloatInput(val data: FloatArray, shape: LongArray) : OnnxInput(shape)
    class LongInput(val data: LongArray, shape: LongArray) : OnnxInput(shape)
}
```

### OnnxTensor

```kotlin
class OnnxTensor(
    val data: FloatArray,
    val shape: LongArray,
)
```

### 세션 생성

```kotlin
// ByteArray로부터 세션 생성
val session = createOnnxSession(modelBytes)

// 파일 경로로부터 세션 생성 (OOM 방지, 대용량 모델에 권장)
val session = createOnnxSessionFromPath("/path/to/model.onnx")
```

## 사용 예시

```kotlin
val session = createOnnxSessionFromPath("/path/to/model.onnx")

val result = session.run(
    mapOf(
        "input_ids" to OnnxInput.LongInput(longArrayOf(1, 2, 3), longArrayOf(1, 3)),
        "attention_mask" to OnnxInput.FloatInput(floatArrayOf(1f, 1f, 1f), longArrayOf(1, 3)),
    )
)

val output = result["output"]!!
println("shape: ${output.shape.toList()}, data: ${output.data.take(5)}")

session.close()
```

## 플랫폼별 구현 특이사항

- **Android / JVM**: `OrtEnvironment`를 사용하여 세션을 생성합니다.
- **iOS**: `ORTSession`을 사용하며, 입출력 텐서는 `NSData`/`NSMutableData`를 통해 변환됩니다.
- **JS / WasmJS**: `onnxruntime-web`의 `InferenceSession`을 사용합니다. `createOnnxSessionFromPath`는 URL 기반 로딩을 수행합니다.
