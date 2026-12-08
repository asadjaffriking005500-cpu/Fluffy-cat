package com.example.game

import androidx.compose.ui.graphics.Color
import kotlin.random.Random

enum class CatColor(val displayName: String) {
    PINK("Berry Cat"),
    BLUE("Sky Cat"),
    ORANGE("Tangerine Cat"),
    PURPLE("Grape Cat"),
    YELLOW("Sunny Cat"),
    WHITE("Snowy Cat")
}

enum class SpecialType {
    NONE,
    STRIPED_H,
    STRIPED_V,
    WRAPPED,
    RAINBOW
}

enum class BoosterType(val title: String, val shortLabel: String, val description: String, val coinCost: Long) {
    HAMMER("Paw Hammer", "Smash", "Tap any 1 cat to smash it", 60L),
    BOMB("Paw Bomb", "Bomb", "Blast a 3x3 area of cats", 90L),
    LOLLIPOP("Rainbow Swirl", "Swirl", "Clear all cats of tapped color", 110L),
    EXTRA_MOVES("+5 Moves", "+5", "Add 5 extra moves immediately", 80L)
}

data class LevelTarget(
    val color: CatColor,
    val requiredCount: Int
)

data class KingdomWorld(
    val id: Int,
    val name: String,
    val subtitle: String,
    val startLevel: Int,
    val endLevel: Int,
    val accentColor: Color
)

data class LevelConfig(
    val levelNumber: Int,
    val world: KingdomWorld,
    val rows: Int,
    val cols: Int,
    val activeMask: List<List<Boolean>>,
    val moves: Int,
    val numColors: Int,
    val targets: List<LevelTarget>,
    val oneStarScore: Int,
    val twoStarScore: Int,
    val threeStarScore: Int
)

object LevelCatalog {
    const val TOTAL_LEVELS = 999

    val worlds: List<KingdomWorld> = listOf(
        KingdomWorld(1, "Cotton Candy Meadow", "Levels 1 – 100", 1, 100, Color(0xFFFF3A8E)),
        KingdomWorld(2, "Berry Blossom Village", "Levels 101 – 200", 101, 200, Color(0xFF1BB2FF)),
        KingdomWorld(3, "Whisker Caramel Valley", "Levels 201 – 300", 201, 300, Color(0xFFFF8A14)),
        KingdomWorld(4, "Starlight Jelly Peaks", "Levels 301 – 400", 301, 400, Color(0xFFA94DFF)),
        KingdomWorld(5, "Rainbow Yarn Harbor", "Levels 401 – 500", 401, 500, Color(0xFF34D058)),
        KingdomWorld(6, "Honeybee Blossom Woods", "Levels 501 – 600", 501, 600, Color(0xFFFFC107)),
        KingdomWorld(7, "Frosting Cloud Spire", "Levels 601 – 700", 601, 700, Color(0xFFFF5C93)),
        KingdomWorld(8, "Bubblegum Lagoon", "Levels 701 – 800", 701, 800, Color(0xFF00BCD4)),
        KingdomWorld(9, "Moonbeam Macaron Keep", "Levels 801 – 900", 801, 900, Color(0xFF8E24AA)),
        KingdomWorld(10, "Royal Rainbow Castle", "Levels 901 – 999", 901, 999, Color(0xFFE91E63))
    )

    fun getWorldForLevel(levelNumber: Int): KingdomWorld {
        val clamped = levelNumber.coerceIn(1, TOTAL_LEVELS)
        return worlds.firstOrNull { clamped in it.startLevel..it.endLevel } ?: worlds.first()
    }

    fun getLevelConfig(levelNumber: Int): LevelConfig {
        val level = levelNumber.coerceIn(1, TOTAL_LEVELS)
        val world = getWorldForLevel(level)
        val rng = Random(level * 7919 + 1337)

        val numColors = when {
            level <= 4 -> 4
            level <= 14 -> 5
            else -> 6
        }

        // Board shape variety across 999 levels, including the iconic 8x7 stepped-corner layout from the concept mockup!
        val rows = 8
        val cols = 7
        val shapeIndex = when (level) {
            1 -> 0 // Full classic rectangle for onboarding
            25 -> 1 // Exact stepped-corner board from reference mockup!
            else -> level % 5
        }

        val mask = List(rows) { r ->
            List(cols) { c ->
                when (shapeIndex) {
                    1 -> {
                        // Iconic Candy Crush stepped-corner layout (8x7 with 4 corner cells omitted)
                        val isCorner = (r == 0 || r == rows - 1) && (c == 0 || c == cols - 1)
                        !isCorner
                    }
                    2 -> {
                        // Top & bottom double-cutout octagon
                        val isTopBottomCut = (r == 0 || r == rows - 1) && (c == 0 || c == cols - 1)
                        val isInnerCut = (r == 1 || r == rows - 2) && (c == 0 || c == cols - 1) && (level % 2 == 0)
                        !(isTopBottomCut || isInnerCut)
                    }
                    3 -> {
                        // Hourglass pinch at middle rows
                        val isPinch = (r == 3 || r == 4) && (c == 0 || c == cols - 1)
                        !isPinch
                    }
                    4 -> {
                        // Center crystal jewel gap or notched corners
                        val isCenterGap = (r == 3 || r == 4) && c == 3
                        val isCorner = (r == 0 || r == rows - 1) && (c == 0 || c == cols - 1)
                        !(isCenterGap || isCorner)
                    }
                    else -> {
                        // Full 7x7 / 8x7 classic board (skip row 7 on even classic boards for crisp square feel)
                        if (level <= 3) r < 7 else true
                    }
                }
            }
        }

        val availableColors = CatColor.entries.take(numColors)
        val moves = when {
            level == 1 -> 20
            level == 25 -> 25
            else -> (20 + (level % 11) + (if (level % 10 == 0) 4 else 0)).coerceIn(18, 34)
        }

        val targetCountForColors = when {
            level <= 3 -> 2
            level <= 30 -> 2
            else -> if (rng.nextInt(100) < 65) 2 else 3
        }

        val chosenColors = if (level == 25) {
            listOf(CatColor.PINK, CatColor.BLUE)
        } else {
            availableColors.shuffled(rng).take(targetCountForColors)
        }

        val baseGoal = when {
            level == 1 -> 10
            level == 25 -> 25
            else -> (14 + (level * 0.08f).toInt() + rng.nextInt(8)).coerceIn(14, 48)
        }

        val targets = chosenColors.mapIndexed { idx, color ->
            val count = if (level == 25) 25 else (baseGoal - idx * 2).coerceAtLeast(10)
            LevelTarget(color = color, requiredCount = count)
        }

        val oneStar = 1200 + level * 25
        val twoStar = (oneStar * 1.7f).toInt()
        val threeStar = (oneStar * 2.5f).toInt()

        return LevelConfig(
            levelNumber = level,
            world = world,
            rows = rows,
            cols = cols,
            activeMask = mask,
            moves = moves,
            numColors = numColors,
            targets = targets,
            oneStarScore = oneStar,
            twoStarScore = twoStar,
            threeStarScore = threeStar
        )
    }
}
