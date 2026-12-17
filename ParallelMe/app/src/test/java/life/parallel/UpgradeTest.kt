package life.parallel

import android.content.Context
import android.graphics.Bitmap
import androidx.room.Room
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class UpgradeTest {
    val app: Context get() = RuntimeEnvironment.getApplication()

    @Test fun actualRoomVersionOneFileKeepsProgressAndReservesLegacyVisits() {
        val file = "migration-" + id() + ".db"
        val day = today().plusDays(2)
        val visit = Visit(0,day,0,false,"演示",200,20,"昵称")
        val job = Job("旧任务",30,day)
        val legacy = json.toJson(mapOf("name" to "曾用昵称","jobs" to listOf(job),
            "reviews" to listOf(mapOf("key" to "old","keep" to "体验保留","doubt" to "",
                "next" to "下次","mood" to "投入","day" to day,"image" to "")),
            "visits" to listOf(visit), "created" to true))
        app.openOrCreateDatabase(file,Context.MODE_PRIVATE,null).use {
            it.execSQL("CREATE TABLE Account (user TEXT NOT NULL, salt BLOB NOT NULL, verifier BLOB NOT NULL, data TEXT NOT NULL, PRIMARY KEY(user))")
            it.execSQL("INSERT INTO Account VALUES (?, ?, ?, ?)", arrayOf("old", byteArrayOf(4),byteArrayOf(1,2),legacy))
            it.version=1
        }
        val db = Room.databaseBuilder(app,Archive::class.java,file).addMigrations(rosterMigration)
            .allowMainThreadQueries().build()
        try {
            runBlocking {
                migrateProfiles(db)
                val row = db.profiles().load("old")!!
                assertArrayEquals(byteArrayOf(1,2),row.verifier)
                assertFalse(row.data.contains("体验保留"))
                val d = row.decodeLife()
                assertEquals(job,d.jobs.single())
                assertEquals("体验保留",d.reviews.single().keep)
                assertNull(d.reviews.single().career)
                assertTrue(d.bookmarks.isEmpty() && d.drafts.isEmpty() && d.serviceUrl.isBlank())
                assertTrue(d.posts.isEmpty())
                assertEquals(visit,d.visits.single())
                assertEquals(3,db.slots().at("old",day,0).size)
                assertFalse(Life().matchSlot(visit,db.slots().at("other",day,0)).available)
                migrateProfiles(db)
                assertEquals(row.data,db.profiles().load("old")!!.data)
            }
        } finally { db.close(); app.deleteDatabase(file) }
    }

    @Test fun wrongOwnerCannotDecodeAndExportsExcludePrivateFields() {
        val d = sample().copy(name="不导出姓名",serviceUrl="https://example.org/guide",
            reviews=listOf(Journal("不导出文字","","","很投入",image="不导出照片.jpg")),
            visits=listOf(Visit(0,today(),0,false,"不导出目标",200,20,"不导出签名")),
            contacts=mapOf(0 to listOf(Message("不导出消息"))))
        val raw = d.encodeFor("first")
        assertFalse(raw.contains("不导出"))
        assertEquals(d,Account("first",byteArrayOf(),byteArrayOf(),raw).decodeLife())
        assertTrue(runCatching { Account("second",byteArrayOf(),byteArrayOf(),raw).decodeLife() }.isFailure)
        val stats = d.exportSummary(true,true)
        assertFalse(stats.contains("不导出") || stats.contains("example.org") || stats.contains("reviews"))
        assertFalse(d.exportSummary(false,true).contains("progress"))
        assertFalse(d.exportSummary(true,false).contains("rewards"))
        assertTrue(stats.contains("plannedMinutes"))
        assertTrue(Network.allowed("https://example.org/guide"))
        assertFalse(Network.allowed("http://example.org/guide"))
        assertFalse(Network.allowed("https://example.org/guide?personal=1"))
    }

    @Test fun oldImagesAreUpgradedAndNewImagesAreReadable() {
        val name = "image-" + id() + ".jpg"
        val tmp = "image-" + id() + ".jpg"
        val db = Room.inMemoryDatabaseBuilder(app,Archive::class.java).allowMainThreadQueries().build()
        try {
            val bitmap = Bitmap.createBitmap(14,10,Bitmap.Config.ARGB_8888)
            app.openFileOutput(name,0).use { bitmap.compress(Bitmap.CompressFormat.JPEG,84,it) }
            app.writeAttachment(tmp,bitmap)
            assertEquals(14,app.readAttachment(tmp)!!.width)
            assertEquals("pm2:",app.openFileInput(tmp).use { it.readBytes().decodeToString().take(4) })
            val life = Life(reviews=listOf(Journal("keep","","","仍好奇",image=name)))
            runBlocking {
                db.profiles().create(Account("one",byteArrayOf(),byteArrayOf(),life.encodeFor("one")))
                app.prepareImages(db)
            }
            assertEquals("pm2:",app.openFileInput(name).use { it.readBytes().decodeToString().take(4) })
            assertEquals(10, app.readAttachment(name)!!.height)
            assertFalse(app.getFileStreamPath(tmp).exists())
        } finally { app.deleteFile(name); app.deleteFile(tmp); db.close() }
    }

    @Test fun sameDeviceMessagesPersistWithNoThirdPartyAccess() {
        val first = id()
        val second = id()
        val extra = id()
        try {
            val start = LocalSquare.change(app) { it.identify(first,"A",Look()).identify(second,"B",Look()).identify(extra,"C",Look()) }
            val route = Direction(start.ids.getValue(first), start.ids.getValue(second))
            val now = System.currentTimeMillis()
            LocalSquare.change(app) { it.send(route, "私密问候",now) }
            val again = LocalSquare.change(app) { it }
            assertTrue(again.visibleTo(again.ids.getValue(extra)).letters.isEmpty())
            assertEquals(ContactState.WAIT,again.contact(route,now))
            assertEquals("私密问候", again.visibleTo(route.to).letters.single().body)
            assertFalse(java.io.File(app.noBackupFilesDir,"square-v1.bin").readText().contains("私密问候"))
            clearSocial(app, first)
            assertTrue(LocalSquare.change(app) { it }.letters.none { it.route == route })
        } finally {
            clearSocial(app,first); clearSocial(app,second); clearSocial(app,extra)
        }
    }
}
