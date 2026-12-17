package life.parallel

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import java.security.KeyStore
import java.util.Base64
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

private const val prefix = "pm2:"
private const val alias = "life.parallel.local.v2"

// Never persist the key in preferences or silently fall back to cleartext if key access fails.
internal object DeviceVault {
    private var current: SecretKey? = null
    @Synchronized fun key(): SecretKey {
        current?.let { return it }
        val store = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        val key = store.getKey(alias, null) as? SecretKey ?:
            KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore").run {
                init(KeyGenParameterSpec.Builder(alias,
                    KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                    .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                    .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                    .setKeySize(256).build())
                generateKey()
            }
        current = key
        return key
    }
}

internal fun seal(raw: String, domain: String = "square"): String {
    val cipher = Cipher.getInstance("AES/GCM/NoPadding")
    cipher.init(Cipher.ENCRYPT_MODE, DeviceVault.key())
    cipher.updateAAD(domain.encodeToByteArray())
    check(cipher.iv.size == 12)
    return prefix + Base64.getEncoder().encodeToString(cipher.iv + cipher.doFinal(raw.encodeToByteArray()))
}

internal fun unseal(raw: String, domain: String = "square"): String {
    require(raw.startsWith(prefix))
    val bytes = Base64.getDecoder().decode(raw.removePrefix(prefix))
    require(bytes.size >= 28)
    val cipher = Cipher.getInstance("AES/GCM/NoPadding")
    cipher.init(Cipher.DECRYPT_MODE, DeviceVault.key(), GCMParameterSpec(128, bytes, 0, 12))
    cipher.updateAAD(domain.encodeToByteArray())
    return cipher.doFinal(bytes, 12, bytes.size - 12).decodeToString()
}

fun Life.encodeFor(owner: String) = seal(json.toJson(this), "profile/$owner")
fun Account.decodeLife(): Life = json.fromJson(
    if (data.trimStart().startsWith("{")) data else unseal(data, "profile/$user"),
    Life::class.java
)

fun Life.exportSummary(includePlan: Boolean, includeBadges: Boolean): String {
    val summary = mutableMapOf<String, Any>("version" to BuildConfig.VERSION_NAME)
    if (includePlan) summary["progress"] = careers.mapIndexed { c, title ->
        val group = jobs.filter { it.career == c }
        mapOf("career" to title, "completed" to group.count { it.state == 1 },
            "tasks" to group.size, "plannedMinutes" to group.sumOf { it.minutes })
    }
    if (includeBadges) summary["rewards"] = mapOf("gems" to gems, "entries" to trades.size)
    return json.toJson(summary)
}
