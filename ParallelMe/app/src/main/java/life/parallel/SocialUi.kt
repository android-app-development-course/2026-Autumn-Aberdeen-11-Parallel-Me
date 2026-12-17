package life.parallel

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.viewModelScope
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Scoped to one account and screen. The persistent snapshot is always read again before a write. */
internal class SquareSession(private val world: World) {
    private val login = world.user
    var book by mutableStateOf(SocialBook())
        private set
    var me by mutableStateOf("")
        private set
    var busy by mutableStateOf(false)
        private set
    var error by mutableStateOf("")
        private set
    var peer by mutableStateOf<String?>(null)
    var inbox by mutableStateOf(false)
    val ready get() = me.isNotEmpty() && !busy

    fun load() = change { this }

    fun change(
        done: () -> Unit = {},
        update: SocialBook.(String) -> SocialBook,
    ) {
        if (busy || login.isBlank() || world.user != login) return
        busy = true
        error = ""
        val life = world.life
        val currentId = me
        world.viewModelScope.launch {
            try {
                val (id, snapshot) = withContext(Dispatchers.IO) {
                    val next = LocalSquare.change(world.app) { before ->
                        // Never recreate a deleted account from a delayed send.
                        if (currentId.isNotBlank()) check(before.ids[login] == currentId)
                        val known = before.identify(login, life.name, life.look)
                        known.update(known.ids.getValue(login))
                    }
                    val mine = next.ids.getValue(login)
                    mine to next.visibleTo(mine)
                }
                if (world.user == login) {
                    me = id
                    book = snapshot
                    done()
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                error = "操作未保存。请刷新广场，检查可用空间或联系权限。"
            } finally {
                busy = false
            }
        }
    }

    fun open(id: String) {
        peer = id
        val incoming = Direction(id, me)
        if (book.letters.any { !it.read && it.route == incoming })
            change { markRead(incoming) }
    }
}

@Composable
internal fun rememberSquare(): SquareSession {
    val v = vm
    val session = remember(v.user, v.route) { SquareSession(v) }
    LaunchedEffect(session) { session.load() }
    return session
}

@Composable
internal fun SquareStatus(s: SquareSession) {
    if (s.error.isNotBlank()) {
        Hint(s.error)
        Link("刷新广场") { s.load() }
    } else if (s.busy) LinearProgressIndicator(modifier = fill)
}

@Composable
internal fun SquareOverlay(s: SquareSession) {
    val peer = s.peer
    if (!s.inbox && peer == null) return
    fun close() {
        if (peer != null) s.peer = null else s.inbox = false
    }
    Dialog(onDismissRequest = ::close, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Column(
            Modifier.widthIn(max = 540.dp).fillMaxWidth().fillMaxHeight(.93f)
                .imePadding().padding(10.dp).clip(round).background(palette.background).padding(16.dp),
            space,
        ) {
            val person = s.book.people[peer]
            Row(fill, space, mid) {
                if (person != null)
                    Portrait(person.look, Modifier.size(50.dp).background(Peach, CircleShape), true)
                Column(Modifier.weight(1f)) {
                    T(person?.alias ?: "消息与关注", 20, true)
                    Hint("同一设备的本机账号 · 不联网")
                }
                Glyph(Icons.Default.Close, "关闭消息", ::close)
            }
            SquareStatus(s)
            if (peer == null) Inbox(s)
            else if (person != null) key(peer) { Conversation(s, person) }
            else Hint("对方账号不可用")
        }
    }
}

@Composable
private fun ColumnScope.Inbox(s: SquareSession) {
    val book = s.book
    val me = s.me
    var tab by remember { mutableIntStateOf(0) }
    Choices(listOf("会话", "我关注的", "关注我的", "黑名单"), tab) { tab = it }
    val users = book.people.values.filter { p ->
        val pair = Direction(me, p.id)
        p.id != me && when (tab) {
            1 -> pair in book.following
            2 -> pair.reverse() in book.following
            3 -> pair in book.blocked
            else -> !book.blocked(pair) && book.letters.any { it.route.involves(p.id) }
        }
    }.sortedByDescending { p -> book.letters.lastOrNull { it.route.involves(p.id) }?.sent ?: 0L }
    if (users.isEmpty()) {
        Panel(bg = palette.surfaceVariant) {
            T(listOf("还没有会话", "还没关注任何人", "还没有关注者", "黑名单为空")[tab], 17, true)
            Hint(if (tab == 3) "拉黑会隐藏彼此的分享并禁止双向私信。"
                else "另一位同学在这台设备上登录并主动分享后，点手记头像就能打招呼。示例角色不会收信。")
        }
    }
    LazyColumn(Modifier.weight(1f), verticalArrangement = space) {
        items(users, key = { it.id }) { p ->
            val last = book.letters.lastOrNull { it.route.involves(p.id) }
            val count = book.letters.count { !it.read && it.route.from == p.id }
            Panel(click = { s.open(p.id) }) {
                Row(fill, space, mid) {
                    Portrait(p.look, Modifier.size(48.dp).background(Peach, CircleShape), true)
                    Column(Modifier.weight(1f)) {
                        T(p.alias, 16, true)
                        T(if (tab == 3) "管理拉黑与举报" else last?.body ?: "去打招呼",
                            14, color = palette.onSurfaceVariant, lines = 1)
                    }
                    if (count > 0) Label("$count 未读")
                }
            }
        }
    }
}

@Composable
private fun ColumnScope.Conversation(s: SquareSession, peer: SquareMember) {
    val me = s.me
    val book = s.book
    val pair = Direction(me, peer.id)
    val mine = pair in book.blocked
    val hidden = book.blocked(pair)
    var report by remember { mutableStateOf(false) }
    var confirm by remember { mutableStateOf(false) }
    var draft by remember { mutableStateOf("") }
    val clock by produceState(System.currentTimeMillis()) {
        while (true) {
            delay(15000)
            value = System.currentTimeMillis()
        }
    }
    val access = book.contact(pair, clock)
    val messages = book.letters.filter { it.route.involves(peer.id) }
    val canTalk = access == ContactState.OPEN || access == ContactState.GREET
    fun send() {
        val text = draft.trim()
        if (text.isNotEmpty() && s.ready && canTalk) {
            val now = System.currentTimeMillis()
            s.change(done = { draft = "" }) { send(pair, text, now) }
        }
    }
    Row(fill.horizontalScroll(rememberScrollState()), space, mid) {
        if (!hidden)
            Tag(if (pair in book.following) "取消关注" else "关注", pair !in book.following) {
                s.change { follow(pair) }
            }
        if (mine || !hidden) Link(if (mine) "解除拉黑" else "拉黑") { confirm = true }
        Link(if (book.reports.any { it.route == pair }) "已举报" else "举报") { report = true }
    }
    if (hidden) {
        Panel(bg = palette.surfaceVariant) {
            T(if (mine) "已拉黑对方" else "当前无法联系", 16, true)
            Hint("双方无法发送私信或查看彼此的手记。")
        }
    } else {
        val format = remember { DateTimeFormatter.ofPattern("MM-dd HH:mm") }
        LazyColumn(Modifier.weight(1f), verticalArrangement = tinyGap, reverseLayout = true) {
            items(messages.asReversed()) { m ->
                val sent = m.route.from == me
                Column(fill, horizontalAlignment = if (sent) Alignment.End else Alignment.Start) {
                    Hint(squareTime(m.sent).format(format))
                    T(m.body, 16, modifier = Modifier.widthIn(max = 290.dp).clip(little)
                        .background(if (sent) palette.surfaceVariant else palette.surface)
                        .padding(horizontal = 14.dp, vertical = 10.dp))
                }
            }
            if (messages.isEmpty()) item { Hint("可以从对方的体验聊起。请勿发送联系方式或私密资料。") }
        }
        when (access) {
            ContactState.WAIT -> Hint("今天已发过招呼。对方关注你或回复后可继续，或等到北京时间明天再打招呼。")
            ContactState.GREET -> Hint("对方关注你或回复前，每天可发 1 条招呼，按北京时间计算。")
            else -> Unit
        }
        if (canTalk) Row(fill, tinyGap, mid) {
            Field(draft, "写一条消息", Modifier.weight(1f), send = ::send) { draft = it.take(500) }
            Button(onClick = ::send, enabled = draft.isNotBlank() && s.ready) {
                Text(if (access == ContactState.GREET && messages.isEmpty()) "打招呼" else "发送")
            }
        }
    }
    if (confirm) Pop(if (mine) "解除拉黑？" else "拉黑这位作者？", { confirm = false }) {
        Hint(if (mine) "解除后不会自动恢复关注。" else "将移除双方关注、隐藏彼此的动态和会话，并停止收发消息。仍可从黑名单举报。")
        Act(if (mine) "确认解除" else "确认拉黑", enabled = s.ready) {
            draft = ""
            s.change(done = { confirm = false }) { block(pair) }
        }
    }
    if (report) Pop("举报此账号", { report = false }) {
        Hint("仅在本机记录举报原因，不提交到外部服务。需要停止联系时请另行拉黑。")
        listOf("骚扰或广告", "不当内容", "冒用身份").forEach { reason ->
            Link(reason) {
                s.change(done = { report = false }) { flag(pair, reason, System.currentTimeMillis()) }
            }
        }
    }
}
