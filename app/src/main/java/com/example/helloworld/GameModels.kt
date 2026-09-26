package com.example.helloworld

data class Point(val x: Float, val y: Float)

enum class EnemyType(val icon: String, val maxHealth: Float, val speed: Float, val reward: Int) {
    WORK("💼", 70f, 0.11f, 12), CLEANING("🧹", 150f, 0.065f, 20),
    TANTRUM("😡", 45f, 0.17f, 15), BUREAUCRACY("📄", 180f, 0.055f, 25)
}

enum class TowerType(val icon: String, val cost: Int, val range: Float, val damage: Float, val cooldown: Float) {
    COFFEE("☕", 45, 0.19f, 12f, 0.42f), PRODUCTIVITY("📅", 75, 0.29f, 27f, 0.82f),
    CHILL("🛋️", 110, 0.22f, 55f, 1.45f)
}

data class Enemy(val id: Int, val type: EnemyType, var pathProgress: Float = 0f,
                 var health: Float = type.maxHealth, var hitFlash: Float = 0f, var burstTimer: Float = 0f)

data class Tower(val id: Int, val type: TowerType, val position: Point, var level: Int = 1,
                 var cooldown: Float = 0f, var attackFlash: Float = 0f) {
    val upgradeCost: Int get() = 35 + (level - 1) * 30
    val effectiveDamage: Float get() = type.damage * (1f + (level - 1) * 0.55f)
    val effectiveRange: Float get() = type.range + (level - 1) * 0.018f
    val effectiveCooldown: Float get() = (type.cooldown * (1f - (level - 1) * 0.08f)).coerceAtLeast(0.2f)
}

data class Projectile(val id: Int, val from: Point, val targetId: Int, var progress: Float = 0f,
                      val damage: Float, val area: Float)
data class FloatingText(val id: Int, val position: Point, val text: String, var age: Float = 0f)
