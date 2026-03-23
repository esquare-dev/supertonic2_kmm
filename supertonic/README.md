# supertonic

[Supertonic 2](https://huggingface.co/Supertone/supertonic-2) TTS 모델을 위한 Kotlin Multiplatform 추론 라이브러리입니다.

Compose Resources나 특정 프레임워크에 의존하지 않으며, `ResourceAccessor` 인터페이스를 통해 리소스 접근을 추상화합니다.

## Third-Party

이 모듈은 [Supertone](https://supertone.ai/)의 [Supertonic 2](https://huggingface.co/Supertone/supertonic-2) TTS 모델을 사용합니다.

- **모델**: https://huggingface.co/Supertone/supertonic-2
- **GitHub**: https://github.com/supertone-inc/supertonic
- **License**: 모델의 라이선스는 Hugging Face 모델 페이지를 참고하세요.

## 지원 플랫폼

Android, iOS, JVM, JS (Browser), WasmJS (Browser)

## 핵심 설계: ModelSource

모델을 어디서 로드할지 선언적으로 지정합니다.

```kotlin
sealed interface ModelSource {
    class Bundled(val resources: ResourceAccessor) : ModelSource
    class Directory(val path: String) : ModelSource
}
```

### ResourceAccessor

앱 번들 리소스 접근을 추상화하는 인터페이스입니다. 호스트 앱에서 구현합니다.

```kotlin
interface ResourceAccessor {
    suspend fun readBytes(path: String): ByteArray
    fun getUri(path: String): String
}
```

**Compose Multiplatform 앱에서의 구현 예시:**

```kotlin
@OptIn(ExperimentalResourceApi::class)
object AppResources : ResourceAccessor {
    override suspend fun readBytes(path: String): ByteArray = Res.readBytes(path)
    override fun getUri(path: String): String = Res.getUri(path)
}
```

## 사용법

### 번들 리소스에서 로드

```kotlin
val tts = SupertonicTTS.create(
    modelSource = ModelSource.Bundled(AppResources),
    onProgress = { println(it) },
)
```

### 외부 디렉토리에서 로드

```kotlin
val tts = SupertonicTTS.create(
    modelSource = ModelSource.Directory("/path/to/supertonic-model"),
)
```

### 음성 합성

```kotlin
val style = tts.loadVoiceStyle("F1")

val pcmData: FloatArray = tts.synthesize(
    text = "안녕하세요, 수퍼토닉입니다.",
    voiceStyle = style,
    lang = "ko",
    totalSteps = 5,   // 높을수록 품질 향상, 속도 저하 (1~10)
    speed = 1.05f,     // 발화 속도 (0.5~2.0)
)

// pcmData: 44100Hz mono Float32 PCM
println("${pcmData.size / 44100.0}초 오디오 생성")

tts.close()
```

## 모델 디렉토리 구조

`ModelSource.Bundled`는 아래 경로에서 리소스를 읽습니다 (Compose Resources `files/` 기준):

```
files/
├── onnx/
│   ├── duration_predictor.onnx
│   ├── text_encoder.onnx
│   ├── vector_estimator.onnx
│   ├── vocoder.onnx
│   └── unicode_indexer.json
└── voice_styles/
    ├── F1.json ~ F5.json
    └── M1.json ~ M5.json
```

`ModelSource.Directory`는 지정된 로컬 경로 아래에 동일한 구조를 기대합니다:

```
/your/model/dir/
├── onnx/
│   ├── duration_predictor.onnx
│   ├── text_encoder.onnx
│   ├── vector_estimator.onnx
│   ├── vocoder.onnx
│   └── unicode_indexer.json
└── voice_styles/
    ├── F1.json
    └── ...
```

## 파라미터 가이드

| 파라미터 | 기본값 | 범위 | 설명 |
|----------|--------|------|------|
| `lang` | `"en"` | `"ko"`, `"en"`, `"ja"`, ... | 언어 태그 |
| `totalSteps` | `5` | 1 ~ 10 | 추론 스텝 수. 높을수록 고품질 |
| `speed` | `1.05` | 0.5 ~ 2.0 | 발화 속도. 낮을수록 느림 |

## 보이스 스타일

| 이름 | 설명 |
|------|------|
| F1 ~ F5 | 여성 보이스 스타일 |
| M1 ~ M5 | 남성 보이스 스타일 |

## 모듈 의존성

```
supertonic → onnxruntime
```

`supertonic`은 `onnxruntime` 모듈을 `api`로 의존하므로, `supertonic`을 의존하면 `onnxruntime`도 자동으로 포함됩니다.

## Android 초기화

Android에서는 `AndroidContextHolder`를 통해 `Context`를 전달해야 합니다. `Activity.onCreate()`에서 초기화하세요:

```kotlin
import com.suho.kmmonnx.supertonic.AndroidContextHolder

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        AndroidContextHolder.appContext = applicationContext
        super.onCreate(savedInstanceState)
        // ...
    }
}
```
