package com.myra.ai.ui

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings as AndroidSettings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.myra.ai.AiStatus
import com.myra.ai.MyraViewModel
import com.myra.ai.data.Message
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.PI
import kotlin.math.max
import kotlin.math.sin

enum class OrbState { IDLE, LISTENING, THINKING, SPEAKING }

fun openUrl(ctx: Context, url: String) {
    try {
        ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    } catch (e: Exception) {
        // no browser available
    }
}

fun openAppSettings(ctx: Context) {
    try {
        val i = Intent(AndroidSettings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + ctx.packageName))
        ctx.startActivity(i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    } catch (e: Exception) {
        // ignore
    }
}

@Composable
fun FuturisticBackground(modifier: Modifier = Modifier, content: @Composable BoxScope.() -> Unit) {
    Box(
        modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Mx.Black, Mx.Navy, Mx.Black)))
            .drawBehind {
                drawRect(
                    Brush.radialGradient(
                        listOf(Mx.Purple.copy(alpha = 0.30f), Color.Transparent),
                        center = Offset(size.width * 0.1f, size.height * 0.08f),
                        radius = size.width * 0.95f
                    )
                )
                drawRect(
                    Brush.radialGradient(
                        listOf(Mx.Cyan.copy(alpha = 0.18f), Color.Transparent),
                        center = Offset(size.width * 0.95f, size.height * 0.92f),
                        radius = size.width * 0.9f
                    )
                )
            },
        content = content
    )
}

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    corner: Dp = 20.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(corner)
    val base = modifier
        .clip(shape)
        .background(Brush.linearGradient(listOf(Color.White.copy(alpha = 0.10f), Color.White.copy(alpha = 0.03f))))
        .border(1.dp, Brush.linearGradient(listOf(Mx.Cyan.copy(alpha = 0.45f), Mx.Purple.copy(alpha = 0.25f))), shape)
    val m = if (onClick != null) base.clickable(onClick = onClick) else base
    Column(m.padding(16.dp), content = content)
}

@Composable
fun MyraChip(text: String, selected: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(50)
    val fill: Brush = if (selected) Brush.horizontalGradient(listOf(Mx.Purple, Mx.Blue))
    else Brush.horizontalGradient(listOf(Color.White.copy(alpha = 0.06f), Color.White.copy(alpha = 0.06f)))
    Box(
        Modifier
            .clip(shape)
            .background(fill)
            .border(1.dp, if (selected) Mx.Cyan.copy(alpha = 0.7f) else Color.White.copy(alpha = 0.15f), shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp)
    ) {
        Text(text, color = Mx.Ink, fontSize = 13.sp)
    }
}

@Composable
fun MyraTopBar(title: String, onBack: (() -> Unit)?, actions: @Composable RowScope.() -> Unit = {}) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (onBack != null) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Mx.Ink)
            }
        } else {
            Spacer(Modifier.width(12.dp))
        }
        Text(title, color = Mx.Ink, fontSize = 20.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
        actions()
    }
}

@Composable
fun SectionTitle(text: String) {
    Text(
        text.uppercase(Locale.ROOT),
        color = Mx.Cyan,
        fontSize = 12.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 1.5.sp,
        modifier = Modifier.padding(top = 18.dp, bottom = 8.dp)
    )
}

@Composable
fun StatusPill(status: AiStatus, label: String) {
    val (color, text) = when (status) {
        AiStatus.NOT_CONFIGURED -> Mx.Warn to "Setup needed"
        AiStatus.READY -> Mx.Good to label
        AiStatus.THINKING -> Mx.Cyan to "Thinking…"
        AiStatus.ERROR -> Mx.Bad to "AI error"
    }
    Row(
        Modifier
            .clip(RoundedCornerShape(50))
            .background(Color.White.copy(alpha = 0.07f))
            .border(1.dp, color.copy(alpha = 0.6f), RoundedCornerShape(50))
            .padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(Modifier.width(6.dp))
        Text(text, color = Mx.Ink, fontSize = 11.sp, maxLines = 1)
    }
}

@Composable
fun ErrorBanner(text: String, actionLabel: String?, onAction: (() -> Unit)?, onDismiss: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 4.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(Mx.Bad.copy(alpha = 0.14f))
            .border(1.dp, Mx.Bad.copy(alpha = 0.5f), RoundedCornerShape(14.dp))
            .padding(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text, color = Mx.Ink, fontSize = 13.sp, modifier = Modifier.weight(1f))
        if (actionLabel != null && onAction != null) {
            TextButton(onClick = onAction) { Text(actionLabel, color = Mx.Cyan, fontSize = 12.sp) }
        }
        TextButton(onClick = onDismiss) { Text("OK", color = Mx.Dim, fontSize = 12.sp) }
    }
}

@Composable
fun MyraTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    singleLine: Boolean = true,
    minLines: Int = 1,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    keyboardType: KeyboardType = KeyboardType.Text,
    trailing: @Composable (() -> Unit)? = null
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        singleLine = singleLine,
        minLines = minLines,
        visualTransformation = visualTransformation,
        trailingIcon = trailing,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedTextColor = Mx.Ink,
            unfocusedTextColor = Mx.Ink,
            focusedBorderColor = Mx.Cyan,
            unfocusedBorderColor = Color.White.copy(alpha = 0.2f),
            cursorColor = Mx.Cyan,
            focusedLabelColor = Mx.Cyan,
            unfocusedLabelColor = Mx.Dim,
            focusedContainerColor = Color.White.copy(alpha = 0.05f),
            unfocusedContainerColor = Color.White.copy(alpha = 0.04f)
        )
    )
}

@Composable
fun ConfirmDialog(title: String, text: String, confirm: String, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Mx.NavyLight,
        title = { Text(title, color = Mx.Ink) },
        text = { Text(text, color = Mx.Dim) },
        confirmButton = { TextButton(onClick = { onConfirm() }) { Text(confirm, color = Mx.Cyan) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel", color = Mx.Dim) } }
    )
}

/** Returns a lambda that checks/requests the microphone permission and then runs [onGranted]. */
@Composable
fun rememberMicLauncher(vm: MyraViewModel, onGranted: () -> Unit): () -> Unit {
    val ctx = LocalContext.current
    val currentOnGranted by rememberUpdatedState(onGranted)
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        if (ok) currentOnGranted() else vm.onMicDenied()
    }
    return remember<() -> Unit> {
        {
            if (ContextCompat.checkSelfPermission(ctx, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
                currentOnGranted()
            } else {
                launcher.launch(Manifest.permission.RECORD_AUDIO)
            }
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Animated AI orb
// ---------------------------------------------------------------------------------------------

@Composable
fun AiOrb(state: OrbState, level: Float, modifier: Modifier = Modifier.size(220.dp)) {
    val t = rememberInfiniteTransition(label = "orb")
    val phase by t.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(if (state == OrbState.THINKING) 1800 else 6000, easing = LinearEasing)),
        label = "phase"
    )
    val pulse by t.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            tween(
                when (state) {
                    OrbState.SPEAKING -> 450
                    OrbState.LISTENING -> 900
                    OrbState.THINKING -> 700
                    OrbState.IDLE -> 2600
                },
                easing = FastOutSlowInEasing
            ),
            RepeatMode.Reverse
        ),
        label = "pulse"
    )
    val lvl by animateFloatAsState(level.coerceIn(0f, 1f), tween(120), label = "level")

    Canvas(modifier) {
        val c = center
        val r = this.size.minDimension / 2f
        val amp = when (state) {
            OrbState.SPEAKING -> 0.10f
            OrbState.LISTENING -> 0.04f
            OrbState.THINKING -> 0.05f
            OrbState.IDLE -> 0.03f
        }
        val core = r * 0.50f * (1f + amp * pulse + lvl * 0.30f)

        drawCircle(
            Brush.radialGradient(
                listOf(Mx.Cyan.copy(alpha = 0.30f + 0.15f * pulse), Mx.Purple.copy(alpha = 0.16f), Color.Transparent),
                center = c,
                radius = r
            ),
            radius = r,
            center = c
        )

        val ringColors = listOf(Mx.Cyan, Mx.Purple, Mx.Blue)
        for (i in 0..2) {
            val rr = r * (0.70f + 0.12f * i)
            val dir = if (i % 2 == 0) 1f else -1f
            rotate(degrees = phase * 360f * dir * (1f + i * 0.5f) + i * 60f, pivot = c) {
                drawArc(
                    brush = Brush.sweepGradient(listOf(Color.Transparent, ringColors[i].copy(alpha = 0.9f), Color.Transparent), center = c),
                    startAngle = 0f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = Offset(c.x - rr, c.y - rr),
                    size = Size(rr * 2f, rr * 2f),
                    style = Stroke(width = 3.5f)
                )
            }
        }

        drawCircle(
            Brush.radialGradient(
                listOf(Color(0xFFD9FBFF), Mx.Cyan, Mx.Blue, Mx.Purple, Color(0xFF1E1B4B)),
                center = Offset(c.x - core * 0.3f, c.y - core * 0.3f),
                radius = core * 1.5f
            ),
            radius = core,
            center = c
        )
        drawCircle(Color.White.copy(alpha = 0.35f), radius = core * 0.16f, center = Offset(c.x - core * 0.35f, c.y - core * 0.4f))
    }
}

@Composable
fun VoiceBars(active: Boolean, level: Float, color: Color, modifier: Modifier = Modifier.height(48.dp).fillMaxWidth()) {
    val t = rememberInfiniteTransition(label = "bars")
    val ph by t.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1200, easing = LinearEasing)),
        label = "barphase"
    )
    Canvas(modifier) {
        val n = 21
        val gap = this.size.width / n
        val w = gap * 0.5f
        for (i in 0 until n) {
            val wave = (sin(ph * 2 * PI + i * 0.55).toFloat() + 1f) / 2f
            val amp = if (active) 0.15f + 0.85f * wave * (0.4f + level.coerceIn(0f, 1f) * 0.6f) else 0.08f
            val h = this.size.height * amp
            drawRoundRect(
                color = color,
                topLeft = Offset(i * gap + (gap - w) / 2f, (this.size.height - h) / 2f),
                size = Size(w, h),
                cornerRadius = CornerRadius(w / 2f, w / 2f)
            )
        }
    }
}

@Composable
fun MicFab(active: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier, fabSize: Dp = 72.dp) {
    val t = rememberInfiniteTransition(label = "mic")
    val ring by t.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1300, easing = LinearEasing)),
        label = "ring"
    )
    Box(modifier.size(fabSize * 1.6f), contentAlignment = Alignment.Center) {
        if (active) {
            Canvas(Modifier.fillMaxSize()) {
                drawCircle(
                    Mx.Cyan.copy(alpha = 0.5f * (1f - ring)),
                    radius = this.size.minDimension / 2f * (0.6f + 0.4f * ring)
                )
            }
        }
        Box(
            Modifier
                .size(fabSize)
                .clip(CircleShape)
                .background(Brush.linearGradient(listOf(Mx.Purple, Mx.Blue, Mx.Cyan)))
                .clickable(onClick = onClick),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                if (active) Icons.Filled.Stop else Icons.Filled.Mic,
                contentDescription = if (active) "Stop" else "Microphone",
                tint = Color.White,
                modifier = Modifier.size(fabSize * 0.45f)
            )
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Chat bubbles
// ---------------------------------------------------------------------------------------------

@Composable
fun MessageBubble(msg: Message, onSpeak: (String) -> Unit) {
    val isUser = msg.role == "user"
    val shape = RoundedCornerShape(
        topStart = 20.dp,
        topEnd = 20.dp,
        bottomStart = if (isUser) 20.dp else 4.dp,
        bottomEnd = if (isUser) 4.dp else 20.dp
    )
    val time = remember(msg.createdAt) { SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date(msg.createdAt)) }
    Row(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start
    ) {
        val styled = if (isUser) {
            Modifier.background(Brush.linearGradient(listOf(Mx.Purple, Mx.Blue)))
        } else {
            Modifier
                .background(Color.White.copy(alpha = 0.07f))
                .border(1.dp, Mx.Cyan.copy(alpha = 0.35f), shape)
        }
        Column(
            Modifier
                .widthIn(max = 320.dp)
                .clip(shape)
                .then(styled)
                .padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            SelectionContainer {
                Text(msg.content, color = Color.White, fontSize = 15.sp, lineHeight = 22.sp)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(time, color = Color.White.copy(alpha = 0.55f), fontSize = 10.sp)
                if (!isUser) {
                    Spacer(Modifier.width(8.dp))
                    IconButton(onClick = { onSpeak(msg.content) }, modifier = Modifier.size(28.dp)) {
                        Icon(Icons.Filled.VolumeUp, contentDescription = "Read aloud", tint = Mx.Cyan, modifier = Modifier.size(16.dp))
                    }
                }
            }
        }
    }
}

@Composable
fun TypingBubble() {
    val t = rememberInfiniteTransition(label = "typing")
    val ph by t.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1000, easing = LinearEasing)),
        label = "typingphase"
    )
    val shape = RoundedCornerShape(20.dp)
    Row(
        Modifier
            .padding(vertical = 4.dp)
            .clip(shape)
            .background(Color.White.copy(alpha = 0.07f))
            .border(1.dp, Mx.Cyan.copy(alpha = 0.35f), shape)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        for (i in 0..2) {
            val a = 0.25f + 0.75f * max(0f, sin((ph * 2 * PI) - i * 0.9).toFloat())
            Box(
                Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(Mx.Cyan.copy(alpha = a))
            )
        }
    }
}
