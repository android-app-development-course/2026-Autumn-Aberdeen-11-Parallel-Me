package life.parallel

import android.graphics.Canvas as Sheet
import android.graphics.Color as Pigment
import android.graphics.Paint
import android.graphics.Path
import android.graphics.LinearGradient
import android.graphics.Shader
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.core.graphics.PathParser
import kotlin.math.*

val hairstyles =
    listOf(
        "栗子侧分",
        "小熊双丸",
        "微风短波",
        "卷云短发",
        "高马尾",
        "春日齐刘海",
        "利落寸头",
        "海浪中分",
        "丸子发髻",
        "蓬松爆卷",
        "低双辫",
        "法式短发",
        "长卷发",
        "斜刘海",
    )
val faces = listOf("软圆", "鹅蛋", "方糖", "桃心", "小梨", "短圆")
val hairColors =
    listOf(
        0xff503134,
        0xff282332,
        0xff8e4535,
        0xffb27142,
        0xfff0ba63,
        0xff744a70,
        0xff426269,
        0xffada6a5,
    )
val skins = listOf(0xffffddb6, 0xffffba83, 0xffe79864, 0xffc57850, 0xff965537, 0xff653b32)

fun shade(v: Int, f: Float): Int {
    fun part(c: Int) = (if (f < 0) c * (1 + f) else c + (255 - c) * f).roundToInt().coerceIn(0, 255)
    return Pigment.rgb(part(Pigment.red(v)), part(Pigment.green(v)), part(Pigment.blue(v)))
}

private val paths = mutableMapOf<String, Path>()
private val tints = mutableMapOf<Pair<Int, Int>, LinearGradient>()

class Ink(val c: Sheet) {
    val p =
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }

    fun color(col: Int, sw: Int = 0): Paint =
        p.apply {
            color = col
            style = if (sw == 0) Paint.Style.FILL else Paint.Style.STROKE
            strokeWidth = sw.toFloat()
        }

    fun path(s: String, v: Int, w: Int = 0) =
        c.drawPath(paths.getOrPut(s) { PathParser.createPathFromPathData(s)!! }, color(v, w))

    fun tinted(s: String, top: Int, bottom: Int) {
        val paint = color(top)
        paint.shader = tints.getOrPut(top to bottom) {
            LinearGradient(62f, 48f, 118f, 157f, top, bottom, Shader.TileMode.CLAMP)
        }
        c.drawPath(paths.getOrPut(s) { PathParser.createPathFromPathData(s)!! }, paint)
        paint.shader = null
    }

    fun dot(x: Int, y: Int, r: Int, v: Int, w: Int = 0) =
        c.drawCircle(x.toFloat(), y.toFloat(), r.toFloat(), color(v, w))

    fun rect(x: Int, y: Int, r: Int, b: Int, k: Int, v: Int, w: Int = 0) =
        c.drawRoundRect(
            x.toFloat(),
            y.toFloat(),
            r.toFloat(),
            b.toFloat(),
            k.toFloat(),
            k.toFloat(),
            color(v, w),
        )

    fun oval(x: Int, y: Int, r: Int, b: Int, v: Int) =
        c.drawOval(x.toFloat(), y.toFloat(), r.toFloat(), b.toFloat(), color(v))

    fun mirror(draw: Ink.() -> Unit) {
        draw()
        c.save()
        c.scale(-1f, 1f, 100f, 0f)
        draw()
        c.restore()
    }

    fun flower(x: Int, y: Int) {
        c.save()
        c.translate(x.toFloat(), y.toFloat())
        repeat(5) {
            oval(-5, -14, 5, 0, 0xfffff8dd.toInt())
            c.rotate(72f)
        }
        dot(0, 0, 5, 0xffffaf22.toInt())
        c.restore()
    }
}

private val facePaths =
    listOf(
        "M38 89C38 47 64 35 100 35S162 47 162 89C168 144 132 154 100 154S32 144 38 89Z",
        "M44 86Q44 35 100 35Q156 35 156 86C156 129 132 161 100 161S44 129 44 86Z",
        "M35 80Q35 34 100 34Q165 34 165 80V118Q165 152 133 153H67Q35 152 35 118Z",
        "M36 85Q36 30 100 38Q164 30 164 85C164 122 125 158 100 158S36 122 36 85Z",
        "M47 82Q47 34 100 34Q153 34 153 82C153 103 171 107 165 129C159 153 127 157 100 157C73 157 41 153 35 129C29 107 47 103 47 82Z",
        "M32 91Q32 40 100 40Q168 40 168 91C174 133 140 145 100 145S26 133 32 91Z",
    )
private val fringe =
    listOf(
        "M28 101Q12 47 55 32Q90 0 142 28Q181 45 172 99Q143 85 133 56Q113 82 69 77L78 66Q54 69 44 93L42 109Z",
        "M30 100Q14 24 100 26Q186 24 170 100Q147 80 135 55Q122 71 98 75L104 63Q72 82 53 77L42 105Z",
        "M30 117Q3 28 87 21Q169 9 174 84L164 129L151 93Q154 67 121 53Q98 75 58 76L41 123Z",
        "M29 90Q2 58 33 43Q28 24 57 24Q75 3 101 20Q136 0 147 30Q183 27 170 64Q188 73 160 96L152 71Q127 80 118 57Q96 85 78 62Q54 87 43 74L43 100Z",
        "M27 97Q9 34 78 26Q159 6 175 63L168 104Q144 75 128 53Q86 91 47 72L41 101Z",
        "M29 117L26 75Q27 17 100 17Q173 17 174 75L171 117L155 91V74H116L110 57L107 74H78L75 64L71 74H47L45 100Z",
        "M38 92Q18 32 74 27H131Q173 29 163 96L151 83V59Q132 54 99 59L57 57L48 83Z",
        "M23 102Q8 52 47 28Q81 8 100 32Q132 4 164 37Q190 61 174 106Q114 95 100 49Q81 92 40 98L39 110Z",
        "M27 98Q11 30 82 23Q154 13 171 67L166 101Q126 79 121 49Q90 79 51 72L40 100Z",
        "M20 97Q-3 85 13 60Q0 33 35 33Q49 0 76 19Q95 -3 123 14Q149 4 158 32Q192 24 186 59Q207 89 169 105L151 73Q123 88 106 60Q79 82 68 64Q56 80 42 76L39 104Z",
        "M24 100Q16 20 101 23Q184 20 176 100Q136 82 100 49Q66 82 44 80L39 111Z",
        "M32 101Q15 54 45 32Q69 16 94 23Q140 6 157 42Q188 43 169 99L149 78L140 55Q119 77 96 71L103 58Q74 79 51 68L44 95Z",
        "M24 104Q6 38 67 26Q117 4 149 40Q185 42 176 107L154 85Q129 57 120 51Q90 76 68 72L75 60Q44 85 39 111Z",
        "M28 100Q20 35 76 29Q117 11 157 22L148 39Q185 44 167 100L149 83L141 56Q102 84 69 77L81 65Q49 77 43 98Z",
    )

fun Ink.doll(a: Look, head: Boolean = false, phase: Float = 0f, mouth: Float = 0f) {
    val skin = skins[a.skin].toInt()
    val blush = shade(skin, -.13f)
    val hair = hairColors[a.tone].toInt()
    val dark = shade(hair, -.2f)
    val shine = shade(hair, .16f)
    val tee = closet[0][a.shirt].color.toInt()
    val jeans = closet[1][a.pants].color.toInt()
    val black = 0xff33232a.toInt()
    val white = 0xfffffcf0.toInt()
    if (!head) oval(37, 237, 163, 255, 0x1d312729)
    c.save()
    c.translate(0f, -2.1f * sin(phase * 6.283f))
    c.save()
    c.scale(a.headX, a.headY, 100f, 110f)
    when (a.hair) {
        0 ->
            path(
                "M30 85Q22 31 100 31Q170 23 170 81Q167 140 184 144Q173 165 149 155Q150 167 127 168H60Q20 169 17 143Q33 142 30 85Z",
                dark,
            )
        1 ->
            mirror {
                dot(44, 40, 34, dark)
                dot(41, 35, 27, hair)
                path("M26 33Q28 23 39 21", shine, 7)
                path("M29 62Q37 39 58 39", 0xffe66945.toInt(), 8)
            }
        2,
        5 -> rect(22, 30, 178, 154, 35, dark)
        4 -> {
            path("M101 38Q180 -19 184 74Q181 138 197 135Q170 173 141 136Z", dark)
            dot(135, 38, 22, 0xffffba32.toInt())
        }
        7,
        12 ->
            mirror {
                rect(25, 53, 89, 175, 31, dark)
                dot(39, 132, 23, dark)
                dot(53, 158, 24, dark)
            }
        8 -> {
            dot(100, 33, 32, dark)
            dot(94, 27, 26, hair)
            rect(64, 38, 136, 52, 7, 0xffed9054.toInt())
        }
        9 ->
            mirror {
                dot(38, 102, 32, dark)
                dot(50, 128, 27, dark)
            }
        10 ->
            mirror {
                repeat(4) {
                    dot(37 + it * 2, 111 + it * 15, 19 - it * 2, dark)
                    dot(31 + it * 2, 110 + it * 15, 12 - it, hair)
                }
                rect(32, 160, 57, 170, 4, tee)
                dot(42, 178, 11, dark)
            }
    }
    c.restore()
    if (!head) {
        mirror {
            rect(66, 200, 94, 241, 12, skin)
            rect(65, 222, 94, 241, 6, white)
            path("M63 231H93V246H49Q44 230 63 231Z", shade(tee, -.32f))
            rect(47, 242, 95, 248, 3, white)
            rect(64, 230, 72, 237, 3, white)
            if (a.shirt != 3 && a.pants != 3) {
                val len = if (a.pants == 4) 217 else 230
                rect(60, 185, 98, len, 8, jeans)
                rect(59, len - 7, 98, len + 1, 4, shade(jeans, .24f))
            }
            path("M78 162Q51 164 46 194", skin, 20)
            dot(46, 196, 12, skin)
            dot(53, 192, 6, skin)
            path("M75 162Q56 165 49 184", shade(tee, -.10f), 25)
            path("M38 182L57 189", shade(tee, .28f), 6)
        }
        if (a.pants == 3) path("M63 191H137L148 222Q100 230 52 222Z", jeans)
        rect(61, 143, 139, 201, 23, tee)
        when (a.shirt) {
            0 -> {
                path("M99 160V199", shade(tee, -.20f), 3)
                rect(108, 174, 128, 188, 4, shade(tee, -.13f))
                rect(109, 174, 127, 179, 2, 0xffffc05a.toInt())
                dot(92, 181, 2, white)
                dot(92, 191, 2, white)
            }
            1 -> repeat(3) { rect(62, 167 + it * 10, 138, 172 + it * 10, 3, white) }
            2 -> {
                rect(68, 171, 132, 203, 9, jeans)
                mirror {
                    rect(72, 152, 82, 184, 4, jeans)
                    dot(77, 176, 3, white)
                }
                rect(88, 178, 112, 194, 6, shade(jeans, .18f))
            }
            3 -> {
                path("M65 173H135L151 221Q100 234 49 221Z", tee)
                rect(63, 181, 137, 188, 3, white)
                flower(101, 184)
            }
            4 -> flower(100, 180)
            else -> {
                mirror { rect(89, 149, 93, 174, 2, white) }
                rect(78, 180, 122, 196, 7, shade(tee, -.12f))
            }
        }
        // A short, soft underside to the fabric and a contact shadow beneath the chin.
        path("M68 195Q99 200 132 195", 0x210e1b2a, 5)
        path("M130 171L131 190", 0x190d1928, 6)
        oval(66, 144, 134, 169, 0x2c371622)
        oval(81, 137, 119, 162, blush)
        if (a.extra == 3) {
            rect(108, 145, 128, 189, 7, 0xffab3135.toInt())
            rect(59, 139, 141, 162, 11, 0xffd34545.toInt())
            rect(107, 178, 129, 183, 2, white)
        }
        if (a.extra == 4) {
            path("M69 147L131 197", 0xff864934.toInt(), 7)
            rect(97, 178, 146, 210, 10, 0xffedaa3a.toInt())
            rect(97, 178, 146, 196, 8, 0xffffcc52.toInt())
            dot(121, 196, 3, white)
        }
    }
    c.scale(a.headX, a.headY, 100f, 110f)
    c.rotate(sin(phase * 6.283f) * 1.5f, 100f, 123f)
    mirror {
        dot(37, 107, 15, skin)
        dot(36, 109, 7, blush)
    }
    tinted(facePaths[a.face], shade(skin, .085f), shade(skin, -.07f))
    c.save()
    c.clipPath(paths.getValue(facePaths[a.face]))
    c.translate(0f, 4f)
    path(fringe[a.hair], 0x282f1720)
    c.restore()
    tinted(fringe[a.hair], shade(hair, .06f), shade(hair, -.23f))
    when (a.hair) {
        3,
        9 -> {
            oval(42, 32, 65, 42, shine)
            oval(72, 24, 94, 34, shine)
            oval(110, 28, 123, 36, shine)
        }
        6 -> repeat(5) { dot(60 + it * 18, 42, 4, shine) }
        7,
        10 -> mirror { path("M46 56Q54 40 73 38", shine, 9) }
        8 -> path("M82 19L100 11", shine, 7)
        else -> {
            path("M54 50Q66 38 87 36", shine, 10)
            dot(104, 34, 5, shine)
        }
    }
    if (a.hair == 0 || a.hair == 5) {
        path("M148 69L165 58", 0xfff8b041.toInt(), 5)
        path("M153 75L169 65", white, 4)
    }
    val y = if (a.face == 5) -5 else 0
    c.save()
    c.translate(0f, y.toFloat())
    mirror {
        oval(45, 116, 66, 127, 0x68f16a54)
        if (a.detail == 1) {
            dot(50, 119, 2, blush)
            dot(57, 116, 2, blush)
            dot(59, 122, 2, blush)
        }
        if (a.detail == 2) dot(36, 122, 5, 0xffffd95c.toInt())
        val brow =
            listOf(
                "M60 86Q68 80 79 83",
                "M58 87L80 83",
                "M60 83Q72 84 79 78",
                "M58 86Q69 76 80 86",
            )[a.brows]
        path(brow, dark, 5)
    }
    for (x in listOf(73, 127)) {
        c.save()
        c.scale(a.eyeScale, a.eyeScale, x.toFloat(), 105f)
        if (phase in .93f..0.966f || a.eyes == 2 || (a.eyes == 3 && x == 127)) {
            c.save()
            c.translate(x.toFloat(), 106f)
            path("M-11 2Q0 -12 11 2", black, 6)
            c.restore()
        } else {
            val k = if (a.eyes == 1) 12 else 16
            rect(x - k, 89, x + k, 121, k, white)
            rect(x - 7, 94, x + 10, 118, 9, black)
            dot(x - 2, 100, 3, white)
            dot(x + 5, 111, 2, 0x99fff2db.toInt())
        }
        c.restore()
    }
    if (a.detail == 3) dot(140, 123, 2, black)
    path("M97 114Q100 118 104 114", blush, 5)
    if (mouth > .05f) {
        val gap = (mouth * 7).roundToInt()
        oval(91, 129 - gap, 109, 131 + gap, black)
        if (gap >= 3) oval(94, 131, 106, 131 + gap, 0xffef665a.toInt())
    } else when (a.smile) {
        0 -> {
            path("M84 124H116Q115 141 100 141Q85 141 84 124Z", black)
            path("M90 136Q100 130 110 136Q100 146 90 136", 0xffef665a.toInt())
            rect(88, 124, 112, 130, 3, white)
        }
        1 -> path("M89 128Q99 138 111 127", black, 5)
        2 -> oval(94, 124, 106, 139, black)
        else -> path("M91 130Q106 133 112 125", black, 5)
    }
    if (a.extra == 1) {
        mirror {
            dot(73, 105, 22, black, 4)
            path("M51 104H38", black, 4)
        }
        path("M95 104H105", black, 4)
    }
    c.restore()
    if (a.extra == 2) flower(49, 64)
    if (a.extra == 5) {
        path("M25 102Q18 16 100 16Q182 16 175 102", 0xff46557a.toInt(), 10)
        mirror {
            rect(16, 81, 40, 125, 12, 0xff42506d.toInt())
            rect(17, 89, 31, 118, 8, 0xff7d94c1.toInt())
        }
    }
    c.restore()
}

@Composable
fun Portrait(
    a: Look,
    modifier: Modifier,
    head: Boolean = false,
    animated: Boolean = false,
    speaking: Boolean = false,
    zoom: Boolean = false,
) {
    val phase = motion(animated || speaking, 4200)
    val syllable = motion(speaking, 310)
    Canvas(modifier.semantics { contentDescription = "${hairstyles[a.hair]}，${faces[a.face]}脸" }) {
        val canvas = drawContext.canvas.nativeCanvas
        val width = if (zoom) 143f else 212f
        val height = if (zoom) 105f else if (head) 187f else 270f
        val k = min(size.width / width, size.height / height)
        canvas.save()
        canvas.clipRect(0f, 0f, size.width, size.height)
        canvas.translate(size.width / 2 - 100 * k, size.height / 2 - (if (zoom) 106f else height / 2 - 9f) * k)
        canvas.scale(k, k)
        val opening = if (speaking) abs(sin(3.14159f * syllable.value)) else 0f
        Ink(canvas).doll(a, head, phase.value, opening)
        canvas.restore()
    }
}
