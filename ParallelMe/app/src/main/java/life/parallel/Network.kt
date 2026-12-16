package life.parallel

import java.util.concurrent.TimeUnit
import kotlinx.coroutines.*
import okhttp3.*
import org.json.JSONObject
import retrofit2.Retrofit
import retrofit2.http.*

interface Remote {
    @GET suspend fun get(@Url url: String): ResponseBody

    @POST suspend fun post(@Url url: String, @Body body: RequestBody): ResponseBody
}

object Network {
    private val api =
        Retrofit.Builder()
            .baseUrl("https://api.open-meteo.com/")
            .client(
                OkHttpClient.Builder()
                    .connectTimeout(6, TimeUnit.SECONDS)
                    .readTimeout(22, TimeUnit.SECONDS)
                    .callTimeout(26, TimeUnit.SECONDS)
                    .followRedirects(false)
                    .build()
            )
            .build()
            .create(Remote::class.java)

    fun allowed(endpoint: String): Boolean {
        val u = HttpUrl.parse(endpoint) ?: return false
        return (u.isHttps || u.host() in listOf("localhost", "127.0.0.1", "10.0.2.2")) &&
            u.username().isBlank() &&
            u.password().isBlank() &&
            u.query() == null
    }

    suspend fun guide(
        endpoint: String,
        msg: List<Message>,
        w: Wish,
        guide: Int,
    ): Pair<Wish, String> {
        require(allowed(endpoint))
        val body = json.toJson(mapOf("turns" to msg.takeLast(10), "wish" to w, "guide" to guide))
        val answer =
            JSONObject(
                api.post(
                        endpoint,
                        RequestBody.create(MediaType.get("application/json; charset=utf-8"), body),
                    )
                    .use { it.string() }
            )
        val text = answer.getString("reply").trim().take(400)
        require(text.isNotEmpty())
        val f = answer.optJSONObject("fields") ?: return w to text
        var a = w
        val keys = w.known.toMutableSet()
        val career = careers.indexOf(f.optString("career"))
        val depth = depths.indexOf(f.optString("depth"))
        if (career >= 0) {
            a = a.copy(career = career)
            keys += "career"
        }
        if (depth >= 0) {
            a = a.copy(depth = depth)
            keys += "depth"
        }
        f.optDouble("hours")
            .takeIf { it in .5..60.0 }
            ?.let {
                a = a.copy(hours = it)
                keys += "hours"
            }
        f.optInt("money", -1)
            .takeIf { it in 0..100000 }
            ?.let {
                a = a.copy(money = it)
                keys += "money"
            }
        f.optInt("commute", -1).takeIf { it in 0..240 }?.let { a = a.copy(commute = it) }
        (f.opt("city") as? String)
            ?.trim()
            ?.takeIf { it.length in 2..16 }
            ?.let {
                a = a.copy(city = it.removeSuffix("市"))
                keys += "city"
            }
        (f.opt("goal") as? String)
            ?.trim()
            ?.takeIf { it.isNotEmpty() }
            ?.let {
                a = a.copy(goal = it.take(160))
                keys += "goal"
            }
        (f.opt("online") as? Boolean)?.let { a = a.copy(online = it) }
        return a.copy(known = keys) to text
    }

    private val places =
        mapOf(
            "广州" to "113.2644,23.1291;113.3245,23.1064",
            "北京" to "116.4074,39.9042;116.3975,39.9087",
            "深圳" to "114.0579,22.5431;114.109,22.545",
            "上海" to "121.4737,31.2304;121.4903,31.2418",
            "成都" to "104.0668,30.5728;104.05,30.65",
            "杭州" to "120.1551,30.2741;120.1495,30.25",
            "佛山" to "113.1214,23.0215;113.1525,23.0272",
        )

    private suspend fun get(url: String) =
        runCatching { withTimeout(8500) { JSONObject(api.get(url).use { it.string() }) } }
            .getOrNull()

    suspend fun context(w: Wish, day: String): ContextInfo = coroutineScope {
        val route = places[w.city]
        val weather = async {
            if (route == null) return@async null
            val (lng, lat) = route.substringBefore(';').split(",")
            get(
                    "https://api.open-meteo.com/v1/forecast?latitude=$lat&longitude=$lng&daily=weather_code,temperature_2m_max,temperature_2m_min&timezone=Asia%2FShanghai&start_date=$day&end_date=$day"
                )
                ?.optJSONObject("daily")
        }
        val commute = async {
            if (route == null) null
            else
                get("https://router.project-osrm.org/route/v1/driving/$route?overview=false")
                    ?.optJSONArray("routes")
                    ?.optJSONObject(0)
        }
        val ref = async {
            val site = listOf("photo", "coffee", "writing")[w.career]
            val term = listOf("lighting", "brewing", "creative")[w.career]
            get(
                    "https://api.stackexchange.com/2.3/search/advanced?site=$site&title=$term&accepted=true&pagesize=1&sort=votes"
                )
                ?.optJSONArray("items")
                ?.optJSONObject(0)
        }
        val d = weather.await()
        val j = commute.await()
        val k = ref.await()
        val code = d?.optJSONArray("weather_code")?.optInt(0, -1) ?: -1
        val desc =
            when (code) {
                0 -> "晴"
                in 1..3 -> "多云"
                45,
                48 -> "有雾"
                in 71..77,
                85,
                86 -> "有雪"
                in 95..99 -> "雷雨"
                else -> "有降水"
            }
        val temp =
            if (d?.optJSONArray("time")?.optString(0) == day && code >= 0)
                "$desc  ${d.optJSONArray("temperature_2m_min")?.optDouble(0)} ~ ${d.optJSONArray("temperature_2m_max")?.optDouble(0)}°C"
            else ""
        val minutes = ((j?.optDouble("duration") ?: 0.0) / 60).toInt()
        ContextInfo(
            w.city,
            day,
            temp,
            temp.isNotEmpty() && code >= 51,
            if (minutes > 0) "示例路线约 $minutes 分钟" else "",
            minutes,
            android.text.Html.fromHtml(k?.optString("title").orEmpty(), android.text.Html.FROM_HTML_MODE_COMPACT)
                .toString()
                .trim()
                .take(160),
            k?.optString("link").orEmpty(),
            w.career,
        )
    }
}
