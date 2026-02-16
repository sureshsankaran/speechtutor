# SpeechTutor

An Android app that helps you improve your public speaking skills with AI-powered feedback. Record your speech, get instant transcription using on-device Whisper AI, and receive detailed Toastmaster-level coaching.

## Features

### On-Device Speech Recognition
- **Whisper.cpp Integration**: Uses the `ggml-tiny.en` model (~75MB) for fast, accurate, and completely offline speech-to-text transcription
- **Privacy First**: All audio processing happens locally on your device - no data sent to external servers
- **16kHz Audio Processing**: Optimized recording settings for speech recognition

### AI-Powered Speech Analysis
- **Comprehensive Scoring**: Get an overall score (1-10) based on Toastmaster evaluation criteria
- **Filler Word Detection**: Automatically counts and tracks filler words (um, uh, like, basically, you know, etc.)
- **Pace Analysis**: Calculates words-per-minute and provides feedback on speaking speed
- **Structure Evaluation**: Analyzes opening hooks, body clarity, and closing impact
- **Prioritized Improvements**: Actionable feedback items sorted by priority (HIGH/MEDIUM/LOW)

### Progress Tracking
- **Session History**: All speech attempts are saved locally with full transcriptions
- **Retry & Compare**: Practice the same speech multiple times and track your improvement
- **Audio Playback**: Re-listen to your recorded speeches from history
- **Storage Management**: View storage usage and delete old recordings

### Modern Android Architecture
- **Jetpack Compose UI**: Beautiful Material 3 design with smooth animations
- **MVVM Pattern**: Clean architecture with ViewModel and StateFlow
- **Hilt DI**: Dependency injection for testable, modular code
- **Room Database**: Persistent local storage for speech history
- **Kotlin Coroutines**: Async operations with structured concurrency

## Screenshots

The app features a clean, intuitive interface:
- **Home Screen**: One-tap recording with model loading status
- **Recording Screen**: Real-time audio visualization with elapsed time
- **Analyzing Screen**: Progress indicator during transcription and analysis
- **Feedback Screen**: Detailed breakdown of your speech performance
- **History Screen**: Browse and manage past speech attempts

## Requirements

- **Android SDK**: API 24+ (Android 7.0 Nougat)
- **Target SDK**: 34 (Android 14)
- **JDK**: 17+
- **Permissions**: 
  - `RECORD_AUDIO` - Required for speech recording
  - `INTERNET` - For AI analysis (future cloud features)
  - `VIBRATE` - For haptic feedback

## Building the Project

### Prerequisites

1. **Android SDK** installed at a known location
2. **JDK 17** (not JDK 25 - AGP incompatible)

### Build Steps

```bash
# Set Java 17 (required for Android Gradle Plugin)
export JAVA_HOME=/opt/homebrew/opt/openjdk@17  # macOS with Homebrew
# Or on Linux: export JAVA_HOME=/usr/lib/jvm/java-17-openjdk

# Set Android SDK location
export ANDROID_HOME=/path/to/android-sdk

# Clone the repository
git clone https://github.com/sureshsankaran/speechtutor.git
cd speechtutor

# Create local.properties (optional - or set ANDROID_HOME)
echo "sdk.dir=$ANDROID_HOME" > local.properties

# Build debug APK
./gradlew assembleDebug

# The APK will be at: app/build/outputs/apk/debug/app-debug.apk
```

### Running Tests

```bash
# Unit tests
./gradlew test

# Instrumented tests (requires device/emulator)
./gradlew connectedAndroidTest
```

## Project Structure

```
speechtutor/
├── app/
│   ├── src/main/
│   │   ├── java/com/speechtutor/app/
│   │   │   ├── data/
│   │   │   │   ├── ai/           # Speech analysis & Whisper transcription
│   │   │   │   ├── audio/        # Audio recording logic
│   │   │   │   ├── db/           # Room database entities & DAOs
│   │   │   │   └── repository/   # Data repository layer
│   │   │   ├── di/               # Hilt dependency injection modules
│   │   │   ├── domain/
│   │   │   │   ├── model/        # Domain models (SpeechAttempt, Feedback)
│   │   │   │   ├── repository/   # Progress tracking
│   │   │   │   └── usecase/      # Business logic (pace, filler words)
│   │   │   └── ui/
│   │   │       ├── screens/      # Compose UI screens
│   │   │       └── theme/        # Material 3 theming
│   │   ├── assets/
│   │   │   └── models/           # Whisper model (ggml-tiny.en.bin)
│   │   └── res/                  # Android resources
│   └── src/test/                 # Unit tests
│   └── src/androidTest/          # Instrumented tests
├── whisper/                      # Whisper.cpp Android library module
│   └── src/main/
│       ├── cpp/                  # Native C++ code (ggml, whisper)
│       └── java/                 # JNI bindings
├── build.gradle.kts              # Root build configuration
└── settings.gradle.kts           # Project settings
```

## Key Components

### WhisperTranscriber
Handles on-device speech-to-text using whisper.cpp:
```kotlin
class WhisperTranscriber(context: Context) {
    suspend fun initialize(): Result<Unit>
    suspend fun transcribe(audioData: ByteArray): Result<String>
}
```

### SpeechAnalyzer
Coordinates transcription and AI feedback generation:
```kotlin
interface ISpeechAnalyzer {
    val modelState: StateFlow<ModelState>
    val analysisState: StateFlow<AnalysisState>
    
    suspend fun analyzeSpeech(
        audioData: ByteArray,
        durationSeconds: Int,
        previousIssues: List<FeedbackItem>?,
        attemptNumber: Int
    ): Result<SpeechAttempt>
}
```

### SpeechFeedback Model
Comprehensive feedback structure:
```kotlin
data class SpeechFeedback(
    val overallScore: Int,           // 1-10
    val summary: String,
    val strengths: List<String>,
    val improvements: List<FeedbackItem>,
    val paceAnalysis: PaceAnalysis,
    val fillerWordAnalysis: FillerWordAnalysis,
    val structureAnalysis: StructureAnalysis,
    val comparisonToPrevious: String?
)
```

## Speech Evaluation Criteria

Based on Toastmaster methodology:

| Category | What's Evaluated |
|----------|------------------|
| **Pace** | Words per minute (optimal: 120-150 WPM) |
| **Filler Words** | Count of um, uh, like, basically, you know, etc. |
| **Opening** | Strong hook vs weak greeting |
| **Closing** | Memorable conclusion vs trailing off |
| **Structure** | Clear organization with distinct points |
| **Clarity** | Message comprehension and articulation |
| **Confidence** | Delivery strength and conviction |

### Scoring Guidelines
- **9-10**: Professional speaker level
- **7-8**: Strong amateur, minor issues
- **5-6**: Average speaker, noticeable problems
- **3-4**: Significant issues need addressing
- **1-2**: Major fundamental problems

## Dependencies

| Library | Version | Purpose |
|---------|---------|---------|
| Jetpack Compose BOM | 2024.06.00 | Modern declarative UI |
| Hilt | 2.50 | Dependency injection |
| Room | 2.6.1 | Local database |
| Kotlin Coroutines | 1.7.3 | Async programming |
| Kotlinx Serialization | 1.6.2 | JSON parsing |
| whisper.cpp | - | On-device speech recognition |

## Testing

The project includes comprehensive tests:

### Unit Tests
- `SpeechCoachPromptTest` - Prompt generation
- `SpeechAnalysisUseCaseTest` - Analysis logic
- `ProgressTrackerTest` - Progress tracking
- `AudioRecorderTest` - Recording logic

### Instrumented Tests (E2E)
- `CriticalE2ETest` - Core user flows
- `FeedbackDisplayE2ETest` - Feedback UI
- `SessionProgressE2ETest` - Multi-attempt sessions
- `PerformanceE2ETest` - Performance benchmarks
- `AccessibilityE2ETest` - Accessibility compliance

## Contributing

1. Fork the repository
2. Create a feature branch (`git checkout -b feature/amazing-feature`)
3. Commit your changes (`git commit -m 'Add amazing feature'`)
4. Push to the branch (`git push origin feature/amazing-feature`)
5. Open a Pull Request

## License

This project is licensed under the MIT License - see the [LICENSE](LICENSE) file for details.

## Acknowledgments

- [whisper.cpp](https://github.com/ggerganov/whisper.cpp) - High-performance C++ inference for OpenAI's Whisper
- [ggml](https://github.com/ggerganov/ggml) - Tensor library for machine learning
- [Toastmasters International](https://www.toastmasters.org/) - Speech evaluation methodology inspiration
