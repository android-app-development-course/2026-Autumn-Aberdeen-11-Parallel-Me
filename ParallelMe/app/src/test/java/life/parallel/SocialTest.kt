package life.parallel

import java.time.Instant
import org.junit.Assert.*
import org.junit.Test

class SocialTest {
    private val fresh = SocialBook().identify("甲账号","甲",Look())
        .identify("乙账号","乙",Look(hair=5)).identify("丙账号","丙",Look())
    private val a = fresh.ids.getValue("甲账号")
    private val b = fresh.ids.getValue("乙账号")
    private val c = fresh.ids.getValue("丙账号")
    private val pair = Direction(a,b)
    private val now = Instant.parse("2026-12-17T15:59:30Z").toEpochMilli()
    private val post = Post("账号","观察","正文","体验心得",image="private.jpg",career=0,actualMinutes=22)

    @Test fun postsAreOptInAndPhotosAreSeparatelyOptIn() {
        assertTrue(fresh.visibleTo(c).entries.isEmpty())
        val shared = fresh.publish(a,post,false)
        val visible = shared.visibleTo(b).entries.single().post
        assertEquals("甲",visible.author)
        assertEquals("",visible.image)
        assertEquals(22,visible.actualMinutes)
        assertTrue(shared.visibleTo(b).ids.isEmpty())
        assertEquals(post.image,shared.publish(a,post,true).visibleTo(c).entries.single().post.image)
        assertEquals(shared, shared.withdraw(b, post.key))
        assertTrue(shared.withdraw(a,post.key).entries.isEmpty())
        assertTrue(runCatching { shared.publish(b,post,false) }.isFailure)
        assertTrue(runCatching { shared.publish(a,examples.first(),false) }.isFailure)
    }

    @Test fun quotaBelongsToPairNotPostAndResetsAtBeijingMidnight() {
        val one = fresh.publish(b,post,false).send(pair,"你好",now)
        val two = one.publish(b,post.copy(key="new"),false)
        val reopened = json.fromJson(json.toJson(two), SocialBook::class.java)
        assertEquals(ContactState.WAIT,reopened.contact(pair,now+29000))
        assertTrue(runCatching { reopened.send(pair,"再次",now+29000) }.isFailure)
        assertEquals(ContactState.GREET,reopened.contact(pair,now+30000))
        assertEquals(ContactState.GREET,reopened.contact(Direction(a,c),now))
        assertTrue(reopened.visibleTo(c).letters.isEmpty())
        assertEquals("你好",reopened.visibleTo(b).letters.single().body)
    }

    @Test fun onlyRecipientFollowOrReplyUnlocks() {
        val one = fresh.send(pair,"一条",now)
        assertEquals(ContactState.WAIT,one.follow(pair).contact(pair,now))
        val followed = one.follow(pair.reverse())
        assertEquals(ContactState.OPEN,followed.contact(pair,now))
        val replied = one.send(pair.reverse(),"你好",now+3000)
        assertEquals(ContactState.OPEN,replied.contact(pair,now+4000))
        assertEquals(ContactState.OPEN,replied.contact(pair.reverse(),now+4000))
        assertEquals(ContactState.BLOCKED, replied.contact(Direction(a,a),now))
    }

    @Test fun blocksHideBothSidesAndDeletionRevokesSharedData() {
        val before = fresh.publish(a,post,true).publish(b,post.copy(key="b"),false)
            .follow(pair).follow(pair.reverse()).send(pair,"hi",now)
        val blocked = before.block(pair)
        assertTrue(blocked.following.isEmpty())
        for (dir in listOf(pair,pair.reverse())) {
            assertEquals(ContactState.BLOCKED, blocked.contact(dir,now))
            assertTrue(runCatching { blocked.send(dir,"no",now) }.isFailure)
            assertTrue(blocked.visibleTo(dir.from).entries.all { it.owner == dir.from })
            assertTrue(blocked.visibleTo(dir.from).letters.isEmpty())
        }
        val gone = blocked.flag(pair,"骚扰",now).remove("甲账号")
        assertFalse(a in gone.people)
        assertTrue(gone.entries.none { it.owner == a })
        assertTrue(gone.blocked.isEmpty() && gone.letters.isEmpty() && gone.reports.isEmpty())
        assertNotEquals(a,gone.identify("甲账号","重建",Look()).ids["甲账号"])
    }

    @Test fun loginIsNotAnAliasEvenAfterARename() {
        val book = fresh.identify("甲账号","甲账号",Look(hair=3))
        assertEquals(a,book.ids["甲账号"])
        assertFalse(book.people.getValue(a).alias.contains("甲账号"))
        assertEquals(3,book.people.getValue(a).look.hair)
    }
}
