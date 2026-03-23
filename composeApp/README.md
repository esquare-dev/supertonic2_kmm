# composeApp

Supertonic 2 TTS 데모 앱입니다. Compose Multiplatform으로 구현되어 Android, iOS, JVM Desktop, JS, WasmJS에서 동작합니다.

## 모델 준비

### 1. 모델 다운로드

Hugging Face에서 Supertonic 2 모델을 받습니다:

- **모델 페이지**: https://huggingface.co/Supertone/supertonic-2
- **데모**: https://huggingface.co/spaces/Supertone/supertonic-2
- **GitHub**: https://github.com/supertone-inc/supertonic

Git LFS로 클론:

```bash
git lfs install
git clone https://huggingface.co/Supertone/supertonic-2
```

또는 Hugging Face에서 개별 파일을 수동으로 다운로드합니다.

### 2-A. 번들 리소스로 사용 (ModelSource.Bundled)

다운받은 파일을 `composeResources/files/` 아래에 배치합니다:

```
composeApp/src/commonMain/composeResources/files/
├── onnx/
│   ├── duration_predictor.onnx
│   ├── text_encoder.onnx
│   ├── vector_estimator.onnx
│   ├── vocoder.onnx
│   └── unicode_indexer.json
└── voice_styles/
    ├── F1.json
    ├── F2.json
    ├── F3.json
    ├── F4.json
    ├── F5.json
    ├── M1.json
    ├── M2.json
    ├── M3.json
    ├── M4.json
    └── M5.json
```

앱에서 사용:

```kotlin
val tts = SupertonicTTS.create(
    modelSource = ModelSource.Bundled(AppResources),
)
```

> **주의**: ONNX 모델 파일이 크기 때문에 (총 ~500MB) Android에서는 OOM을 방지하기 위해 내부적으로 스트리밍 방식으로 캐시에 복사한 뒤 파일 경로로 세션을 생성합니다.

### 2-B. 외부 디렉토리에서 사용 (ModelSource.Directory)

모델 파일을 앱 번들에 포함하지 않고, 디바이스의 로컬 경로에서 직접 로드할 수 있습니다. 다운받은 모델을 원하는 위치에 배치합니다:

```
/path/to/supertonic-model/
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

앱에서 사용:

```kotlin
val tts = SupertonicTTS.create(
    modelSource = ModelSource.Directory("/path/to/supertonic-model"),
)
```

이 방식의 장점:
- 앱 바이너리 크기가 작아집니다
- 모델 업데이트 시 앱 재빌드가 필요 없습니다
- 여러 모델을 동적으로 전환할 수 있습니다

> **참고**: JS/WasmJS 플랫폼에서는 파일 시스템 접근이 불가능하므로 `ModelSource.Directory`를 사용할 수 없습니다. `ModelSource.Bundled`만 지원됩니다.

## 앱 기능

### Setup 섹션
- **Voice style**: 보이스 선택 (F1~F5: 여성, M1~M5: 남성)
- **Language**: 언어 코드 (`ko`, `en`, `ja`, ...)
- **Speed**: 발화 속도 (0.50 ~ 2.00)
- **Quality (steps)**: 추론 스텝 수 (1 ~ 10, 높을수록 품질 향상)
- **Load Engine & Style** 버튼: TTS 엔진 초기화 및 보이스 스타일 로드

### Playback 섹션
- **Text 입력**: 합성할 텍스트
- **Play** 버튼: 설정된 엔진/스타일로 합성 및 재생
- **Stop** 버튼: 재생 중지

## 오디오 재생

[basic-sound](https://github.com/LexiLabs-App/basic-sound) 라이브러리를 사용합니다.

TTS가 생성한 Float32 PCM 데이터를 WAV 파일로 변환한 뒤 재생합니다:

| 플랫폼 | WAV 저장 방식 |
|--------|---------------|
| Android | 캐시 디렉토리 (`context.cacheDir`) |
| JVM | 시스템 임시 디렉토리 (`java.io.tmpdir`) |
| iOS | `NSTemporaryDirectory()` |
| JS / WasmJS | Base64 Data URI (파일 시스템 미사용) |

## 빌드 및 실행

### Android

```bash
./gradlew :composeApp:assembleDebug
```

### JVM Desktop

```bash
./gradlew :composeApp:run
```

### JS Browser

```bash
./gradlew :composeApp:jsBrowserDevelopmentRun
```

### WasmJS Browser

```bash
./gradlew :composeApp:wasmJsBrowserDevelopmentRun
```

### iOS

Xcode에서 `iosApp/iosApp.xcworkspace`를 열고 실행합니다.

## 모듈 의존성

```
composeApp → supertonic → onnxruntime
                 ↑
           basic-sound (오디오 재생)
           mp_stools (sprintf / 포맷)
```

## Android 설정

`MainActivity`에서 `AndroidContextHolder`를 초기화해야 합니다:

```kotlin
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        AndroidContextHolder.appContext = applicationContext
        // ...
    }
}
```

## Gradle 메모리 설정

ONNX 모델이 크기 때문에 빌드 시 충분한 힙 메모리가 필요합니다. `gradle.properties`에 다음이 설정되어 있습니다:

```properties
kotlin.daemon.jvmargs=-Xmx6144M
org.gradle.jvmargs=-Xmx6144M -Dfile.encoding=UTF-8
```
