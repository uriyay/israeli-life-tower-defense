package com.example.helloworld

import android.util.Log
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.zIndex
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.min

@Composable
fun GameScreen(engine: GameEngine, @Suppress("UNUSED_PARAMETER") frame: Int) {
    Box(Modifier.fillMaxSize().background(Color(0xFF111827))) {
        Canvas(
            Modifier
                .fillMaxSize()
                .zIndex(0f)
                .padding(top = 48.dp, bottom = 66.dp)
                .pointerInput(Unit) {
                    detectTapGestures { offset ->
                        Log.d("TowerDefense", "MAP TAP: x=${offset.x}, y=${offset.y}, size=${size.width}x${size.height}")
                        engine.placeOrUpgrade(Point(offset.x / size.width, offset.y / size.height))
                    }
                }
        ) {

            drawGame(engine)
        }
        Row(Modifier.fillMaxWidth().zIndex(2f).padding(horizontal = 14.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("TOWER DEFENSE AGAINST LIFE", color = Color.White, fontSize = 19.sp, fontWeight = FontWeight.Bold)
            Text("WAVE ${engine.wave}   💰 ${engine.money}   ❤️ ${engine.lives}", color = Color(0xFFFFE082), fontSize = 18.sp, fontWeight = FontWeight.Bold)
        }
        Row(Modifier.fillMaxWidth().align(Alignment.BottomCenter).zIndex(2f).padding(8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            TowerType.values().forEach { type ->
                Button(onClick = { Log.d("TowerDefense", "TOWER BUTTON CLICK: ${type.name}") ; engine.selectedType = type }, modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(containerColor = if (engine.selectedType == type) Color(0xFF2563EB) else Color(0xFF263449))) {
                    Text("${type.icon} ${type.cost}", fontSize = 15.sp)
                }
            }
            Button(onClick = { Log.d("TowerDefense", "START/RESTART BUTTON CLICK") ; if (engine.gameOver) engine.reset() else engine.startWave() }, modifier = Modifier.weight(1.25f),
                colors = ButtonDefaults.buttonColors(containerColor = if (engine.gameOver) Color(0xFFDC2626) else Color(0xFF16A34A))) {
                Text(if (engine.gameOver) "RESTART" else if (engine.waveRunning) "WAVE RUNNING" else "START WAVE", fontSize = 14.sp)
            }
        }
        Text(engine.message, Modifier.align(Alignment.BottomStart).padding(start = 16.dp, bottom = 68.dp), color = Color(0xFFCBD5E1), fontSize = 13.sp)
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawGame(engine: GameEngine) {
    val w = size.width; val h = size.height; val unit = min(w, h)
    fun px(p: Point) = Offset(p.x * w, p.y * h)
    val path = (0..100).map { engine.pathPoint(it / 100f) }
    for (i in 0 until path.lastIndex) {
        drawLine(Color(0xFF34445C), px(path[i]), px(path[i + 1]), strokeWidth = unit * .105f)
        drawLine(Color(0xFF8B7355), px(path[i]), px(path[i + 1]), strokeWidth = unit * .078f)
        drawLine(Color(0xFFD3B47A), px(path[i]), px(path[i + 1]), strokeWidth = unit * .006f)
    }
    engine.buildSpots().forEach { spot ->
        val center = px(spot)
        drawCircle(Color(0x553B82F6), unit * .047f, center)
        drawCircle(Color(0xFF64748B), unit * .047f, center, style = Stroke(unit * .004f))
    }
    engine.towers.forEach { tower ->
        val center = px(tower.position)
        if (engine.selectedTowerId == tower.id) drawCircle(Color(0x4438BDF8), tower.effectiveRange * unit, center)
        drawCircle(if (tower.attackFlash > 0f) Color(0xFFFFF59D) else Color(0xFF1E293B), unit * .039f, center)
        drawCircle(Color(0xFF60A5FA), unit * .039f, center, style = Stroke(unit * .005f))
        drawLabel(tower.type.icon, center.x - unit * .025f, center.y + unit * .015f, unit * .046f)
        drawLabel("${tower.level}", center.x + unit * .025f, center.y - unit * .025f, unit * .025f, android.graphics.Color.WHITE)
    }
    engine.enemies.forEach { enemy ->
        val center = px(engine.pathPoint(enemy.pathProgress))
        drawCircle(if (enemy.hitFlash > 0f) Color.White else Color(0xFF7F1D1D), unit * .035f, center)
        drawCircle(Color(0xFFF87171), unit * .035f, center, style = Stroke(unit * .004f))
        drawLabel(enemy.type.icon, center.x - unit * .023f, center.y + unit * .015f, unit * .043f)
        drawRect(Color(0xFF1F2937), topLeft = Offset(center.x - unit * .028f, center.y - unit * .060f), size = Size(unit * .056f, unit * .008f))
        drawRect(Color(0xFF4ADE80), topLeft = Offset(center.x - unit * .028f, center.y - unit * .060f), size = Size(unit * .056f * (enemy.health / enemy.type.maxHealth).coerceIn(0f, 1f), unit * .008f))
    }
    engine.projectiles.forEach { projectile ->
        val target = engine.enemies.firstOrNull { it.id == projectile.targetId } ?: return@forEach
        val a = px(projectile.from); val b = px(engine.pathPoint(target.pathProgress))
        drawCircle(Color(0xFFFFD166), unit * .010f, Offset(a.x + (b.x - a.x) * projectile.progress, a.y + (b.y - a.y) * projectile.progress))
    }
    engine.floatingTexts.forEach { floating ->
        val p = px(floating.position); drawLabel(floating.text, p.x, p.y - floating.age * unit * .12f, unit * .035f)
    }
    if (engine.gameOver) {
        drawRect(Color(0xAA000000))
        drawLabel("LIFE OVERLOAD", w * .36f, h * .46f, unit * .08f)
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawLabel(text: String, x: Float, y: Float, size: Float, color: Int = android.graphics.Color.WHITE) {
    drawContext.canvas.nativeCanvas.drawText(text, x, y, android.graphics.Paint().apply {
        textSize = size; this.color = color; isFakeBoldText = true; isAntiAlias = true
    })
}
