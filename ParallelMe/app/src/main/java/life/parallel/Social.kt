package life.parallel

import android.content.Context
import android.util.AtomicFile
import java.io.File
import java.time.Instant
import java.time.ZoneId

// An alias is meaningful only on this installation. Never use the editable name as an identity.
internal data class SquareMember(val id: String, val alias: String, val look: Look)

internal data class SharedEntry(val owner: String, val post: Post)

internal data class Direction(val from: String, val to: String) {
    fun reverse() = Direction(to, from)
    fun involves(id: String) = from == id || to == id
}

internal data class Letter(
    val route: Direction,
    val body: String,
    val sent: Long,
    val read: Boolean = false,
)

internal data class LocalFlag(val route: Direction, val reason: String, val sent: Long)

private val china = ZoneId.of("Asia/Shanghai")
internal fun squareTime(ms: Long) = Instant.ofEpochMilli(ms).atZone(china)

internal enum class ContactState {
    BLOCKED, WAIT, GREET, OPEN
}

// Only explicitly shared entries are copied here. Private journals, source jobs, logins and
// agreements never go into an entry. Logins are only used by the encrypted local identity index.
internal data class SocialBook(
    val ids: Map<String, String> = emptyMap(),
    val people: Map<String, SquareMember> = emptyMap(),
    val entries: List<SharedEntry> = emptyList(),
    val following: Set<Direction> = emptySet(),
    val blocked: Set<Direction> = emptySet(),
    val letters: List<Letter> = emptyList(),
    val reports: List<LocalFlag> = emptyList(),
) {
    fun identify(user: String, name: String, look: Look): SocialBook {
        require(user.isNotBlank())
        val me = ids[user] ?: id()
        val alias = name.trim().take(14).takeUnless {
            it.isBlank() || it.contains(user, ignoreCase = true)
        } ?: "探索者 · " + me.take(4).uppercase()
        val member = SquareMember(me, alias, look)
        return copy(ids = ids + (user to me), people = people + (me to member))
    }

    fun blocked(pair: Direction) = pair in blocked || pair.reverse() in blocked

    fun contact(pair: Direction, now: Long): ContactState {
        if (pair.from == pair.to || pair.from !in people || pair.to !in people || blocked(pair))
            return ContactState.BLOCKED
        val incoming = pair.reverse()
        val sent = letters.lastOrNull { it.route == pair }
        if (incoming in following || (sent != null && letters.any { it.route == incoming }))
            return ContactState.OPEN
        if (sent != null && squareTime(sent.sent).toLocalDate() == squareTime(now).toLocalDate())
            return ContactState.WAIT
        return ContactState.GREET
    }

    fun send(pair: Direction, text: String, now: Long): SocialBook {
        require(text.trim().length in 1..500)
        check(contact(pair, now) in listOf(ContactState.GREET, ContactState.OPEN))
        return copy(letters = letters + Letter(pair, text.trim(), now))
    }

    fun markRead(incoming: Direction) = copy(
        letters = letters.map { if (it.route == incoming) it.copy(read = true) else it }
    )

    fun follow(pair: Direction): SocialBook {
        check(!blocked(pair) && pair.from in people && pair.to in people && pair.from != pair.to)
        return copy(following = following.toggle(pair))
    }

    fun block(pair: Direction): SocialBook {
        check(pair.from in people && pair.to in people && pair.from != pair.to)
        return copy(
            blocked = blocked.toggle(pair),
            following = following - pair - pair.reverse(),
        )
    }

    fun flag(pair: Direction, reason: String, now: Long): SocialBook {
        check(pair.from in people && pair.to in people && pair.from != pair.to)
        return copy(reports = reports.filterNot { it.route == pair } + LocalFlag(pair, reason, now))
    }

    fun publish(me: String, post: Post, includePhoto: Boolean): SocialBook {
        val author = people.getValue(me)
        // Existing private posts never enter the shared collection by migration.
        check(!post.sample && entries.none { it.post.key == post.key && it.owner != me })
        val visible = post.copy(
            author = author.alias,
            look = author.look,
            image = if (includePhoto) post.image else "",
        )
        return copy(entries = listOf(SharedEntry(me, visible)) + withdraw(me, post.key).entries)
    }

    fun withdraw(me: String, key: String) =
        copy(entries = entries.filterNot { it.owner == me && it.post.key == key })

    fun remove(user: String): SocialBook {
        val me = ids[user] ?: return this
        return copy(
            ids = ids - user,
            people = people - me,
            entries = entries.filterNot { it.owner == me },
            following = following.filterNot { it.involves(me) }.toSet(),
            blocked = blocked.filterNot { it.involves(me) }.toSet(),
            letters = letters.filterNot { it.route.involves(me) },
            reports = reports.filterNot { it.route.involves(me) },
        )
    }

    // Return only the public identities visible from this account. In particular, neither another
    // account's login nor a third party's inbox should ever reach a screen or a navigation argument.
    fun visibleTo(me: String): SocialBook {
        require(me in people)
        val visible = entries.filterNot { blocked(Direction(me, it.owner)) }
        val follows = following.filter { it.involves(me) }.toSet()
        val blocks = blocked.filter { it.involves(me) }.toSet()
        val messages = letters.filter { it.route.involves(me) && !blocked(it.route) }
        val peers = (follows + blocks + messages.map { it.route })
            .flatMap { listOf(it.from, it.to) }.toSet() + visible.map { it.owner } + me
        return SocialBook(
            people = people.filterKeys { it in peers },
            entries = visible,
            following = follows,
            blocked = blocks,
            letters = messages,
            reports = reports.filter { it.route.from == me },
        )
    }
}

// A single app process owns this file. Read, check the latest permission/quota, and replace the
// encrypted snapshot under one lock so double taps and two screens cannot spend the same greeting.
internal object LocalSquare {
    @Synchronized
    fun change(context: Context, operation: (SocialBook) -> SocialBook): SocialBook {
        val file = AtomicFile(File(context.noBackupFilesDir, "square-v1.bin"))
        val prior = try {
            file.openRead().use { json.fromJson(unseal(it.readBytes().decodeToString()), SocialBook::class.java) }
                ?: error("Invalid square data")
        } catch (missing: java.io.FileNotFoundException) {
            if (file.baseFile.exists()) throw missing
            SocialBook()
        }
        val result = operation(prior)
        if (prior != result) {
            val encrypted = seal(json.toJson(result)).encodeToByteArray()
            val out = file.startWrite()
            try {
                out.write(encrypted)
                file.finishWrite(out)
            } catch (e: Exception) {
                file.failWrite(out)
                throw e
            }
        }
        return result
    }
}

fun clearSocial(context: Context, user: String) {
    LocalSquare.change(context) { it.remove(user) }
}
