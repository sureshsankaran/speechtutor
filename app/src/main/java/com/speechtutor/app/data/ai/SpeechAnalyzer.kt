package com.speechtutor.app.data.ai

import android.content.Context
import android.util.Log
import com.speechtutor.app.sdk.*
import com.speechtutor.app.domain.model.*
import com.speechtutor.app.domain.usecase.CalculatePaceUseCase
import com.speechtutor.app.domain.usecase.CountFillerWordsUseCase
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.*
import javax.inject.Inject
import javax.inject.Singleton

private const val TAG = "SpeechAnalyzer"

/**
 * Orchestrates speech analysis using on-device AI.
 * STT for transcription -> Local analysis -> LLM for coaching feedback.
 */
@Singleton
class SpeechAnalyzer @Inject constructor(
    @ApplicationContext private val context: Context,
    private val calculatePaceUseCase: CalculatePaceUseCase,
    private val countFillerWordsUseCase: CountFillerWordsUseCase
) : ISpeechAnalyzer {
    private val json = Json { ignoreUnknownKeys = true; isLenient = true }
    
    private val _modelState = MutableStateFlow<ModelState>(ModelState.NotLoaded)
    override val modelState: StateFlow<ModelState> = _modelState.asStateFlow()

    private val _analysisState = MutableStateFlow<AnalysisState>(AnalysisState.Idle)
    override val analysisState: StateFlow<AnalysisState> = _analysisState.asStateFlow()

    companion object {
        const val LLM_MODEL = "smollm2-360m"
        const val STT_MODEL = "whisper-tiny"
    }

    /**
     * Initialize SDK and register backends.
     */
    override suspend fun initialize() {
        Log.d(TAG, "initialize() called")
        withContext(Dispatchers.IO) {
            try {
                // Register the LlamaCPP backend for LLM
                Log.d(TAG, "Registering LlamaCPP...")
                LlamaCPP.register()
                
                // Set context for Vosk transcription
                Log.d(TAG, "Setting context for Vosk...")
                RunAnywhere.setContext(context)
                
                // Initialize SDK
                Log.d(TAG, "Initializing RunAnywhere...")
                RunAnywhere.initialize(environment = SDKEnvironment.DEVELOPMENT)
                
                Log.d(TAG, "SDK initialized, setting modelState to NotLoaded")
                _modelState.value = ModelState.NotLoaded
            } catch (e: Exception) {
                Log.e(TAG, "SDK initialization failed: ${e.message}", e)
                _modelState.value = ModelState.Error("SDK initialization failed: ${e.message}")
            }
        }
    }

    /**
     * Download and load required models.
     */
    override suspend fun loadModels() {
        Log.d(TAG, "loadModels() called")
        withContext(Dispatchers.IO) {
            try {
                // Download STT model
                Log.d(TAG, "Downloading STT model: $STT_MODEL")
                _modelState.value = ModelState.Downloading(0f, STT_MODEL)
                RunAnywhere.downloadModel(STT_MODEL).collect { progress ->
                    _modelState.value = ModelState.Downloading(progress.progress, STT_MODEL)
                }
                
                // Load STT model
                Log.d(TAG, "Loading STT model: $STT_MODEL")
                _modelState.value = ModelState.Loading(STT_MODEL)
                RunAnywhere.loadSTTModel(STT_MODEL)

                // Download LLM model
                Log.d(TAG, "Downloading LLM model: $LLM_MODEL")
                _modelState.value = ModelState.Downloading(0f, LLM_MODEL)
                RunAnywhere.downloadModel(LLM_MODEL).collect { progress ->
                    _modelState.value = ModelState.Downloading(progress.progress, LLM_MODEL)
                }
                
                // Load LLM model
                Log.d(TAG, "Loading LLM model: $LLM_MODEL")
                _modelState.value = ModelState.Loading(LLM_MODEL)
                RunAnywhere.loadLLMModel(LLM_MODEL)

                Log.d(TAG, "All models loaded, setting modelState to Ready")
                _modelState.value = ModelState.Ready
            } catch (e: Exception) {
                Log.e(TAG, "Failed to load models: ${e.message}", e)
                _modelState.value = ModelState.Error("Failed to load models: ${e.message}")
            }
        }
    }

    /**
     * Check if models are ready.
     */
    override fun isReady(): Boolean = _modelState.value == ModelState.Ready

    /**
     * Analyze a speech recording and generate feedback.
     */
    override suspend fun analyzeSpeech(
        audioData: ByteArray,
        durationSeconds: Int,
        previousIssues: List<FeedbackItem>?,
        attemptNumber: Int
    ): Result<SpeechAttempt> = withContext(Dispatchers.IO) {
        try {
            // Step 1: Transcribe audio
            _analysisState.value = AnalysisState.Transcribing
            val transcription = transcribeAudio(audioData)
            
            if (transcription.isBlank()) {
                _analysisState.value = AnalysisState.Error("Could not transcribe audio. Please speak clearly.")
                return@withContext Result.failure(Exception("Empty transcription"))
            }
            
            _analysisState.value = AnalysisState.TranscriptionComplete(transcription)

            // Step 2: Local analysis (fast)
            val paceAnalysis = calculatePaceUseCase(transcription, durationSeconds)
            val fillerAnalysis = countFillerWordsUseCase(transcription, durationSeconds)

            // Step 3: LLM feedback (may stream)
            _analysisState.value = AnalysisState.GeneratingFeedback
            val llmFeedback = generateLLMFeedback(transcription, durationSeconds, previousIssues)

            // Step 4: Combine into final result
            val feedback = combineFeedback(llmFeedback, paceAnalysis, fillerAnalysis)
            
            val attempt = SpeechAttempt(
                transcription = transcription,
                durationSeconds = durationSeconds,
                feedback = feedback,
                attemptNumber = attemptNumber
            )

            _analysisState.value = AnalysisState.FeedbackComplete(attempt)
            Result.success(attempt)

        } catch (e: Exception) {
            _analysisState.value = AnalysisState.Error("Analysis failed: ${e.message}")
            Result.failure(e)
        }
    }

    private suspend fun transcribeAudio(audioData: ByteArray): String {
        return try {
            val result = RunAnywhere.transcribeWithOptions(
                audioData = audioData,
                options = STTOptions(
                    language = "en",
                    enablePunctuation = true
                )
            )
            result.text
        } catch (e: Exception) {
            throw Exception("Transcription failed: ${e.message}")
        }
    }

    private suspend fun generateLLMFeedback(
        transcription: String,
        durationSeconds: Int,
        previousIssues: List<FeedbackItem>?
    ): LLMFeedbackResponse {
        val systemPrompt = SpeechCoachPrompt.getSystemPrompt()
        val userPrompt = SpeechCoachPrompt.createFeedbackPrompt(
            transcription = transcription,
            durationSeconds = durationSeconds,
            previousIssues = previousIssues
        )

        val result = RunAnywhere.generate(
            prompt = userPrompt,
            options = LLMGenerationOptions(
                maxTokens = 1000,
                temperature = 0.7f,
                systemPrompt = systemPrompt
            )
        )

        return parseLLMResponse(result.text)
    }

    private fun parseLLMResponse(response: String): LLMFeedbackResponse {
        // Extract JSON from response (may be wrapped in markdown code blocks)
        val jsonString = response
            .replace("```json", "")
            .replace("```", "")
            .trim()

        return try {
            val jsonElement = json.parseToJsonElement(jsonString)
            val jsonObject = jsonElement.jsonObject

            LLMFeedbackResponse(
                overallScore = jsonObject["overallScore"]?.jsonPrimitive?.intOrNull ?: 5,
                summary = jsonObject["summary"]?.jsonPrimitive?.contentOrNull ?: "Analysis complete.",
                strengths = jsonObject["strengths"]?.jsonArray?.mapNotNull { 
                    it.jsonPrimitive.contentOrNull 
                } ?: emptyList(),
                improvements = parseImprovements(jsonObject["improvements"]?.jsonArray),
                structureFeedback = jsonObject["structureAnalysis"]?.jsonObject?.let {
                    StructureFeedbackResponse(
                        hasStrongOpening = it["hasStrongOpening"]?.jsonPrimitive?.booleanOrNull ?: false,
                        hasStrongClosing = it["hasStrongClosing"]?.jsonPrimitive?.booleanOrNull ?: false,
                        hasClearStructure = it["hasClearStructure"]?.jsonPrimitive?.booleanOrNull ?: false,
                        feedback = it["feedback"]?.jsonPrimitive?.contentOrNull ?: ""
                    )
                },
                comparisonToPrevious = jsonObject["comparisonToPrevious"]?.jsonPrimitive?.contentOrNull
            )
        } catch (e: Exception) {
            // Fallback if JSON parsing fails
            LLMFeedbackResponse(
                overallScore = 5,
                summary = response.take(200),
                strengths = listOf("Speech completed"),
                improvements = emptyList(),
                structureFeedback = null,
                comparisonToPrevious = null
            )
        }
    }

    private fun parseImprovements(jsonArray: JsonArray?): List<FeedbackItem> {
        if (jsonArray == null) return emptyList()
        
        return jsonArray.mapNotNull { element ->
            try {
                val obj = element.jsonObject
                FeedbackItem(
                    category = FeedbackCategory.valueOf(
                        obj["category"]?.jsonPrimitive?.contentOrNull ?: "CONTENT"
                    ),
                    issue = obj["issue"]?.jsonPrimitive?.contentOrNull ?: "",
                    suggestion = obj["suggestion"]?.jsonPrimitive?.contentOrNull ?: "",
                    priority = Priority.valueOf(
                        obj["priority"]?.jsonPrimitive?.contentOrNull ?: "MEDIUM"
                    )
                )
            } catch (e: Exception) {
                null
            }
        }
    }

    private fun combineFeedback(
        llmFeedback: LLMFeedbackResponse,
        paceAnalysis: PaceAnalysis,
        fillerAnalysis: FillerWordAnalysis
    ): SpeechFeedback {
        return SpeechFeedback(
            overallScore = llmFeedback.overallScore,
            summary = llmFeedback.summary,
            strengths = llmFeedback.strengths,
            improvements = llmFeedback.improvements,
            paceAnalysis = paceAnalysis,
            fillerWordAnalysis = fillerAnalysis,
            structureAnalysis = llmFeedback.structureFeedback?.let {
                StructureAnalysis(
                    hasStrongOpening = it.hasStrongOpening,
                    hasStrongClosing = it.hasStrongClosing,
                    hasClearStructure = it.hasClearStructure,
                    feedback = it.feedback
                )
            } ?: StructureAnalysis(
                hasStrongOpening = false,
                hasStrongClosing = false,
                hasClearStructure = false,
                feedback = "Structure analysis not available."
            ),
            comparisonToPrevious = llmFeedback.comparisonToPrevious
        )
    }

    override fun reset() {
        _analysisState.value = AnalysisState.Idle
    }
}

// Internal data classes for LLM response parsing
private data class LLMFeedbackResponse(
    val overallScore: Int,
    val summary: String,
    val strengths: List<String>,
    val improvements: List<FeedbackItem>,
    val structureFeedback: StructureFeedbackResponse?,
    val comparisonToPrevious: String?
)

private data class StructureFeedbackResponse(
    val hasStrongOpening: Boolean,
    val hasStrongClosing: Boolean,
    val hasClearStructure: Boolean,
    val feedback: String
)
