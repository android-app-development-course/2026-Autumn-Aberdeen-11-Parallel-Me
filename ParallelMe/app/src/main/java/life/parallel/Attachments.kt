package life.parallel

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.AtomicFile
import java.io.ByteArrayOutputStream
import java.util.Base64

private val managed = Regex("image-[0-9a-fA-F-]{36}[.]jpg")
internal val Life.attachments: Set<String>
    get() = (posts.map { it.image } + reviews.map { it.image }).filter { managed.matches(it) }.toSet()

private fun Context.storeImage(file: String, jpeg: ByteArray) {
    require(managed.matches(file))
    val encrypted = seal(Base64.getEncoder().encodeToString(jpeg), "image/$file")
    val target = AtomicFile(getFileStreamPath(file))
    val out = target.startWrite()
    try {
        out.write(encrypted.encodeToByteArray())
        target.finishWrite(out)
    } catch (e: Exception) {
        target.failWrite(out)
        throw e
    }
}

internal fun Context.writeAttachment(file: String, bmp: Bitmap) {
    val jpeg = ByteArrayOutputStream()
    check(bmp.compress(Bitmap.CompressFormat.JPEG, 85, jpeg))
    storeImage(file, jpeg.toByteArray())
}

private fun ByteArray.isLegacyJpeg() = size > 2 && first() == (-1).toByte() && this[1] == (-40).toByte()

internal fun Context.readAttachment(file: String): Bitmap? {
    require(managed.matches(file))
    val raw = AtomicFile(getFileStreamPath(file)).openRead().use { it.readBytes() }
    val bytes = if (raw.isLegacyJpeg()) raw else Base64.getDecoder().decode(unseal(raw.decodeToString(), "image/$file"))
    return BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
}

/** Run only during startup, before the first screen can create a new draft. */
internal suspend fun Context.prepareImages(db: Archive) {
    val referenced = db.profiles().all().flatMap { it.decodeLife().attachments }.toSet()
    val public = LocalSquare.change(this) { it }.entries.map { it.post.image }.toSet()
    val keep = referenced + public
    for (file in fileList().filter { managed.matches(it) }) {
        if (file !in keep) {
            deleteFile(file)
            continue
        }
        val target = AtomicFile(getFileStreamPath(file))
        target.openRead().use { input ->
            if (input.read() != 255 || input.read() != 216) return@use
            val jpeg = byteArrayOf(-1, -40) + input.readBytes()
            storeImage(file, jpeg)
        }
    }
}
