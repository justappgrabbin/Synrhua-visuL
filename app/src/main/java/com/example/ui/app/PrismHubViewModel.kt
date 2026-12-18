package com.example.ui.app

import android.app.Application
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import android.view.inputmethod.InputMethodManager
import androidx.core.content.getSystemService
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.BenchmarkResult
import com.example.core.PrismCoreHub
import com.example.data.local.AppPrivacyRuleEntity
import com.example.data.local.DiscoveryEdgeEntity
import com.example.data.local.DiscoveryNodeEntity
import com.example.data.local.KnowledgeDocEntity
import com.example.data.local.MacroEntity
import com.example.data.local.MacroLogEntity
import com.example.data.local.NeuralExperienceEntity
import com.example.data.local.PersonalWordEntity
import com.example.data.local.PrismSettings
import com.example.data.local.VisualRecipeEntity
import com.example.engines.automation.MacroStep
import com.example.engines.automation.MacroStepKind
import com.example.engines.upstream.InducedRule
import com.example.engines.upstream.InductionExample
import com.example.engines.upstream.PatternTuple
import com.example.engines.upstream.ProvenanceRegistry
import com.example.engines.upstream.ProvenanceVerificationResult
import com.example.engines.voice.VoiceEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID

data class ImeStatus(
    val isEnabledInSystem: Boolean = false,
    val isSelectedAsDefault: Boolean = false
)

class PrismHubViewModel(application: Application) : AndroidViewModel(application) {
    val hub = PrismCoreHub.getInstance(application)

    val settings: StateFlow<PrismSettings> = hub.settings
    val personalWords: StateFlow<List<PersonalWordEntity>> =
        hub.dao.observePersonalWords().stateIn(viewModelScope, SharingStarted.Lazily, emptyList())
    val knowledgeDocs: StateFlow<List<KnowledgeDocEntity>> =
        hub.dao.observeKnowledgeDocs().stateIn(viewModelScope, SharingStarted.Lazily, emptyList())
    val discoveryNodes: StateFlow<List<DiscoveryNodeEntity>> =
        hub.dao.observeDiscoveryNodes().stateIn(viewModelScope, SharingStarted.Lazily, emptyList())
    val discoveryEdges: StateFlow<List<DiscoveryEdgeEntity>> =
        hub.dao.observeDiscoveryEdges().stateIn(viewModelScope, SharingStarted.Lazily, emptyList())
    val visualRecipes: StateFlow<List<VisualRecipeEntity>> =
        hub.dao.observeVisualRecipes().stateIn(viewModelScope, SharingStarted.Lazily, emptyList())
    val macros: StateFlow<List<MacroEntity>> =
        hub.dao.observeMacros().stateIn(viewModelScope, SharingStarted.Lazily, emptyList())
    val macroLogs: StateFlow<List<MacroLogEntity>> =
        hub.dao.observeMacroLogs().stateIn(viewModelScope, SharingStarted.Lazily, emptyList())
    val neuralExperiences: StateFlow<List<NeuralExperienceEntity>> =
        hub.dao.observeNeuralExperiences().stateIn(viewModelScope, SharingStarted.Lazily, emptyList())
    val privacyRules: StateFlow<List<AppPrivacyRuleEntity>> =
        hub.dao.observePrivacyRules().stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    private val _imeStatus = MutableStateFlow(ImeStatus())
    val imeStatus: StateFlow<ImeStatus> = _imeStatus.asStateFlow()

    private val _benchmarks = MutableStateFlow<List<BenchmarkResult>>(emptyList())
    val benchmarks: StateFlow<List<BenchmarkResult>> = _benchmarks.asStateFlow()

    private val _provenanceResults = MutableStateFlow<List<ProvenanceVerificationResult>>(emptyList())
    val provenanceResults: StateFlow<List<ProvenanceVerificationResult>> = _provenanceResults.asStateFlow()

    private val _inducedRules = MutableStateFlow<List<InducedRule>>(emptyList())
    val inducedRules: StateFlow<List<InducedRule>> = _inducedRules.asStateFlow()

    private val _hubNotice = MutableStateFlow("")
    val hubNotice: StateFlow<String> = _hubNotice.asStateFlow()

    init {
        refreshImeStatus()
        loadProvenanceAudit()
    }

    fun refreshImeStatus() {
        val ctx = getApplication<Application>()
        val imm = ctx.getSystemService<InputMethodManager>()
        val pkg = ctx.packageName
        val enabled = imm?.enabledInputMethodList?.any { it.packageName == pkg } == true
        val defaultId = runCatching {
            Settings.Secure.getString(ctx.contentResolver, Settings.Secure.DEFAULT_INPUT_METHOD)
        }.getOrNull().orEmpty()
        _imeStatus.value = ImeStatus(
            isEnabledInSystem = enabled,
            isSelectedAsDefault = defaultId.startsWith("$pkg/")
        )
    }

    fun openInputMethodSettings() {
        val ctx = getApplication<Application>()
        val intent = Intent(Settings.ACTION_INPUT_METHOD_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { ctx.startActivity(intent) }
    }

    fun showInputMethodPicker() {
        refreshImeStatus()
        if (!_imeStatus.value.isEnabledInSystem) {
            _hubNotice.value = "First tap '1. Enable IME' and flip the toggle switch ON for Prism Keys Smart Keyboard."
        }
        val ctx = getApplication<Application>()
        ctx.getSystemService<InputMethodManager>()?.showInputMethodPicker()
    }

    fun updateSettings(transform: (PrismSettings) -> PrismSettings) {
        viewModelScope.launch {
            hub.preferences.update(transform)
        }
    }

    fun importKnowledgeUri(uri: Uri) {
        viewModelScope.launch {
            val imported = hub.importKnowledgeUri(uri)
            _hubNotice.value = if (imported != null) {
                "Indexed '${imported.title}' into local Knowledge Engine."
            } else {
                "Could not read selected file."
            }
        }
    }

    fun exportVisualRecipe(recipe: VisualRecipeEntity, format: String) {
        viewModelScope.launch {
            val doc = runCatching { hub.visualRenderer.decodeRecipeJson(recipe.recipeJson) }.getOrNull() ?: return@launch
            val (file, uri) = hub.exportVisualArtifact(doc, format)
            val share = Intent(Intent.ACTION_SEND).apply {
                type = when (format.lowercase()) {
                    "svg" -> "image/svg+xml"
                    "gif" -> "image/gif"
                    "obj" -> "text/plain"
                    "json" -> "application/json"
                    else -> "image/png"
                }
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, recipe.title)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            runCatching {
                getApplication<Application>().startActivity(
                    Intent.createChooser(share, "Export ${recipe.title}").apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
                )
            }
            _hubNotice.value = "Exported ${format.uppercase()}: ${file.name}"
        }
    }

    fun deleteRecipe(id: String) {
        viewModelScope.launch(Dispatchers.IO) { hub.dao.deleteVisualRecipe(id) }
    }

    fun deletePersonalWord(word: String) {
        viewModelScope.launch(Dispatchers.IO) { hub.dao.deletePersonalWord(word) }
    }

    fun clearAllPersonalData() {
        viewModelScope.launch {
            hub.clearPersonalData()
            _hubNotice.value = "Cleared personal vocabulary, neural experiences, and unpinned clipboard."
        }
    }

    fun resetNeuralNetwork() {
        viewModelScope.launch(Dispatchers.IO) {
            hub.neuralNet.reset()
            hub.dao.clearNeuralExperiences()
            hub.preferences.update { it.copy(neuralWeightsJson = "") }
            _hubNotice.value = "Reset Experiential Neural Net weights to prior initialization."
        }
    }

    fun setPrivacyRule(pkg: String, learningAllowed: Boolean, watcherAllowed: Boolean, networkAllowed: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            hub.updatePrivacyRule(pkg, learningAllowed, watcherAllowed, networkAllowed)
            _hubNotice.value = "Updated privacy rule for $pkg"
        }
    }

    fun createMacro(name: String, trigger: String, voiceTrigger: String, kind: MacroStepKind, param: String) {
        if (name.isBlank() || trigger.isBlank()) return
        viewModelScope.launch(Dispatchers.IO) {
            val stepsJson = hub.automationEngine.encodeSteps(listOf(MacroStep(kind, param)))
            hub.dao.upsertMacro(
                MacroEntity(
                    id = "macro-${UUID.randomUUID().toString().take(8)}",
                    name = name.trim(),
                    triggerAbbrev = trigger.trim(),
                    voiceTrigger = voiceTrigger.trim(),
                    stepsJson = stepsJson,
                    enabled = true
                )
            )
            _hubNotice.value = "Saved macro '${name.trim()}'"
        }
    }

    fun deleteMacro(id: String) {
        viewModelScope.launch(Dispatchers.IO) { hub.dao.deleteMacro(id) }
    }

    fun enrollVoiceProfile(name: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val measuredHz = hub.voiceEngine.measureMicrophonePitchHz() ?: run {
                _hubNotice.value = "No voice sample captured. Check microphone access and try again."
                return@launch
            }
            hub.preferences.update {
                it.copy(
                    enrolledSpeakerName = name.ifBlank { "Primary Speaker" },
                    enrolledSpeakerPitchHz = measuredHz
                )
            }
            _hubNotice.value = "Enrolled voice profile '${name.ifBlank { "Primary Speaker" }}' (~${measuredHz.toInt()} Hz)"
        }
    }

    fun induceSampleMorphRule(baseA: String, baseB: String, outA: String, outB: String) {
        val rule = hub.enhancedAutoLing.induceRule(
            listOf(
                InductionExample(PatternTuple(listOf(baseA), listOf("present")), PatternTuple(listOf(outA), listOf("past"))),
                InductionExample(PatternTuple(listOf(baseB), listOf("present")), PatternTuple(listOf(outB), listOf("past")))
            )
        )
        _inducedRules.value = hub.enhancedAutoLing.getRules()
        _hubNotice.value = if (rule != null) "Induced ${rule.status} rule (${rule.id})" else "Need more examples to induce rule."
    }

    fun runBenchmarks() {
        viewModelScope.launch {
            _benchmarks.value = hub.runSelfBenchmarkSuite()
            _hubNotice.value = "Completed 6 live engine self-benchmarks."
        }
    }

    fun loadProvenanceAudit() {
        viewModelScope.launch(Dispatchers.IO) {
            _provenanceResults.value = runCatching {
                ProvenanceRegistry.verifyAllPreservedFiles(getApplication())
            }.getOrDefault(emptyList())
        }
    }
}
