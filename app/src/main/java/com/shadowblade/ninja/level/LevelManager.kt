package com.shadowblade.ninja.level

import com.shadowblade.ninja.core.EnemyType
import com.shadowblade.ninja.entities.*

class LevelData(
    val index: Int,
    val name: String,
    val spawnX: Float,
    val spawnY: Float,
    val worldWidth: Float,
    val deathY: Float,
    val goalX: Float,
    val goalY: Float,
    val isBossLevel: Boolean,
    val skyTheme: SkyTheme,
    val platforms: MutableList<Platform>,
    val movingPlatforms: MutableList<MovingPlatform>,
    val spikes: MutableList<SpikeTrap>,
    val saws: MutableList<SpinningSaw>,
    val boulders: MutableList<Boulder>,
    val checkpoints: MutableList<Checkpoint>,
    val scrolls: MutableList<GoldenScroll>,
    val coins: MutableList<Coin>,
    val enemies: MutableList<Enemy>,
    val props: MutableList<SceneryProp>
)

enum class SkyTheme(
    val topColor: Int,
    val midColor: Int,
    val horizonColor: Int,
    val moonColor: Int,
    val moonHaloColor: Int,
    val farMountain: Int,
    val midMountain: Int,
    val fogColor: Int
) {
    INDIGO_MOON(
        topColor = 0xFF070B1A.toInt(),
        midColor = 0xFF141E3F.toInt(),
        horizonColor = 0xFF2B3A6B.toInt(),
        moonColor = 0xFFFFF6DA.toInt(),
        moonHaloColor = 0x33B8D8FF,
        farMountain = 0xFF162040.toInt(),
        midMountain = 0xFF0E152C.toInt(),
        fogColor = 0x227A94C8
    ),
    CRIMSON_TWILIGHT(
        topColor = 0xFF120814.toInt(),
        midColor = 0xFF2E1226.toInt(),
        horizonColor = 0xFF692736.toInt(),
        moonColor = 0xFFFFE5B8.toInt(),
        moonHaloColor = 0x33FF9B71,
        farMountain = 0xFF331428.toInt(),
        midMountain = 0xFF1D0D1A.toInt(),
        fogColor = 0x22C46D7A
    ),
    SILVER_PEAKS(
        topColor = 0xFF050A14.toInt(),
        midColor = 0xFF102238.toInt(),
        horizonColor = 0xFF274A66.toInt(),
        moonColor = 0xFFEBF7FF.toInt(),
        moonHaloColor = 0x389BD4FF,
        farMountain = 0xFF152940.toInt(),
        midMountain = 0xFF0C1829.toInt(),
        fogColor = 0x2692C4E8
    ),
    ONI_SANCTUM(
        topColor = 0xFF06091A.toInt(),
        midColor = 0xFF10193B.toInt(),
        horizonColor = 0xFF1D3B6E.toInt(),
        moonColor = 0xFFE0F2FE.toInt(),
        moonHaloColor = 0x4438BDF8,
        farMountain = 0xFF0F1B3A.toInt(),
        midMountain = 0xFF0A1124.toInt(),
        fogColor = 0x2838BDF8
    )
}

object LevelManager {
    private var nextEnemyId = 1

    fun buildLevel(index: Int): LevelData {
        nextEnemyId = 1
        return when (index) {
            0 -> buildBambooMist()
            1 -> buildCrimsonGorge()
            2 -> buildMoonlitPeaks()
            else -> buildOniSanctum()
        }
    }

    private fun enemy(
        type: EnemyType,
        x: Float,
        groundY: Float,
        minX: Float,
        maxX: Float
    ): Enemy {
        val h = when (type) {
            EnemyType.SPEAR_GUARD -> 68f
            EnemyType.SWORD_SAMURAI -> 74f
            EnemyType.SHIELD_SOLDIER -> 72f
            EnemyType.ONI_BOSS -> 136f
        }
        return Enemy(nextEnemyId++, type, x, groundY - h, minX, maxX)
    }

    private fun coinArc(list: MutableList<Coin>, startX: Float, y: Float, count: Int, spacing: Float = 46f, arcH: Float = 0f) {
        for (i in 0 until count) {
            val t = if (count <= 1) 0f else i.toFloat() / (count - 1)
            val arc = kotlin.math.sin(t * kotlin.math.PI).toFloat() * arcH
            list.add(Coin(startX + i * spacing, y - arc))
        }
    }

    // ------------------------------------------------------------------
    // LEVEL 1: BAMBOO MIST (Forest Shrine - smooth onboarding + secrets)
    // ------------------------------------------------------------------
    private fun buildBambooMist(): LevelData {
        val platforms = mutableListOf(
            // Opening forest ledge
            Platform(-200f, 560f, 860f, 360f, PlatformStyle.CLIFF),
            // Raised bamboo terrace (Scroll 1 route)
            Platform(380f, 370f, 210f, 26f, PlatformStyle.WOOD_BRIDGE, oneWay = true),
            // Gap jump -> Spear Guard courtyard
            Platform(790f, 540f, 680f, 380f, PlatformStyle.CLIFF),
            // Elevated roof ledge
            Platform(1020f, 390f, 220f, 28f, PlatformStyle.WOOD_BRIDGE, oneWay = true),
            // First pit with retracting spikes bridge
            Platform(1610f, 560f, 700f, 360f, PlatformStyle.STONE),
            // Floating lanterns step
            Platform(2440f, 470f, 160f, 28f, PlatformStyle.FLOATING, oneWay = true),
            Platform(2720f, 390f, 170f, 28f, PlatformStyle.FLOATING, oneWay = true),
            // High secret cliff for Scroll 2
            Platform(2950f, 290f, 220f, 32f, PlatformStyle.FLOATING, oneWay = true),
            // Mid checkpoint plateau
            Platform(2640f, 560f, 880f, 360f, PlatformStyle.CLIFF),
            // Wooden bridge spanning chasm
            Platform(3650f, 530f, 360f, 30f, PlatformStyle.WOOD_BRIDGE, oneWay = true),
            // Saw & Samurai gauntlet
            Platform(4150f, 550f, 920f, 370f, PlatformStyle.STONE),
            Platform(4420f, 380f, 190f, 26f, PlatformStyle.WOOD_BRIDGE, oneWay = true),
            // Wall-jump tower leading to Scroll 3 + Shrine Goal
            Platform(5020f, 280f, 64f, 270f, PlatformStyle.STONE),
            Platform(5210f, 210f, 210f, 30f, PlatformStyle.FLOATING, oneWay = true),
            Platform(5200f, 560f, 980f, 360f, PlatformStyle.CLIFF)
        )

        val movingPlatforms = mutableListOf(
            MovingPlatform(2350f, 530f, 120f, 26f, 2560f, 530f, speed = 110f),
            MovingPlatform(3510f, 470f, 120f, 26f, 3640f, 360f, speed = 95f)
        )

        val spikes = mutableListOf(
            SpikeTrap(1760f, 560f, 96f, 36f, SpikeOrientation.UP, retracting = false),
            SpikeTrap(2060f, 560f, 128f, 38f, SpikeOrientation.UP, retracting = true, cycleSpeed = 2.0f),
            SpikeTrap(4320f, 550f, 96f, 36f, SpikeOrientation.UP, retracting = true, cycleSpeed = 2.1f, phaseOffset = 1.1f),
            SpikeTrap(4740f, 550f, 96f, 36f, SpikeOrientation.UP, retracting = false)
        )

        val saws = mutableListOf(
            SpinningSaw(3830f, 475f, 34f, moveAmpX = 115f, moveSpeed = 1.9f),
            SpinningSaw(4610f, 485f, 36f, moveAmpY = 65f, moveSpeed = 2.2f)
        )

        val checkpoints = mutableListOf(
            Checkpoint(1680f, 560f),
            Checkpoint(2760f, 560f),
            Checkpoint(5290f, 560f)
        )

        val scrolls = mutableListOf(
            GoldenScroll(0, 485f, 315f),
            GoldenScroll(1, 3060f, 232f),
            GoldenScroll(2, 5315f, 152f)
        )

        val coins = mutableListOf<Coin>()
        coinArc(coins, 260f, 505f, 5, 48f, 45f)
        coinArc(coins, 880f, 485f, 4, 48f, 0f)
        coinArc(coins, 1050f, 335f, 4, 48f, 0f)
        coinArc(coins, 2460f, 415f, 3, 44f, 0f)
        coinArc(coins, 2900f, 505f, 5, 46f, 0f)
        coinArc(coins, 3700f, 470f, 5, 56f, 38f)
        coinArc(coins, 4440f, 325f, 4, 48f, 0f)
        coinArc(coins, 5400f, 505f, 5, 46f, 0f)

        val enemies = mutableListOf(
            enemy(EnemyType.SPEAR_GUARD, 960f, 540f, 820f, 1410f),
            enemy(EnemyType.SPEAR_GUARD, 1930f, 560f, 1870f, 2050f),
            enemy(EnemyType.SWORD_SAMURAI, 3140f, 560f, 2920f, 3480f),
            enemy(EnemyType.SPEAR_GUARD, 4220f, 550f, 4170f, 4310f),
            enemy(EnemyType.SWORD_SAMURAI, 4860f, 550f, 4780f, 5010f)
        )

        val props = mutableListOf(
            SceneryProp(PropType.TORII_GATE, 120f, 560f, 1.05f),
            SceneryProp(PropType.BAMBOO_CLUSTER, 280f, 560f, 1.1f),
            SceneryProp(PropType.CHERRY_TREE, 610f, 560f, 1.0f),
            SceneryProp(PropType.HANGING_VINE, 1080f, 418f, 0.9f),
            SceneryProp(PropType.LANTERN, 1290f, 540f, 1.0f),
            SceneryProp(PropType.BAMBOO_CLUSTER, 1500f, 540f, 1.2f),
            SceneryProp(PropType.CAMPFIRE, 1680f, 560f, 1.0f),
            SceneryProp(PropType.TORII_GATE, 2760f, 560f, 1.0f),
            SceneryProp(PropType.CHERRY_TREE, 3360f, 560f, 1.15f),
            SceneryProp(PropType.BAMBOO_CLUSTER, 4190f, 550f, 1.0f),
            SceneryProp(PropType.LANTERN, 4940f, 550f, 1.0f),
            SceneryProp(PropType.CHERRY_TREE, 5560f, 560f, 1.25f),
            SceneryProp(PropType.SHINTO_SHRINE, 5780f, 560f, 1.25f)
        )

        return LevelData(
            index = 0,
            name = "Bamboo Mist",
            spawnX = 110f,
            spawnY = 470f,
            worldWidth = 6100f,
            deathY = 860f,
            goalX = 5780f,
            goalY = 560f,
            isBossLevel = false,
            skyTheme = SkyTheme.INDIGO_MOON,
            platforms = platforms,
            movingPlatforms = movingPlatforms,
            spikes = spikes,
            saws = saws,
            boulders = mutableListOf(),
            checkpoints = checkpoints,
            scrolls = scrolls,
            coins = coins,
            enemies = enemies,
            props = props
        )
    }

    // ------------------------------------------------------------------
    // LEVEL 2: CRIMSON GORGE (Boulder Chase + Shield Soldiers)
    // ------------------------------------------------------------------
    private fun buildCrimsonGorge(): LevelData {
        val platforms = mutableListOf(
            // Start cliff
            Platform(-200f, 550f, 760f, 380f, PlatformStyle.CLIFF),
            // Boulder chase downhill slope segments (fast frantic running!)
            Platform(560f, 570f, 700f, 360f, PlatformStyle.STONE),
            Platform(1260f, 600f, 700f, 360f, PlatformStyle.STONE),
            Platform(1960f, 620f, 720f, 340f, PlatformStyle.CLIFF),
            // Escape ledge above boulder path (Scroll 1!)
            Platform(1180f, 410f, 210f, 26f, PlatformStyle.WOOD_BRIDGE, oneWay = true),
            Platform(1840f, 430f, 200f, 26f, PlatformStyle.WOOD_BRIDGE, oneWay = true),
            // Safe checkpoint landing after boulder falls into gorge
            Platform(2820f, 560f, 720f, 370f, PlatformStyle.CLIFF),
            // Mid chasm with moving gear platforms
            Platform(3720f, 480f, 180f, 28f, PlatformStyle.FLOATING, oneWay = true),
            Platform(4080f, 560f, 920f, 360f, PlatformStyle.STONE),
            // High ceiling overhang with ceiling spikes
            Platform(4350f, 310f, 320f, 56f, PlatformStyle.STONE),
            // Secret upper deck for Scroll 2
            Platform(4380f, 210f, 200f, 24f, PlatformStyle.WOOD_BRIDGE, oneWay = true),
            // Final bridge and shrine
            Platform(5180f, 510f, 320f, 28f, PlatformStyle.WOOD_BRIDGE, oneWay = true),
            Platform(5660f, 560f, 900f, 360f, PlatformStyle.CLIFF),
            // High ledge for Scroll 3
            Platform(5720f, 340f, 180f, 28f, PlatformStyle.FLOATING, oneWay = true)
        )

        val movingPlatforms = mutableListOf(
            MovingPlatform(3560f, 540f, 120f, 26f, 3680f, 430f, speed = 135f),
            MovingPlatform(5020f, 540f, 120f, 26f, 5160f, 450f, speed = 125f)
        )

        val spikes = mutableListOf(
            SpikeTrap(1010f, 570f, 96f, 34f, SpikeOrientation.UP, retracting = true, cycleSpeed = 2.4f),
            SpikeTrap(1680f, 600f, 96f, 34f, SpikeOrientation.UP, retracting = true, cycleSpeed = 2.5f, phaseOffset = 1.2f),
            // Ceiling spikes under overhang
            SpikeTrap(4390f, 366f, 240f, 42f, SpikeOrientation.DOWN, retracting = false),
            SpikeTrap(4510f, 560f, 96f, 36f, SpikeOrientation.UP, retracting = true, cycleSpeed = 2.2f)
        )

        val saws = mutableListOf(
            SpinningSaw(3810f, 420f, 36f, moveAmpY = 85f, moveSpeed = 2.3f),
            SpinningSaw(4860f, 495f, 38f, moveAmpX = 110f, moveSpeed = 2.5f),
            SpinningSaw(5340f, 445f, 34f, moveAmpX = 120f, moveSpeed = 2.1f)
        )

        val boulders = mutableListOf(
            Boulder(
                triggerX = 620f,
                startX = 280f,
                startY = 420f,
                radius = 78f,
                maxSpeed = 355f,
                endX = 2780f
            )
        )

        val checkpoints = mutableListOf(
            Checkpoint(2900f, 560f),
            Checkpoint(4160f, 560f)
        )

        val scrolls = mutableListOf(
            GoldenScroll(0, 1285f, 352f),
            GoldenScroll(1, 4480f, 152f),
            GoldenScroll(2, 5810f, 282f)
        )

        val coins = mutableListOf<Coin>()
        coinArc(coins, 640f, 515f, 6, 62f, 0f)
        coinArc(coins, 1340f, 545f, 6, 62f, 0f)
        coinArc(coins, 2060f, 565f, 6, 62f, 0f)
        coinArc(coins, 3740f, 425f, 3, 52f, 0f)
        coinArc(coins, 4250f, 505f, 4, 52f, 0f)
        coinArc(coins, 5210f, 455f, 5, 58f, 35f)

        val enemies = mutableListOf(
            enemy(EnemyType.SPEAR_GUARD, 2320f, 620f, 2050f, 2630f),
            enemy(EnemyType.SHIELD_SOLDIER, 3260f, 560f, 3050f, 3500f),
            enemy(EnemyType.SWORD_SAMURAI, 4340f, 560f, 4200f, 4480f),
            enemy(EnemyType.SHIELD_SOLDIER, 4760f, 560f, 4640f, 4960f),
            enemy(EnemyType.SWORD_SAMURAI, 6000f, 560f, 5820f, 6180f)
        )

        val props = mutableListOf(
            SceneryProp(PropType.TORII_GATE, 140f, 550f, 1.0f),
            SceneryProp(PropType.LANTERN, 520f, 550f, 1.0f),
            SceneryProp(PropType.CAMPFIRE, 2900f, 560f, 1.05f),
            SceneryProp(PropType.CHERRY_TREE, 3120f, 560f, 1.1f),
            SceneryProp(PropType.TORII_GATE, 4160f, 560f, 1.0f),
            SceneryProp(PropType.LANTERN, 4920f, 560f, 1.0f),
            SceneryProp(PropType.CHERRY_TREE, 5940f, 560f, 1.15f),
            SceneryProp(PropType.SHINTO_SHRINE, 6240f, 560f, 1.25f)
        )

        return LevelData(
            index = 1,
            name = "Crimson Gorge",
            spawnX = 110f,
            spawnY = 460f,
            worldWidth = 6560f,
            deathY = 880f,
            goalX = 6240f,
            goalY = 560f,
            isBossLevel = false,
            skyTheme = SkyTheme.CRIMSON_TWILIGHT,
            platforms = platforms,
            movingPlatforms = movingPlatforms,
            spikes = spikes,
            saws = saws,
            boulders = boulders,
            checkpoints = checkpoints,
            scrolls = scrolls,
            coins = coins,
            enemies = enemies,
            props = props
        )
    }

    // ------------------------------------------------------------------
    // LEVEL 3: MOONLIT PEAKS (Cliff Citadel + Gauntlet + Boulder 2)
    // ------------------------------------------------------------------
    private fun buildMoonlitPeaks(): LevelData {
        val platforms = mutableListOf(
            Platform(-200f, 580f, 680f, 360f, PlatformStyle.CLIFF),
            // Stepping cliffs across mist
            Platform(620f, 500f, 180f, 28f, PlatformStyle.FLOATING, oneWay = true),
            Platform(960f, 430f, 190f, 28f, PlatformStyle.FLOATING, oneWay = true),
            // Upper citadel wall
            Platform(1300f, 490f, 760f, 420f, PlatformStyle.STONE),
            // Wall-jump shaft to Scroll 1
            Platform(1620f, 220f, 58f, 190f, PlatformStyle.STONE),
            Platform(1770f, 190f, 180f, 26f, PlatformStyle.FLOATING, oneWay = true),
            // Twin saw bridge
            Platform(2220f, 510f, 340f, 28f, PlatformStyle.WOOD_BRIDGE, oneWay = true),
            Platform(2720f, 540f, 840f, 380f, PlatformStyle.CLIFF),
            // Boulder sprint ramp
            Platform(3560f, 565f, 880f, 360f, PlatformStyle.STONE),
            Platform(4440f, 595f, 720f, 340f, PlatformStyle.STONE),
            // Overhead beam for escaping boulder + Scroll 2
            Platform(4180f, 390f, 200f, 26f, PlatformStyle.WOOD_BRIDGE, oneWay = true),
            // Final sanctuary ledge
            Platform(5320f, 540f, 920f, 380f, PlatformStyle.CLIFF),
            Platform(5520f, 340f, 200f, 26f, PlatformStyle.FLOATING, oneWay = true)
        )

        val movingPlatforms = mutableListOf(
            MovingPlatform(2060f, 480f, 120f, 26f, 2180f, 360f, speed = 135f),
            MovingPlatform(2580f, 490f, 120f, 26f, 2690f, 410f, speed = 130f),
            MovingPlatform(5150f, 550f, 125f, 26f, 5290f, 430f, speed = 140f)
        )

        val spikes = mutableListOf(
            SpikeTrap(1460f, 490f, 96f, 36f, SpikeOrientation.UP, retracting = true, cycleSpeed = 2.4f),
            SpikeTrap(1850f, 490f, 96f, 36f, SpikeOrientation.UP, retracting = false),
            SpikeTrap(3000f, 540f, 128f, 38f, SpikeOrientation.UP, retracting = true, cycleSpeed = 2.6f),
            SpikeTrap(3850f, 565f, 96f, 34f, SpikeOrientation.UP, retracting = true, cycleSpeed = 2.5f, phaseOffset = 1.0f),
            SpikeTrap(4690f, 595f, 96f, 34f, SpikeOrientation.UP, retracting = false)
        )

        val saws = mutableListOf(
            SpinningSaw(720f, 440f, 34f, moveAmpY = 70f, moveSpeed = 2.2f),
            SpinningSaw(2390f, 455f, 38f, moveAmpX = 125f, moveSpeed = 2.7f),
            SpinningSaw(3260f, 470f, 36f, moveAmpY = 75f, moveSpeed = 2.5f),
            SpinningSaw(5700f, 480f, 38f, moveAmpX = 110f, moveSpeed = 2.3f)
        )

        val boulders = mutableListOf(
            Boulder(
                triggerX = 3590f,
                startX = 3240f,
                startY = 420f,
                radius = 74f,
                maxSpeed = 380f,
                endX = 5240f
            )
        )

        val checkpoints = mutableListOf(
            Checkpoint(1360f, 490f),
            Checkpoint(2800f, 540f),
            Checkpoint(5400f, 540f)
        )

        val scrolls = mutableListOf(
            GoldenScroll(0, 1860f, 134f),
            GoldenScroll(1, 4280f, 334f),
            GoldenScroll(2, 5620f, 282f)
        )

        val coins = mutableListOf<Coin>()
        coinArc(coins, 660f, 445f, 3, 46f, 0f)
        coinArc(coins, 990f, 375f, 3, 46f, 0f)
        coinArc(coins, 2260f, 450f, 5, 55f, 38f)
        coinArc(coins, 3660f, 505f, 6, 58f, 0f)
        coinArc(coins, 4500f, 535f, 5, 58f, 0f)

        val enemies = mutableListOf(
            enemy(EnemyType.SWORD_SAMURAI, 1520f, 490f, 1340f, 1800f),
            enemy(EnemyType.SHIELD_SOLDIER, 2890f, 540f, 2760f, 2980f),
            enemy(EnemyType.SWORD_SAMURAI, 3410f, 540f, 3150f, 3530f),
            enemy(EnemyType.SPEAR_GUARD, 4890f, 595f, 4810f, 5120f),
            enemy(EnemyType.SHIELD_SOLDIER, 5620f, 540f, 5480f, 5820f),
            enemy(EnemyType.SWORD_SAMURAI, 5860f, 540f, 5580f, 5980f)
        )

        val props = mutableListOf(
            SceneryProp(PropType.TORII_GATE, 120f, 580f, 1.0f),
            SceneryProp(PropType.BAMBOO_CLUSTER, 340f, 580f, 1.15f),
            SceneryProp(PropType.CAMPFIRE, 1360f, 490f, 1.0f),
            SceneryProp(PropType.LANTERN, 2000f, 490f, 1.0f),
            SceneryProp(PropType.TORII_GATE, 2800f, 540f, 1.0f),
            SceneryProp(PropType.CHERRY_TREE, 3180f, 540f, 1.15f),
            SceneryProp(PropType.CAMPFIRE, 5400f, 540f, 1.05f),
            SceneryProp(PropType.SHINTO_SHRINE, 6000f, 540f, 1.3f)
        )

        return LevelData(
            index = 2,
            name = "Moonlit Peaks",
            spawnX = 100f,
            spawnY = 490f,
            worldWidth = 6260f,
            deathY = 890f,
            goalX = 6000f,
            goalY = 540f,
            isBossLevel = false,
            skyTheme = SkyTheme.SILVER_PEAKS,
            platforms = platforms,
            movingPlatforms = movingPlatforms,
            spikes = spikes,
            saws = saws,
            boulders = boulders,
            checkpoints = checkpoints,
            scrolls = scrolls,
            coins = coins,
            enemies = enemies,
            props = props
        )
    }

    // ------------------------------------------------------------------
    // LEVEL 4: ONI SANCTUM (Boss Arena - 2-Phase Oni Samurai Boss)
    // ------------------------------------------------------------------
    private fun buildOniSanctum(): LevelData {
        val platforms = mutableListOf(
            // Main wide sanctum floor
            Platform(-120f, 575f, 1740f, 360f, PlatformStyle.STONE),
            // Left & right arena walls
            Platform(-80f, 0f, 120f, 575f, PlatformStyle.CLIFF),
            Platform(1460f, 0f, 120f, 575f, PlatformStyle.CLIFF),
            // Elevated dodging ledges
            Platform(210f, 400f, 220f, 26f, PlatformStyle.WOOD_BRIDGE, oneWay = true),
            Platform(1070f, 400f, 220f, 26f, PlatformStyle.WOOD_BRIDGE, oneWay = true),
            Platform(640f, 310f, 220f, 26f, PlatformStyle.FLOATING, oneWay = true)
        )

        val scrolls = mutableListOf(
            GoldenScroll(0, 320f, 342f),
            GoldenScroll(1, 750f, 252f),
            GoldenScroll(2, 1180f, 342f)
        )

        val coins = mutableListOf<Coin>()
        coinArc(coins, 260f, 345f, 3, 55f, 0f)
        coinArc(coins, 1120f, 345f, 3, 55f, 0f)

        val boss = Enemy(
            id = nextEnemyId++,
            type = EnemyType.ONI_BOSS,
            startX = 1090f,
            startY = 575f - 136f,
            patrolMinX = 70f,
            patrolMaxX = 1440f
        )

        val props = mutableListOf(
            SceneryProp(PropType.TORII_GATE, 750f, 575f, 1.55f),
            SceneryProp(PropType.CHERRY_TREE, 150f, 575f, 1.25f),
            SceneryProp(PropType.CHERRY_TREE, 1340f, 575f, 1.25f, flip = true),
            SceneryProp(PropType.LANTERN, 440f, 575f, 1.15f),
            SceneryProp(PropType.LANTERN, 1060f, 575f, 1.15f),
            SceneryProp(PropType.CAMPFIRE, 540f, 575f, 1.0f),
            SceneryProp(PropType.CAMPFIRE, 960f, 575f, 1.0f)
        )

        return LevelData(
            index = 3,
            name = "Oni Sanctum",
            spawnX = 220f,
            spawnY = 485f,
            worldWidth = 1520f,
            deathY = 860f,
            goalX = 750f,
            goalY = 575f,
            isBossLevel = true,
            skyTheme = SkyTheme.ONI_SANCTUM,
            platforms = platforms,
            movingPlatforms = mutableListOf(),
            spikes = mutableListOf(),
            saws = mutableListOf(),
            boulders = mutableListOf(),
            checkpoints = mutableListOf(),
            scrolls = scrolls,
            coins = coins,
            enemies = mutableListOf(boss),
            props = props
        )
    }
}
