package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.CandySoundEngine
import com.example.data.GameStorage
import com.example.data.LevelProgress
import com.example.data.PlayerProfile
import com.example.data.UiState
import com.example.game.BoosterType
import com.example.game.CatColor
import com.example.game.CatTile
import com.example.game.GridPos
import com.example.game.LevelCatalog
import com.example.game.LevelConfig
import com.example.game.Match3Engine
import com.example.game.SwapStepResult
import com.example.game.TriggeredSpecialEffect
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class GameStatus {
    PLAYING,
    PAUSED,
    WON,
    OUT_OF_MOVES
}

data class BoardEffectEvent(
    val id: Long,
    val clearedCells: Map<GridPos, CatColor>,
    val triggeredSpecials: List<TriggeredSpecialEffect>,
    val scoreGained: Int,
    val anchorPos: GridPos,
    val boosterUsed: BoosterType? = null
)

data class GameBoardState(
    val config: LevelConfig,
    val board: List<List<CatTile?>>,
    val movesLeft: Int,
    val score: Int = 0,
    val collectedByColor: Map<CatColor, Int> = emptyMap(),
    val selectedPos: GridPos? = null,
    val activeBooster: BoosterType? = null,
    val status: GameStatus = GameStatus.PLAYING,
    val comboMessage: String? = null,
    val hintPair: Pair<GridPos, GridPos>? = null,
    val lastEffect: BoardEffectEvent? = null,
    val invalidSwapPair: Pair<GridPos, GridPos>? = null,
    val earnedStars: Int = 0,
    val coinsRewarded: Int = 0,
    val isBusy: Boolean = false
)

class MainViewModel(
    private val storage: GameStorage
) : ViewModel() {

    val profileState: StateFlow<UiState<PlayerProfile>> = storage.observeProfile()
        .map<PlayerProfile, UiState<PlayerProfile>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing profile", rootError)
            emit(UiState.Error(rootError.message ?: "Failed to load player profile"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    val levelsState: StateFlow<UiState<Map<Int, LevelProgress>>> = storage.observeLevels()
        .map<Map<Int, LevelProgress>, UiState<Map<Int, LevelProgress>>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing level progress", rootError)
            emit(UiState.Error(rootError.message ?: "Failed to load level progress"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    private val _gameState = MutableStateFlow<GameBoardState?>(null)
    val gameState: StateFlow<GameBoardState?> = _gameState.asStateFlow()

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    private val _boosterPrompt = MutableStateFlow<BoosterType?>(null)
    val boosterPrompt: StateFlow<BoosterType?> = _boosterPrompt.asStateFlow()

    private var idleHintJob: Job? = null
    private var boardAnimJob: Job? = null
    private var effectSeq = 1L

    init {
        viewModelScope.launch {
            storage.ensureInitialized()
        }
    }

    private fun currentProfileOrDefault(): PlayerProfile {
        return (profileState.value as? UiState.Success)?.data ?: PlayerProfile()
    }

    private fun soundEnabled(): Boolean = currentProfileOrDefault().soundEnabled

    fun startLevel(levelNumber: Int) {
        boardAnimJob?.cancel()
        idleHintJob?.cancel()
        val config = LevelCatalog.getLevelConfig(levelNumber)
        val board = Match3Engine.createInitialBoard(config)
        _gameState.value = GameBoardState(
            config = config,
            board = board,
            movesLeft = config.moves,
            score = 0,
            collectedByColor = emptyMap(),
            selectedPos = null,
            activeBooster = null,
            status = GameStatus.PLAYING
        )
        scheduleHintTimer()
    }

    fun clearActiveGame() {
        boardAnimJob?.cancel()
        idleHintJob?.cancel()
        _gameState.value = null
        _boosterPrompt.value = null
    }

    fun setPaused(paused: Boolean) {
        _gameState.update { state ->
            if (state == null) null
            else if (paused && state.status == GameStatus.PLAYING) state.copy(status = GameStatus.PAUSED)
            else if (!paused && state.status == GameStatus.PAUSED) state.copy(status = GameStatus.PLAYING)
            else state
        }
    }

    fun cancelActiveBooster() {
        _gameState.update { it?.copy(activeBooster = null) }
    }

    fun dismissBoosterPrompt() {
        _boosterPrompt.value = null
    }

    fun onTileTapped(pos: GridPos) {
        val state = _gameState.value ?: return
        if (state.status != GameStatus.PLAYING || state.isBusy) return
        if (!state.config.activeMask[pos.row][pos.col]) return

        val armed = state.activeBooster
        if (armed != null && armed != BoosterType.EXTRA_MOVES) {
            executeBoosterOnCell(armed, pos)
            return
        }

        val currentSel = state.selectedPos
        if (currentSel == null) {
            CandySoundEngine.playPop(soundEnabled())
            _gameState.update { it?.copy(selectedPos = pos, hintPair = null) }
            scheduleHintTimer()
        } else if (currentSel == pos) {
            _gameState.update { it?.copy(selectedPos = null) }
        } else if (Match3Engine.areAdjacent(currentSel, pos)) {
            performSwap(currentSel, pos)
        } else {
            CandySoundEngine.playPop(soundEnabled())
            _gameState.update { it?.copy(selectedPos = pos, hintPair = null) }
            scheduleHintTimer()
        }
    }

    fun onTileSwiped(from: GridPos, to: GridPos) {
        val state = _gameState.value ?: return
        if (state.status != GameStatus.PLAYING || state.isBusy) return
        if (!Match3Engine.areAdjacent(from, to)) return
        performSwap(from, to)
    }

    private fun performSwap(from: GridPos, to: GridPos) {
        val state = _gameState.value ?: return
        val result = Match3Engine.trySwap(state.board, state.config, from, to)
        if (result == null) {
            boardAnimJob?.cancel()
            boardAnimJob = viewModelScope.launch {
                val originalBoard = state.board
                val bouncedBoard = Match3Engine.swapSnapshot(originalBoard, from, to)
                _gameState.update {
                    it?.copy(
                        board = bouncedBoard,
                        selectedPos = null,
                        comboMessage = null,
                        isBusy = true
                    )
                }
                delay(120L)
                CandySoundEngine.playInvalid(soundEnabled())
                _gameState.update {
                    it?.copy(
                        board = originalBoard,
                        invalidSwapPair = from to to
                    )
                }
                delay(210L)
                _gameState.update { it?.copy(invalidSwapPair = null, isBusy = false) }
            }
            return
        }

        val newMoves = (state.movesLeft - 1).coerceAtLeast(0)
        applyBoardResolution(
            previous = state,
            result = result,
            newMovesLeft = newMoves,
            anchor = to,
            boosterUsed = null
        )
    }

    fun onBoosterSelected(boosterType: BoosterType) {
        val state = _gameState.value ?: return
        if (state.isBusy) return
        val profile = currentProfileOrDefault()
        val count = when (boosterType) {
            BoosterType.HAMMER -> profile.hammerCount
            BoosterType.BOMB -> profile.bombCount
            BoosterType.LOLLIPOP -> profile.lollipopCount
            BoosterType.EXTRA_MOVES -> profile.extraMovesCount
        }
        if (count <= 0L) {
            _boosterPrompt.value = boosterType
            return
        }

        if (boosterType == BoosterType.EXTRA_MOVES) {
            if (state.status == GameStatus.PLAYING || state.status == GameStatus.OUT_OF_MOVES) {
                CandySoundEngine.playSpecial(soundEnabled())
                _gameState.update {
                    it?.copy(
                        movesLeft = it.movesLeft + 5,
                        status = GameStatus.PLAYING,
                        activeBooster = null,
                        comboMessage = "+5 Moves!"
                    )
                }
                viewModelScope.launch {
                    storage.consumeBooster(BoosterType.EXTRA_MOVES, profile)
                }
                clearComboBannerDelayed()
            }
            return
        }

        if (state.status != GameStatus.PLAYING) return
        val toggled = if (state.activeBooster == boosterType) null else boosterType
        CandySoundEngine.playPop(soundEnabled())
        _gameState.update { it?.copy(activeBooster = toggled, selectedPos = null) }
    }

    private fun executeBoosterOnCell(booster: BoosterType, target: GridPos) {
        val state = _gameState.value ?: return
        val profile = currentProfileOrDefault()
        val result = Match3Engine.applyBooster(state.board, state.config, booster, target) ?: return

        CandySoundEngine.playSpecial(soundEnabled())
        viewModelScope.launch {
            storage.consumeBooster(booster, profile)
        }

        applyBoardResolution(
            previous = state.copy(activeBooster = null),
            result = result,
            newMovesLeft = state.movesLeft,
            anchor = target,
            boosterUsed = booster
        )
    }

    private fun applyBoardResolution(
        previous: GameBoardState,
        result: SwapStepResult,
        newMovesLeft: Int,
        anchor: GridPos,
        boosterUsed: BoosterType?
    ) {
        idleHintJob?.cancel()
        boardAnimJob?.cancel()
        boardAnimJob = viewModelScope.launch {
            _gameState.update {
                it?.copy(
                    movesLeft = newMovesLeft,
                    selectedPos = null,
                    activeBooster = null,
                    hintPair = null,
                    invalidSwapPair = null,
                    isBusy = true
                )
            }

            // Phase 1: Smooth visual swap glide before matching
            if (result.swappedBoard != null) {
                _gameState.update { it?.copy(board = result.swappedBoard) }
                delay(105L)
            }

            // Phase 2: Play each cascade wave smoothly
            var runningScore = previous.score
            val waves = result.waves
            if (waves.isNotEmpty()) {
                waves.forEachIndexed { idx, wave ->
                    if (wave.triggeredSpecials.isNotEmpty() || boosterUsed != null) {
                        CandySoundEngine.playSpecial(soundEnabled())
                    } else {
                        CandySoundEngine.playMatch(soundEnabled(), idx + 1)
                    }
                    runningScore += wave.waveScore
                    val waveEffect = BoardEffectEvent(
                        id = effectSeq++,
                        clearedCells = wave.clearedColorMap,
                        triggeredSpecials = wave.triggeredSpecials,
                        scoreGained = wave.waveScore,
                        anchorPos = anchor,
                        boosterUsed = if (idx == 0) boosterUsed else null
                    )
                    _gameState.update {
                        it?.copy(
                            board = wave.boardAfterDrop,
                            score = runningScore,
                            lastEffect = waveEffect
                        )
                    }
                    if (idx < waves.lastIndex) {
                        delay(220L)
                    } else {
                        delay(150L)
                    }
                }
            }

            // Phase 3: Final state, collected targets, shuffle, and win/loss check
            val updatedCollected = previous.collectedByColor.toMutableMap()
            result.clearedByColor.forEach { (color, count) ->
                updatedCollected[color] = (updatedCollected[color] ?: 0) + count
            }

            val allTargetsMet = previous.config.targets.all { target ->
                (updatedCollected[target.color] ?: 0) >= target.requiredCount
            }

            val moveBonus = if (allTargetsMet) newMovesLeft * 150 else 0
            val finalScore = previous.score + result.scoreGained + moveBonus

            val nextStatus = when {
                allTargetsMet -> GameStatus.WON
                newMovesLeft <= 0 -> GameStatus.OUT_OF_MOVES
                else -> GameStatus.PLAYING
            }

            val earnedStars = if (nextStatus == GameStatus.WON) {
                when {
                    finalScore >= previous.config.threeStarScore -> 3
                    finalScore >= previous.config.twoStarScore -> 2
                    else -> 1
                }
            } else 0

            val banner = when {
                nextStatus == GameStatus.WON -> "Sweet Clear!"
                result.shuffled -> "Board Shuffled!"
                result.cascadeWaves >= 4 -> "Awesome x${result.cascadeWaves}!"
                result.cascadeWaves == 3 -> "Super Fluffy!"
                result.triggeredSpecials.isNotEmpty() || boosterUsed != null -> "Candy Blast!"
                result.specialsCreated > 0 -> "Candy Power!"
                result.cascadeWaves == 2 -> "Sweet!"
                else -> null
            }

            val coinsEarned = if (nextStatus == GameStatus.WON) (25 + earnedStars * 15) else 0

            _gameState.value = previous.copy(
                board = result.newBoard,
                movesLeft = newMovesLeft,
                score = finalScore,
                collectedByColor = updatedCollected,
                selectedPos = null,
                activeBooster = null,
                status = nextStatus,
                comboMessage = banner,
                hintPair = null,
                lastEffect = _gameState.value?.lastEffect,
                invalidSwapPair = null,
                earnedStars = earnedStars,
                coinsRewarded = coinsEarned,
                isBusy = false
            )

            if (nextStatus == GameStatus.WON) {
                idleHintJob?.cancel()
                CandySoundEngine.playVictory(soundEnabled())
                val existingLevel = (levelsState.value as? UiState.Success)?.data?.get(previous.config.levelNumber)
                val profile = currentProfileOrDefault()
                viewModelScope.launch {
                    val res = storage.recordLevelVictory(
                        levelNumber = previous.config.levelNumber,
                        starsEarned = earnedStars,
                        scoreEarned = finalScore,
                        existingLevel = existingLevel,
                        currentProfile = profile
                    )
                    if (res.isFailure) {
                        _statusBanner.value = "Could not sync score right now; please check connection."
                    }
                }
            } else {
                scheduleHintTimer()
                if (banner != null) clearComboBannerDelayed()
            }
        }
    }

    private fun scheduleHintTimer() {
        idleHintJob?.cancel()
        idleHintJob = viewModelScope.launch {
            delay(5000L)
            val current = _gameState.value ?: return@launch
            if (current.status == GameStatus.PLAYING) {
                val hint = Match3Engine.findHintMove(current.board, current.config)
                _gameState.update { it?.copy(hintPair = hint) }
            }
        }
    }

    private fun clearComboBannerDelayed() {
        viewModelScope.launch {
            delay(1300L)
            _gameState.update { state ->
                if (state?.status == GameStatus.PLAYING) state.copy(comboMessage = null) else state
            }
        }
    }

    fun toggleSound() {
        val profile = currentProfileOrDefault()
        viewModelScope.launch {
            storage.updateSettings(!profile.soundEnabled, profile.hapticsEnabled)
        }
    }

    fun toggleHaptics() {
        val profile = currentProfileOrDefault()
        viewModelScope.launch {
            storage.updateSettings(profile.soundEnabled, !profile.hapticsEnabled)
        }
    }

    fun buyBooster(boosterType: BoosterType) {
        val profile = currentProfileOrDefault()
        if (profile.coins < boosterType.coinCost) {
            _statusBanner.value = "Need ${boosterType.coinCost} coins for ${boosterType.title}."
            return
        }
        viewModelScope.launch {
            val res = storage.buyBoosterWithCoins(boosterType, boosterType.coinCost, profile)
            if (res.isSuccess) {
                CandySoundEngine.playSpecial(profile.soundEnabled)
                _boosterPrompt.value = null
                _statusBanner.value = "Added +1 ${boosterType.title}!"
            }
        }
    }

    fun dismissBanner() {
        _statusBanner.value = null
    }

    private companion object {
        const val TAG = "MainViewModel"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
