package life.parallel

import javax.crypto.KeyGenerator

// Robolectric has no hardware-backed Keystore. A per-process test key exercises real AES-GCM.
class TestApplication : ParallelApp() {
    override fun onCreate() {
        super.onCreate()
        val field = DeviceVault::class.java.getDeclaredField("current")
        field.isAccessible = true
        if (field.get(DeviceVault) == null)
            field.set(DeviceVault, KeyGenerator.getInstance("AES").apply { init(256) }.generateKey())
    }
}
