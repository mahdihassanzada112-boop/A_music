package com.amusic.features.vault

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.amusic.core.common.LockType
import com.amusic.core.common.VaultCode

/**
 * One way of typing the secret. [onSecret] is called with the PIN, or with the encoded pattern,
 * only when it is long enough to be a valid one.
 */
@Composable
fun LockInput(type: LockType, enabled: Boolean, onSecret: (String) -> Unit) {
    when (type) {
        LockType.PIN -> PinInput(enabled, onSecret)
        LockType.PATTERN -> PatternInput(enabled, onSecret)
    }
}

@Composable
private fun PinInput(enabled: Boolean, onSecret: (String) -> Unit) {
    var pin by remember { mutableStateOf("") }
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(Modifier.height(24.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            repeat(pin.length) {
                Box(Modifier.size(14.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary))
            }
        }
        val rows = listOf("123", "456", "789")
        rows.forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                row.forEach { d -> Key(d.toString(), enabled && pin.length < VaultCode.MAX_PIN) { pin += d } }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Key("⌫", enabled && pin.isNotEmpty(), "pin_back") { pin = pin.dropLast(1) }
            Key("0", enabled && pin.length < VaultCode.MAX_PIN) { pin += "0" }
            Key("OK", enabled && VaultCode.validPin(pin), "pin_ok") {
                val entered = pin
                pin = ""
                onSecret(entered)
            }
        }
    }
}

@Composable
private fun Key(label: String, enabled: Boolean, tag: String = "pin_$label", onClick: () -> Unit) {
    OutlinedButton(onClick, Modifier.size(72.dp).testTag(tag), enabled = enabled, shape = CircleShape) {
        Text(label, style = MaterialTheme.typography.titleLarge)
    }
}

@Composable
private fun PatternInput(enabled: Boolean, onSecret: (String) -> Unit) {
    val dots = remember { mutableStateListOf<Int>() }
    var finger by remember { mutableStateOf<Offset?>(null) }
    var tooShort by remember { mutableStateOf(false) }
    val dotColor = MaterialTheme.colorScheme.onSurfaceVariant
    val lineColor = MaterialTheme.colorScheme.primary
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Canvas(
            Modifier.widthIn(max = 300.dp).fillMaxWidth().aspectRatio(1f).testTag("pattern_pad")
                .pointerInput(enabled) {
                    if (!enabled) return@pointerInput
                    val cell = size.width / 3f
                    fun hit(p: Offset): Int? {
                        for (i in 0..8) {
                            val c = Offset((i % 3 + 0.5f) * cell, (i / 3 + 0.5f) * cell)
                            if ((p - c).getDistance() < cell * 0.32f) return i
                        }
                        return null
                    }
                    detectDragGestures(
                        onDragStart = { p ->
                            dots.clear()
                            tooShort = false
                            finger = p
                            hit(p)?.let { dots.add(it) }
                        },
                        onDrag = { change, _ ->
                            finger = change.position
                            hit(change.position)?.let { if (it !in dots) dots.add(it) }
                        },
                        onDragEnd = {
                            finger = null
                            val entered = dots.toList()
                            dots.clear()
                            if (VaultCode.validPattern(entered)) onSecret(VaultCode.encodePattern(entered)) else tooShort = true
                        },
                        onDragCancel = { finger = null; dots.clear() },
                    )
                },
        ) {
            val cell = size.width / 3f
            fun center(i: Int) = Offset((i % 3 + 0.5f) * cell, (i / 3 + 0.5f) * cell)
            for (k in 1 until dots.size) {
                drawLine(lineColor, center(dots[k - 1]), center(dots[k]), 8.dp.toPx(), StrokeCap.Round)
            }
            val tail = finger
            if (dots.isNotEmpty() && tail != null) {
                drawLine(lineColor, center(dots.last()), tail, 8.dp.toPx(), StrokeCap.Round)
            }
            for (i in 0..8) {
                val on = i in dots
                drawCircle(if (on) lineColor else dotColor, if (on) 16.dp.toPx() else 10.dp.toPx(), center(i))
                if (!on) drawCircle(dotColor, 22.dp.toPx(), center(i), style = Stroke(1.5.dp.toPx()))
            }
        }
        if (tooShort) {
            Spacer(Modifier.height(8.dp))
            Text(stringResource(R.string.vault_pattern_short), color = MaterialTheme.colorScheme.error)
        }
    }
}
