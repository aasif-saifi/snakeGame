package com.example.game

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

enum class Direction { UP, DOWN, LEFT, RIGHT }
enum class Difficulty { EASY, MEDIUM, HARD }
enum class GameScreen { HOME, SETTINGS, HIGH_SCORES, GAME, GAME_OVER }

data class Point(val x: Int, val y: Int)

data class Particle(
    val x: Float,
    val y: Float,
    val vx: Float,
    val vy: Float,
    val color: Long,
    val size: Float,
    val ageMax: Int,
    var age: Int = 0
)

data class GameUiState(
    val screen: GameScreen = GameScreen.HOME,
    val snake: List<Point> = listOf(Point(10, 10), Point(10, 11), Point(10, 12)),
    val direction: Direction = Direction.UP,
    val food: Point = Point(10, 5),
    val foodColor: Long = 0xFFFF3B30, // Red
    val score: Int = 0,
    val highScore: Int = 0,
    val difficulty: Difficulty = Difficulty.MEDIUM,
    val countdown: Int = 0, // 0 means no countdown
    val isPaused: Boolean = false,
    val particles: List<Particle> = emptyList(),
    val isSoundOn: Boolean = true,
    val isMusicOn: Boolean = true,
    val isVibrationOn: Boolean = true,
    val eyeBlinkState: Boolean = false, // Blinking eyes
    val foodPulseScale: Float = 1.0f
)

class GameViewModel(context: Context) : ViewModel() {
    private val _uiState = MutableStateFlow(GameUiState())
    val uiState: StateFlow<GameUiState> = _uiState.asStateFlow()

    val soundSynth = SoundSynth(context.applicationContext)
    private val sharedPrefs = context.getSharedPreferences("SnakePrefs", Context.MODE_PRIVATE)

    // Game loop control
    private var gameJob: Job? = null
    private var visualJob: Job? = null
    private var nextDirection: Direction = Direction.UP

    // Grid Dimensions
    val gridWidth = 20
    val gridHeight = 22

    // Colorful food choices
    private val foodColors = listOf(
        0xFFFF2D55, // Red/Pink
        0xFFFF9500, // Orange
        0xFFFFCC00, // Yellow
        0xFF4CD964, // Green
        0xFF5AC8FA, // Light Blue
        0xFF007AFF, // Blue
        0xFF5856D6  // Purple
    )

    init {
        // Load settings and high score
        val highScore = sharedPrefs.getInt("high_score", 0)
        val diffStr = sharedPrefs.getString("difficulty", Difficulty.MEDIUM.name) ?: Difficulty.MEDIUM.name
        val diff = try { Difficulty.valueOf(diffStr) } catch (e: Exception) { Difficulty.MEDIUM }

        _uiState.update {
            it.copy(
                highScore = highScore,
                difficulty = diff,
                isSoundOn = soundSynth.isSoundOn(),
                isMusicOn = soundSynth.isMusicOn(),
                isVibrationOn = soundSynth.isVibrationOn()
            )
        }

        // Start 60 FPS Visual Ticker (handles particles, food pulsing, eyes blinking)
        startVisualTicker()
    }

    fun navigateTo(screen: GameScreen) {
        soundSynth.playClick()
        if (screen == GameScreen.GAME) {
            startNewGame()
        } else {
            // Stop background music if moving back to home or menus
            if (screen == GameScreen.HOME) {
                soundSynth.stopBgm()
            }
            _uiState.update { it.copy(screen = screen, isPaused = false) }
            stopGameLoop()
        }
    }

    fun togglePause() {
        soundSynth.playClick()
        if (_uiState.value.screen != GameScreen.GAME) return
        val currentlyPaused = _uiState.value.isPaused
        _uiState.update { it.copy(isPaused = !currentlyPaused) }

        if (currentlyPaused) {
            // Resumed
            soundSynth.startBgm()
            startGameLoop()
        } else {
            // Paused
            soundSynth.stopBgm()
            stopGameLoop()
        }
    }

    private fun startNewGame() {
        soundSynth.stopBgm()
        nextDirection = Direction.UP

        val initialSnake = listOf(
            Point(gridWidth / 2, gridHeight / 2),
            Point(gridWidth / 2, gridHeight / 2 + 1),
            Point(gridWidth / 2, gridHeight / 2 + 2)
        )

        _uiState.update {
            it.copy(
                screen = GameScreen.GAME,
                snake = initialSnake,
                direction = Direction.UP,
                score = 0,
                isPaused = false,
                particles = emptyList()
            )
        }

        spawnFood()

        // Start the game with countdown
        startCountdown()
    }

    private fun startCountdown() {
        viewModelScope.launch {
            _uiState.update { it.copy(countdown = 3) }
            soundSynth.playClick()
            delay(800)
            _uiState.update { it.copy(countdown = 2) }
            soundSynth.playClick()
            delay(800)
            _uiState.update { it.copy(countdown = 1) }
            soundSynth.playClick()
            delay(800)
            _uiState.update { it.copy(countdown = 0) } // Go!
            
            soundSynth.startBgm()
            startGameLoop()
        }
    }

    private fun startGameLoop() {
        stopGameLoop()
        gameJob = viewModelScope.launch {
            while (true) {
                val delayMs = getTickDelay()
                delay(delayMs)
                if (!_uiState.value.isPaused && _uiState.value.countdown == 0) {
                    moveSnake()
                }
            }
        }
    }

    private fun stopGameLoop() {
        gameJob?.cancel()
        gameJob = null
    }

    private fun startVisualTicker() {
        visualJob = viewModelScope.launch {
            var counter = 0
            while (true) {
                delay(16) // ~60 FPS
                counter++

                _uiState.update { state ->
                    // Update particles
                    val updatedParticles = state.particles.mapNotNull { p ->
                        if (p.age >= p.ageMax) null
                        else p.copy(
                            x = p.x + p.vx,
                            y = p.y + p.vy,
                            age = p.age + 1
                        )
                    }

                    // Update food pulsing (pulsing sine wave)
                    val pulse = 1.0f + 0.15f * sin(counter * 0.12f)

                    // Blinking eyes logic (blink every 150 frames, duration of 8 frames)
                    val blink = (counter % 180) in 0..8

                    state.copy(
                        particles = updatedParticles,
                        foodPulseScale = pulse,
                        eyeBlinkState = blink
                    )
                }
            }
        }
    }

    private fun moveSnake() {
        val state = _uiState.value
        val snake = state.snake
        val head = snake.first()
        val currentDir = nextDirection

        // Snake cannot move in opposite direction
        val resolvedDir = if (
            (currentDir == Direction.UP && state.direction == Direction.DOWN) ||
            (currentDir == Direction.DOWN && state.direction == Direction.UP) ||
            (currentDir == Direction.LEFT && state.direction == Direction.RIGHT) ||
            (currentDir == Direction.RIGHT && state.direction == Direction.LEFT)
        ) {
            state.direction
        } else {
            currentDir
        }

        // Calculate new head coordinate
        val newHead = when (resolvedDir) {
            Direction.UP -> Point(head.x, head.y - 1)
            Direction.DOWN -> Point(head.x, head.y + 1)
            Direction.LEFT -> Point(head.x - 1, head.y)
            Direction.RIGHT -> Point(head.x + 1, head.y)
        }

        // Check Wall Collision
        if (newHead.x < 0 || newHead.x >= gridWidth || newHead.y < 0 || newHead.y >= gridHeight) {
            handleGameOver()
            return
        }

        // Check Self Collision (exclude tail tip if it moves out)
        val bodyToCheck = snake.subList(0, snake.size - 1)
        if (bodyToCheck.contains(newHead)) {
            handleGameOver()
            return
        }

        // Move logic
        val newSnake = mutableListOf(newHead)
        val foodEaten = newHead == state.food

        if (foodEaten) {
            newSnake.addAll(snake) // snake grows
            val newScore = state.score + 1
            var updatedHighScore = state.highScore

            if (newScore > state.highScore) {
                updatedHighScore = newScore
                sharedPrefs.edit().putInt("high_score", updatedHighScore).apply()
            }

            _uiState.update {
                it.copy(
                    score = newScore,
                    highScore = updatedHighScore
                )
            }

            // Play sound and trigger particles
            soundSynth.playEat()
            triggerExplosion(state.food, state.foodColor)
            spawnFood()
        } else {
            newSnake.addAll(snake.subList(0, snake.size - 1))
        }

        _uiState.update {
            it.copy(
                snake = newSnake,
                direction = resolvedDir
            )
        }
    }

    private fun handleGameOver() {
        stopGameLoop()
        soundSynth.stopBgm()
        soundSynth.playGameOverSound()
        soundSynth.vibrate()
        _uiState.update { it.copy(screen = GameScreen.GAME_OVER) }
    }

    private fun spawnFood() {
        val state = _uiState.value
        val snake = state.snake
        var newFood: Point
        var attempts = 0

        do {
            newFood = Point(
                Random.nextInt(gridWidth),
                Random.nextInt(gridHeight)
            )
            attempts++
        } while (snake.contains(newFood) && attempts < 200)

        val newColor = foodColors[Random.nextInt(foodColors.size)]

        _uiState.update {
            it.copy(
                food = newFood,
                foodColor = newColor
            )
        }
    }

    private fun triggerExplosion(gridPos: Point, color: Long) {
        val count = 24
        val newParticles = mutableListOf<Particle>()
        // Convert grid coordinates to abstract unit space coordinates (e.g. center of the grid cell)
        val startX = gridPos.x.toFloat() + 0.5f
        val startY = gridPos.y.toFloat() + 0.5f

        for (i in 0 until count) {
            val angle = (2.0 * Math.PI * i / count) + Random.nextDouble(-0.15, 0.15)
            val speed = Random.nextFloat() * 0.18f + 0.08f
            val vx = (cos(angle) * speed).toFloat()
            val vy = (sin(angle) * speed).toFloat()
            val size = Random.nextFloat() * 4f + 3f
            val life = Random.nextInt(18, 32)

            newParticles.add(
                Particle(
                    x = startX,
                    y = startY,
                    vx = vx,
                    vy = vy,
                    color = color,
                    size = size,
                    ageMax = life
                )
            )
        }

        _uiState.update { state ->
            state.copy(particles = state.particles + newParticles)
        }
    }

    private fun getTickDelay(): Long {
        val baseDelay = when (_uiState.value.difficulty) {
            Difficulty.EASY -> 220L
            Difficulty.MEDIUM -> 150L
            Difficulty.HARD -> 95L
        }
        // Speed increases dynamically as score increases (reduces delay by 3.5ms per score point, floor at 45ms)
        val speedFactor = (_uiState.value.score * 3.5).toLong()
        return (baseDelay - speedFactor).coerceAtLeast(45L)
    }

    fun onSwipe(dir: Direction) {
        val state = _uiState.value
        // Ignore reverse directions instantly
        if (
            (dir == Direction.UP && state.direction == Direction.DOWN) ||
            (dir == Direction.DOWN && state.direction == Direction.UP) ||
            (dir == Direction.LEFT && state.direction == Direction.RIGHT) ||
            (dir == Direction.RIGHT && state.direction == Direction.LEFT)
        ) {
            return
        }
        nextDirection = dir
    }

    fun setDifficulty(diff: Difficulty) {
        soundSynth.playClick()
        sharedPrefs.edit().putString("difficulty", diff.name).apply()
        _uiState.update { it.copy(difficulty = diff) }
    }

    fun updateAudioSettings(sound: Boolean, music: Boolean, vibration: Boolean) {
        soundSynth.updateSettings(sound, music, vibration)
        _uiState.update {
            it.copy(
                isSoundOn = sound,
                isMusicOn = music,
                isVibrationOn = vibration
            )
        }
    }

    fun clearHighScore() {
        soundSynth.playClick()
        sharedPrefs.edit().putInt("high_score", 0).apply()
        _uiState.update { it.copy(highScore = 0) }
    }

    override fun onCleared() {
        super.onCleared()
        stopGameLoop()
        visualJob?.cancel()
        soundSynth.stopBgm()
    }
}
