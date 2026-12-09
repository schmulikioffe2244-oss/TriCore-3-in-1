package com.example.game

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.CustomLevelEntity
import com.example.data.GameProgressEntity
import com.example.data.TrioBoxRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class GameViewModel(private val repository: TrioBoxRepository) : ViewModel() {

    val progress: StateFlow<GameProgressEntity> = repository.gameProgress
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), GameProgressEntity())

    val customLevels: StateFlow<List<CustomLevelEntity>> = repository.customLevels
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _activeMatch = MutableStateFlow<ActiveMatchConfig?>(null)
    val activeMatch: StateFlow<ActiveMatchConfig?> = _activeMatch.asStateFlow()

    private val _editorState = MutableStateFlow<CustomLevelEntity?>(null)
    val editorState: StateFlow<CustomLevelEntity?> = _editorState.asStateFlow()

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    init {
        viewModelScope.launch {
            repository.ensureInitialProgress()
        }
    }

    fun startRandomMatch() {
        val currentProgress = progress.value
        val layout = RandomLevelGenerator.generate(currentProgress.randomGamesPlayed)
        _activeMatch.value = ActiveMatchConfig(
            isRandomMode = true,
            customLevelId = null,
            layout = layout
        )
    }

    fun startCustomMatch(level: CustomLevelEntity) {
        val elements = ObstacleCatalog.decodePlaced(level.elementsJson)
        val layout = GeneratedMatchLayout(
            title = level.name,
            subtitle = "Eigenes Level · ${elements.size} Elemente",
            goalOffsetX = level.goalOffsetX,
            goalWidthFraction = level.goalWidthFraction,
            elements = elements,
            difficultyMultiplier = (1.0f + elements.size * 0.1f).coerceAtMost(3.5f)
        )
        _activeMatch.value = ActiveMatchConfig(
            isRandomMode = false,
            customLevelId = level.id,
            layout = layout
        )
    }

    fun closeMatch() {
        _activeMatch.value = null
    }

    fun onMatchFinished(config: ActiveMatchConfig, breakdown: ScoreBreakdown) {
        viewModelScope.launch {
            repository.recordMatchResult(
                isRandomMode = config.isRandomMode,
                customLevelId = config.customLevelId,
                won = breakdown.won,
                scoreEarned = breakdown.totalScore,
                coinsEarned = breakdown.coinsEarned,
                xpEarned = breakdown.xpEarned,
                starsEarned = breakdown.stars,
                elapsedMs = breakdown.elapsedMs
            )
        }
    }

    fun upgradeStat(statKey: String) {
        viewModelScope.launch {
            val ok = repository.upgradeStat(statKey)
            _statusMessage.value = if (ok) "Upgrade erfolgreich!" else "Nicht genug Coins oder Max-Level erreicht."
        }
    }

    fun upgradeCost(currentLevel: Int): Int = repository.upgradeCost(currentLevel)

    fun openNewLevelEditor() {
        if (customLevels.value.size >= TrioBoxRepository.MAX_CUSTOM_LEVELS) {
            _statusMessage.value = "Limit erreicht: Maximal ${TrioBoxRepository.MAX_CUSTOM_LEVELS} eigene Levels möglich."
            return
        }
        _editorState.value = CustomLevelEntity(
            name = "Mein Level ${customLevels.value.size + 1}",
            description = "",
            elementsJson = "[]"
        )
    }

    fun openEditLevel(level: CustomLevelEntity) {
        _editorState.value = level
    }

    fun closeEditor() {
        _editorState.value = null
    }

    fun saveCustomLevel(
        existingId: Long,
        name: String,
        description: String,
        elements: List<PlacedElement>,
        goalOffsetX: Float,
        goalWidthFraction: Float,
        onSaved: (CustomLevelEntity) -> Unit = {}
    ) {
        viewModelScope.launch {
            val cleanName = name.trim().ifBlank { "Eigenes Level" }
            val existing = customLevels.value.firstOrNull { it.id == existingId }
            val entity = (existing ?: CustomLevelEntity(name = cleanName, elementsJson = "[]")).copy(
                id = existingId,
                name = cleanName,
                description = description.trim(),
                elementsJson = ObstacleCatalog.encodePlaced(elements),
                goalOffsetX = goalOffsetX,
                goalWidthFraction = goalWidthFraction
            )
            val result = repository.saveCustomLevel(entity)
            result.onSuccess { savedId ->
                _statusMessage.value = "Level \"$cleanName\" gespeichert!"
                _editorState.value = null
                onSaved(entity.copy(id = savedId))
            }.onFailure { err ->
                _statusMessage.value = err.message ?: "Fehler beim Speichern."
            }
        }
    }

    fun deleteCustomLevel(id: Long) {
        viewModelScope.launch {
            repository.deleteCustomLevel(id)
            _statusMessage.value = "Level gelöscht."
        }
    }

    fun clearStatus() {
        _statusMessage.value = null
    }

    class Factory(private val repository: TrioBoxRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return GameViewModel(repository) as T
        }
    }
}

data class ActiveMatchConfig(
    val isRandomMode: Boolean,
    val customLevelId: Long?,
    val layout: GeneratedMatchLayout
)
