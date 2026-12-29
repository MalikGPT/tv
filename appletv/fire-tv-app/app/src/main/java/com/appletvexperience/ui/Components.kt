package com.appletvexperience.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Focusable card: scales up, glows and gets an accent ring when focused. Works with D-pad + Select; long-press Select = onLongClick. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun FocusCard(
    modifier: Modifier = Modifier, shape: RoundedCornerShape = RoundedCornerShape(20.dp), focusScale: Float = 0.12f,
    onLongClick: (() -> Unit)? = null, onClick: () -> Unit, content: @Composable BoxScope.(focused: Boolean) -> Unit,
) {
    val pal = LocalPalette.current; val k = LocalIntensity.current
    var focused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(if (focused) 1f + focusScale * (0.35f + 0.65f * k) else 1f, tween(if (k <= 0.05f) 0 else 160), label = "focusScale")
    Box(
        modifier
            .onFocusChanged { focused = it.isFocused }
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .shadow(if (focused) 18.dp else 3.dp, shape, ambientColor = pal.accent, spotColor = pal.accent)
            .clip(shape)
            .background(if (focused) pal.glassStrong else pal.glass)
            .border(if (focused) 3.dp else 1.dp, if (focused) pal.accent else pal.border, shape)
            .combinedClickable(onClick = onClick, onLongClick = onLongClick),
    ) { content(focused) }
}

@Composable
fun GlassButton(text: String, modifier: Modifier = Modifier, primary: Boolean = false, onClick: () -> Unit) {
    val pal = LocalPalette.current
    FocusCard(modifier.defaultMinSize(minHeight = 52.dp), RoundedCornerShape(16.dp), 0.06f, onClick = onClick) { f ->
        Box(Modifier.background(if (primary) pal.accent.copy(alpha = if (f) 1f else 0.85f) else Color.Transparent).padding(horizontal = 22.dp, vertical = 14.dp), contentAlignment = Alignment.Center) {
            Text(text, color = if (primary) Color.White else pal.text, fontSize = 18.sp, fontWeight = FontWeight.Medium)
        }
    }
}

@Composable
fun Panel(modifier: Modifier = Modifier, padding: Dp = 24.dp, content: @Composable ColumnScope.() -> Unit) {
    val pal = LocalPalette.current
    Column(modifier.clip(RoundedCornerShape(28.dp)).background(pal.glass).border(1.dp, pal.border, RoundedCornerShape(28.dp)).padding(padding), content = content)
}

@Composable fun Title(text: String) { Text(text, color = LocalPalette.current.text, fontSize = 38.sp, fontWeight = FontWeight.Bold) }
@Composable fun Body(text: String, dim: Boolean = false, size: Int = 18) { val p = LocalPalette.current; Text(text, color = if (dim) p.textDim else p.text, fontSize = size.sp) }

/** A row with a label, value and -/+ buttons, for sliders that must work with a D-pad. */
@Composable
fun Stepper(label: String, value: String, onMinus: () -> Unit, onPlus: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) { Body(label); Body(value, dim = true, size = 15) }
        GlassButton("−", onClick = onMinus); Spacer(Modifier.width(12.dp)); GlassButton("+", onClick = onPlus)
    }
}

@Composable
fun ToggleRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit, hint: String? = null) {
    val pal = LocalPalette.current
    FocusCard(Modifier.fillMaxWidth(), RoundedCornerShape(16.dp), 0.03f, onClick = { onChange(!checked) }) {
        Row(Modifier.padding(horizontal = 20.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) { Body(label); if (hint != null) Body(hint, dim = true, size = 14) }
            Box(Modifier.size(width = 56.dp, height = 30.dp).clip(RoundedCornerShape(15.dp)).background(if (checked) pal.accent else pal.border)) {
                Box(Modifier.padding(3.dp).size(24.dp).align(if (checked) Alignment.CenterEnd else Alignment.CenterStart).clip(RoundedCornerShape(12.dp)).background(Color.White))
            }
        }
    }
}
