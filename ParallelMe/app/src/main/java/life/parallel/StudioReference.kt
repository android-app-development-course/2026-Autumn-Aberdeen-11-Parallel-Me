package life.parallel

import android.content.ContentResolver
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

// Transient picker access only. The bitmap, URI and permission are never stored in a profile.
@Composable
internal fun ReferenceControl(uri: Uri?, set: (Uri?) -> Unit) {
    var explain by remember { mutableStateOf(false) }
    val v = vm
    val picker = rememberLauncherForActivityResult(PickVisualMedia()) { it?.let(set) }
    Link(if (uri == null) "照片对照" else "移除照片") {
        if (uri == null) explain = true else set(null)
    }
    if (explain) {
        Pop("对照照片，手动调整", { explain = false }) {
            T("选择一张照片放在造型旁边，方便比较五官。也可以直接跳过。")
            Hint("仅在这次编辑中查看。应用不上传照片、不保存副本，也不做面部识别。可随时点「移除照片」。")
            Act("选择一张照片") {
                explain = false
                runCatching { picker.launch(PickVisualMediaRequest(PickVisualMedia.ImageOnly)) }
                    .onFailure { v.say("无法打开选图工具，仍可手动调整造型") }
            }
            Act("跳过", light = true) { explain = false }
        }
    }
}

private fun referenceBitmap(resolver: ContentResolver, uri: Uri): Bitmap? {
    if (uri.scheme != ContentResolver.SCHEME_CONTENT) return null
    if (Build.VERSION.SDK_INT >= 28) {
        return ImageDecoder.decodeBitmap(ImageDecoder.createSource(resolver, uri)) { decoder, image, _ ->
            val longest = maxOf(image.size.width, image.size.height)
            decoder.setTargetSampleSize((longest / 640).coerceAtLeast(1))
            decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
        }
    }
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true; inSampleSize = 1 }
    resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
    bounds.inJustDecodeBounds = false
    while (maxOf(bounds.outWidth, bounds.outHeight) / bounds.inSampleSize > 960) {
        bounds.inSampleSize *= 2
    }
    return resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
}

@Composable
internal fun ReferencePane(uri: Uri, modifier: Modifier) {
    val resolver = LocalContext.current.contentResolver
    val bitmap by produceState<Result<Bitmap?>?>(null, uri) {
        value = withContext(Dispatchers.IO) {
            try {
                Result.success(referenceBitmap(resolver, uri))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Result.failure(e)
            }
        }
    }
    Box(modifier.clip(round).background(palette.surfaceVariant), Alignment.Center) {
        val image = bitmap?.getOrNull()
        when {
            bitmap == null -> CircularProgressIndicator(Modifier.size(30.dp))
            image == null -> Hint("照片暂时无法读取，请移除后重试", Modifier.padding(12.dp))
            else -> Image(image.asImageBitmap(), "本次捏脸对照照片", Modifier.fillMaxSize(), contentScale = ContentScale.Fit)
        }
    }
}
