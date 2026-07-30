package com.example.game

import kotlin.math.cos
import kotlin.math.sin

enum class GameState {
    MENU, LEVELS, GARAGE, PLAYING, SUCCESS, GAMEOVER
}

// 2D Vector Helper for OBB Separating Axis Theorem (SAT) collision math
data class Vector2D(val x: Float, val y: Float) {
    operator fun plus(other: Vector2D) = Vector2D(x + other.x, y + other.y)
    operator fun minus(other: Vector2D) = Vector2D(x - other.x, y - other.y)
    operator fun times(scalar: Float) = Vector2D(x * scalar, y * scalar)
    fun dot(other: Vector2D) = x * other.x + y * other.y
    fun length() = kotlin.math.sqrt(x * x + y * y)
    fun normalized(): Vector2D {
        val l = length()
        return if (l > 0) Vector2D(x / l, y / l) else Vector2D(0f, 0f)
    }
}

// Obstacles positioned dynamically inside 0..1000 coordinate space
enum class ObstacleType {
    WALL,
    COLUMN,
    CONE,
    BARRIER,
    PARKED_CAR,
    CARGO,
    GLASS_WALL
}

data class ObstacleRect(
    val id: Int,
    val x: Float,          // Center X in 1000-unit square space
    val y: Float,          // Center Y in 1000-unit square space
    val width: Float,      // Width in 1000-unit space
    val height: Float,     // Height in 1000-unit space
    val angleDegrees: Float = 0f,
    val type: ObstacleType = ObstacleType.WALL,
    val colorHex: Long = 0xFF546E7A
) {
    // Math to get corner vertices for OBB collision matching
    fun getCornerVertices(): List<Vector2D> {
        val rad = Math.toRadians(angleDegrees.toDouble()).toFloat()
        val cosA = cos(rad)
        val sinA = sin(rad)
        
        // Offset vectors from center
        val dxW = (width / 2f) * cosA
        val dyW = (width / 2f) * sinA
        val dxH = -(height / 2f) * sinA
        val dyH = (height / 2f) * cosA

        return listOf(
            Vector2D(x + dxW + dxH, y + dyW + dyH), // Front Right
            Vector2D(x - dxW + dxH, y - dyW + dyH), // Front Left
            Vector2D(x - dxW - dxH, y - dyW - dyH), // Back Left
            Vector2D(x + dxW - dxH, y + dyW - dyH)  // Back Right
        )
    }
}

// Spark and tire smoke animation particles
data class Particle(
    val x: Float,
    val y: Float,
    val vx: Float,
    val vy: Float,
    val colorHex: Long,
    val size: Float,
    val maxLifetimeMs: Float,
    var ageMs: Float = 0f,
    val alpha: Float = 0.8f
)

// Level data configuration
data class ParkingLevel(
    val id: Int,
    val name: String,
    val description: String,
    // Start vehicle positioning
    val startX: Float,
    val startY: Float,
    val startAngleDegrees: Float,
    // Winning slot parameters
    val targetX: Float,
    val targetY: Float,
    val targetWidth: Float,
    val targetHeight: Float,
    val targetAngleDegrees: Float, // Target angle to park (usually 0, 90, 180, 270)
    // Limits
    val parTimeSeconds: Float,
    val bronzeCoins: Int = 10,
    val silverCoins: Int = 20,
    val goldCoins: Int = 40,
    // Obstacle setup
    val obstacles: List<ObstacleRect> = emptyList()
) {
    companion object {
        val ALL_LEVELS = listOf(
            ParkingLevel(
                id = 1,
                name = "Temel Eğitim",
                description = "Geniş liman şeridinde dubalar arasında düz sürüş yapıp aracı sarı park alanına hizalayın.",
                startX = 500f,
                startY = 850f,
                startAngleDegrees = 0f, // Facing UP
                targetX = 500f,
                targetY = 220f,
                targetWidth = 120f,
                targetHeight = 180f,
                targetAngleDegrees = 0f,
                parTimeSeconds = 25f,
                obstacles = listOf(
                    // Outer fence walls
                    ObstacleRect(1, 100f, 500f, 40f, 1000f, 0f, ObstacleType.WALL), // Left wall
                    ObstacleRect(2, 900f, 500f, 40f, 1000f, 0f, ObstacleType.WALL), // Right wall
                    ObstacleRect(3, 500f, 80f, 800f, 40f, 0f, ObstacleType.WALL),   // Top wall
                    // Training lane cones
                    ObstacleRect(4, 380f, 600f, 25f, 25f, 0f, ObstacleType.CONE),
                    ObstacleRect(5, 620f, 600f, 25f, 25f, 0f, ObstacleType.CONE),
                    ObstacleRect(6, 380f, 400f, 25f, 25f, 0f, ObstacleType.CONE),
                    ObstacleRect(7, 620f, 400f, 25f, 25f, 0f, ObstacleType.CONE),
                    // Side parked cars as decorative elements
                    ObstacleRect(8, 240f, 300f, 100f, 170f, 0f, ObstacleType.PARKED_CAR, 0xFF3F51B5),
                    ObstacleRect(9, 760f, 300f, 100f, 170f, 0f, ObstacleType.PARKED_CAR, 0xFFE91E63)
                )
            ),
            ParkingLevel(
                id = 2,
                name = "Paralel Sınavı",
                description = "İki diğer lüks aracın arasına sürtmeden paralel şekilde yanaşıp park frenini çekin.",
                startX = 250f,
                startY = 780f,
                startAngleDegrees = 0f,
                targetX = 750f,
                targetY = 480f,
                targetWidth = 120f,
                targetHeight = 200f,
                targetAngleDegrees = 0f,
                parTimeSeconds = 40f,
                obstacles = listOf(
                    // Surrounding border
                    ObstacleRect(1, 100f, 500f, 40f, 1000f, 0f, ObstacleType.WALL),
                    ObstacleRect(2, 900f, 500f, 40f, 1000f, 0f, ObstacleType.WALL),
                    ObstacleRect(3, 500f, 80f, 800f, 40f, 0f, ObstacleType.WALL),
                    ObstacleRect(4, 500f, 920f, 800f, 40f, 0f, ObstacleType.WALL),
                    // Parallel Park Slot boundary cars: Target is 750, 480
                    ObstacleRect(5, 750f, 280f, 110f, 180f, 0f, ObstacleType.PARKED_CAR, 0xFF9C27B0), // Parked car ahead
                    ObstacleRect(6, 750f, 680f, 110f, 180f, 0f, ObstacleType.PARKED_CAR, 0xFFFF5722), // Parked car behind
                    // Cones marking the parallel lane edge
                    ObstacleRect(7, 580f, 380f, 20f, 20f, 0f, ObstacleType.CONE),
                    ObstacleRect(8, 580f, 580f, 20f, 20f, 0f, ObstacleType.CONE),
                    // Traffic barrier to navigate around
                    ObstacleRect(9, 420f, 600f, 220f, 30f, 45f, ObstacleType.BARRIER)
                )
            ),
            ParkingLevel(
                id = 3,
                name = "Geri Geri Park",
                description = "90 derece dönüşlü dar otopark cebine arka vitesle süzülüp yerleşin. Unutmayın, vitesi R'ye alın!",
                startX = 820f,
                startY = 220f,
                startAngleDegrees = 180f, // facing down
                targetX = 220f,
                targetY = 700f,
                targetWidth = 190f,
                targetHeight = 110f,
                targetAngleDegrees = 90f, // Facing right/left sideways parking!
                parTimeSeconds = 45f,
                obstacles = listOf(
                    // Lab borders
                    ObstacleRect(1, 500f, 80f, 900f, 40f, 0f, ObstacleType.WALL),
                    ObstacleRect(2, 80f, 500f, 40f, 880f, 0f, ObstacleType.WALL),
                    ObstacleRect(3, 920f, 500f, 40f, 880f, 0f, ObstacleType.WALL),
                    ObstacleRect(4, 500f, 920f, 880f, 40f, 0f, ObstacleType.WALL),
                    // Central large dividing wall of columns
                    ObstacleRect(5, 500f, 450f, 580f, 40f, 0f, ObstacleType.WALL),
                    // Adjacent parked cars near target space
                    ObstacleRect(6, 220f, 530f, 170f, 100f, 90f, ObstacleType.PARKED_CAR, 0xFF4CAF50),
                    ObstacleRect(7, 220f, 870f, 170f, 100f, 90f, ObstacleType.PARKED_CAR, 0xFF795548),
                    // Narrow guide cones
                    ObstacleRect(8, 480f, 680f, 22f, 22f, 0f, ObstacleType.CONE),
                    ObstacleRect(9, 480f, 850f, 22f, 22f, 0f, ObstacleType.CONE)
                )
            ),
            ParkingLevel(
                id = 4,
                name = "AVM Labirenti",
                description = "Metro AVM bodrum katında kolonlar ve beton bariyerlerin arasında manevralar yapın.",
                startX = 180f,
                startY = 830f,
                startAngleDegrees = 0f,
                targetX = 800f,
                targetY = 180f,
                targetWidth = 120f,
                targetHeight = 180f,
                targetAngleDegrees = 0f,
                parTimeSeconds = 60f,
                obstacles = listOf(
                    // Outer walls
                    ObstacleRect(1, 500f, 80f, 900f, 30f, 0f, ObstacleType.WALL),
                    ObstacleRect(2, 500f, 920f, 900f, 30f, 0f, ObstacleType.WALL),
                    ObstacleRect(3, 80f, 500f, 30f, 870f, 0f, ObstacleType.WALL),
                    ObstacleRect(4, 920f, 500f, 30f, 870f, 0f, ObstacleType.WALL),
                    // Pillars / Columns
                    ObstacleRect(5, 350f, 350f, 60f, 60f, 0f, ObstacleType.COLUMN),
                    ObstacleRect(6, 650f, 350f, 60f, 60f, 0f, ObstacleType.COLUMN),
                    ObstacleRect(7, 350f, 650f, 60f, 60f, 0f, ObstacleType.COLUMN),
                    ObstacleRect(8, 650f, 650f, 60f, 60f, 0f, ObstacleType.COLUMN),
                    // Maze barriers
                    ObstacleRect(9, 500f, 500f, 240f, 30f, 90f, ObstacleType.WALL), // vertical barrier middle
                    ObstacleRect(10, 220f, 480f, 150f, 35f, 0f, ObstacleType.BARRIER), // side wall
                    ObstacleRect(11, 780f, 520f, 150f, 35f, 0f, ObstacleType.BARRIER), // side wall 2
                    // Parked Obstacle Cars
                    ObstacleRect(12, 650f, 180f, 100f, 170f, 0f, ObstacleType.PARKED_CAR, 0xFF607D8B)
                )
            ),
            ParkingLevel(
                id = 5,
                name = "Kargo Deposu",
                description = "Yoğun tır konteynerleri ve kargo sandıkları arasında milimetrik hareketlerle park edin.",
                startX = 820f,
                startY = 800f,
                startAngleDegrees = 270f, // facing left
                targetX = 180f,
                targetY = 180f,
                targetWidth = 180f,
                targetHeight = 120f,
                targetAngleDegrees = 90f, // horizontal park slot
                parTimeSeconds = 65f,
                obstacles = listOf(
                    // Level boundary
                    ObstacleRect(1, 500f, 80f, 900f, 30f, 0f, ObstacleType.WALL),
                    ObstacleRect(2, 500f, 920f, 900f, 30f, 0f, ObstacleType.WALL),
                    ObstacleRect(3, 80f, 500f, 30f, 870f, 0f, ObstacleType.WALL),
                    ObstacleRect(4, 920f, 500f, 30f, 870f, 0f, ObstacleType.WALL),
                    // Shipping Containers/Crates (Large blockages)
                    ObstacleRect(5, 500f, 220f, 220f, 110f, 15f, ObstacleType.CARGO, 0xFF3E2723),
                    ObstacleRect(6, 340f, 750f, 300f, 120f, -10f, ObstacleType.CARGO, 0xFFD84315),
                    ObstacleRect(7, 720f, 480f, 130f, 270f, 45f, ObstacleType.CARGO, 0xFF004D40),
                    // Wooden cargo box right next to target slot
                    ObstacleRect(8, 180f, 380f, 120f, 100f, 0f, ObstacleType.CARGO, 0xFFA1887F),
                    // Red hazard cones
                    ObstacleRect(9, 420f, 450f, 24f, 24f, 0f, ObstacleType.CONE),
                    ObstacleRect(10, 480f, 520f, 24f, 24f, 0f, ObstacleType.CONE)
                )
            ),
            ParkingLevel(
                id = 6,
                name = "Efsane Vale",
                description = "Zamana karşı yarışta devasa bariyerler, dar virajlar ve lüks otel girişindeki son otopark cepleri.",
                startX = 180f,
                startY = 180f,
                startAngleDegrees = 90f, // facing right
                targetX = 820f,
                targetY = 820f,
                targetWidth = 110f,
                targetHeight = 180f,
                targetAngleDegrees = 180f, // park facing down
                parTimeSeconds = 75f,
                obstacles = listOf(
                    // Outer walls
                    ObstacleRect(1, 500f, 60f, 920f, 30f, 0f, ObstacleType.WALL),
                    ObstacleRect(2, 500f, 940f, 920f, 30f, 0f, ObstacleType.WALL),
                    ObstacleRect(3, 60f, 500f, 30f, 910f, 0f, ObstacleType.WALL),
                    ObstacleRect(4, 940f, 500f, 30f, 910f, 0f, ObstacleType.WALL),
                    // Winding corridors of concrete barriers forcing multi-point turns
                    ObstacleRect(5, 520f, 180f, 450f, 35f, 0f, ObstacleType.BARRIER), // Horizontal top block
                    ObstacleRect(6, 420f, 460f, 550f, 35f, 0f, ObstacleType.BARRIER), // Horizontal middle grid block
                    ObstacleRect(7, 520f, 720f, 450f, 35f, 0f, ObstacleType.BARRIER), // Horizontal bottom block
                    // Parked cars creating a choke point
                    ObstacleRect(8, 720f, 820f, 100f, 160f, 0f, ObstacleType.PARKED_CAR, 0xFF3E2723),
                    ObstacleRect(9, 920f, 820f, 100f, 160f, 0f, ObstacleType.PARKED_CAR, 0xFF311B92),
                    ObstacleRect(10, 480f, 300f, 150f, 100f, 30f, ObstacleType.PARKED_CAR, 0xFF006064),
                    // Cones around the valet roundabout
                    ObstacleRect(11, 400f, 600f, 18f, 18f, 0f, ObstacleType.CONE),
                    ObstacleRect(12, 350f, 570f, 18f, 18f, 0f, ObstacleType.CONE),
                    ObstacleRect(13, 300f, 600f, 18f, 18f, 0f, ObstacleType.CONE)
                )
            )
        )
    }
}

// Customizations Option Specifications
data class CarModel(
    val idString: String,
    val name: String,
    val bodyType: String,
    val defaultColor: Long,
    val defaultStripe: Long,
    val cost: Int,
    val speedBonus: Float,
    val description: String
) {
    companion object {
        val ALL_MODELS = listOf(
            CarModel("model_0", "Retro Park", "Sedan", 0xFFFF2A2A, 0xFFFFFFFF, 0, 1.00f, "Standart manevra kabiliyeti sunan sedan araç."),
            CarModel("model_1", "Yarı Sürat", "Coupe", 0xFF00E5FF, 0xFFFF0055, 30, 1.15f, "Daha kompakt, kıvrak ve hassas direksiyon sistemi."),
            CarModel("model_2", "Pist Kasırgası", "Supercar", 0xFF39FF14, 0xFFFFFFFF, 60, 1.25f, "Özel aerodinamik gövdeli geniş drift otopark canavarı."),
            CarModel("model_3", "Vale Kralı", "Hypercar", 0xFFFFD700, 0xFF1C1D24, 120, 1.40f, "Hücresel şasi, lüks direksiyon ve maksimum kararlılık.")
        )
    }
}

data class SpoilerOption(
    val idString: String,
    val name: String,
    val cost: Int,
    val speedBonus: Float,
    val description: String
) {
    companion object {
        val OPTIONS = listOf(
            SpoilerOption("spoiler_0", "Rüzgarlık Yok", 0, 1.00f, "Hafif fabrika çıkışı orijinal görünüm."),
            SpoilerOption("spoiler_1", "Sokak Kanadı", 15, 1.03f, "Orta boy spoiler ile dengeli dönüş hassasiyeti."),
            SpoilerOption("spoiler_2", "Aero GT Wing", 35, 1.08f, "Virajlarda üstün tutuş gücü sağlayan aerodinamik GT kanat."),
            SpoilerOption("spoiler_3", "Karbon Vale", 70, 1.15f, "Hafif karbon rüzgarlık ile ultra kıvrak otopark sürüşü.")
        )
    }
}

data class BodyKitOption(
    val idString: String,
    val name: String,
    val cost: Int,
    val shieldBonus: Int, // extra hearts/hits
    val description: String
) {
    companion object {
        val OPTIONS = listOf(
            BodyKitOption("kit_0", "Standart Şasi", 0, 0, "Fabrikasyon şasi dayanımı."),
            BodyKitOption("kit_1", "Sokak Zırhı", 20, 1, "Güçlendirilmiş yan tamponlar (+1 Çarpma Direnci)."),
            BodyKitOption("kit_2", "Geniş Gövde (Widebody)", 45, 2, "Geniş çelik alaşımlı yan etekler (+2 Çarpma Direnci)."),
            BodyKitOption("kit_3", "Neon Alt Işık (Underglow)", 90, 3, "Pulsing mavi LED aydınlatmalı ultra darbe emici (+3 Çarpma Direnci).")
        )
    }
}

// Paint color schemes
data class PaintColor(
    val name: String,
    val colorHex: Long
) {
    companion object {
        val PRIMARY_PAINTS = listOf(
            PaintColor("Alev Kırmızısı", 0xFFFF2A2A),
            PaintColor("Cyber Mavi", 0xFF00E5FF),
            PaintColor("Asit Yeşili", 0xFF39FF14),
            PaintColor("Mor Fırtına", 0xFFD500F9),
            PaintColor("Hayalet Siyahı", 0xFF1C1D24),
            PaintColor("Saf Altın", 0xFFFFD700),
            PaintColor("Metalik Gümüş", 0xFFE0E0E0),
            PaintColor("Neon Turuncu", 0xFFFF9100)
        )

        val STRIPE_PAINTS = listOf(
            PaintColor("Çizgisiz", 0x00000000), // Transparent
            PaintColor("Kar Beyazı", 0xFFFFFFFF),
            PaintColor("Gece Siyahı", 0xFF1C1D24),
            PaintColor("Yarış Sarısı", 0xFFFFEA00),
            PaintColor("Sıcak Pembe", 0xFFFF0055),
            PaintColor("Elektrik Mavi", 0xFF00E5FF)
        )
    }
}
