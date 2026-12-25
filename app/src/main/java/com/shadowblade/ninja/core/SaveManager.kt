package com.shadowblade.ninja.core

import android.content.Context
import android.content.SharedPreferences

class SaveManager(context: Context) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences("shadow_blade_save", Context.MODE_PRIVATE)

    var coins: Int
        get() = prefs.getInt("coins", 0)
        set(value) = prefs.edit().putInt("coins", value.coerceAtLeast(0)).apply()

    var unlockedLevels: Int
        get() = prefs.getInt("unlocked_levels", 1).coerceIn(1, GameCatalog.levels.size)
        set(value) = prefs.edit().putInt("unlocked_levels", value.coerceIn(1, GameCatalog.levels.size)).apply()

    var muted: Boolean
        get() = prefs.getBoolean("muted", false)
        set(value) = prefs.edit().putBoolean("muted", value).apply()

    fun getBestStars(levelIndex: Int): Int =
        prefs.getInt("level_${levelIndex}_stars", 0).coerceIn(0, 3)

    fun setBestStars(levelIndex: Int, stars: Int) {
        val prev = getBestStars(levelIndex)
        if (stars > prev) {
            prefs.edit().putInt("level_${levelIndex}_stars", stars.coerceIn(0, 3)).apply()
        }
    }

    fun isScrollCollected(levelIndex: Int, scrollId: Int): Boolean =
        prefs.getBoolean("level_${levelIndex}_scroll_${scrollId}", false)

    fun markScrollCollected(levelIndex: Int, scrollId: Int) {
        prefs.edit().putBoolean("level_${levelIndex}_scroll_${scrollId}", true).apply()
    }

    fun getCollectedScrollCount(levelIndex: Int): Int {
        var count = 0
        for (i in 0..2) {
            if (isScrollCollected(levelIndex, i)) count++
        }
        return count
    }

    fun getUpgradeLevel(type: UpgradeType): Int =
        prefs.getInt("upgrade_${type.id}", 0).coerceIn(0, type.maxLevel)

    fun buyUpgrade(type: UpgradeType): Boolean {
        val current = getUpgradeLevel(type)
        if (current >= type.maxLevel) return false
        val cost = type.costForNext(current)
        if (coins < cost) return false
        coins -= cost
        prefs.edit().putInt("upgrade_${type.id}", current + 1).apply()
        return true
    }

    // Derived gameplay stats
    fun getDashCooldown(): Float = when (getUpgradeLevel(UpgradeType.DASH_COOLDOWN)) {
        0 -> 1.15f
        1 -> 0.90f
        2 -> 0.68f
        else -> 0.48f
    }

    fun getMaxHealth(): Int = 3 + getUpgradeLevel(UpgradeType.MAX_HEALTH)

    fun getShurikenDamage(): Int = 1 + getUpgradeLevel(UpgradeType.SHURIKEN_DAMAGE)

    fun recordLevelComplete(levelIndex: Int, scrollFlags: BooleanArray) {
        var count = 0
        for (i in scrollFlags.indices) {
            if (scrollFlags[i]) {
                markScrollCollected(levelIndex, i)
                count++
            }
        }
        // Always grant at least 1 star for clearing the level; 2 for >=1 scroll; 3 for all 3 scrolls
        val stars = when {
            count >= 3 -> 3
            count >= 1 -> 2
            else -> 1
        }
        setBestStars(levelIndex, stars)
        if (levelIndex + 2 > unlockedLevels) {
            unlockedLevels = (levelIndex + 2).coerceAtMost(GameCatalog.levels.size)
        }
    }
}
