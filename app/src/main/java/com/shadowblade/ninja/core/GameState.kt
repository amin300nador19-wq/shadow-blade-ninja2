package com.shadowblade.ninja.core

enum class GameMode {
    MENU,
    LEVEL_SELECT,
    UPGRADES,
    PLAYING,
    PAUSED,
    LEVEL_COMPLETE,
    GAME_OVER,
    VICTORY
}

enum class PlayerAnimState {
    IDLE,
    RUN,
    JUMP,
    DOUBLE_JUMP,
    FALL,
    WALL_SLIDE,
    DASH_SLASH,
    THROW,
    STEALTH,
    HURT,
    DEAD
}

enum class EnemyType {
    SPEAR_GUARD,
    SWORD_SAMURAI,
    SHIELD_SOLDIER,
    ONI_BOSS
}

enum class EnemyState {
    PATROL,
    ALERT,
    WINDUP,
    ATTACK,
    RECOVER,
    HURT,
    STUNNED,
    DEAD
}

enum class BossAttackType {
    NONE,
    SWEEP_SLASH,
    DASH_CHARGE,
    JUMP_SLAM,
    SHADOW_WAVE
}

enum class UpgradeType(
    val id: String,
    val title: String,
    val description: String,
    val maxLevel: Int,
    val baseCost: Int,
    val costStep: Int
) {
    DASH_COOLDOWN(
        id = "dash_cd",
        title = "Swift Gale",
        description = "Faster dash-slash cooldown",
        maxLevel = 3,
        baseCost = 40,
        costStep = 45
    ),
    MAX_HEALTH(
        id = "max_hp",
        title = "Iron Spirit",
        description = "+1 Max heart per rank",
        maxLevel = 3,
        baseCost = 60,
        costStep = 65
    ),
    SHURIKEN_DAMAGE(
        id = "shuriken_dmg",
        title = "Razor Stars",
        description = "Stronger shuriken damage",
        maxLevel = 3,
        baseCost = 35,
        costStep = 40
    );

    fun costForNext(currentLevel: Int): Int = baseCost + currentLevel * costStep
}

data class LevelMeta(
    val index: Int,
    val title: String,
    val subtitle: String,
    val isBoss: Boolean = false
)

object GameCatalog {
    val levels = listOf(
        LevelMeta(0, "Bamboo Mist", "I. Forest Shrine"),
        LevelMeta(1, "Crimson Gorge", "II. Boulder Pass"),
        LevelMeta(2, "Moonlit Peaks", "III. Cliff Citadel"),
        LevelMeta(3, "Oni Sanctum", "IV. Boss Arena", isBoss = true)
    )
}
