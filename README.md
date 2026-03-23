# KmmOnnx

Kotlin Multiplatform 프로젝트 — Android, iOS, Web, Desktop (JVM) 지원.

Supertonic 2 TTS 모델을 활용한 음성 합성 데모 앱입니다.

## 프로젝트 구조

| 모듈 | 설명 |
|------|------|
| [composeApp](./composeApp) | Compose Multiplatform 데모 앱 (UI, 오디오 재생) |
| [supertonic](./supertonic) | Supertonic 2 TTS 추론 라이브러리 |
| [onnxruntime](./onnxruntime) | ONNX Runtime Kotlin Multiplatform 래퍼 |
| [iosApp](./iosApp) | iOS 앱 엔트리포인트 |

```
composeApp → supertonic → onnxruntime
```

## Third-Party

이 프로젝트는 다음 오픈소스 프로젝트를 사용합니다:

| 라이브러리 | 용도 | 라이선스 |
|-----------|------|----------|
| [Microsoft ONNX Runtime](https://github.com/microsoft/onnxruntime) | 크로스플랫폼 ML 추론 엔진 | MIT |
| [Supertonic 2](https://huggingface.co/Supertone/supertonic-2) | TTS 모델 ([GitHub](https://github.com/supertone-inc/supertonic)) | 모델 페이지 참고 |
| [basic-sound](https://github.com/LexiLabs-App/basic-sound) | Kotlin Multiplatform 오디오 재생 | MIT |
| [mp_stools](https://github.com/sergeych/mp_stools) | 멀티플랫폼 `sprintf` / 문자열 포맷 (`composeApp` UI) | MIT |

## 빌드 및 실행

### Android

```bash
./gradlew :composeApp:assembleDebug
```

### Desktop (JVM)

```bash
./gradlew :composeApp:run
```

### Web (WasmJS)

```bash
./gradlew :composeApp:wasmJsBrowserDevelopmentRun
```

### Web (JS)

```bash
./gradlew :composeApp:jsBrowserDevelopmentRun
```

### iOS

Xcode에서 `iosApp/iosApp.xcworkspace`를 열고 실행합니다.

아직 onnx runtime에 대해서 undefined symbol error가 발생합니다.
추후 아래 내용을 좋은 방향으로 수정합니다.
https://github.com/maplibre/maplibre-compose/blob/main/buildSrc/src/main/kotlin/spm-maplibre.gradle.kts
https://github.com/DevGitPit/supertonic
https://kotlinlang.org/docs/multiplatform/multiplatform-spm-import.html#specific-deployment-versions

