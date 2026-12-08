package com.example.game

import kotlin.math.abs
import kotlin.random.Random

data class CatTile(
    val id: Long,
    val color: CatColor,
    val special: SpecialType = SpecialType.NONE
)

data class GridPos(val row: Int, val col: Int)

data class TriggeredSpecialEffect(
    val pos: GridPos,
    val special: SpecialType,
    val color: CatColor
)

data class CascadeWaveStep(
    val boardAfterDrop: List<List<CatTile?>>,
    val clearedColorMap: Map<GridPos, CatColor>,
    val triggeredSpecials: List<TriggeredSpecialEffect>,
    val waveScore: Int
)

data class SwapStepResult(
    val swappedBoard: List<List<CatTile?>>? = null,
    val waves: List<CascadeWaveStep> = emptyList(),
    val newBoard: List<List<CatTile?>>,
    val clearedPositions: Set<GridPos>,
    val clearedColorMap: Map<GridPos, CatColor>,
    val clearedByColor: Map<CatColor, Int>,
    val triggeredSpecials: List<TriggeredSpecialEffect>,
    val scoreGained: Int,
    val specialsCreated: Int,
    val cascadeWaves: Int,
    val shuffled: Boolean
)

object Match3Engine {
    private var nextTileId = 1L
    private fun newId(): Long = nextTileId++

    fun createInitialBoard(config: LevelConfig): List<List<CatTile?>> {
        val palette = CatColor.entries.take(config.numColors)
        val board = MutableList(config.rows) { MutableList<CatTile?>(config.cols) { null } }

        for (r in 0 until config.rows) {
            for (c in 0 until config.cols) {
                if (!config.activeMask[r][c]) continue
                val forbidden = mutableSetOf<CatColor>()
                if (c >= 2 && board[r][c - 1]?.color == board[r][c - 2]?.color) {
                    board[r][c - 1]?.color?.let { forbidden.add(it) }
                }
                if (r >= 2 && board[r - 1][c]?.color == board[r - 2][c]?.color) {
                    board[r - 1][c]?.color?.let { forbidden.add(it) }
                }
                val candidates = palette.filter { it !in forbidden }.ifEmpty { palette }
                board[r][c] = CatTile(id = newId(), color = candidates.random())
            }
        }

        // Seed a Rainbow Star Cat on Level 25 center if empty/valid just like the iconic showcase,
        // or keep normal board and ensure a valid move exists!
        if (config.levelNumber == 25) {
            val midR = 3
            val midC = 4
            if (config.activeMask[midR][midC]) {
                board[midR][midC] = CatTile(id = newId(), color = CatColor.PINK, special = SpecialType.RAINBOW)
            }
        }

        return ensurePlayableBoard(board, config)
    }

    fun areAdjacent(a: GridPos, b: GridPos): Boolean {
        return abs(a.row - b.row) + abs(a.col - b.col) == 1
    }

    fun swapSnapshot(
        board: List<List<CatTile?>>,
        from: GridPos,
        to: GridPos
    ): List<List<CatTile?>> {
        val tileA = board[from.row][from.col]
        val tileB = board[to.row][to.col]
        return board.mapIndexed { r, row ->
            row.mapIndexed { c, tile ->
                when {
                    r == from.row && c == from.col -> tileB
                    r == to.row && c == to.col -> tileA
                    else -> tile
                }
            }
        }
    }

    fun trySwap(
        board: List<List<CatTile?>>,
        config: LevelConfig,
        from: GridPos,
        to: GridPos
    ): SwapStepResult? {
        if (!areAdjacent(from, to)) return null
        if (!isValidActive(from, config) || !isValidActive(to, config)) return null
        val tileA = board[from.row][from.col] ?: return null
        val tileB = board[to.row][to.col] ?: return null

        val working = board.map { it.toMutableList() }.toMutableList()
        working[from.row][from.col] = tileB
        working[to.row][to.col] = tileA
        val swappedSnapshot = working.map { it.toList() }

        // Special-special or Rainbow swaps always execute!
        if (tileA.special == SpecialType.RAINBOW || tileB.special == SpecialType.RAINBOW ||
            (tileA.special != SpecialType.NONE && tileB.special != SpecialType.NONE)
        ) {
            val initialClear = resolveSpecialSwap(working, config, from, to, tileB, tileA)
            return resolveCascades(
                board = working,
                config = config,
                preCleared = initialClear.first,
                initialScore = initialClear.second,
                swappedSnapshot = swappedSnapshot
            )
        }

        val matches = findMatchGroups(working, config)
        if (matches.isEmpty()) return null

        return resolveCascades(
            board = working,
            config = config,
            preCleared = emptySet(),
            initialScore = 0,
            swapOrigin = listOf(from, to),
            swappedSnapshot = swappedSnapshot
        )
    }

    fun applyBooster(
        board: List<List<CatTile?>>,
        config: LevelConfig,
        booster: BoosterType,
        target: GridPos
    ): SwapStepResult? {
        if (!isValidActive(target, config)) return null
        val working = board.map { it.toMutableList() }.toMutableList()
        val toClear = mutableSetOf<GridPos>()

        when (booster) {
            BoosterType.HAMMER -> {
                if (working[target.row][target.col] == null) return null
                toClear.add(target)
            }
            BoosterType.BOMB -> {
                for (dr in -1..1) {
                    for (dc in -1..1) {
                        val pos = GridPos(target.row + dr, target.col + dc)
                        if (isValidActive(pos, config) && working[pos.row][pos.col] != null) {
                            toClear.add(pos)
                        }
                    }
                }
            }
            BoosterType.LOLLIPOP -> {
                val tappedTile = working[target.row][target.col] ?: return null
                for (r in 0 until config.rows) {
                    for (c in 0 until config.cols) {
                        if (working[r][c]?.color == tappedTile.color) {
                            toClear.add(GridPos(r, c))
                        }
                    }
                }
            }
            BoosterType.EXTRA_MOVES -> return null
        }

        return resolveCascades(
            board = working,
            config = config,
            preCleared = toClear,
            initialScore = 250
        )
    }

    private fun resolveSpecialSwap(
        board: MutableList<MutableList<CatTile?>>,
        config: LevelConfig,
        posA: GridPos,
        posB: GridPos,
        tileAtA: CatTile,
        tileAtB: CatTile
    ): Pair<Set<GridPos>, Int> {
        val cleared = mutableSetOf<GridPos>()
        var bonusScore = 0

        if (tileAtA.special == SpecialType.RAINBOW && tileAtB.special == SpecialType.RAINBOW) {
            for (r in 0 until config.rows) {
                for (c in 0 until config.cols) {
                    if (board[r][c] != null) cleared.add(GridPos(r, c))
                }
            }
            bonusScore = 1500
        } else if (tileAtA.special == SpecialType.RAINBOW || tileAtB.special == SpecialType.RAINBOW) {
            val rainbowPos = if (tileAtA.special == SpecialType.RAINBOW) posA else posB
            val otherTile = if (tileAtA.special == SpecialType.RAINBOW) tileAtB else tileAtA
            cleared.add(rainbowPos)
            for (r in 0 until config.rows) {
                for (c in 0 until config.cols) {
                    val t = board[r][c]
                    if (t != null && t.color == otherTile.color) {
                        if (otherTile.special == SpecialType.STRIPED_H || otherTile.special == SpecialType.STRIPED_V) {
                            board[r][c] = t.copy(special = if (Random.nextBoolean()) SpecialType.STRIPED_H else SpecialType.STRIPED_V)
                        } else if (otherTile.special == SpecialType.WRAPPED) {
                            board[r][c] = t.copy(special = SpecialType.WRAPPED)
                        }
                        cleared.add(GridPos(r, c))
                    }
                }
            }
            bonusScore = 800
        } else if ((tileAtA.special == SpecialType.STRIPED_H || tileAtA.special == SpecialType.STRIPED_V) &&
            (tileAtB.special == SpecialType.STRIPED_H || tileAtB.special == SpecialType.STRIPED_V)
        ) {
            // Cross blast!
            for (c in 0 until config.cols) if (board[posB.row][c] != null) cleared.add(GridPos(posB.row, c))
            for (r in 0 until config.rows) if (board[r][posB.col] != null) cleared.add(GridPos(r, posB.col))
            bonusScore = 500
        } else if (tileAtA.special == SpecialType.WRAPPED && tileAtB.special == SpecialType.WRAPPED) {
            for (dr in -2..2) {
                for (dc in -2..2) {
                    val p = GridPos(posB.row + dr, posB.col + dc)
                    if (isValidActive(p, config) && board[p.row][p.col] != null) cleared.add(p)
                }
            }
            bonusScore = 700
        } else {
            // Striped + Wrapped = 3 rows + 3 cols mega cross!
            for (dr in -1..1) {
                val r = posB.row + dr
                if (r in 0 until config.rows) {
                    for (c in 0 until config.cols) if (board[r][c] != null) cleared.add(GridPos(r, c))
                }
            }
            for (dc in -1..1) {
                val c = posB.col + dc
                if (c in 0 until config.cols) {
                    for (r in 0 until config.rows) if (board[r][c] != null) cleared.add(GridPos(r, c))
                }
            }
            bonusScore = 900
        }

        return cleared to bonusScore
    }

    private fun resolveCascades(
        board: MutableList<MutableList<CatTile?>>,
        config: LevelConfig,
        preCleared: Set<GridPos>,
        initialScore: Int,
        swapOrigin: List<GridPos> = emptyList(),
        swappedSnapshot: List<List<CatTile?>>? = null
    ): SwapStepResult {
        val totalCleared = mutableSetOf<GridPos>()
        val clearedColorMap = mutableMapOf<GridPos, CatColor>()
        val triggeredSpecials = mutableListOf<TriggeredSpecialEffect>()
        val waveSteps = mutableListOf<CascadeWaveStep>()
        val colorCounts = mutableMapOf<CatColor, Int>()
        var totalScore = initialScore
        var specialsCreated = 0
        var wave = 0

        var pendingClears = preCleared.toMutableSet()
        var currentOrigins = swapOrigin

        while (true) {
            val matchGroups = if (wave == 0 && pendingClears.isNotEmpty()) {
                emptyList()
            } else {
                findMatchGroups(board, config)
            }

            if (pendingClears.isEmpty() && matchGroups.isEmpty()) break

            wave++
            val waveMultiplier = wave
            val spawnSpecials = mutableMapOf<GridPos, CatTile>()
            val waveClearedColors = mutableMapOf<GridPos, CatColor>()
            val waveTriggeredSpecials = mutableListOf<TriggeredSpecialEffect>()
            var waveScore = if (wave == 1) initialScore else 0

            for (group in matchGroups) {
                val specialToSpawn = when {
                    group.maxLineLen >= 5 -> SpecialType.RAINBOW
                    group.isIntersecting -> SpecialType.WRAPPED
                    group.maxLineLen == 4 -> if (group.preferHorizontal) SpecialType.STRIPED_H else SpecialType.STRIPED_V
                    else -> SpecialType.NONE
                }

                if (specialToSpawn != SpecialType.NONE) {
                    val spawnPos = group.positions.firstOrNull { it in currentOrigins } ?: group.positions.first()
                    val baseColor = board[spawnPos.row][spawnPos.col]?.color ?: group.color
                    spawnSpecials[spawnPos] = CatTile(id = newId(), color = baseColor, special = specialToSpawn)
                    specialsCreated++
                }

                pendingClears.addAll(group.positions)
            }

            // Expand chain reactions for any special tiles caught in pendingClears!
            val expanded = expandSpecialChainReactions(board, config, pendingClears)
            totalCleared.addAll(expanded)

            for (pos in expanded) {
                val tile = board[pos.row][pos.col]
                if (tile != null) {
                    if (tile.special != SpecialType.NONE) {
                        val specEff = TriggeredSpecialEffect(pos, tile.special, tile.color)
                        triggeredSpecials.add(specEff)
                        waveTriggeredSpecials.add(specEff)
                    }
                    clearedColorMap.putIfAbsent(pos, tile.color)
                    waveClearedColors[pos] = tile.color
                    colorCounts[tile.color] = (colorCounts[tile.color] ?: 0) + 1
                    val pts = 30 * waveMultiplier
                    totalScore += pts
                    waveScore += pts
                    board[pos.row][pos.col] = null
                }
            }

            // Place newly formed special tiles
            for ((pos, specialTile) in spawnSpecials) {
                board[pos.row][pos.col] = specialTile
                totalScore += 100
                waveScore += 100
            }

            // Drop gravity & refill
            applyGravityAndRefill(board, config)
            waveSteps.add(
                CascadeWaveStep(
                    boardAfterDrop = board.map { it.toList() },
                    clearedColorMap = waveClearedColors,
                    triggeredSpecials = waveTriggeredSpecials,
                    waveScore = waveScore
                )
            )
            pendingClears = mutableSetOf()
            currentOrigins = emptyList()
        }

        val finalBoard = ensurePlayableBoard(board, config)
        val wasShuffled = finalBoard !== board

        return SwapStepResult(
            swappedBoard = swappedSnapshot,
            waves = waveSteps,
            newBoard = finalBoard,
            clearedPositions = totalCleared,
            clearedColorMap = clearedColorMap,
            clearedByColor = colorCounts,
            triggeredSpecials = triggeredSpecials,
            scoreGained = totalScore,
            specialsCreated = specialsCreated,
            cascadeWaves = wave.coerceAtLeast(1),
            shuffled = wasShuffled
        )
    }

    private fun expandSpecialChainReactions(
        board: List<List<CatTile?>>,
        config: LevelConfig,
        initial: Set<GridPos>
    ): Set<GridPos> {
        val result = initial.toMutableSet()
        val queue = ArrayDeque(initial)
        val processedSpecials = mutableSetOf<GridPos>()

        while (queue.isNotEmpty()) {
            val pos = queue.removeFirst()
            if (pos in processedSpecials) continue
            val tile = board[pos.row][pos.col] ?: continue
            if (tile.special == SpecialType.NONE) continue
            processedSpecials.add(pos)

            val triggered = mutableListOf<GridPos>()
            when (tile.special) {
                SpecialType.STRIPED_H -> {
                    for (c in 0 until config.cols) {
                        if (board[pos.row][c] != null) triggered.add(GridPos(pos.row, c))
                    }
                }
                SpecialType.STRIPED_V -> {
                    for (r in 0 until config.rows) {
                        if (board[r][pos.col] != null) triggered.add(GridPos(r, pos.col))
                    }
                }
                SpecialType.WRAPPED -> {
                    for (dr in -1..1) {
                        for (dc in -1..1) {
                            val p = GridPos(pos.row + dr, pos.col + dc)
                            if (isValidActive(p, config) && board[p.row][p.col] != null) triggered.add(p)
                        }
                    }
                }
                SpecialType.RAINBOW -> {
                    val targetColor = CatColor.entries.take(config.numColors).random()
                    for (r in 0 until config.rows) {
                        for (c in 0 until config.cols) {
                            if (board[r][c]?.color == targetColor) triggered.add(GridPos(r, c))
                        }
                    }
                }
                SpecialType.NONE -> Unit
            }

            for (tPos in triggered) {
                if (result.add(tPos)) {
                    queue.addLast(tPos)
                }
            }
        }
        return result
    }

    private fun applyGravityAndRefill(
        board: MutableList<MutableList<CatTile?>>,
        config: LevelConfig
    ) {
        val palette = CatColor.entries.take(config.numColors)
        for (c in 0 until config.cols) {
            val activeRows = (0 until config.rows).filter { config.activeMask[it][c] }
            val existingTiles = activeRows.mapNotNull { board[it][c] }
            val missingCount = activeRows.size - existingTiles.size
            val newTiles = List(missingCount) { CatTile(id = newId(), color = palette.random()) }
            val combined = newTiles + existingTiles
            activeRows.forEachIndexed { idx, r ->
                board[r][c] = combined[idx]
            }
        }
    }

    private data class MatchGroup(
        val color: CatColor,
        val positions: Set<GridPos>,
        val maxLineLen: Int,
        val isIntersecting: Boolean,
        val preferHorizontal: Boolean
    )

    private fun findMatchGroups(
        board: List<List<CatTile?>>,
        config: LevelConfig
    ): List<MatchGroup> {
        data class Run(val color: CatColor, val positions: List<GridPos>, val horizontal: Boolean)
        val runs = mutableListOf<Run>()

        // Horizontal runs
        for (r in 0 until config.rows) {
            var c = 0
            while (c < config.cols) {
                val startTile = board[r][c]
                if (!config.activeMask[r][c] || startTile == null || startTile.special == SpecialType.RAINBOW) {
                    c++
                    continue
                }
                val list = mutableListOf(GridPos(r, c))
                var nc = c + 1
                while (nc < config.cols && config.activeMask[r][nc] &&
                    board[r][nc]?.color == startTile.color &&
                    board[r][nc]?.special != SpecialType.RAINBOW
                ) {
                    list.add(GridPos(r, nc))
                    nc++
                }
                if (list.size >= 3) runs.add(Run(startTile.color, list, horizontal = true))
                c = nc
            }
        }

        // Vertical runs
        for (c in 0 until config.cols) {
            var r = 0
            while (r < config.rows) {
                val startTile = board[r][c]
                if (!config.activeMask[r][c] || startTile == null || startTile.special == SpecialType.RAINBOW) {
                    r++
                    continue
                }
                val list = mutableListOf(GridPos(r, c))
                var nr = r + 1
                while (nr < config.rows && config.activeMask[nr][c] &&
                    board[nr][c]?.color == startTile.color &&
                    board[nr][c]?.special != SpecialType.RAINBOW
                ) {
                    list.add(GridPos(nr, c))
                    nr++
                }
                if (list.size >= 3) runs.add(Run(startTile.color, list, horizontal = false))
                r = nr
            }
        }

        if (runs.isEmpty()) return emptyList()

        // Merge intersecting runs of the same color
        val used = BooleanArray(runs.size)
        val groups = mutableListOf<MatchGroup>()

        for (i in runs.indices) {
            if (used[i]) continue
            used[i] = true
            val color = runs[i].color
            val posSet = runs[i].positions.toMutableSet()
            var maxLen = runs[i].positions.size
            var hasH = runs[i].horizontal
            var hasV = !runs[i].horizontal
            var changed = true

            while (changed) {
                changed = false
                for (j in runs.indices) {
                    if (!used[j] && runs[j].color == color && runs[j].positions.any { it in posSet }) {
                        used[j] = true
                        posSet.addAll(runs[j].positions)
                        maxLen = maxOf(maxLen, runs[j].positions.size)
                        if (runs[j].horizontal) hasH = true else hasV = true
                        changed = true
                    }
                }
            }

            groups.add(
                MatchGroup(
                    color = color,
                    positions = posSet,
                    maxLineLen = maxLen,
                    isIntersecting = hasH && hasV,
                    preferHorizontal = hasH && !hasV
                )
            )
        }
        return groups
    }

    fun findHintMove(board: List<List<CatTile?>>, config: LevelConfig): Pair<GridPos, GridPos>? {
        val dirs = listOf(0 to 1, 1 to 0)
        for (r in 0 until config.rows) {
            for (c in 0 until config.cols) {
                val p1 = GridPos(r, c)
                val t1 = board[r][c] ?: continue
                for ((dr, dc) in dirs) {
                    val p2 = GridPos(r + dr, c + dc)
                    if (!isValidActive(p2, config)) continue
                    val t2 = board[p2.row][p2.col] ?: continue
                    if (t1.special == SpecialType.RAINBOW || t2.special == SpecialType.RAINBOW ||
                        (t1.special != SpecialType.NONE && t2.special != SpecialType.NONE)
                    ) {
                        return p1 to p2
                    }
                    val copy = board.map { it.toMutableList() }
                    copy[p1.row][p1.col] = t2
                    copy[p2.row][p2.col] = t1
                    if (findMatchGroups(copy, config).isNotEmpty()) {
                        return p1 to p2
                    }
                }
            }
        }
        return null
    }

    private fun ensurePlayableBoard(
        board: List<List<CatTile?>>,
        config: LevelConfig
    ): List<List<CatTile?>> {
        if (findHintMove(board, config) != null) return board

        val palette = CatColor.entries.take(config.numColors)
        repeat(20) {
            val candidate = board.map { row ->
                row.map { tile ->
                    tile?.copy(id = newId(), color = palette.random())
                }
            }
            if (findMatchGroups(candidate, config).isEmpty() && findHintMove(candidate, config) != null) {
                return candidate
            }
        }
        return board
    }

    private fun isValidActive(pos: GridPos, config: LevelConfig): Boolean {
        return pos.row in 0 until config.rows &&
            pos.col in 0 until config.cols &&
            config.activeMask[pos.row][pos.col]
    }
}
