package life.parallel

import android.graphics.Bitmap
import android.graphics.Canvas as Sheet
import android.graphics.Paint
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.semantics.*
import kotlin.math.*
import kotlin.random.Random

val scenes =
    listOf(
        "晨光小屋",
        "城市街口",
        "地铁站台",
        "玻璃高楼",
        "共享工作室",
        "咖啡吧台",
        "午后公园",
        "雨天街巷",
        "河畔长椅",
        "创作书桌",
        "摄影棚",
        "安静图书馆",
        "手作工坊",
        "城市天台",
        "黄昏车站",
        "夜间房间",
    )
val workScenes = listOf(10, 5, 9)

class Pixel(val c: Sheet, val s: Int) {
    private val paint = Paint()
    private val rand = Random(s + 145)
    private val night = s == 15
    private val dusk = s == 14 || s == 13
    private val wet = s == 7
    private val wood = 0x95583d
    private val dark = 0x493939
    private val glow = 0xffe2a2
    private val cream = 0xffedc1
    private val rim = 0x664537
    private val leaf = 0x466e50
    private val colors = intArrayOf(0xb75d42, 0xf7b858, 0x638f84, 0x715165, 0xe88a5b, 0xffdd99)

    private fun r(x: Int, y: Int, w: Int, h: Int, v: Int) {
        paint.color = v or -0x1000000
        c.drawRect(x.toFloat(), y.toFloat(), (x + w).toFloat(), (y + h).toFloat(), paint)
    }

    private fun blob(x: Int, y: Int, w: Int, h: Int, v: Int) {
        r(x + 2, y, w - 4, h, v)
        r(x, y + 2, w, h - 4, v)
        r(x + 1, y + 1, w - 2, h - 2, v)
    }

    private fun sky() {
        val sky =
            when {
                night -> 0x353752
                wet -> 0x7997a7
                dusk -> 0xe38979
                else -> 0x86cace
            }
        r(0, 0, 256, 144, sky)
        for (i in 0..6) r(0, 10 + i * 10, 256, 10, shade(sky, .065f * (i + 1)))
        if (night) repeat(90) { r(rand.nextInt(256), rand.nextInt(70), 1, 1, cream) }
        if (!wet) {
            val x = if (night) 64 else 190
            val y = if (dusk) 31 else 14
            blob(x, y, 20, 20, cream)
            blob(x + 3, y - 2, 14, 24, cream)
            if (night) blob(x + 5, y - 5, 20, 20, sky)
        }
        if (!night)
            repeat(8) {
                val x = rand.nextInt(256)
                val y = rand.nextInt(6, 55)
                val v = if (wet) 0x9eb5bf else if (dusk) 0xffcc91 else 0xfff7d8
                r(x, y, 35, 3, v)
                r(x + 4, y - 3, 23, 4, v)
                r(x + 9, y - 6, 12, 4, v)
                r(x + 37, y, 4, 2, v)
            }
        for (k in 0..1) for (i in -1..20) {
            val x = i * 16 + k * 6
            val y = rand.nextInt(36, 68) + k * 14
            val v =
                when {
                    night -> 0x393954
                    wet -> 0x668292
                    dusk -> 0xab646c
                    else -> 0x80aaa6
                }
            val wall = shade(v, if (k == 0) .27f else -.07f)
            r(x, y, 15, 88, wall)
            r(x + 9, y + 1, 6, 85, shade(wall, -.1f))
            r(x + 3, y - 3, 6, 3, wall)
            for (a in 0..1) for (b in 0..6) r(
                x + 2 + 4 * a,
                y + 4 + b * 7,
                2,
                4,
                if ((night || dusk) && rand.nextBoolean()) glow else shade(wall, .18f),
            )
        }
    }

    private fun tree(x: Int, y: Int, n: Int = 1) {
        r(x - 3 * n, y - 31 * n, 6 * n, 31 * n, wood)
        r(x + 1, y - 29 * n, 3 * n, 29 * n, rim)
        for (i in 0..6) r(x - i * n, y - (14 + i) * n, 3 * n, 3 * n, rim)
        for (i in 0..5) {
            val a = x + listOf(-13, -2, -14, 0, -7, -3)[i] * n
            val b = y - listOf(29, 30, 37, 38, 44, 35)[i] * n
            val color = if (dusk) 0x8d6655 else if (wet) 0x436762 else 0x6b9856
            blob(a, b, n * 15, n * 13, shade(color, -.24f))
            blob(a, b, n * 14, n * 9, color)
            for (j in 0..9) r(
                a + rand.nextInt(12 * n),
                b + rand.nextInt(8 * n),
                n * 2,
                n,
                shade(color, if (j % 2 == 0) .24f else -.09f),
            )
        }
    }

    private fun plant(x: Int, y: Int) {
        r(x - 8, y - 1, 18, 2, rim)
        r(x - 6, y - 10, 12, 10, 0xc2734f)
        r(x - 4, y - 8, 4, 8, 0xe5935e)
        r(x - 7, y - 11, 14, 3, 0xf9b071)
        r(x, y - 28, 1, 17, leaf)
        repeat(5) { i ->
            val dx = if (i % 2 == 0) -8 else 1
            blob(x + dx, y - 18 - i * 3, 8, 6, if (i % 2 == 0) leaf else 0x729e54)
            r(x + dx + 1, y - 17 - i * 3, 4, 1, 0xb3c771)
        }
    }

    private fun books(x: Int, y: Int, n: Int = 8) {
        repeat(n) {
            val h = rand.nextInt(7, 15)
            val a = x + it * 4
            r(a, y - h, 3, h, colors.random(rand))
            r(a, y - h + 2, 3, 1, cream)
            r(a, y - 2, 3, 1, wood)
        }
    }

    private fun board(x: Int, y: Int, w: Int) {
        r(x, y, w, 6, rim)
        r(x, y, w, 3, 0xd28952)
        r(x, y, w, 1, 0xffd58c)
    }

    private fun table(x: Int, y: Int, w: Int) {
        r(x + 4, y, 5, 124 - y, wood)
        r(x + w - 10, y, 5, 124 - y, wood)
        r(x + 4, y, w - 9, 10, rim)
        board(x, y, w)
        r(x + 8, y + 6, w - 19, 3, wood)
    }

    private fun lamp(x: Int, y: Int) {
        r(x, 0, 2, y, dark)
        r(x - 4, y - 2, 10, 5, dark)
        r(x - 8, y + 2, 18, 5, leaf)
        blob(x - 5, y + 7, 12, 6, glow)
        r(x - 11, y + 6, 24, 3, 0x355347)
        r(x - 10, y + 8, 22, 1, 0xffc466)
    }

    private fun mug(x: Int, y: Int) {
        r(x + 6, y - 6, 5, 5, cream)
        r(x + 7, y - 5, 3, 3, wood)
        r(x, y - 8, 8, 8, cream)
        r(x + 1, y - 7, 6, 2, wood)
        r(x + 1, y - 1, 7, 1, 0xdd9460)
    }

    private fun camera(x: Int, y: Int) {
        for (i in 0..16) {
            r(x - i / 2, y + i * 2, 2, 2, dark)
            r(x + i / 2, y + i * 2, 2, 2, dark)
        }
        r(x - 1, y + 1, 2, 30, rim)
        rectCam(x, y)
    }

    private fun rectCam(x: Int, y: Int) {
        r(x - 9, y - 11, 18, 12, 0x2d3038)
        r(x - 6, y - 14, 8, 4, dark)
        r(x - 9, y - 10, 18, 3, 0x74747c)
        blob(x - 3, y - 9, 10, 10, dark)
        blob(x - 2, y - 8, 8, 8, 0x78a4a5)
        r(x, y - 7, 4, 5, 0x213e4c)
        r(x + 3, y - 7, 2, 2, cream)
        r(x - 8, y - 6, 2, 2, 0xfa754c)
    }

    private fun room() {
        val wall =
            if (s == 10) 0x91b5ae else if (s == 5) 0xd7a067 else if (s == 11) 0xb77649 else 0xe9bd88
        r(0, 0, 256, 101, wall)
        r(0, 0, 256, 6, rim)
        board(0, 4, 256)
        for (i in 0..32) r(i * 8, 10, 1, 87, shade(wall, -.045f))
        r(0, 81, 256, 22, shade(wall, -.18f))
        board(0, 79, 256)
        r(0, 99, 256, 5, rim)
        for (i in 0..6) {
            val y = 104 + i * 7
            r(0, y, 256, 7, wood)
            repeat(7) { j ->
                val x = j * 46 - if (i % 2 == 0) 13 else 34
                r(x, y, 45, 6, shade(0xc48255, rand.nextFloat() * .18f - .08f))
                r(x + 1, y, 43, 1, 0xe6a165)
                r(x + 4, y + 3, rand.nextInt(3, 30), 1, 0xbe7b4a)
            }
        }
        val wx = if (s == 0 || s == 15 || s == 9) 130 else 15
        r(wx - 5, 12, 111, 74, rim)
        r(wx - 3, 14, 107, 70, 0xffd495)
        c.save()
        c.clipRect(wx, 16, wx + 101, 81)
        sky()
        tree(wx + 15, 98)
        c.restore()
        for (i in 1..2) {
            r(wx + 33 * i, 16, 4, 66, wood)
            r(wx + 33 * i, 16, 1, 66, cream)
        }
        r(wx, 38, 101, 3, wood)
        board(wx - 9, 81, 119)
        for (x in listOf(wx - 6, wx + 95)) {
            val v = if (s == 10) 0x496262 else 0xe5844d
            for (i in 0..3) r(
                x + i * 4,
                12,
                4,
                62 - i % 2 * 5,
                shade(v, if (i % 2 == 0) .12f else -.06f),
            )
            r(x - 1, 52, 18, 4, glow)
        }
        if (!night)
            for (i in 0..24) {
                paint.color = 0x22ffefaa
                c.drawRect(
                    (wx + 16 - i * 2).toFloat(),
                    81 + i * 2f,
                    (wx + 50 - i * 2).toFloat(),
                    83 + i * 2f,
                    paint,
                )
            }
        val bx = if (wx == 15) 151 else 25
        when (s) {
            0,
            15 -> {
                r(6, 77, 16, 46, rim)
                rectBed()
                r(28, 24, 48, 36, wood)
                r(31, 27, 42, 30, cream)
                r(34, 30, 36, 24, 0x91b8aa)
                blob(56, 32, 10, 10, glow)
                repeat(10) { r(34 + it * 3, 42 + abs(5 - it), 6, 8, leaf) }
                table(174, 94, 73)
                books(182, 94, 4)
                mug(210, 94)
                lamp(204, 27)
                plant(239, 125)
            }
            5 -> {
                r(142, 18, 96, 44, wood)
                r(145, 21, 90, 38, 0x325651)
                for (i in 0..3) {
                    r(152, 28 + i * 8, rand.nextInt(18, 44), 2, cream)
                    r(211, 28 + i * 8, 14, 2, glow)
                }
                for (x in listOf(38, 94, 190)) lamp(x, 15)
                r(134, 91, 122, 35, 0x965039)
                repeat(13) { r(135 + it * 10, 93, 7, 30, 0xc77547) }
                board(132, 90, 124)
                r(132, 121, 124, 5, rim)
                r(176, 68, 37, 22, dark)
                r(178, 69, 33, 9, 0xb8c7b3)
                r(179, 80, 31, 9, wood)
                repeat(3) {
                    mug(178 + it * 11, 68)
                    r(180 + it * 11, 80, 4, 4, dark)
                }
                mug(148, 90)
                plant(235, 90)
                table(3, 95, 68)
                plant(18, 95)
                mug(47, 95)
                for (x in listOf(156, 217)) {
                    r(x - 6, 113, 3, 20, dark)
                    r(x + 6, 113, 3, 20, dark)
                    board(x - 10, 110, 21)
                }
            }
            10 -> {
                r(144, 17, 97, 99, 0xf5dcaf)
                r(144, 99, 97, 16, 0xe6c695)
                board(139, 12, 107)
                r(169, 42, 3, 75, dark)
                blob(155, 32, 31, 28, dark)
                blob(158, 34, 25, 23, cream)
                r(160, 39, 21, 14, 0xfffff0)
                table(191, 86, 39)
                plant(210, 86)
                camera(76, 90)
                plant(22, 119)
                lamp(130, 23)
            }
            else -> {
                r(bx - 6, 15, 90, 66, rim)
                for (i in 0..2) {
                    books(bx, 35 + 20 * i, 19)
                    board(bx - 5, 35 + 20 * i, 88)
                }
                if (s == 4) {
                    r(10, 24, 111, 57, rim)
                    r(13, 27, 105, 50, 0x35615a)
                    for (i in 0..4) {
                        r(20 + i * 18, 34 + i % 2 * 12, 14, 12, colors[i])
                        r(23 + i * 18, 36 + i % 2 * 12, 7, 2, cream)
                    }
                    r(23, 66, 58, 2, cream)
                    r(23, 71, 34, 2, cream)
                }
                table(115, 97, 121)
                plant(218, 97)
                mug(131, 97)
                lamp(157, 20)
                if (s == 11) books(156, 97, 11)
                else if (s == 12) {
                    for (i in 0..5) r(159 + i * 6, 77, 4, 20, colors[i])
                    r(152, 91, 45, 6, rim)
                } else {
                    r(153, 69, 47, 27, dark)
                    r(156, 72, 41, 21, 0xa2d2ca)
                    for (i in 0..3) r(162, 76 + i * 4, rand.nextInt(9, 29), 2, 0xf7eed6)
                    r(150, 95, 53, 2, 0xccc6af)
                }
                plant(14, 121)
            }
        }
        blob(66, 118, 100, 18, 0xab563f)
        blob(69, 120, 94, 14, 0xffcd84)
        blob(72, 121, 88, 12, 0xcf6844)
        repeat(13) {
            r(77 + it * 6, 123, 3, 1, glow)
            r(77 + it * 6, 130, 3, 1, glow)
        }
        if (night) {
            c.drawColor(0x68202049)
            blob(193, 36, 24, 4, 0xffcb64)
            r(199, 40, 12, 4, cream)
        }
    }

    private fun rectBed() {
        r(12, 94, 78, 28, wood)
        r(12, 96, 78, 16, cream)
        blob(16, 87, 32, 12, 0xffffec)
        blob(43, 92, 50, 23, 0x538882)
        repeat(5) { r(48 + it * 9, 94, 3, 19, 0x80b4a1) }
        board(9, 114, 84)
    }

    private fun outside() {
        sky()
        r(0, 89, 256, 55, if (wet) 0x769096 else 0xe8b777)
        if (s == 6 || s == 8) {
            r(0, 78, 256, 28, if (s == 6) 0xa7bc62 else 0x68b6b0)
            repeat(100) {
                r(
                    rand.nextInt(256),
                    rand.nextInt(80, 106),
                    rand.nextInt(2, 10),
                    1,
                    if (s == 8) 0xafe2cc else 0x759c55,
                )
            }
            for (x in listOf(25, 210, 249)) tree(x, 107, 2)
            for (x in listOf(11, 72, 172, 223)) tree(x, 96)
            r(0, 129, 256, 20, 0x709351)
            repeat(90) {
                r(
                    rand.nextInt(255),
                    rand.nextInt(130, 143),
                    3,
                    2,
                    if (it % 3 == 0) cream else 0x92b35b,
                )
            }
        } else if (s == 2 || s == 14) {
            r(0, 40, 256, 60, 0xffdea1)
            r(0, 79, 256, 9, 0x548785)
            for (i in 0..6) {
                val x = i * 42 - 12
                blob(x, 49, 34, 25, rim)
                r(x + 2, 51, 30, 21, 0x629295)
                r(x + 4, 52, 25, 2, 0xa0ccc4)
                if (i % 3 == 0) {
                    r(x - 2, 44, 38, 2, rim)
                    r(x + 15, 45, 2, 55, rim)
                }
            }
            r(0, 98, 256, 8, dark)
            r(0, 109, 256, 3, 0xffdc61)
            for (i in 0..3) {
                r(i * 90 - 17, 0, 8, 109, 0x57615b)
            }
            board(0, 0, 256)
            r(0, 4, 256, 11, rim)
            r(73, 16, 67, 13, dark)
            for (i in 0..12) r(78 + i * 4, 21, 2, 3, glow)
        } else {
            for (i in 0..2) {
                val x = i * 105 - 46
                val v = if (s == 3) 0x447378 else colors[i]
                if (s != 13) {
                    r(x, 31, 82, 77, 0xf2cb93)
                    r(x + 6, 50, 70, 57, dark)
                    repeat(3) { j ->
                        r(x + 9 + j * 23, 55, 19, 39, if (wet) 0xe8ac62 else 0x68969a)
                    }
                    r(x, 43, 82, 12, v)
                    repeat(7) { j -> r(x + j * 12, 43, 6, 12, cream) }
                    r(x + 10, 36, 56, 3, wood)
                }
            }
            if (s == 3) {
                r(0, 0, 256, 105, 0x375863)
                for (i in 0..7) for (j in 0..3) {
                    val x = i * 33
                    val y = j * 26
                    r(x, y, 30, 23, if ((i + j) % 3 == 0) 0x619aa8 else 0x74b0bb)
                    for (k in 0..21) r(x + 23 - k, y + k, 4, 1, 0x8cc8c8)
                    r(x + 2, y + 21, 28, 2, 0x4e7a8b)
                }
                r(99, 62, 61, 43, dark)
                r(101, 65, 56, 40, 0x466772)
                r(127, 65, 2, 40, cream)
                r(94, 60, 72, 3, cream)
            }
            if (s == 13) {
                r(0, 89, 256, 15, rim)
                board(0, 87, 256)
                plant(38, 110)
                plant(216, 110)
            } else {
                tree(40, 114, 2)
                tree(226, 115)
                r(0, 130, 256, 14, 0x536166)
            }
            if (wet)
                repeat(70) {
                    r(rand.nextInt(256), rand.nextInt(110, 144), rand.nextInt(2, 13), 1, 0xadc7bc)
                }
        }
        for (x in listOf(156, 208)) r(x, 108, 4, 17, rim)
        for (i in 0..2) board(151, 94 + i * 8, 68)
    }

    fun background() {
        if (s in listOf(0, 4, 5, 9, 10, 11, 12, 15)) room() else outside()
    }

    fun animate(t: Float, a: Look, mode: Int, career: Int) {
        val frame = (t * 24).toInt()
        val walking = mode == 1 || (mode == 0 && s in listOf(1, 2, 3, 6, 7, 8, 13, 14))
        val working = mode == 2 || (mode == 0 && s in listOf(4, 5, 9, 10, 11, 12))
        val wave = mode == 3
        val x = if (walking) 114 + (sin(t * 6.283) * 50).toInt() else if (s == 10) 106 else 109
        val y = 124
        if (wet)
            for (i in 0..63) {
                val ax = (i * 53 + 270 - 21 * t).toInt() % 256
                val ay = (i * 97 + 144 * t).toInt() % 144
                r(ax, ay, 1, 4, 0xc6dfd9)
                r(ax - 1, ay + 4, 1, 2, 0xb8d4df)
            }
        if (s in listOf(0, 4, 5, 9, 10, 11, 12, 15)) {
            // Stripes of late sunlight and wallpaper flecks between objects.
            for (i in 0..10) {
                val x = 4 + (i * 47 + frame / 6) % 247
                val y = 15 + (i * 17 + frame / 3) % 67
                r(x, y, 1, 1, if (night) 0xd8b084 else 0xfff5c5)
            }
            if (s == 5) {
                val x = 94
                r(x - 13, 66, 26, 10, 0x92502f)
                r(x - 12, 62, 24, 5, 0xffcf73)
                for (n in 0..3) {
                    r(x - 10 + n * 6, 61 + n % 2, 5, 3, 0xb96535)
                    r(x - 9 + n * 6, 61 + n % 2, 2, 1, cream)
                }
            }
        }
        if (s == 13 || s == 14 || s == 6 || s == 8 || s == 1) {
            for (n in 0..2) {
                val bx = ((t * 298).toInt() + n * 16) % 298 - 24
                val by = 13 + (n % 2) * 5
                r(bx, by, 3, 1, 0x544355)
                r(bx - 3, by - 1 - (frame + n) % 2, 3, 1, 0x544355)
                r(bx + 3, by - 1 - (frame + n) % 2, 3, 1, 0x544355)
            }
        }
        if (s == 8)
            repeat(13) { i ->
                r((i * 37 + frame) % 256, 80 + (i * 7) % 23, if (i % 2 == 0) 4 else 2, 1, cream)
            }
        if (s == 5 || s == 9 || s == 0 || s == 15) {
            val ax =
                when (s) {
                    5 -> 151
                    9 -> 134
                    else -> 213
                }
            repeat(7) { i ->
                r(ax + (sin(i + t * 12.56) * 2).toInt(), 81 - i * 2 - (frame % 6 / 3), 2, 2, cream)
            }
        }
        if (!wet)
            repeat(12) { i ->
                val ax = (i * 53 + t * 8).toInt() % 248
                val ay = (i * 67 + 14 - t * 10).toInt() % 104
                r(ax, ay, 1, 1, cream)
                if ((frame + i) % 10 == 1) {
                    r(ax - 1, ay, 3, 1, cream)
                    r(ax, ay - 1, 1, 3, cream)
                }
            }
        // An independent companion with a moving tail.
        val cat = if (s == 10) 39 else 181
        r(cat, 126, 22, 2, rim)
        blob(cat, 118, 18, 8, 0xf5994b)
        r(cat, 113, 10, 10, 0xffb462)
        r(cat, 111, 3, 3, wood)
        r(cat + 7, 111, 3, 3, wood)
        r(cat + 1, 117, 2, 1, dark)
        r(cat + 6, 117, 2, 1, dark)
        r(cat + 2, 120, 5, 3, cream)
        repeat(5) { i ->
            r(cat + 16 + i, 122 - i * (1 + frame / 6 % 2), 3, 3, if (i == 4) cream else 0xf69846)
        }
        c.save()
        c.translate(x.toFloat(), y.toFloat())
        if (walking && t > .25f && t < .75f) c.scale(-1f, 1f)
        val skin = skins[a.skin].toInt()
        val hair = hairColors[a.tone].toInt()
        val top = closet[0][a.shirt].color.toInt()
        val pants = closet[1][a.pants].color.toInt()
        val step = if (walking) (sin(t * 25.13) * 4).toInt() else 0
        r(-16, 0, 32, 3, rim)
        for (i in listOf(-1, 1)) {
            val foot = i * 5 + step * i
            r(foot - 3, -14, 7, 13, pants)
            r(foot - 3, -4, 9, 4, dark)
            r(foot - 3, -1, 10, 2, cream)
        }
        c.translate(0f, if (frame % 6 < 3) -1f else 0f)
        if (a.hair in listOf(0, 2, 4, 5, 7, 10, 12)) blob(-15, -40, 30, 22, hair)
        blob(-10, -28, 20, 16, top)
        r(-10, -14, 20, 2, shade(top, -.2f))
        if (a.shirt == 1) repeat(3) { r(-9, -22 + it * 4, 18, 1, cream) }
        if (a.shirt == 3 || a.pants == 3) r(-12, -15, 24, 7, if (a.shirt == 3) top else pants)
        if (a.shirt == 2) {
            r(-7, -26, 3, 11, pants)
            r(5, -26, 3, 11, pants)
            r(-9, -19, 18, 7, pants)
        }
        r(-12, -25, 5, 11, top)
        r(-12, -15, 5, 5, skin)
        blob(-14, -53, 29, 27, hair)
        blob(-11, -46, 24, 19, skin)
        blob(-14, -50, 30, 7, hair)
        r(-11, -45, 5, 5, hair)
        r(-14, -42, 4, 10, hair)
        if (a.hair == 6) r(-11, -47, 25, 4, skin)
        when (a.hair) {
            0 -> {
                r(-8, -46, 7, 4, hair)
                r(-16, -28, 5, 3, hair)
                r(11, -40, 3, 10, hair)
            }
            1 -> {
                blob(-16, -58, 13, 11, hair)
                blob(6, -58, 13, 11, hair)
                r(-13, -49, 4, 2, top)
                r(9, -49, 4, 2, top)
            }
            2 -> {
                r(-16, -46, 4, 15, hair)
                r(-6, -45, 6, 3, hair)
                r(11, -46, 4, 16, hair)
            }
            3,
            9 -> {
                for (n in 0..4) blob(-16 + n * 6, -56 + n % 2 * 3, 10, 10, hair)
                if (a.hair == 9) {
                    blob(-19, -49, 8, 17, hair)
                    blob(10, -50, 9, 13, hair)
                }
            }
            4 -> {
                blob(-19, -53, 10, 23, hair)
                r(-16, -50, 3, 5, top)
            }
            5 -> {
                r(-10, -46, 23, 5, hair)
                r(8, -42, 2, 2, skin)
            }
            7 -> {
                r(0, -47, 3, 5, skin)
                r(-10, -45, 6, 3, hair)
                r(8, -45, 6, 3, hair)
            }
            8 -> {
                blob(-6, -61, 14, 10, hair)
                r(-6, -53, 15, 2, 0xf4af4c)
            }
            10 -> {
                repeat(4) {
                    blob(-17, -36 + it * 4, 7, 7, hair)
                    blob(12, -36 + it * 4, 7, 7, hair)
                }
                r(-16, -22, 6, 2, top)
                r(13, -22, 6, 2, top)
            }
            11 -> {
                r(-12, -45, 8, 4, hair)
                r(5, -45, 4, 2, hair)
            }
            12 -> {
                blob(-17, -34, 9, 12, hair)
                blob(11, -36, 7, 12, hair)
            }
            13 -> {
                for (i in 0..4) r(-9 + i * 4, -44 - i, 5, 4, hair)
            }
        }
        if (a.hair == 0 || a.extra == 2) r(-12, -45, 6, 2, 0xffc447)
        r(-7, -51, 9, 2, shade(hair, .25f))
        for (i in listOf(-3, 7)) {
            r(i, -39, 3, if (frame == 13 || a.eyes == 2) 1 else 5, 0x38242a)
            if (a.extra == 1) {
                r(i - 3, -41, 9, 1, dark)
                r(i - 3, -34, 9, 1, dark)
                r(i - 3, -40, 1, 6, dark)
                r(i + 5, -40, 1, 6, dark)
            }
        }
        r(1, -32, 5, 2, 0x9b4a36)
        r(-8, -34, 4, 2, 0xf68760)
        if (a.smile == 0) {
            r(0, -33, 7, 2, 0x813631)
            r(1, -33, 5, 1, cream)
        }
        if (a.smile == 2) r(2, -34, 3, 4, rim)
        if (a.extra == 2) {
            r(-11, -48, 4, 9, cream)
            r(-14, -46, 10, 4, cream)
            r(-11, -46, 4, 4, 0xf5b634)
        }
        if (a.extra == 3) r(-11, -28, 23, 4, 0xc44138)
        if (a.extra == 4) r(0, -21, 12, 9, 0xe9aa31)
        if (a.extra == 5) r(-15, -42, 7, 11, 0x566894)
        val arm = if (frame % 6 < 3) 0 else 3
        if (wave) {
            r(9, -25, 11, 6, top)
            r(16 + arm, -33, 5, 11, skin)
        } else if (working) {
            r(8, -24, 11, 7, top)
            r(15, -23 - arm, 5, 6, skin)
            when (career) {
                0 -> {
                    rectCam(18, -23 - arm * 2)
                    if (frame == 6) {
                        r(22, -44, 2, 12, cream)
                        r(17, -39, 12, 2, cream)
                    }
                }
                1 -> {
                    mug(16, -19 - arm)
                    r(19, -33 - arm, 2, 4, cream)
                }
                else -> {
                    r(12, -21, 18, 3, dark)
                    r(25, -34, 8, 14, 0x5e7f8b)
                    r(14, -23 - arm, 5, 3, skin)
                }
            }
        } else {
            r(9 + step / 2, -25, 5, 12, top)
            r(9 + step / 2, -14, 5, 5, skin)
        }
        c.restore()
    }
}

fun landscape(s: Int) =
    Bitmap.createBitmap(256, 144, Bitmap.Config.ARGB_8888).also { Pixel(Sheet(it), s).background() }

fun sceneFrame(canvas: Sheet, base: Bitmap, s: Int, look: Look, t: Float, mode: Int, career: Int) {
    canvas.drawBitmap(base, 0f, 0f, null)
    Pixel(canvas, s).animate(t, look, mode, career)
}

@Composable
fun Scene(
    s: Int,
    look: Look,
    modifier: Modifier,
    career: Int = 0,
    running: Boolean = true,
    speed: Int = 1,
    action: Int = 0,
) {
    val base = remember(s) { landscape(s) }
    val reduced = LocalReduced.current
    val phase = remember { mutableFloatStateOf(0f) }
    LaunchedEffect(running, speed, reduced) {
        if (!running || reduced) return@LaunchedEffect
        var last = withFrameNanos { it }
        while (true) {
            kotlinx.coroutines.delay(42)
            val now = withFrameNanos { it }
            phase.floatValue =
                (phase.floatValue + (now - last).coerceAtMost(250000000L) / 4000000000f * speed) %
                    1f
            last = now
        }
    }
    val bmp = remember { Bitmap.createBitmap(256, 144, Bitmap.Config.ARGB_8888) }
    val buffer = remember { Sheet(bmp) }
    val paint = remember { Paint().apply { isFilterBitmap = false } }
    Canvas(modifier.semantics { contentDescription = scenes[s] + "像素场景" }) {
        sceneFrame(buffer, base, s, look, phase.floatValue, action, career)
        val canvas = drawContext.canvas.nativeCanvas
        val scale = max(size.width / 256f, size.height / 144f)
        val x = (size.width - 256 * scale) / 2
        val y = (size.height - 144 * scale) / 2
        canvas.save()
        canvas.clipRect(0f, 0f, size.width, size.height)
        canvas.drawBitmap(
            bmp,
            null,
            android.graphics.RectF(x, y, x + 256f * scale, y + 144f * scale),
            paint,
        )
        canvas.restore()
    }
}
