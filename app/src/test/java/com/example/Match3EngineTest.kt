package com.example

import com.example.game.BoosterType
import com.example.game.LevelCatalog
import com.example.game.Match3Engine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class Match3EngineTest {
    @Test
    fun all999LevelsHaveValidConfigs() {
        assertEquals(999, LevelCatalog.TOTAL_LEVELS)
        for (level in 1..999) {
            val cfg = LevelCatalog.getLevelConfig(level)
            assertEquals(level, cfg.levelNumber)
            assertTrue(cfg.moves >= 18)
            assertTrue(cfg.targets.isNotEmpty())
            assertTrue(cfg.activeMask.flatten().any { it })
        }
    }

    @Test
    fun boardGeneratesPlayableMoveAndBoostersWork() {
        val cfg = LevelCatalog.getLevelConfig(25)
        val board = Match3Engine.createInitialBoard(cfg)
        val hint = Match3Engine.findHintMove(board, cfg)
        assertNotNull("Initial board must have a valid move", hint)

        val swapResult = Match3Engine.trySwap(board, cfg, hint!!.first, hint.second)
        assertNotNull("Hint move must produce a valid swap", swapResult)
        assertTrue(swapResult!!.scoreGained > 0)

        val center = com.example.game.GridPos(3, 3)
        val bombResult = Match3Engine.applyBooster(board, cfg, BoosterType.BOMB, center)
        assertNotNull(bombResult)
        assertTrue(bombResult!!.clearedPositions.size >= 5)
    }
}
