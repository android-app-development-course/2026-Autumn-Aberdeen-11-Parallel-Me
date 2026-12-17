package life.parallel

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp

internal val lights = listOf("顺光", "侧光", "逆光")
private val stills = listOf(R.drawable.light_front, R.drawable.light_side, R.drawable.light_back)
private val clues = listOf("杯身正面较亮，影子向后藏在杯碟旁。", "左边受光、右边变暗，杯身的弧度更清楚。",
    "杯口有一圈亮边，投影朝向镜头。")

// Store only the selected lighting index per task. Nothing is recorded from the device camera.
internal fun Life.photoNote(job: Job): String {
    val n = photos[job.key]?.takeIf { it in lights.indices } ?: return ""
    return "取景练习 · " + lights[n] + "  " + clues[n]
}

@Composable
internal fun LightPractice(job: Job, close: () -> Unit) {
    val v = vm
    val prior = data.photos[job.key]
    var light by rememberSaveable(job.key) { mutableIntStateOf(prior ?: 0) }
    var captures by rememberSaveable(job.key) { mutableIntStateOf(if (prior == null) 0 else 7) }
    var shots by rememberSaveable(job.key) { mutableIntStateOf(0) }
    val haptic = androidx.compose.ui.platform.LocalHapticFeedback.current
    fun has(n: Int) = (captures and (1 shl n)) != 0
    Pop("三种用光", close) {
        Label("取景练习   /   " + captures.countOneBits() + "  张，共 3 张")
        Box(fill.aspectRatio(4f / 3f).clip(little).background(InkGreen)) {
            Image(painterResource(stills[light]), lights[light] + "下的杯子。" + clues[light], Modifier.fillMaxSize())
            Canvas(Modifier.matchParentSize()) {
                for (k in 1..2) {
                    val x = size.width * k / 3f
                    val y = size.height * k / 3f
                    drawLine(Color.White.copy(.37f), Offset(x, 0f), Offset(x, size.height), 1.dp.toPx())
                    drawLine(Color.White.copy(.37f), Offset(0f, y), Offset(size.width, y), 1.dp.toPx())
                }
            }
            Box(Modifier.align(Alignment.Center).size(43.dp).border(1.dp, sun, little))
            T("35 mm  ·  " + lights[light], 12, true, Cream,
                Modifier.align(Alignment.BottomStart).padding(10.dp).background(InkGreen.copy(.84f), pill)
                    .padding(horizontal = 10.dp, vertical = 5.dp))
        }
        Row(fill, Arrangement.SpaceEvenly, mid) {
            lights.forEachIndexed { n, name -> Tag(name, light == n) { light = n } }
        }
        Hint(clues[light])
        Row(fill, space, mid) {
            Box(Modifier.size(62.dp).clip(CircleShape).background(Forest)
                .semantics { contentDescription = "快门 · " + lights[light] }
                .clickable(role = Role.Button) {
                    captures = captures or (1 shl light)
                    shots++
                    haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress)
                }
                .padding(5.dp).border(2.dp, Cream, CircleShape).padding(5.dp).background(Cream, CircleShape))
            Column(Modifier.weight(1f), tinyGap) {
                T(if (has(light)) "已拍下" + lights[light] + (if (shots > 0) " · 本轮第 $shots 次" else "，可重拍")
                    else "按快门拍下" + lights[light], 15, true,
                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite })
                Hint(if (captures == 7) "点缩略图比较，保留最喜欢的一张。" else "切换光位拍齐三张。模拟取景，不访问相机。")
            }
        }
        Row(fill, tinyGap) {
            lights.forEachIndexed { n, name ->
                Column(Modifier.weight(1f).clip(little)
                    .border(2.dp, if (light == n) palette.primary else palette.outlineVariant, little)
                    .clickable { light = n }.padding(5.dp), horizontalAlignment = center) {
                    if (has(n)) Image(painterResource(stills[n]), name + "照片", fill.aspectRatio(4f / 3f).clip(little))
                    else Box(fill.aspectRatio(4f / 3f).background(palette.surfaceVariant, little),
                        contentAlignment = Alignment.Center) { T("＋", 19) }
                    T(name, 13, light == n)
                }
            }
        }
        if (captures == 7) {
            Act("选用" + lights[light] + "，带入复盘") {
                val live = v.life
                v.save(live.copy(photos = live.photos + (job.key to light)))
                v.say("已保留光位。完成推演时可编辑复盘文字。")
                close()
            }
            Link("重新拍一组") { captures = 0; light = 0; shots = 0 }
        }
        Hint("仅保存选中的光位，不会勾选真实任务。")
    }
}
