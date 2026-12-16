package life.parallel

import android.provider.Settings
import androidx.compose.animation.core.*
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext

val LocalReduced = compositionLocalOf { false }

@Composable
fun motion(active: Boolean, ms: Int): State<Float> {
    val context = LocalContext.current
    val enabled = remember {
        Settings.Global.getFloat(
            context.contentResolver,
            Settings.Global.ANIMATOR_DURATION_SCALE,
            1f,
        ) > 0
    }
    if (!active || LocalReduced.current || !enabled) return remember { mutableFloatStateOf(0f) }
    return rememberInfiniteTransition(label = "scene")
        .animateFloat(0f, 1f, infiniteRepeatable(tween(ms, easing = LinearEasing)), label = "tick")
}
