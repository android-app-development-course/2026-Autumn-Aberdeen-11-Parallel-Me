package life.parallel

import android.app.*
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.database.sqlite.SQLiteException
import android.database.sqlite.SQLiteFullException
import android.os.Build
import android.util.Log
import androidx.compose.runtime.*
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.room.*
import androidx.room.Entity
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.work.*
import com.google.gson.Gson
import com.google.gson.JsonParseException
import java.io.IOException
import java.security.GeneralSecurityException
import java.security.MessageDigest
import java.security.SecureRandom
import java.time.Duration
import java.time.LocalDateTime
import java.util.concurrent.TimeUnit
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

open class ParallelApp : Application(), androidx.work.Configuration.Provider {
    override val workManagerConfiguration: androidx.work.Configuration
        get() = androidx.work.Configuration.Builder().build()
}

val json = Gson()

@Entity
data class Account(
    @PrimaryKey val user: String,
    val salt: ByteArray,
    val verifier: ByteArray,
    val data: String,
)

@Dao
interface Profiles {
    @Query("SELECT * FROM Account WHERE substr(data,1,1) = '{' ORDER BY user")
    suspend fun legacy(): List<Account>

    @Query("SELECT * FROM Account") suspend fun all(): List<Account>

    @Query("SELECT * FROM Account WHERE user=:user") suspend fun load(user: String): Account?

    @Insert suspend fun create(account: Account)

    @Query("UPDATE Account SET data=:data WHERE user=:user")
    suspend fun save(user: String, data: String)

    @Query("DELETE FROM Account WHERE user=:user") suspend fun remove(user: String)
}

val rosterMigration = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) { db.execSQL(BOOKING_TABLE_SQL) }
}

suspend fun migrateProfiles(db: Archive) = db.withTransaction {
    for (a in db.profiles().legacy()) {
        val original = a.decodeLife()
        val life = if (a.user == DEMO) original.copy(messages = original.messages.map {
            if (it.source == "示例" && it.text.contains("选出三张喜欢的照片"))
                it.copy(text = "计划已经生成。今天的具体安排可以在任务卡上查看。")
            else it
        }) else original
        backfillSlots(db, a.user, life)
        db.profiles().save(a.user, life.encodeFor(a.user))
    }
}

@Database(entities = [Account::class, BookingSlot::class], version = 2)
abstract class Archive : RoomDatabase() {
    abstract fun profiles(): Profiles
    abstract fun slots(): BookingDao

    companion object {
        @Volatile private var instance: Archive? = null

        fun open(ctx: Context): Archive =
            instance
                ?: synchronized(this) {
                    instance
                        ?: Room.databaseBuilder(
                                ctx.applicationContext,
                                Archive::class.java,
                                "parallel.db",
                            )
                            .addMigrations(rosterMigration)
                            .build()
                            .also { instance = it }
                }
    }
}

fun verify(pass: String, salt: ByteArray): ByteArray =
    SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
        .generateSecret(PBEKeySpec(pass.toCharArray(), salt, 210000, 256))
        .encoded

val Context.settings by preferencesDataStore("preferences")
private val session = stringPreferencesKey("account")
private val quiet = booleanPreferencesKey("reduced")
private val modeKey = intPreferencesKey("mode")
private val reminders = booleanPreferencesKey("notify")
private val server = stringPreferencesKey("endpoint")
private val voice = booleanPreferencesKey("speech")
const val DEMO = "林悦 · 演示"

// The reserved demo profile has no password. Keep the existing non-null Room columns.
private fun demoAccount() = Account(DEMO, byteArrayOf(), byteArrayOf(), sample().encodeFor(DEMO))

internal fun accountError(error: Exception): String =
    when (error) {
        is SQLiteFullException -> "设备空间不足，请腾出空间后再试"
        is SQLiteException -> "本地账号数据库暂时无法访问，请重新打开应用"
        is JsonParseException -> "无法读取账号进度，请保留应用数据并反馈问题"
        is GeneralSecurityException -> "设备无法完成密码校验，请重试"
        is IOException -> "无法读写本机登录状态，请重试"
        else -> "暂时无法打开本地账号，请重试或反馈问题"
    }

fun sample(): Life {
    val w = Wish(goal = "看看摄影师怎样用光线讲故事", known = questions.keys.toSet())
    return Life(
        wish = w,
        jobs = schedule(w, emptyList()),
        created = true,
        messages =
            listOf(
                Message("我想试试摄影师的生活，每周有 4 小时，预算 300 元，在广州。", true),
                Message("摄影计划已经生成。看看今天的任务卡，随时告诉我你想怎样调整。", source = "示例"),
            ),
    )
}

class World(val app: Application) : AndroidViewModel(app) {
    private val db = Archive.open(app)
    private val dao = db.profiles()
    var calendarDay by mutableStateOf(today())
    var calendarFilter by mutableIntStateOf(0)
    var calendarSearch by mutableStateOf("")
    var allReviews by mutableStateOf(false)
    var reviewOrigin by mutableStateOf<String?>(null)
    fun startReview(career: Int, on: String, seed: String = "", origin: String? = null) {
        reviewOrigin = origin
        selected = ""
        reviewCareer = career
        reviewDay = on
        reviewSeed = seed
        go("journal")
    }
    var reviewSeed by mutableStateOf("")
    var reviewCareer by mutableStateOf<Int?>(null)
    var reviewDay by mutableStateOf<String?>(null)
    var savingVisit by mutableStateOf(false)
        private set
    var narratorActive by mutableStateOf(false)
    var utterance by mutableIntStateOf(0)
    var narrationRequest by mutableStateOf("")
    private var guideRequest: kotlinx.coroutines.Job? = null

    fun narrate(text: String) {
        narrationRequest = text
        utterance++
    }
    private fun leavePage() {
        if (route == "journal") {
            reviewSeed = ""; reviewCareer = null; reviewDay = null; reviewOrigin = null
        }
        if (route in listOf("chat", "story")) narrate("")
    }
    val editingActivePlan get() = history.lastOrNull() == "plan" && life.careerJobs.isNotEmpty()

    fun showCalendar(date: String, filtered: Boolean = true) {
        calendarDay = date
        calendarFilter = if (filtered) 5 else 0
        calendarSearch = ""
        go("plan")
    }
    private fun changeDraft(new: CareerDraft) {
        guideRequest?.cancel()
        thinking = false
        save(life.withDraft(new))
        go("chat")
    }
    fun restoreCareer(career: Int) {
        life.drafts[career]?.let { changeDraft(it) }
    }
    fun switchCareer(career: Int, inherit: Boolean) {
        require(career in careers.indices)
        val old = life.conversation.wish
        val start = if (inherit) old.copy(career = career, goal = "",
            known = (old.known + "career") - "goal") else Wish(career = career, known = setOf("career"))
        changeDraft(CareerDraft(start, listOf(Message("我想试试" + careers[career], true),
            Message(questions.getValue("goal")))))
    }
    fun configureGuide(url: String) {
        require(url.isBlank() || Network.allowed(url))
        guideRequest?.cancel()
        thinking = false
        endpoint = url
        save(life.copy(serviceUrl = url))
    }

    private val writes = Mutex()
    var life by mutableStateOf(Life())
        private set

    var user by mutableStateOf("")
        private set

    var ready by mutableStateOf(false)
    var busy by mutableStateOf(false)
    var thinking by mutableStateOf(false)
    var loading by mutableStateOf(false)
    var reduced by mutableStateOf(false)
    var mode by mutableIntStateOf(0)
    var remind by mutableStateOf(false)
    var speak by mutableStateOf(false)
    var endpoint by mutableStateOf("")
    var notice by mutableStateOf("")
    var route by mutableStateOf("world")
        private set

    private var history = listOf<String>()
    var day by mutableStateOf(today())
    var selected by mutableStateOf("")
    var host by mutableIntStateOf(0)
    var practice by mutableStateOf(false)
    // The source detail must survive opening and discarding a new booking.
    var visitKey by mutableStateOf("")
    var booking by mutableStateOf<Visit?>(null)
    var resume by mutableStateOf(false)
    var stamp by mutableIntStateOf(0)
    private var epoch = 0


    fun say(text: String) {
        notice = text
        stamp++
    }

    fun go(dest: String) {
        if (dest == route || savingVisit) return
        if (route == "reviews" && dest != "journal") allReviews = false
        leavePage()
        if (dest in tabs) history = if (dest == "world") emptyList() else listOf("world")
        else history = history + route
        route = dest
    }

    fun finishReview(seeAll: Boolean) {
        if (route != "journal") return
        if (history.lastOrNull() == "reviews") back()
        else { leavePage(); route = "reviews" }
        allReviews = seeAll
    }

    fun back() {
        if (savingVisit) return
        if (route == "reviews") allReviews = false
        leavePage()
        if (route == "book") resume = false
        route = history.lastOrNull() ?: "world"
        history = history.dropLast(1)
    }

    fun prefs(updateAlarm: Boolean = false) {
        viewModelScope.launch {
            app.settings.edit {
                it[quiet] = reduced
                it[modeKey] = mode
                it.remove(server)
                it[reminders] = remind
                it[voice] = speak
            }
        }
        if (!updateAlarm) return
        val wm = WorkManager.getInstance(app)
        if (remind) {
            val now = LocalDateTime.now()
            var morning = now.toLocalDate().atTime(9, 0)
            if (morning <= now) morning = morning.plusDays(1)
            val req =
                PeriodicWorkRequestBuilder<Morning>(24, TimeUnit.HOURS)
                    .setInitialDelay(
                        Duration.between(now, morning).toMinutes().coerceAtLeast(1),
                        TimeUnit.MINUTES,
                    )
                    .build()
            wm.enqueueUniquePeriodicWork("morning", ExistingPeriodicWorkPolicy.KEEP, req)
        } else wm.cancelUniqueWork("morning")
    }

    init {
        viewModelScope.launch {
            runCatching {
                    val p = app.settings.data.first()
                    reduced = p[quiet] ?: false
                    mode = p[modeKey] ?: 0
                    if (p[server] != null) app.settings.edit { it.remove(server) }
                    migrateProfiles(db)
                    if (app.fileList().any { it.startsWith("image-") }) {
                        try { withContext(Dispatchers.IO) { app.prepareImages(db) } }
                        catch (e: Exception) { say("部分旧照片暂未升级，原文件已保留") }
                    }
                    remind = p[reminders] ?: false
                    speak = p[voice] ?: false
                    val name = p[session] ?: ""
                    if (name.isNotBlank()) dao.load(name)?.let { enter(it) }
                }
                .onFailure { say("本机数据读取失败，请重新登录") }
            ready = true
        }
    }

    private suspend fun enter(a: Account) {
        val d = withContext(Dispatchers.IO) { a.decodeLife() }
        endpoint = d.serviceUrl.takeIf { it.isNotBlank() && Network.allowed(it) }.orEmpty()
        reviewSeed = ""; reviewCareer = null; reviewDay = null; reviewOrigin = null
        allReviews = false
        calendarDay = today(); calendarFilter = 0; calendarSearch = ""
        life = d
        user = a.user
        history = emptyList()
        route = if (d.created) "world" else "face"
        day = today()
        selected = ""
        resume = false
        visitKey = ""
        booking = null
        host = 0
        practice = false
    }

    fun auth(name: String, pass: String, create: Boolean = false, demo: Boolean = false) {
        if (busy) return
        val n = if (demo) DEMO else name.trim()
        if (!demo && (n.length !in 2..20 || n == DEMO || pass.length !in 6..128))
            return say("请输入 2–20 字的账号和至少 6 位的密码")
        busy = true
        viewModelScope.launch {
            try {
                writes.withLock {
                    val found = dao.load(n)
                    if (create && found != null) return@withLock say("这个本地账号已经存在")
                    val acc =
                        if (found == null) {
                            if (!demo && !create) return@withLock say("账号或密码不正确")
                            val account =
                                withContext(Dispatchers.Default) {
                                    if (demo) {
                                        demoAccount()
                                    } else {
                                        val salt =
                                            ByteArray(16).also { SecureRandom().nextBytes(it) }
                                        Account(
                                            n,
                                            salt,
                                            verify(pass, salt),
                                            Life(name = n).encodeFor(n),
                                        )
                                    }
                                }
                            dao.create(account)
                            account
                        } else {
                            if (
                                !demo &&
                                    !MessageDigest.isEqual(
                                        found.verifier,
                                        withContext(Dispatchers.Default) {
                                            verify(pass, found.salt)
                                        },
                                    )
                            )
                                return@withLock say("账号或密码不正确")
                            found
                        }
                    app.settings.edit { it[session] = n }
                    enter(acc)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("ParallelMe.Auth", "Local account failure: " + e.javaClass.simpleName)
                say(accountError(e))
            } finally {
                busy = false
            }
        }
    }

    fun logout(delete: Boolean = false) {
        if (savingVisit || busy || user.isBlank()) return
        val n = user
        val old = life
        guideRequest?.cancel()
        narrate("")
        endpoint = ""
        epoch++
        thinking = false
        loading = false
        busy = true
        user = ""
        life = Life()
        visitKey = ""; booking = null; resume = false
        history = emptyList()
        route = "world"
        viewModelScope.launch {
            try {
                writes.withLock {
                    app.settings.edit { it.remove(session) }
                    if (delete) {
                        withContext(Dispatchers.IO) { clearSocial(app, n) }
                        db.withTransaction {
                            db.slots().clearOwner(n)
                            dao.remove(n)
                        }
                        (old.posts.map { it.image } + old.reviews.map { it.image })
                            .filter { it.isNotEmpty() }
                            .forEach { app.deleteFile(it) }
                    }
                }
            } catch (e: Exception) {
                say("清理未完成，请重新进入账号检查数据")
            } finally {
                busy = false
            }
        }
    }

    fun resetDemo() {
        if (user != DEMO || savingVisit) return
        val old = life
        epoch++
        guideRequest?.cancel()
        thinking = false
        loading = false
        savingVisit = true
        viewModelScope.launch {
            try {
                writes.withLock {
                    val fresh = sample()
                    val encoded = withContext(Dispatchers.IO) {
                        clearSocial(app, DEMO)
                        fresh.encodeFor(DEMO)
                    }
                    db.withTransaction {
                        db.slots().clearOwner(DEMO)
                        dao.save(DEMO, encoded)
                    }
                    life = fresh
                    visitKey = ""; booking = null; resume = false
                    endpoint = ""
                    calendarFilter = 0; calendarDay = today(); calendarSearch = ""
                    (old.posts.map { it.image } + old.reviews.map { it.image })
                        .filter { it.isNotEmpty() }.forEach { app.deleteFile(it) }
                }
                savingVisit = false
                go("world")
            } catch (e: Exception) { say("重置失败，请检查本机存储") }
            finally { savingVisit = false }
        }
    }

    fun commitVisit(next: Life, after: () -> Unit) {
        if (savingVisit || user.isBlank()) return
        val owner = user
        val before = life
        savingVisit = true
        viewModelScope.launch {
            try {
                writes.withLock {
                    db.withTransaction {
                        val persisted = checkNotNull(dao.load(owner)).decodeLife()
                        if (persisted.visits != before.visits)
                            throw BookingConflict("预约状态已变化，请重新加载")
                        syncSlots(db, owner, before, next)
                        dao.save(owner, next.encodeFor(owner))
                    }
                    life = next
                }
                savingVisit = false
                after()
            } catch (e: BookingConflict) {
                say(e.message ?: "请重新选择场次")
            } catch (e: Exception) {
                say("预约未写入，原安排保持不变")
            } finally {
                savingVisit = false
            }
        }
    }

    fun save(next: Life) {
        if (user.isEmpty() || next == life || savingVisit) return
        if (next.visits != life.visits) return say("预约内容已变更，请重新打开此页")
        val n = user
        val prev = life
        life = next
        if (next.gems > prev.gems) say("获得 ${next.gems-prev.gems} 颗宝石")
        viewModelScope.launch {
            runCatching {
                    writes.withLock {
                        dao.save(n, withContext(Dispatchers.IO) { next.encodeFor(n) })
                        val removed = prev.attachments - next.attachments
                        if (removed.isNotEmpty()) withContext(Dispatchers.IO) {
                            removed.forEach { app.deleteFile(it) }
                        }
                    }
                }
                .onFailure { say("数据未保存，请检查可用空间") }
        }
    }

    fun send(text: String) {
        if (thinking || text.isBlank()) return
        val msg = text.trim().take(600)
        val before = life.draft ?: life.wish
        val parsed = parse(msg, before)
        val switching = parsed.career != before.career
        val previous = if (switching) life.drafts[parsed.career] else null
        // Apply explicit changes to the target career's saved conditions, not the one we left.
        val w = previous?.let { parse(msg, it.wish) } ?: parsed
        val base = if (switching) life.withDraft(CareerDraft(w, previous?.messages.orEmpty())) else life
        val messages = (base.messages + Message(msg, true)).takeLast(200)
        save(base.copy(messages = messages, draft = w))
        val e = epoch
        thinking = true
        guideRequest = viewModelScope.launch {
            val remote =
                if (endpoint.isBlank()) null
                else runCatching { Network.guide(endpoint, messages, w, life.guide) }.getOrNull()
            if (e != epoch) return@launch
            val durations = parseDurations(normalizedNumbers(msg), (previous?.wish ?: before).next())
            val wish = remote?.first?.copy(
                career = if ("career" in w.known) w.career else remote.first.career,
                hours = if (durations.week != null || durations.trip != null || durations.ambiguous) w.hours else remote.first.hours,
                commute = if (durations.week != null || durations.trip != null || durations.ambiguous) w.commute else remote.first.commute,
                known = if ("hours" !in w.known && (durations.ambiguous || durations.trip != null)) remote.first.known - "hours" else remote.first.known,
            ) ?: w
            val question = questions[wish.next()]
            val local =
                when {
                    wish == before && question != null -> "还没听清这个条件，可以直接点下方的选项。"
                    wish == before -> "想换个节奏吗？可以说「每周改成两小时」或「先只做线上」。"
                    question == null -> "我整理好了一份草案。打开预览，确认合适后再放进日程。"
                    "career" in wish.known ->
                        listOf("从光影开始，试一次小小的创作。", "从一杯咖啡开始，看看你喜欢哪一环。", "从一个选题开始，把想法变成作品。")[
                            wish.career]
                    else -> "记下啦。"
                }
            val concise =
                if (life.guide == 1 && question != null) "进度 ${wish.known.size}/6，先确定可行范围。"
                else local
            val reply = if (durations.ambiguous) "你说的是每周能投入的时间，还是单程通勤时间？"
                else (remote?.second ?: concise) + (question?.let { "\n$it" } ?: "")
            val source =
                if (remote != null) "在线 AI" else if (endpoint.isBlank()) "本地向导" else "网络暂不可用 · 已转本地"
            if (life.messages == messages && life.draft == w) {
                save(life.copy(draft = wish, messages = messages + Message(reply, source = source)))
                if (speak && route == "chat") narrate(reply)
            }
            thinking = false
        }
    }

    fun fetch() {
        if (loading) return
        loading = true
        val e = epoch
        val d = day
        val w = life.wish
        viewModelScope.launch {
            val info = runCatching { Network.context(w, d) }.getOrNull()
            if (e == epoch) {
                if (info != null) save(life.copy(info = info))
                say(
                    if (info == null || (info.weather + info.travel + info.reference).isBlank())
                        "暂无在线资料，可继续本地推演"
                    else "已更新可用资料"
                )
                loading = false
            }
        }
    }
}

val tabs = listOf("world", "plan", "plaza", "journey", "profile")

class Morning(ctx: Context, p: WorkerParameters) : CoroutineWorker(ctx, p) {
    override suspend fun doWork(): Result {
        val ctx = applicationContext
        val pref = ctx.settings.data.first()
        if (
            pref[reminders] != true ||
                (Build.VERSION.SDK_INT >= 33 &&
                    ctx.checkSelfPermission("android.permission.POST_NOTIFICATIONS") !=
                        PackageManager.PERMISSION_GRANTED)
        )
            return Result.success()
        val acc =
            Archive.open(ctx).profiles().load(pref[session] ?: return Result.success())
                ?: return Result.success()
        val n =
            acc.decodeLife().careerJobs.count {
                it.day == today() && it.state == 0
            }
        if (n > 0) {
            val mgr =
                ctx.getSystemService(NotificationManager::class.java) ?: return Result.success()
            mgr.createNotificationChannel(
                NotificationChannel("today", "每日探索", NotificationManager.IMPORTANCE_DEFAULT)
            )
            val intent =
                PendingIntent.getActivity(
                    ctx,
                    0,
                    Intent(ctx, MainActivity::class.java),
                    PendingIntent.FLAG_IMMUTABLE,
                )
            mgr.notify(
                11,
                Notification.Builder(ctx, "today")
                    .setSmallIcon(R.drawable.portal)
                    .setContentTitle("平行人生实验室")
                    .setContentText("今天还有 $n 件小事等你探索")
                    .setContentIntent(intent)
                    .setAutoCancel(true)
                    .build(),
            )
        }
        return Result.success()
    }
}
