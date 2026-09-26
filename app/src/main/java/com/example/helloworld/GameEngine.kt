package com.example.helloworld

import kotlin.math.hypot
import kotlin.random.Random

class GameEngine {
    val enemies = mutableListOf<Enemy>(); val towers = mutableListOf<Tower>()
    val projectiles = mutableListOf<Projectile>(); val floatingTexts = mutableListOf<FloatingText>()
    var money = 180; private set; var lives = 10; private set; var wave = 0; private set
    var waveRunning = false; private set; var waveToSpawn = 0; private set; var selectedType = TowerType.COFFEE
    var selectedTowerId: Int? = null; var gameOver = false; private set
    var message = "Build towers, then start wave 1"; private set
    private var nextId = 1; private var spawnTimer = 0f
    private val path = listOf(Point(-0.05f, .32f), Point(.20f, .32f), Point(.20f, .68f),
        Point(.50f, .68f), Point(.50f, .28f), Point(.78f, .28f), Point(1.05f, .55f))
    private val buildSpots = listOf(Point(.10f, .15f), Point(.10f, .84f), Point(.33f, .84f),
        Point(.34f, .48f), Point(.63f, .47f), Point(.67f, .14f), Point(.87f, .78f))

    fun pathPoint(progress: Float): Point {
        val scaled = progress.coerceIn(0f, 1f) * (path.size - 1)
        val index = scaled.toInt().coerceAtMost(path.size - 2); val local = scaled - index
        val a = path[index]; val b = path[index + 1]
        return Point(a.x + (b.x - a.x) * local, a.y + (b.y - a.y) * local)
    }
    fun buildSpots() = buildSpots

    fun startWave() {
        if (gameOver || waveRunning) return
        wave++; waveToSpawn = 5 + wave * 2; spawnTimer = 0f; waveRunning = true
        message = "Wave $wave: life's little problems incoming!"
    }

    fun placeOrUpgrade(point: Point) {
        if (gameOver) return
        val existing = towers.minByOrNull { distance(it.position, point) }
        if (existing != null && distance(existing.position, point) < .07f) {
            selectedTowerId = existing.id
            if (money >= existing.upgradeCost && existing.level < 5) {
                money -= existing.upgradeCost; existing.level++
                floatingTexts += FloatingText(nextId++, existing.position, "UPGRADED!")
            } else if (existing.level >= 5) message = "That tower is maxed"
            else message = "Need ${existing.upgradeCost} coins to upgrade"
            return
        }
        val spot = buildSpots.minByOrNull { distance(it, point) } ?: return
        if (distance(spot, point) > .075f || towers.any { distance(it.position, spot) < .08f }) return
        if (money < selectedType.cost) { message = "Need ${selectedType.cost} coins for ${selectedType.icon}"; return }
        money -= selectedType.cost; towers += Tower(nextId++, selectedType, spot)
        selectedTowerId = towers.last().id; message = "${selectedType.icon} tower placed"
    }

    fun update(dt: Float) {
        if (gameOver) return
        updateEffects(dt); if (waveRunning) updateSpawning(dt); updateEnemies(dt); updateTowers(dt); updateProjectiles(dt)
        if (waveRunning && waveToSpawn == 0 && enemies.isEmpty() && projectiles.isEmpty()) {
            waveRunning = false; money += 30 + wave * 5; message = "Wave cleared! Bonus +${30 + wave * 5}"
        }
    }
    private fun updateSpawning(dt: Float) {
        spawnTimer -= dt
        if (waveToSpawn > 0 && spawnTimer <= 0f) {
            val roll = Random.nextFloat(); val type = when {
                wave >= 3 && roll < .18f -> EnemyType.BUREAUCRACY
                wave >= 2 && roll < .38f -> EnemyType.CLEANING
                roll < .58f -> EnemyType.TANTRUM else -> EnemyType.WORK
            }
            enemies += Enemy(nextId++, type); waveToSpawn--; spawnTimer = (0.65f - wave * .025f).coerceAtLeast(.28f)
        }
    }
    private fun updateEnemies(dt: Float) {
        enemies.forEach { enemy ->
            val burst = if (enemy.type == EnemyType.TANTRUM) {
                enemy.burstTimer -= dt; if (enemy.burstTimer <= 0f) enemy.burstTimer = 1.6f
                if (enemy.burstTimer < .35f) 1.75f else .85f
            } else 1f
            enemy.pathProgress += enemy.type.speed * burst * dt; enemy.hitFlash = (enemy.hitFlash - dt).coerceAtLeast(0f)
        }
        val reached = enemies.filter { it.pathProgress >= 1f }
        reached.forEach { lives--; floatingTexts += FloatingText(nextId++, Point(.9f, .16f), "-1 LIFE") }
        enemies.removeAll(reached.toSet())
        if (lives <= 0) { lives = 0; gameOver = true; waveRunning = false; message = "Life overwhelmed. Tap restart." }
    }
    private fun updateTowers(dt: Float) {
        towers.forEach { tower ->
            tower.cooldown -= dt; tower.attackFlash = (tower.attackFlash - dt).coerceAtLeast(0f)
            if (tower.cooldown > 0f) return@forEach
            val target = enemies.filter { distance(tower.position, pathPoint(it.pathProgress)) <= tower.effectiveRange }.maxByOrNull { it.pathProgress }
            if (target != null) {
                tower.cooldown = tower.effectiveCooldown; tower.attackFlash = .12f
                projectiles += Projectile(nextId++, tower.position, target.id, damage = tower.effectiveDamage, area = if (tower.type == TowerType.CHILL) .075f else 0f)
            }
        }
    }
    private fun updateProjectiles(dt: Float) {
        val done = mutableListOf<Projectile>()
        projectiles.forEach { projectile ->
            projectile.progress += dt * 4.5f
            if (projectile.progress >= 1f) {
                val target = enemies.firstOrNull { it.id == projectile.targetId }
                if (target != null) {
                    val impact = pathPoint(target.pathProgress)
                    enemies.filter { distance(pathPoint(it.pathProgress), impact) <= projectile.area }
                        .forEach { it.health -= projectile.damage; it.hitFlash = .14f }
                    if (projectile.area == 0f) target.health -= projectile.damage
                }
                done += projectile
            }
        }
        projectiles.removeAll(done.toSet())
        val defeated = enemies.filter { it.health <= 0f }
        defeated.forEach { money += it.type.reward; floatingTexts += FloatingText(nextId++, pathPoint(it.pathProgress), "+${it.type.reward}") }
        enemies.removeAll(defeated.toSet())
    }
    private fun updateEffects(dt: Float) { floatingTexts.forEach { it.age += dt }; floatingTexts.removeAll { it.age > .8f } }
    fun reset() {
        enemies.clear(); towers.clear(); projectiles.clear(); floatingTexts.clear(); money = 180; lives = 10; wave = 0
        waveToSpawn = 0; spawnTimer = 0f; waveRunning = false; gameOver = false; selectedTowerId = null
        message = "Build towers, then start wave 1"
    }
    private fun distance(a: Point, b: Point) = hypot(a.x - b.x, a.y - b.y)
}
