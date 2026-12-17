package life.parallel

import android.provider.Settings
import androidx.compose.animation.core.*
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext

val LocalReduced = compositionLocalOf { false }

@Composable
fun motion(active: Boolean, ms: Int): State<Float> {
    if (!active || LocalReduced.current) return remember { mutableFloatStateOf(0f) }
    return rememberInfiniteTransition(label = "scene")
        .animateFloat(0f, 1f, infiniteRepeatable(tween(ms, easing = LinearEasing)), label = "tick")
}

internal fun isSystemReduced(ctx: android.content.Context) =
    Settings.Global.getFloat(ctx.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) <= 0f
