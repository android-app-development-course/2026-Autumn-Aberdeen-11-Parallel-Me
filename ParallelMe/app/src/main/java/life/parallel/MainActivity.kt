package life.parallel

import android.os.Bundle
import android.speech.tts.TextToSpeech
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts.*
import androidx.activity.viewModels
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.*
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.*
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.*
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.*
import androidx.compose.ui.text.input.*
import androidx.compose.ui.text.style.*
import androidx.compose.ui.unit.*
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import java.util.Locale
import kotlinx.coroutines.delay

val compactWidth
    @Composable
    get() =
        with(LocalDensity.current) { LocalWindowInfo.current.containerSize.width.toDp() < 370.dp }
val compactHeight
    @Composable
    get() =
        with(LocalDensity.current) { LocalWindowInfo.current.containerSize.height.toDp() < 700.dp }
val Cream = Color(0xFFF8F5ED)
val Forest = Color(0xFF234C3C)
val InkGreen = Color(0xFF203D32)
val Terra = Color(0xFFB54F30)
val Sage = Color(0xFFE3ECD9)
val Peach = Color(0xFFF8DEBE)
val creamPaper = Color(0xFFFFFEFA)
val sun = Color(0xFFFFCA65)
val colorDay =
    lightColorScheme(
        primary = Terra,
        onPrimary = Color.White,
        secondary = Forest,
        onBackground = InkGreen,
        background = Cream,
        surface = creamPaper,
        onSurface = InkGreen,
        surfaceVariant = Sage,
        onSurfaceVariant = Color(0xff596b60),
        outlineVariant = Color(0xFFE2E2D5),
        outline = Color(0xff81948a),
    )
val colorNight =
    darkColorScheme(
        primary = Color(0xffffaf88),
        onPrimary = Color(0xff572a1c),
        background = Color(0xff14241f),
        surface = Color(0xff20342c),
        onBackground = Cream,
        onSurface = Cream,
        surfaceVariant = Color(0xff30493d),
        onSurfaceVariant = Color(0xffb3c8bb),
        outlineVariant = Color(0xff3a564a),
    )
val palette
    @Composable get() = MaterialTheme.colorScheme
val LocalGame = staticCompositionLocalOf<World> { error("World unavailable") }
val vm
    @Composable get() = LocalGame.current
val data
    @Composable get() = vm.life
val round = RoundedCornerShape(23.dp)
val little = RoundedCornerShape(15.dp)
val pill = RoundedCornerShape(50)
val fill = Modifier.fillMaxWidth()
val space = Arrangement.spacedBy(12.dp)
val mid = Alignment.CenterVertically
val titleWeight = FontWeight.Bold
val tinyGap = Arrangement.spacedBy(7.dp)
val center = Alignment.CenterHorizontally
val lang = Locale.SIMPLIFIED_CHINESE

class MainActivity : ComponentActivity() {
    val world by viewModels<World>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val v = world
            val dark =
                when (v.mode) {
                    0 -> isSystemInDarkTheme()
                    1 -> false
                    else -> true
                }
            LaunchedEffect(dark) {
                val style = if (dark) SystemBarStyle.dark(0) else SystemBarStyle.light(0, 0)
                enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
            }
            MaterialTheme(colorScheme = if (dark) colorNight else colorDay) {
                CompositionLocalProvider(LocalGame provides v, LocalReduced provides v.reduced) {
                    Shell()
                }
            }
        }
    }
}

@Composable
fun Shell() {
    val v = vm
    var splash by remember { mutableStateOf(true) }
    LaunchedEffect(Unit) {
        delay(if (v.reduced) 100 else 920)
        splash = false
    }
    var speech by remember { mutableStateOf<TextToSpeech?>(null) }
    DisposableEffect(v.speak) {
        var reader: TextToSpeech? = null
        if (v.speak)
            reader =
                TextToSpeech(v.app) {
                    if (it == TextToSpeech.SUCCESS) {
                        reader?.language = lang
                        speech = reader
                    }
                }
        onDispose {
            reader?.shutdown()
            speech = null
        }
    }
    LaunchedEffect(v.speaking, speech) {
        if (v.speaking.isNotBlank() && speech != null) {
            speech?.speak(v.speaking, TextToSpeech.QUEUE_FLUSH, null, "reply")
            v.speaking = ""
        }
    }
    Box(
        Modifier.fillMaxSize().background(palette.background).safeDrawingPadding().imePadding(),
        contentAlignment = Alignment.TopCenter,
    ) {
        val r = v.route
        if (splash || !v.ready) Welcome()
        else if (v.user.isBlank()) Login()
        else {
            BackHandler(r != "world") {
                if (r == "face" && !v.life.created) v.logout() else v.back()
            }
            Column(Modifier.widthIn(max = 660.dp).fillMaxSize()) {
                Header()
                Box(Modifier.weight(1f)) {
                    key(r) {
                        var shown by remember { mutableStateOf(false) }
                        LaunchedEffect(Unit) { shown = true }
                        val opacity by
                            animateFloatAsState(
                                if (shown || v.reduced) 1f else .6f,
                                tween(200),
                                label = "enter",
                            )
                        Column(
                            Modifier.fillMaxSize().graphicsLayer {
                                alpha = opacity
                                translationY = (1 - opacity) * 40
                            }
                        ) {
                            when (r) {
                                "world" -> Home()
                                "face",
                                "closet" -> Studio(r == "closet")
                                "gems" -> Gems()
                                "chat" -> Chat()
                                "draft" -> Draft()
                                "plan" -> Plan()
                                "story" -> Story()
                                "plaza" -> Square()
                                "post" -> Article()
                                "compose" -> WritePost()
                                "journey" -> Journey()
                                "hosts" -> Hosts()
                                "host" -> Person()
                                "contact" -> Talk()
                                "book" -> Book()
                                "visit" -> VisitDetails()
                                "reviews" -> Reviews()
                                "journal" -> WriteReview()
                                "profile" -> Profile()
                                "settings" -> SettingsPage()
                                "member" -> Member()
                                "orders" -> Orders()
                            }
                        }
                    }
                }
                if (r in tabs) Bottom()
            }
        }
        LaunchedEffect(v.stamp) {
            delay(2550)
            v.notice = ""
        }
        AnimatedVisibility(
            v.notice.isNotEmpty(),
            Modifier.align(Alignment.TopCenter).padding(horizontal = 16.dp, vertical = 9.dp),
        ) {
            Row(Modifier.clip(pill).background(Forest).padding(16.dp, 12.dp), tinyGap, mid) {
                if ("宝石" in v.notice) Gem()
                T(v.notice, 14, true, Color.White)
            }
        }
    }
}

@Composable
fun T(
    text: String,
    n: Int = 15,
    b: Boolean = false,
    color: Color = palette.onSurface,
    modifier: Modifier = Modifier,
    lines: Int = Int.MAX_VALUE,
    align: TextAlign? = null,
) {
    Text(
        text,
        modifier,
        color = color,
        fontSize = n.sp,
        lineHeight = (n * 1.43).sp,
        fontWeight = if (b) titleWeight else FontWeight.Normal,
        maxLines = lines,
        overflow = TextOverflow.Ellipsis,
        textAlign = align,
    )
}

@Composable
fun Hint(s: String, modifier: Modifier = Modifier) =
    T(s, 13, false, palette.onSurfaceVariant, modifier)

@Composable fun Label(s: String) = T(s, 12, true, palette.primary)

@Composable
fun Section(s: String, action: String = "", onClick: () -> Unit = {}) {
    Row(fill, Arrangement.SpaceBetween, mid) {
        T(s, 19, true, modifier = Modifier.weight(1f))
        if (action != "") Link(action, onClick)
    }
}

@Composable
fun Head(tag: String, title: String, sub: String = "") {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Label(tag)
        T(title, if (compactWidth) 22 else 26, true)
        if (sub != "") Hint(sub)
    }
}

@Composable
fun Page(body: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier.fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(start = 19.dp, end = 19.dp, top = 10.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        content = body,
    )
}

@Composable
fun Panel(
    modifier: Modifier = Modifier,
    bg: Color = palette.surface,
    click: (() -> Unit)? = null,
    body: @Composable ColumnScope.() -> Unit,
) {
    val m =
        modifier
            .fillMaxWidth()
            .clip(round)
            .background(bg)
            .then(
                if (bg == palette.surface) Modifier.border(1.dp, palette.outlineVariant, round)
                else Modifier
            )
    Column(
        (if (click == null) m else m.clickable(onClick = click)).padding(17.dp),
        tinyGap,
        content = body,
    )
}

@Composable
fun Act(
    text: String,
    modifier: Modifier = Modifier,
    light: Boolean = false,
    enabled: Boolean = true,
    action: () -> Unit,
) {
    Button(
        action,
        modifier.fillMaxWidth().heightIn(min = 50.dp),
        enabled,
        shape = little,
        colors =
            ButtonDefaults.buttonColors(
                containerColor = if (light) palette.surfaceVariant else palette.primary,
                contentColor = if (light) palette.onSurface else palette.onPrimary,
            ),
        contentPadding = PaddingValues(12.dp, 11.dp),
    ) {
        Text(text, fontSize = 15.sp, fontWeight = titleWeight, textAlign = TextAlign.Center)
    }
}

@Composable
fun Link(s: String, f: () -> Unit) {
    TextButton(
        onClick = f,
        contentPadding = PaddingValues(6.dp, 5.dp),
        modifier = Modifier.heightIn(min = 40.dp),
    ) {
        Text(s, color = palette.primary, fontWeight = titleWeight, fontSize = 14.sp)
    }
}

@Composable
fun Glyph(icon: ImageVector, label: String, action: () -> Unit) {
    IconButton(action) { Icon(icon, label, tint = palette.onSurface) }
}

@Composable
fun Tag(text: String, yes: Boolean = false, action: () -> Unit) {
    val bg = if (yes) palette.primary else palette.surface
    T(
        text,
        13,
        true,
        if (yes) palette.onPrimary else palette.onSurface,
        Modifier.clip(pill)
            .background(bg)
            .border(1.dp, if (yes) bg else palette.outlineVariant, pill)
            .clickable(onClick = action)
            .padding(15.dp, 11.dp),
    )
}

@Composable
fun Choices(items: List<String>, selected: Int, select: (Int) -> Unit) {
    val scroll = rememberScrollState()
    LaunchedEffect(selected) { if (selected == 0) scroll.scrollTo(0) }
    Row(fill.horizontalScroll(scroll), tinyGap, mid) {
        items.forEachIndexed { i, x -> Tag(x, selected == i) { select(i) } }
    }
}

@Composable
fun Field(
    s: String,
    name: String,
    modifier: Modifier = Modifier,
    multi: Boolean = false,
    number: Boolean = false,
    pass: Boolean = false,
    send: (() -> Unit)? = null,
    change: (String) -> Unit,
) {
    var show by remember { mutableStateOf(false) }
    OutlinedTextField(
        s,
        { change(it.take(if (multi) 2500 else 600)) },
        modifier.fillMaxWidth(),
        singleLine = !multi,
        minLines = if (multi) 3 else 1,
        shape = little,
        label = { Text(name, fontSize = 13.sp, maxLines = 1) },
        textStyle = LocalTextStyle.current.copy(fontSize = 16.sp),
        visualTransformation =
            if (pass && !show) PasswordVisualTransformation() else VisualTransformation.None,
        trailingIcon =
            if (pass) {
                { Link(if (show) "隐藏" else "显示") { show = !show } }
            } else null,
        keyboardOptions =
            KeyboardOptions(
                keyboardType =
                    when {
                        pass -> KeyboardType.Password
                        number -> KeyboardType.Decimal
                        else -> KeyboardType.Text
                    },
                imeAction =
                    if (send != null) ImeAction.Send
                    else if (multi) ImeAction.Default else ImeAction.Done,
            ),
        keyboardActions = KeyboardActions(onSend = { send?.invoke() }),
    )
}

@Composable
fun CheckLine(text: String, value: Boolean, change: (Boolean) -> Unit) {
    Row(fill.clickable { change(!value) }, verticalAlignment = mid) {
        Checkbox(value, change)
        T(text, 14, modifier = Modifier.weight(1f))
    }
}

@Composable
fun Pop(title: String, close: () -> Unit, body: @Composable ColumnScope.() -> Unit) {
    Dialog(close, DialogProperties(usePlatformDefaultWidth = false)) {
        Column(
            Modifier.widthIn(max = 480.dp)
                .fillMaxWidth()
                .padding(16.dp)
                .clip(round)
                .background(palette.surface)
                .verticalScroll(rememberScrollState())
                .padding(18.dp),
            space,
        ) {
            Row(fill, Arrangement.SpaceBetween, mid) {
                T(title, 20, true, modifier = Modifier.weight(1f))
                Glyph(Icons.Default.Close, "关闭", close)
            }
            body()
        }
    }
}

@Composable
fun Menu(icon: ImageVector, s: String, sub: String = "", click: () -> Unit) {
    Row(fill.clip(little).clickable(onClick = click).padding(vertical = 8.dp), space, mid) {
        Box(
            Modifier.size(41.dp).background(palette.surfaceVariant, CircleShape),
            Alignment.Center,
        ) {
            Icon(icon, null, tint = palette.onSurface, modifier = Modifier.size(21.dp))
        }
        Column(Modifier.weight(1f)) {
            T(s, 15, true)
            if (sub != "") Hint(sub)
        }
        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = palette.onSurfaceVariant)
    }
}

@Composable
fun Gem() {
    Canvas(Modifier.size(19.dp)) {
        val c = drawContext.canvas.nativeCanvas
        c.save()
        c.scale(size.width / 20, size.height / 20)
        Ink(c).apply {
            path("M1 8L5 3H15L19 8L10 18Z", 0xff208865.toInt())
            path("M1 8H19L15 3H5Z", 0xff4bc694.toInt())
            path("M6 8L10 3L14 8Z", 0xffbcffcd.toInt())
            path("M6 8H14L10 17Z", 0xff62ce9b.toInt())
        }
        c.restore()
    }
}

@Composable
fun Logo(modifier: Modifier) {
    Icon(
        androidx.compose.ui.res.painterResource(R.drawable.portal),
        "平行人生",
        modifier.clip(RoundedCornerShape(28)),
        tint = Color.Unspecified,
    )
}

@Composable
fun Header() {
    val v = vm
    val d = data
    Row(
        fill.padding(horizontal = if (compactWidth) 9.dp else 15.dp, vertical = 8.dp),
        Arrangement.spacedBy(if (compactWidth) 6.dp else 9.dp),
        mid,
    ) {
        if (v.route in tabs) Logo(Modifier.size(33.dp))
        else
            Glyph(Icons.AutoMirrored.Filled.ArrowBack, "返回") {
                if (!d.created) v.logout() else v.back()
            }
        Text(
            "Parallel Me",
            Modifier.weight(1f),
            fontFamily = FontFamily.Serif,
            fontWeight = titleWeight,
            color = palette.onSurface,
            fontSize = if (compactWidth) 16.sp else 21.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Row(
            Modifier.clip(pill)
                .background(palette.surfaceVariant)
                .clickable { if (d.created) v.go("gems") }
                .padding(11.dp, 7.dp),
            tinyGap,
            mid,
        ) {
            Gem()
            T("${d.gems}", 14, true)
        }
        Portrait(
            d.look,
            Modifier.size(39.dp).clip(CircleShape).background(Peach).clickable {
                if (d.created) v.go("profile")
            },
            true,
        )
    }
}

@Composable
fun Bottom() {
    val v = vm
    val icons =
        listOf(
            Icons.Default.Home,
            Icons.Default.DateRange,
            Icons.Default.FavoriteBorder,
            Icons.Default.Place,
            Icons.Default.Person,
        )
    val names = listOf("世界", "计划", "广场", "旅程", "我的")
    HorizontalDivider(color = palette.outlineVariant)
    Row(fill.background(palette.surface).padding(vertical = 7.dp), Arrangement.SpaceEvenly) {
        tabs.forEachIndexed { i, k ->
            val yes = k == v.route
            val tint = if (yes) palette.primary else palette.onSurfaceVariant
            Column(
                Modifier.weight(1f).clip(little).clickable { v.go(k) },
                horizontalAlignment = center,
            ) {
                Box(
                    Modifier.size(53.dp, 32.dp)
                        .background(if (yes) tint.copy(.12f) else Color.Transparent, pill),
                    Alignment.Center,
                ) {
                    Icon(icons[i], null, tint = tint, modifier = Modifier.size(23.dp))
                }
                T(names[i], 12, yes, tint)
            }
        }
    }
}

@Composable
fun Welcome() {
    val t = motion(true, 1250)
    Column(
        Modifier.fillMaxSize().background(Forest),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = center,
    ) {
        Box(Modifier.size(215.dp, 172.dp), contentAlignment = Alignment.Center) {
            val arch = RoundedCornerShape(60.dp, 60.dp, 7.dp, 7.dp)
            Box(
                Modifier.offset(x = (-25).dp)
                    .graphicsLayer { translationX = -t.value * 55 }
                    .size(108.dp, 159.dp)
                    .background(Peach, arch)
            )
            Box(
                Modifier.offset(x = 25.dp, y = 10.dp)
                    .graphicsLayer { translationX = t.value * 55 }
                    .size(108.dp, 145.dp)
                    .clip(arch)
            ) {
                Scene(6, Look(), Modifier.fillMaxSize())
            }
        }
        Spacer(Modifier.height(24.dp))
        Text(
            "Parallel Me",
            color = Cream,
            fontFamily = FontFamily.Serif,
            fontSize = 34.sp,
            fontWeight = titleWeight,
        )
        T("平 行 人 生 实 验 室", 14, true, Peach)
    }
}

@Composable
fun Login() {
    val v = vm
    var create by remember { mutableStateOf(false) }
    var name by remember { mutableStateOf("") }
    var pass by remember { mutableStateOf("") }
    Column(
        Modifier.widthIn(max = 560.dp)
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        space,
    ) {
        Box(fill.heightIn(min = 232.dp).clip(round).background(Forest)) {
            Column(Modifier.fillMaxWidth(.65f).padding(start = 18.dp, top = 21.dp), space) {
                Text(
                    "Parallel Me",
                    fontSize = 23.sp,
                    fontFamily = FontFamily.Serif,
                    color = Cream,
                    fontWeight = titleWeight,
                )
                T("为另一种人生，\n留一点时间。", if (compactWidth) 18 else 22, true, Cream)
                T("LIFE   /   LAB", 11, true, sun)
            }
            Box(
                Modifier.align(Alignment.BottomEnd)
                    .padding(end = 10.dp)
                    .fillMaxWidth(.39f)
                    .height(169.dp)
                    .background(Peach, RoundedCornerShape(76.dp, 76.dp, 0.dp, 0.dp))
            ) {
                Portrait(
                    Look(hair = 1, extra = 2),
                    Modifier.fillMaxSize().offset(y = 8.dp),
                    animated = true,
                )
            }
        }
        Head("平行人生实验室", if (create) "创建你的本地账号" else "欢迎来到平行世界")
        Field(name, "账号") { name = it.take(20) }
        Field(pass, "密码 · 至少 6 位", pass = true) { pass = it.take(128) }
        Act(if (v.busy) "正在打开…" else if (create) "创建账号" else "登录", enabled = !v.busy) {
            v.auth(name, pass, create)
        }
        Row(fill, Arrangement.SpaceBetween, mid) {
            Link(if (create) "用已有账号登录" else "创建账号") { create = !create }
            Link("使用演示账号") { v.auth("", "", demo = true) }
        }
        Hint("账号和探索记录保存在这台设备。演示账号共用一份示例进度，试用时请使用昵称和测试资料。")
    }
}
