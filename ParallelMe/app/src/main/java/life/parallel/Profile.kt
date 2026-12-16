package life.parallel

import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts.*
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.*
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.platform.*
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.*
import androidx.compose.ui.text.input.*
import androidx.compose.ui.text.style.*
import androidx.compose.ui.unit.*
import androidx.core.app.NotificationManagerCompat

@Composable
fun Profile() {
    val d = data
    val v = vm
    var edit by remember { mutableStateOf(false) }
    var name by remember { mutableStateOf(d.name) }
    var future by remember { mutableStateOf(false) }
    Page {
        Panel(bg = palette.surfaceVariant) {
            Row(fill, tinyGap, mid) {
                Portrait(d.look, Modifier.size(110.dp, 147.dp), animated = true)
                Column(Modifier.weight(1f), tinyGap) {
                    T(d.name, 23, true, lines = 2)
                    Label(levels[d.member])
                    Hint("${d.finished} 项完成   ${d.reviews.size} 篇复盘")
                    Link("修改昵称") { edit = true }
                }
            }
            Row(fill, space) {
                Act("捏脸造型", Modifier.weight(1f)) { v.go("face") }
                Act("时装衣橱", Modifier.weight(1f)) { v.go("closet") }
            }
        }
        Section("探索向导")
        Choices(listOf("暖暖 · 温和", "小曜 · 简洁"), d.guide) { v.save(d.copy(guide = it)) }
        Panel {
            Menu(Icons.Default.Star, "宝石与成就", "${d.gems} 颗可用") { v.go("gems") }
            Menu(Icons.Default.Create, "私密复盘", "回看每一次尝试") { v.go("reviews") }
            Menu(Icons.Default.FavoriteBorder, "会员中心") { v.go("member") }
            Menu(Icons.AutoMirrored.Filled.List, "我的订单") { v.go("orders") }
            Menu(Icons.Default.Settings, "偏好与 AI 服务") { v.go("settings") }
            Menu(Icons.Default.PlayArrow, "VR 探索 · 未来计划") { future = true }
        }
        Act("退出当前账号", light = true) { v.logout() }
    }
    if (edit)
        Pop("修改昵称", { edit = false }) {
            Field(name, "昵称") { name = it.take(14) }
            Act("保存", enabled = name.isNotBlank()) {
                v.save(d.copy(name = name.trim()))
                edit = false
            }
        }
    if (future)
        Pop("未来的沉浸体验", { future = false }) {
            Scene(13, d.look, fill.aspectRatio(16 / 9f).clip(little))
            T("未来希望让你走进自己的像素世界，亲眼看一看另一个选择。当前版本提供手机上的分幕推演。")
        }
}

@Composable
fun SettingsPage() {
    val v = vm
    val d = data
    var endpoint by remember { mutableStateOf(v.endpoint) }
    var confirm by remember { mutableStateOf("") }
    val ctx = LocalContext.current
    val ask =
        rememberLauncherForActivityResult(RequestPermission()) { ok ->
            v.remind = ok
            v.prefs(updateAlarm = true)
            if (!ok) v.say("提醒未启用，请检查通知权限")
        }
    val output =
        rememberLauncherForActivityResult(CreateDocument("application/json")) { uri ->
            if (uri != null)
                runCatching {
                        checkNotNull(ctx.contentResolver.openOutputStream(uri))
                            .bufferedWriter()
                            .use { it.write(json.toJson(d)) }
                    }
                    .onSuccess { v.say("本机数据已导出") }
                    .onFailure { v.say("导出失败，请检查可用空间") }
        }
    Page {
        Head("PREFERENCES", "偏好设置", v.user + "  /  仅限本机")
        Section("外观与提醒")
        Choices(listOf("跟随系统", "明亮", "深色"), v.mode) {
            v.mode = it
            v.prefs()
        }
        CheckLine("减少动态效果", v.reduced) {
            v.reduced = it
            v.prefs()
        }
        CheckLine("朗读向导回复（需系统语音包）", v.speak) {
            v.speak = it
            v.prefs()
        }
        CheckLine("早上九点左右提醒今日任务", v.remind) { enabled ->
            if (enabled && Build.VERSION.SDK_INT >= 33)
                ask.launch("android.permission.POST_NOTIFICATIONS")
            else if (enabled && !NotificationManagerCompat.from(ctx).areNotificationsEnabled()) {
                runCatching {
                    ctx.startActivity(
                        Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                            .putExtra(Settings.EXTRA_APP_PACKAGE, ctx.packageName)
                    )
                }
            } else {
                v.remind = enabled
                v.prefs(updateAlarm = true)
            }
        }
        Panel {
            Section("AI 向导")
            Label(if (v.endpoint == "") "当前使用本地规则" else "已配置在线服务 · 失败自动回退")
            Hint("连接你自己控制的模型代理后，会向该服务发送最近 10 条对话与探索条件。服务地址为本机各账号共用，请勿填写 API 密钥。留空仅使用本地规则。")
            Field(endpoint, "HTTPS 代理完整地址") { endpoint = it }
            Link("填入 Android 模拟器地址") { endpoint = "http://10.0.2.2:8787/guide" }
            Link("填入 USB 调试转发地址") { endpoint = "http://127.0.0.1:8787/guide" }
            Act("保存服务设置") {
                val url = endpoint.trim()
                if (url.isEmpty() || Network.allowed(url)) {
                    v.endpoint = url
                    v.prefs()
                    v.say("服务设置已保存")
                } else v.say("请使用 HTTPS 或本机调试地址")
            }
            Link("关闭在线服务") {
                endpoint = ""
                v.endpoint = ""
                v.prefs()
                v.say("已切换到本地向导")
            }
        }
        Panel {
            Section("本机数据")
            Hint("导出包含聊天、复盘、手记和预约，图片仅保留本地文件名。请妥善保存。")
            Link("导出我的探索记录") { output.launch("Parallel-Me-" + today() + ".json") }
            if (v.user == DEMO) Link("重置演示进度") { confirm = "重置" }
            Link("删除本地账号与记录") { confirm = "删除" }
        }
        Hint("Parallel Me   /   v1.0.0\n移动智能应用开发 · 第十一组")
    }
    if (confirm != "")
        Pop("确认$confirm？", { confirm = "" }) {
            T("当前账号的进度会被清除，操作无法撤回。其他账号不受影响。")
            Act("确认$confirm") {
                if (confirm == "删除") v.logout(true)
                else {
                    v.save(sample())
                    confirm = ""
                    v.go("world")
                }
            }
        }
}
