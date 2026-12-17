package life.parallel

import android.app.Activity
import android.content.Intent
import android.os.Handler
import android.os.Looper
import android.speech.RecognizerIntent
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts.StartActivityForResult
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.material3.IconButton
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import java.util.Locale

/** One engine for the visible activity. Ignore callbacks for a previous page or utterance. */
@Composable
internal fun Narrator(v: World) {
    var engine by remember { mutableStateOf<TextToSpeech?>(null) }
    var ready by remember { mutableStateOf(false) }
    val main = remember { Handler(Looper.getMainLooper()) }
    val requested = v.narrationRequest.isNotBlank()
    DisposableEffect(requested, v) {
        var released = false
        var tts: TextToSpeech? = null
        fun unavailable() {
            if (!released) {
                v.narratorActive = false
                v.narrate("")
                v.say("未能使用中文语音，请阅读分幕文字或手动操作")
            }
        }
        if (requested) {
            runCatching {
                tts = TextToSpeech(v.app) { status ->
                    main.post {
                        if (released) return@post
                        val speaker = tts
                        if (status != TextToSpeech.SUCCESS || speaker == null) {
                            unavailable()
                            return@post
                        }
                        runCatching {
                            check(speaker.setLanguage(Locale.SIMPLIFIED_CHINESE) >= 0)
                            val offline = speaker.voices.orEmpty().firstOrNull {
                                it.locale.language == "zh" && !it.isNetworkConnectionRequired &&
                                    it.locale.country in listOf("CN", "") &&
                                    "notInstalled" !in it.features.orEmpty()
                            }
                            if (offline != null) check(speaker.setVoice(offline) == TextToSpeech.SUCCESS)
                            check(speaker.voice?.isNetworkConnectionRequired == false)
                            speaker.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                                private fun event(id: String, fn: () -> Unit) {
                                    main.post { if (!released && v.utterance.toString() == id) fn() }
                                }
                                override fun onStart(utteranceId: String) = event(utteranceId) {
                                    v.narratorActive = true
                                }
                                override fun onDone(utteranceId: String) = event(utteranceId) {
                                    v.narratorActive = false
                                    v.narrate("")
                                }
                                @Deprecated("Android callback")
                                override fun onError(utteranceId: String) = event(utteranceId) { unavailable() }
                            })
                            engine = speaker
                            ready = true
                        }.onFailure { unavailable() }
                    }
                }
            }.onFailure { unavailable() }
        }
        onDispose {
            released = true
            v.narratorActive = false
            ready = false
            engine = null
            runCatching { tts?.stop() }
            runCatching { tts?.shutdown() }
        }
    }
    LaunchedEffect(v.utterance, ready) {
        val line = v.narrationRequest
        if (ready && line.isNotBlank()) {
            val ok = runCatching {
                engine?.speak(line.take(TextToSpeech.getMaxSpeechInputLength()),
                    TextToSpeech.QUEUE_FLUSH, null, v.utterance.toString()) == TextToSpeech.SUCCESS
            }.getOrDefault(false)
            if (!ok) {
                v.narrate("")
                v.say("此设备无法朗读，请使用屏幕文字")
            }
        }
    }
}

/** Explicit, single-shot system input. No ongoing microphone service or automatic send. */
@Composable
internal fun VoiceCapture(label: String, prompt: String, result: (String) -> Unit) {
    val v = vm
    var ask by remember { mutableStateOf(false) }
    val owner = remember { v.user }
    val origin = remember { v.route }
    val latest by rememberUpdatedState(result)
    val capture = rememberLauncherForActivityResult(StartActivityForResult()) { r ->
        if (v.user != owner || v.route != origin) return@rememberLauncherForActivityResult
        val words = if (r.resultCode == Activity.RESULT_OK)
            r.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()?.trim()
        else null
        if (!words.isNullOrBlank()) latest(words)
        else v.say("未收到语音，可以重试、输入文字或使用按钮")
    }
    val ink = palette.primary
    IconButton({ v.narrate(""); ask = true }, Modifier.semantics { contentDescription = label }) {
        Canvas(Modifier.size(25.dp)) {
            val u = size.minDimension / 24f
            drawRoundRect(ink, Offset(8*u, u), Size(8*u, 13*u), CornerRadius(4*u))
            drawArc(ink, 0f, 180f, false, Offset(4*u, 2*u), Size(16*u, 16*u),
                style = Stroke(2*u, cap = StrokeCap.Round))
            drawLine(ink, Offset(12*u, 18*u), Offset(12*u, 22*u), 2*u)
            drawLine(ink, Offset(8*u, 22*u), Offset(16*u, 22*u), 2*u, StrokeCap.Round)
        }
    }
    if (ask) Pop("单次语音输入", { ask = false }) {
        T(prompt, 16, true)
        Hint("系统语音服务将接收本次声音。会优先请求离线识别，具体服务可能联网。应用仅接收识别文字，不保存录音。请勿说出敏感信息。")
        Act("仅听这一次") {
            ask = false
            runCatching {
                capture.launch(Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
                    .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                    .putExtra(RecognizerIntent.EXTRA_LANGUAGE, "zh-CN")
                    .putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true)
                    .putExtra(RecognizerIntent.EXTRA_PROMPT, prompt))
            }.onFailure { v.say("此设备没有可用的语音识别，请使用文字或按钮") }
        }
        Link("取消") { ask = false }
    }
}

internal enum class SpokenAction(val phrase: String) {
    FORWARD("下一幕"), BACK("上一幕"), REPEAT("重播"), PLAN("返回计划"), STOP("停止朗读")
}

internal fun spokenAction(text: String): SpokenAction? {
    val command = text.trim().trimEnd('。','！','!','.', '？','?').replace(" ", "")
    return SpokenAction.entries.firstOrNull { it.phrase == command }
}
