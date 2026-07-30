package com.example.game

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.HighScore
import com.example.data.HighScoreDatabase
import com.example.data.HighScoreRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.Date
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

class GameViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: HighScoreRepository
    private val prefs = application.getSharedPreferences("car_game_prefs", Context.MODE_PRIVATE)

    init {
        val db = HighScoreDatabase.getDatabase(application)
        repository = HighScoreRepository(db.highScoreDao())
    }

    val topScores: StateFlow<List<HighScore>> = repository.topScores.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    // Current Game View/Screen State
    private val _gameState = MutableStateFlow(GameState.MENU)
    val gameState = _gameState.asStateFlow()

    // ----------------------------------------------------
    // LEVEL SELECTION STATE
    // ----------------------------------------------------
    private val _selectedLevel = MutableStateFlow<ParkingLevel?>(null)
    val selectedLevel = _selectedLevel.asStateFlow()

    private val _unlockedLevelId = MutableStateFlow(prefs.getInt("unlocked_level_id", 1))
    val unlockedLevelId = _unlockedLevelId.asStateFlow()

    // Map of levelId -> stars earned (Key stored as "levels_stars_<id>")
    private val _starsEarned = MutableStateFlow<Map<Int, Int>>(emptyMap())
    val starsEarned = _starsEarned.asStateFlow()

    // ----------------------------------------------------
    // IN-GAME DRIVING & PHYSICS STATE
    // ----------------------------------------------------
    private val _playerX = MutableStateFlow(500f) // virtual center X (0..1000)
    val playerX = _playerX.asStateFlow()

    private val _playerY = MutableStateFlow(850f) // virtual center Y (0..1000)
    val playerY = _playerY.asStateFlow()

    private val _playerAngle = MutableStateFlow(0f) // heading angle (degrees, 0 is facing UP/NORTH)
    val playerAngle = _playerAngle.asStateFlow()

    private val _playerSpeed = MutableStateFlow(0f) // current speed (pixels/sec, negative for reverse)
    val playerSpeed = _playerSpeed.asStateFlow()

    private val _steerAngle = MutableStateFlow(0f) // steering wheel rotation (-35f..35f degrees)
    val steerAngle = _steerAngle.asStateFlow()

    private val _currentGear = MutableStateFlow("D") // "D" (Drive), "R" (Reverse), "P" (Park)
    val currentGear = _currentGear.asStateFlow()

    // ----------------------------------------------------
    // PROGRESS & MECHANICS
    // ----------------------------------------------------
    private val _timeLeftSeconds = MutableStateFlow(35f)
    val timeLeftSeconds = _timeLeftSeconds.asStateFlow()

    private val _collisionCount = MutableStateFlow(0)
    val collisionCount = _collisionCount.asStateFlow()

    private val _maxCollisionsAllowed = MutableStateFlow(3)
    val maxCollisionsAllowed = _maxCollisionsAllowed.asStateFlow()

    private val _successProgress = MutableStateFlow(0f) // 0..1 (must keep parked in zone to trigger victory)
    val successProgress = _successProgress.asStateFlow()

    // Precision Parking Mechanics
    private val _precisionPercentage = MutableStateFlow(0f)
    val precisionPercentage = _precisionPercentage.asStateFlow()

    private val _isInParkingZone = MutableStateFlow(false)
    val isInParkingZone = _isInParkingZone.asStateFlow()

    private val _precisionBonusCoins = MutableStateFlow(0)
    val precisionBonusCoins = _precisionBonusCoins.asStateFlow()

    private val _precisionRatingText = MutableStateFlow("")
    val precisionRatingText = _precisionRatingText.asStateFlow()

    // Game end rewards
    private val _earnedCoins = MutableStateFlow(0)
    val earnedCoins = _earnedCoins.asStateFlow()

    private val _gainedStars = MutableStateFlow(0)
    val gainedStars = _gainedStars.asStateFlow()

    // Aesthetic screen shock vibrations and particles
    private val _shakeDurationMs = MutableStateFlow(0L)
    val shakeDurationMs = _shakeDurationMs.asStateFlow()

    private val _particles = MutableStateFlow<List<Particle>>(emptyList())
    val particles = _particles.asStateFlow()

    // ----------------------------------------------------
    // GARAGE CUSTOMIZATION & UPGRADES STATE
    // ----------------------------------------------------
    private val _totalCoins = MutableStateFlow(prefs.getInt("total_coins", 30)) // free 30 starting coins
    val totalCoins = _totalCoins.asStateFlow()

    private val _currentModelIndex = MutableStateFlow(prefs.getInt("current_model_index", 0))
    val currentModelIndex = _currentModelIndex.asStateFlow()

    private val _currentPaintColor = MutableStateFlow(prefs.getLong("current_paint_color", 0xFFFF2A2A))
    val currentPaintColor = _currentPaintColor.asStateFlow()

    private val _currentStripeColor = MutableStateFlow(prefs.getLong("current_stripe_color", 0xFFFFFFFF))
    val currentStripeColor = _currentStripeColor.asStateFlow()

    private val _currentSpoilerIndex = MutableStateFlow(prefs.getInt("current_spoiler_index", 0))
    val currentSpoilerIndex = _currentSpoilerIndex.asStateFlow()

    private val _currentBodyKitIndex = MutableStateFlow(prefs.getInt("current_body_kit_index", 0))
    val currentBodyKitIndex = _currentBodyKitIndex.asStateFlow()

    private val _engineLevel = MutableStateFlow(prefs.getInt("engine_level", 1)) // Range 1..5
    val engineLevel = _engineLevel.asStateFlow()

    private val _tiresLevel = MutableStateFlow(prefs.getInt("tires_level", 1)) // Range 1..5
    val tiresLevel = _tiresLevel.asStateFlow()

    private val _unlockedParts = MutableStateFlow(
        prefs.getStringSet("unlocked_parts", setOf("model_0", "spoiler_0", "kit_0")) ?: setOf("model_0", "spoiler_0", "kit_0")
    )
    val unlockedParts = _unlockedParts.asStateFlow()

    // Control triggers mapping
    var steerLeftActive = false
    var steerRightActive = false
    var gasPedalActive = false
    var brakePedalActive = false

    init {
        loadCompletedStars()
    }

    private fun loadCompletedStars() {
        val map = mutableMapOf<Int, Int>()
        ParkingLevel.ALL_LEVELS.forEach { level ->
            val stars = prefs.getInt("levels_stars_${level.id}", 0)
            if (stars > 0) {
                map[level.id] = stars
            }
        }
        _starsEarned.value = map
    }

    // ----------------------------------------------------
    // HELPER SETTERS & GARAGE SAVING
    // ----------------------------------------------------
    private fun savePreferenceInt(key: String, value: Int) {
        prefs.edit().putInt(key, value).apply()
    }

    private fun savePreferenceLong(key: String, value: Long) {
        prefs.edit().putLong(key, value).apply()
    }

    private fun savePreferenceStringSet(key: String, value: Set<String>) {
        prefs.edit().putStringSet(key, value).apply()
    }

    fun buyAndEquipModel(index: Int) {
        val m = CarModel.ALL_MODELS[index]
        val parts = _unlockedParts.value.toMutableSet()
        if (m.idString in parts) {
            _currentModelIndex.value = index
            savePreferenceInt("current_model_index", index)
        } else if (_totalCoins.value >= m.cost) {
            _totalCoins.value -= m.cost
            savePreferenceInt("total_coins", _totalCoins.value)
            parts.add(m.idString)
            _unlockedParts.value = parts
            savePreferenceStringSet("unlocked_parts", parts)
            _currentModelIndex.value = index
            savePreferenceInt("current_model_index", index)
        }
    }

    fun buyAndEquipSpoiler(index: Int) {
        val s = SpoilerOption.OPTIONS[index]
        val parts = _unlockedParts.value.toMutableSet()
        if (s.idString in parts) {
            _currentSpoilerIndex.value = index
            savePreferenceInt("current_spoiler_index", index)
        } else if (_totalCoins.value >= s.cost) {
            _totalCoins.value -= s.cost
            savePreferenceInt("total_coins", _totalCoins.value)
            parts.add(s.idString)
            _unlockedParts.value = parts
            savePreferenceStringSet("unlocked_parts", parts)
            _currentSpoilerIndex.value = index
            savePreferenceInt("current_spoiler_index", index)
        }
    }

    fun buyAndEquipBodyKit(index: Int) {
        val k = BodyKitOption.OPTIONS[index]
        val parts = _unlockedParts.value.toMutableSet()
        if (k.idString in parts) {
            _currentBodyKitIndex.value = index
            savePreferenceInt("current_body_kit_index", index)
        } else if (_totalCoins.value >= k.cost) {
            _totalCoins.value -= k.cost
            savePreferenceInt("total_coins", _totalCoins.value)
            parts.add(k.idString)
            _unlockedParts.value = parts
            savePreferenceStringSet("unlocked_parts", parts)
            _currentBodyKitIndex.value = index
            savePreferenceInt("current_body_kit_index", index)
        }
    }

    fun setPaintColors(primary: Long, stripe: Long) {
        _currentPaintColor.value = primary
        _currentStripeColor.value = stripe
        savePreferenceLong("current_paint_color", primary)
        savePreferenceLong("current_stripe_color", stripe)
    }

    fun getUpgradeCost(targetLevel: Int): Int {
        return targetLevel * 25
    }

    fun upgradeEngine() {
        val nextLevel = _engineLevel.value + 1
        if (nextLevel <= 5) {
            val cost = getUpgradeCost(nextLevel)
            if (_totalCoins.value >= cost) {
                _totalCoins.value -= cost
                savePreferenceInt("total_coins", _totalCoins.value)
                _engineLevel.value = nextLevel
                savePreferenceInt("engine_level", nextLevel)
            }
        }
    }

    fun upgradeTires() {
        val nextLevel = _tiresLevel.value + 1
        if (nextLevel <= 5) {
            val cost = getUpgradeCost(nextLevel)
            if (_totalCoins.value >= cost) {
                _totalCoins.value -= cost
                savePreferenceInt("total_coins", _totalCoins.value)
                _tiresLevel.value = nextLevel
                savePreferenceInt("tires_level", nextLevel)
            }
        }
    }

    fun resetUnlockedProgress() {
        prefs.edit().clear().apply()
        _totalCoins.value = 30
        _currentModelIndex.value = 0
        _currentPaintColor.value = 0xFFFF2A2A
        _currentStripeColor.value = 0xFFFFFFFF
        _currentSpoilerIndex.value = 0
        _currentBodyKitIndex.value = 0
        _engineLevel.value = 1
        _tiresLevel.value = 1
        _unlockedLevelId.value = 1
        _unlockedParts.value = setOf("model_0", "spoiler_0", "kit_0")
        loadCompletedStars()
    }

    // ----------------------------------------------------
    // IN-GAME MECHANICS & TRIGGERS
    // ----------------------------------------------------
    fun selectAndStartLevel(level: ParkingLevel) {
        _selectedLevel.value = level
        
        // Reset spawning position
        _playerX.value = level.startX
        _playerY.value = level.startY
        _playerAngle.value = level.startAngleDegrees
        _playerSpeed.value = 0f
        _steerAngle.value = 0f
        _currentGear.value = "D"

        // Setup statistics
        _timeLeftSeconds.value = level.parTimeSeconds
        _collisionCount.value = 0
        
        // Extra body armor shield hits based on equipped body kit
        val kitBonus = BodyKitOption.OPTIONS[_currentBodyKitIndex.value].shieldBonus
        _maxCollisionsAllowed.value = 3 + kitBonus

        _successProgress.value = 0f
        _precisionPercentage.value = 0f
        _isInParkingZone.value = false
        _precisionBonusCoins.value = 0
        _precisionRatingText.value = ""
        _particles.value = emptyList()

        // Clear triggers
        steerLeftActive = false
        steerRightActive = false
        gasPedalActive = false
        brakePedalActive = false

        _gameState.value = GameState.PLAYING
    }

    fun toggleGear() {
        when (_currentGear.value) {
            "D" -> _currentGear.value = "R"
            "R" -> _currentGear.value = "P"
            else -> _currentGear.value = "D"
        }
    }

    fun setGear(gear: String) {
        _currentGear.value = gear
    }

    fun triggerCrashEffect(x: Float, y: Float) {
        _shakeDurationMs.value = 250L
        val list = _particles.value.toMutableList()
        // Spawn glowing orange sparks
        for (i in 1..8) {
            val a = Random.nextFloat() * 2 * Math.PI.toFloat()
            val velocity = 30f + Random.nextFloat() * 100f
            list.add(
                Particle(
                    x = x,
                    y = y,
                    vx = cos(a) * velocity,
                    vy = sin(a) * velocity,
                    colorHex = 0xFFFF9100,
                    size = 5f + Random.nextFloat() * 8f,
                    maxLifetimeMs = 300f + Random.nextFloat() * 300f
                )
            )
        }
        _particles.value = list.take(60)
    }

    fun triggerDriftSmoke() {
        val list = _particles.value.toMutableList()
        val rad = Math.toRadians(_playerAngle.value.toDouble()).toFloat()
        // Back of current wheels coordinates
        val bx = _playerX.value + sin(rad) * 45f
        val by = _playerY.value + cos(rad) * 45f
        
        for (i in 1..2) {
            list.add(
                Particle(
                    x = bx,
                    y = by,
                    vx = (Random.nextFloat() - 0.5f) * 15f - sin(rad) * 10f,
                    vy = (Random.nextFloat() - 0.5f) * 15f + cos(rad) * 10f,
                    colorHex = 0xFFCCCCCC, // white/grey rubber dust puffs
                    size = 12f + Random.nextFloat() * 15f,
                    maxLifetimeMs = 500f + Random.nextFloat() * 300f
                )
            )
        }
        _particles.value = list.take(60)
    }

    private fun updateParticles(deltaMs: Long) {
        val list = _particles.value.mapNotNull { p ->
            p.ageMs += deltaMs
            if (p.ageMs >= p.maxLifetimeMs) {
                null // remove dead particle
            } else {
                p.copy(
                    x = p.x + p.vx * (deltaMs / 1000f),
                    y = p.y + p.vy * (deltaMs / 1000f)
                )
            }
        }
        _particles.value = list
    }

    // ----------------------------------------------------
    // REWARDS & LEVEL SUCCESS ENGINE
    // ----------------------------------------------------
    private fun triggerLevelCleared() {
        val level = _selectedLevel.value ?: return
        
        // Stars calculation:
        // 1 Star: Simply completed.
        // 2 Stars: Under par time.
        // 3 Stars: Under par time AND 0 collisions!
        var stars = 1
        val timeSpent = level.parTimeSeconds - _timeLeftSeconds.value
        val isDoubleClear = _timeLeftSeconds.value > 0f
        if (isDoubleClear) {
            stars = 2
            if (_collisionCount.value == 0) {
                stars = 3
            }
        }

        _gainedStars.value = stars

        // Calculate base earned coins reward
        val baseCoins = when (stars) {
            3 -> level.goldCoins
            2 -> level.silverCoins
            else -> level.bronzeCoins
        }

        // Calculate Precision Parking Bonus based on alignment accuracy
        val finalPrecision = _precisionPercentage.value
        val (bonusCoins, ratingLabel) = when {
            finalPrecision >= 85f -> Pair(25, "MÜKEMMEL PARK (%${finalPrecision.toInt()})")
            finalPrecision >= 65f -> Pair(15, "HARİKA PARK (%${finalPrecision.toInt()})")
            finalPrecision >= 45f -> Pair(8, "İYİ PARK (%${finalPrecision.toInt()})")
            else -> Pair(0, "STANDART PARK (%${finalPrecision.toInt()})")
        }

        _precisionBonusCoins.value = bonusCoins
        _precisionRatingText.value = ratingLabel

        val totalCoinsWon = baseCoins + bonusCoins
        _earnedCoins.value = totalCoinsWon

        // Add coins to user total
        _totalCoins.value += totalCoinsWon
        savePreferenceInt("total_coins", _totalCoins.value)

        // Save progress stars inside preferences if it's the personal best
        val previousBest = prefs.getInt("levels_stars_${level.id}", 0)
        if (stars > previousBest) {
            prefs.edit().putInt("levels_stars_${level.id}", stars).apply()
            loadCompletedStars()
        }

        // Unlock next Level automatically
        val nextLevelId = level.id + 1
        if (nextLevelId <= ParkingLevel.ALL_LEVELS.size && nextLevelId > _unlockedLevelId.value) {
            _unlockedLevelId.value = nextLevelId
            savePreferenceInt("unlocked_level_id", nextLevelId)
        }

        // Save HighScore record to Room Database to keep it fully utilized!
        viewModelScope.launch(Dispatchers.IO) {
            val scoreEntry = HighScore(
                score = stars, // Store stars earned
                coins = totalCoinsWon,
                date = System.currentTimeMillis(),
                carColorName = PaintColor.PRIMARY_PAINTS.firstOrNull { it.colorHex == _currentPaintColor.value }?.name ?: "Özel",
                playerName = "Seviye ${level.id} (${level.name})"
            )
            repository.insertScore(scoreEntry)
        }

        _gameState.value = GameState.SUCCESS
    }

    fun clearRoomHistory() {
        viewModelScope.launch(Dispatchers.IO) {
            repository.clearAll()
        }
    }

    fun setGameState(state: GameState) {
        _gameState.value = state
    }

    // ----------------------------------------------------
    // SAT (Separating Axis Theorem) OVERLAPPING COLLISION CHECKER
    // ----------------------------------------------------
    private fun checkCollisionOBB(
        cx1: Float, cy1: Float, w1: Float, h1: Float, a1Rad: Float,
        cx2: Float, cy2: Float, w2: Float, h2: Float, a2Rad: Float
    ): Boolean {
        // Construct lists of standard vertices
        val box1 = getCornerVertices(cx1, cy1, w1, h1, a1Rad)
        val box2 = getCornerVertices(cx2, cy2, w2, h2, a2Rad)

        // Find axes perpendicular to edges on both rectangles
        val axes = listOf(
            Vector2D(cos(a1Rad), sin(a1Rad)),
            Vector2D(-sin(a1Rad), cos(a1Rad)),
            Vector2D(cos(a2Rad), sin(a2Rad)),
            Vector2D(-sin(a2Rad), cos(a2Rad))
        )

        for (axis in axes) {
            // Project vertices on the axis
            val proj1 = box1.map { it.dot(axis) }
            val proj2 = box2.map { it.dot(axis) }

            val min1 = proj1.minOrNull() ?: 0f
            val max1 = proj1.maxOrNull() ?: 0f
            val min2 = proj2.minOrNull() ?: 0f
            val max2 = proj2.maxOrNull() ?: 0f

            // Check overlap
            if (max1 < min2 || max2 < min1) {
                return false // Separating axis exists: no collision!
            }
        }
        return true // Collides on all projections
    }

    private fun getCornerVertices(cx: Float, cy: Float, width: Float, height: Float, angleRad: Float): List<Vector2D> {
        val cosA = cos(angleRad)
        val sinA = sin(angleRad)

        // Offsets FRONT/REAR and LEFT/RIGHT half-sizes
        val dxW = (width / 2f) * cosA
        val dyW = (width / 2f) * sinA
        val dxH = -(height / 2f) * sinA
        val dyH = (height / 2f) * cosA

        return listOf(
            Vector2D(cx + dxW + dxH, cy + dyW + dyH),
            Vector2D(cx - dxW + dxH, cy - dyW + dyH),
            Vector2D(cx - dxW - dxH, cy - dyW - dyH),
            Vector2D(cx + dxW - dxH, cy + dyW - dyH)
        )
    }

    // ----------------------------------------------------
    // IN-GAME FRAME PHYSICS UPDATE TICKER
    // ----------------------------------------------------
    fun tickGame(deltaMs: Long) {
        if (_gameState.value != GameState.PLAYING) return
        val level = _selectedLevel.value ?: return

        val dt = deltaMs / 1000f // time interval in fraction of a second

        // 1. Decrement clock timer
        _timeLeftSeconds.value = (_timeLeftSeconds.value - dt).coerceAtLeast(0f)
        if (_timeLeftSeconds.value <= 0f) {
            _gameState.value = GameState.GAMEOVER
            return
        }

        // 2. Compute upgraded spec adjustments
        val engineMultiplier = 1.0f + (_engineLevel.value - 1) * 0.15f
        val steerUpgradeFactor = 1.0f + (_tiresLevel.value - 1) * 0.12f

        // 3. Smooth steering input update
        val targetSteer = when {
            steerLeftActive -> -35f * steerUpgradeFactor
            steerRightActive -> 35f * steerUpgradeFactor
            else -> 0f // auto-straighten tires
        }
        val currentSteer = _steerAngle.value
        val steeringRotateRate = 180f * dt // angle degrees/sec
        _steerAngle.value = if (currentSteer < targetSteer) {
            (currentSteer + steeringRotateRate).coerceAtMost(targetSteer)
        } else {
            (currentSteer - steeringRotateRate).coerceAtLeast(targetSteer)
        }

        // Steering active causes tiny smoke trace if speeding
        if (abs(_steerAngle.value) > 20f && abs(_playerSpeed.value) > 70f) {
            triggerDriftSmoke()
        }

        // 4. Update gas speed acceleration rate
        val speedValue = _playerSpeed.value
        var accel = 0f

        val maxForwardSpeed = 140f * engineMultiplier
        val maxReverseSpeed = 70f * engineMultiplier
        val accRate = 220f * engineMultiplier
        val decelerationCoefficient = 120f // engine coasting drag
        val brakingPedalCoefficient = 480f // active pedal brake

        if (_currentGear.value == "P") {
            _playerSpeed.value = 0f
        } else {
            if (gasPedalActive) {
                if (_currentGear.value == "D") {
                    accel = accRate
                } else if (_currentGear.value == "R") {
                    accel = -accRate
                }
            }

            var newSpeed = speedValue
            if (accel != 0f) {
                newSpeed += accel * dt
                // Emitting gentle smoke on hard gas throttle
                if (Random.nextInt(10) == 3) triggerDriftSmoke()
            } else {
                // Apply deceleration drag
                if (newSpeed > 0f) {
                    newSpeed = (newSpeed - decelerationCoefficient * dt).coerceAtLeast(0f)
                } else if (newSpeed < 0f) {
                    newSpeed = (newSpeed + decelerationCoefficient * dt).coerceAtMost(0f)
                }
            }

            // Apply manual foot brake pedal
            if (brakePedalActive) {
                if (newSpeed > 0f) {
                    newSpeed = (newSpeed - brakingPedalCoefficient * dt).coerceAtLeast(0f)
                } else if (newSpeed < 0f) {
                    newSpeed = (newSpeed + brakingPedalCoefficient * dt).coerceAtMost(0f)
                }
            }

            _playerSpeed.value = newSpeed.coerceIn(-maxReverseSpeed, maxForwardSpeed)
        }

        // 5. Transform vehicle displacement coordinates
        val distanceTraveled = _playerSpeed.value * dt
        val currentHeadingDegrees = _playerAngle.value
        val currentHeadingRad = Math.toRadians(currentHeadingDegrees.toDouble()).toFloat()

        // Turn rate calculation based on steering wheel and speed (no stationary spinning)
        val wheelbase = 100f
        val steerRad = Math.toRadians(_steerAngle.value.toDouble()).toFloat()
        
        if (abs(distanceTraveled) > 0.05f) {
            val deltaAngleRad = (distanceTraveled / wheelbase) * sin(steerRad)
            val updatedHeadingDeg = Math.toDegrees((currentHeadingRad + deltaAngleRad).toDouble()).toFloat()
            _playerAngle.value = (updatedHeadingDeg % 360f + 360f) % 360f
        }

        // Forward vector dx, dy formulas
        val nextRad = Math.toRadians(_playerAngle.value.toDouble()).toFloat()
        val moveX = sin(nextRad) * distanceTraveled
        val moveY = -cos(nextRad) * distanceTraveled

        val prevX = _playerX.value
        val prevY = _playerY.value
        val expectedX = (prevX + moveX).coerceIn(30f, 970f)
        val expectedY = (prevY + moveY).coerceIn(30f, 970f)

        // Set anticipated position
        _playerX.value = expectedX
        _playerY.value = expectedY

        // 6. Collision assessment
        var hitObstacle = false
        val carBodyWidth = 46f
        val carBodyHeight = 85f

        for (obs in level.obstacles) {
            val hasCollision = checkCollisionOBB(
                _playerX.value, _playerY.value, carBodyWidth, carBodyHeight, nextRad,
                obs.x, obs.y, obs.width, obs.height, Math.toRadians(obs.angleDegrees.toDouble()).toFloat()
            )
            if (hasCollision) {
                hitObstacle = true
                break
            }
        }

        // Boundary shock
        if (hitObstacle) {
            _playerX.value = prevX
            _playerY.value = prevY
            
            // Rebound physics velocity bounce
            _playerSpeed.value = -_playerSpeed.value * 0.4f
            
            _collisionCount.value = _collisionCount.value + 1
            triggerCrashEffect(prevX, prevY)

            if (_collisionCount.value >= _maxCollisionsAllowed.value) {
                _gameState.value = GameState.GAMEOVER
                return
            }
        }

        // 7. Success Zone Alignment check & Precision calculation
        val distToTargetZone = kotlin.math.sqrt(
            (_playerX.value - level.targetX).let { it * it } + (_playerY.value - level.targetY).let { it * it }
        )

        // Check if orientation angle is aligned (supports forward or rear-in)
        val angleRemainder = abs(_playerAngle.value - level.targetAngleDegrees) % 180f
        val alignAngleDiff = minOf(angleRemainder, 180f - angleRemainder)
        val isAligned = alignAngleDiff < 20f // Tolerance of 20 degrees

        val maxAllowedDist = 45f
        val insideParkBox = distToTargetZone < maxAllowedDist && isAligned

        _isInParkingZone.value = insideParkBox

        if (insideParkBox) {
            // Compute real-time precision percentage (0..100) based on position and angle accuracy
            val distScore = (1f - (distToTargetZone / maxAllowedDist)).coerceIn(0f, 1f)
            val angleScore = (1f - (alignAngleDiff / 20f)).coerceIn(0f, 1f)
            val precision = (distScore * 0.60f + angleScore * 0.40f) * 100f
            _precisionPercentage.value = precision
        } else {
            // Decay precision indicator if outside zone
            _precisionPercentage.value = (_precisionPercentage.value - dt * 50f).coerceAtLeast(0f)
        }

        if (insideParkBox && abs(_playerSpeed.value) < 1.5f) {
            // Require gear set to "P" OR holding "brake" to successfully claim slot!
            if (_currentGear.value == "P" || brakePedalActive) {
                _successProgress.value = (_successProgress.value + dt / 1.5f).coerceAtMost(1.0f)
                if (_successProgress.value >= 1.0f) {
                    triggerLevelCleared()
                }
            } else {
                // Decay success bar if car is floating or not secured
                _successProgress.value = (_successProgress.value - dt * 0.4f).coerceAtLeast(0f)
            }
        } else {
            _successProgress.value = (_successProgress.value - dt * 2.0f).coerceAtLeast(0f)
        }

        // 8. Decay shaking duration
        if (_shakeDurationMs.value > 0L) {
            _shakeDurationMs.value = (_shakeDurationMs.value - deltaMs).coerceAtLeast(0L)
        }

        // Update particle physics
        updateParticles(deltaMs)
    }
}
