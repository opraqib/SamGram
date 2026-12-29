package com.exteragram.messenger.samgram

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase as AndroidDb
import android.database.sqlite.SQLiteOpenHelper
import androidx.collection.LongSparseArray
import com.exteragram.messenger.isMessageHistoryDeletedEnabled
import com.exteragram.messenger.isMessageHistoryEditedEnabled
import org.telegram.messenger.ApplicationLoader
import org.telegram.messenger.MessageObject
import org.telegram.messenger.MessagesStorage
import org.telegram.tgnet.TLRPC
import java.util.Locale

/**
 * SamGram: deleted / edited message history (AyuGram-inspired), slice 1.
 *
 * Capture + local storage only; viewer UI is slice 2. Design:
 * workspace/forks/samgram/message-history-design.md
 *
 * How capture works: MessagesController posts delete/edit writes to
 * MessagesStorage's FIFO storage queue. These entry points are called
 * immediately before those writes are posted, and post a capture runnable
 * to the same queue, so the old messages_v2 rows are still readable when
 * capture runs. Normal delete/edit processing is unchanged.
 *
 * Everything is wrapped in try/catch: capture must never break update
 * handling. Local only, nothing is uploaded. Master pref defaults OFF.
 */
object MessageHistory {

    const val KIND_DELETED = "deleted"
    const val KIND_EDITED = "edited"

    private const val MAX_ROWS = 10_000
    private const val DB_VERSION = 1

    data class Entry(
        val id: Long,
        val kind: String,
        val dialogId: Long,
        val messageId: Int,
        val senderId: Long,
        val messageDate: Int,
        val capturedAt: Int,
        val text: String?,
        val newText: String?,
        val mediaKind: String?,
        val mediaId: Long,
        val mediaName: String?,
        val mediaMime: String?,
        val out: Boolean,
        val groupedId: Long
    )

    private class Helper(context: Context, account: Int) :
        SQLiteOpenHelper(context, "samgram_history_$account.db", null, DB_VERSION) {

        override fun onCreate(db: AndroidDb) {
            db.execSQL(
                "CREATE TABLE history(" +
                    "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                    "kind TEXT NOT NULL," +
                    "dialog_id INTEGER NOT NULL," +
                    "message_id INTEGER NOT NULL," +
                    "sender_id INTEGER NOT NULL DEFAULT 0," +
                    "message_date INTEGER NOT NULL DEFAULT 0," +
                    "captured_at INTEGER NOT NULL," +
                    "text TEXT," +
                    "new_text TEXT," +
                    "media_kind TEXT," +
                    "media_id INTEGER NOT NULL DEFAULT 0," +
                    "media_name TEXT," +
                    "media_mime TEXT," +
                    "out INTEGER NOT NULL DEFAULT 0," +
                    "grouped_id INTEGER NOT NULL DEFAULT 0)"
            )
            db.execSQL("CREATE INDEX history_dialog_idx ON history(dialog_id, captured_at)")
            db.execSQL("CREATE INDEX history_captured_idx ON history(captured_at)")
        }

        override fun onUpgrade(db: AndroidDb, oldVersion: Int, newVersion: Int) {
            // v1: nothing to migrate yet.
        }
    }

    private val helpers = HashMap<Int, Helper>()

    @Synchronized
    private fun db(account: Int): AndroidDb {
        val helper = helpers.getOrPut(account) {
            Helper(ApplicationLoader.applicationContext, account)
        }
        return helper.writableDatabase
    }

    // ---- capture entry points (called from MessagesController) ----

    /**
     * [deleted] maps dialogId -> message ids; key 0 means private/basic-group
     * deletions where the update carried no dialog id (mirrors
     * MessagesController's deletedMessages map).
     */
    @JvmStatic
    fun captureDeleted(
        account: Int,
        storage: MessagesStorage,
        deleted: LongSparseArray<ArrayList<Int>>
    ) {
        try {
            if (!isMessageHistoryDeletedEnabled() || deleted.size() == 0) return
            // Copy now: caller may reuse/mutate the map after we return.
            val snapshot = ArrayList<Pair<Long, ArrayList<Int>>>(deleted.size())
            for (i in 0 until deleted.size()) {
                val ids = deleted.valueAt(i)
                if (!ids.isNullOrEmpty()) {
                    snapshot.add(deleted.keyAt(i) to ArrayList(ids))
                }
            }
            if (snapshot.isEmpty()) return
            storage.storageQueue.postRunnable {
                try {
                    val capturedAt = (System.currentTimeMillis() / 1000).toInt()
                    for ((dialogId, ids) in snapshot) {
                        // Same query shapes as markMessagesAsDeletedInternal.
                        val sql = if (dialogId != 0L) {
                            String.format(
                                Locale.US,
                                "SELECT uid, data FROM messages_v2 WHERE mid IN(%s) AND uid = %d",
                                ids.joinToString(","), dialogId
                            )
                        } else {
                            String.format(
                                Locale.US,
                                "SELECT uid, data FROM messages_v2 WHERE mid IN(%s) AND is_channel = 0",
                                ids.joinToString(",")
                            )
                        }
                        for ((uid, message) in readMessages(storage, sql)) {
                            if (isCapturable(message)) {
                                insert(account, KIND_DELETED, uid, message, null, capturedAt)
                            }
                        }
                    }
                    prune(account)
                } catch (e: Throwable) {
                    // Capture failure must never break delete processing.
                }
            }
        } catch (e: Throwable) {
            // Same: never throw into update handling.
        }
    }

    /**
     * [editing] maps dialogId -> new versions of edited messages. The old
     * versions are read from messages_v2 before putMessages overwrites them.
     * Only real text/media changes are recorded.
     */
    @JvmStatic
    fun captureEdited(
        account: Int,
        storage: MessagesStorage,
        editing: LongSparseArray<ArrayList<MessageObject>>
    ) {
        try {
            if (!isMessageHistoryEditedEnabled() || editing.size() == 0) return
            val snapshot = ArrayList<Pair<Long, ArrayList<TLRPC.Message>>>(editing.size())
            for (i in 0 until editing.size()) {
                val objects = editing.valueAt(i)
                if (!objects.isNullOrEmpty()) {
                    snapshot.add(
                        editing.keyAt(i) to
                            ArrayList(objects.mapNotNull { it.messageOwner })
                    )
                }
            }
            if (snapshot.isEmpty()) return
            storage.storageQueue.postRunnable {
                try {
                    val capturedAt = (System.currentTimeMillis() / 1000).toInt()
                    for ((dialogId, newMessages) in snapshot) {
                        val ids = newMessages.map { it.id }
                        if (ids.isEmpty()) continue
                        val sql = String.format(
                            Locale.US,
                            "SELECT uid, data FROM messages_v2 WHERE mid IN(%s) AND uid = %d",
                            ids.joinToString(","), dialogId
                        )
                        val oldById = HashMap<Int, TLRPC.Message>()
                        for ((_, message) in readMessages(storage, sql)) {
                            oldById[message.id] = message
                        }
                        for (newMessage in newMessages) {
                            val old = oldById[newMessage.id] ?: continue
                            if (!isCapturable(old)) continue
                            val textChanged = (old.message ?: "") != (newMessage.message ?: "")
                            val mediaChanged = mediaId(old) != mediaId(newMessage)
                            if (textChanged || mediaChanged) {
                                insert(
                                    account, KIND_EDITED, dialogId, old,
                                    newMessage.message, capturedAt
                                )
                            }
                        }
                    }
                    prune(account)
                } catch (e: Throwable) {
                    // Capture failure must never break edit processing.
                }
            }
        } catch (e: Throwable) {
            // Same: never throw into update handling.
        }
    }

    // ---- read API for slice 2 viewer ----

    @JvmStatic
    fun count(account: Int): Int {
        return try {
            db(account).rawQuery("SELECT COUNT(*) FROM history", null).use { cursor ->
                if (cursor.moveToFirst()) cursor.getInt(0) else 0
            }
        } catch (e: Throwable) {
            0
        }
    }

    @JvmStatic
    fun list(account: Int, dialogId: Long, limit: Int): List<Entry> {
        val result = ArrayList<Entry>()
        try {
            val selection = if (dialogId != 0L) "dialog_id = ?" else null
            val args = if (dialogId != 0L) arrayOf(dialogId.toString()) else null
            db(account).query(
                "history", null, selection, args, null, null,
                "captured_at DESC, id DESC", limit.toString()
            ).use { cursor ->
                while (cursor.moveToNext()) {
                    result.add(
                        Entry(
                            id = cursor.getLong(0),
                            kind = cursor.getString(1) ?: KIND_DELETED,
                            dialogId = cursor.getLong(2),
                            messageId = cursor.getInt(3),
                            senderId = cursor.getLong(4),
                            messageDate = cursor.getInt(5),
                            capturedAt = cursor.getInt(6),
                            text = cursor.getString(7),
                            newText = cursor.getString(8),
                            mediaKind = cursor.getString(9),
                            mediaId = cursor.getLong(10),
                            mediaName = cursor.getString(11),
                            mediaMime = cursor.getString(12),
                            out = cursor.getInt(13) != 0,
                            groupedId = cursor.getLong(14)
                        )
                    )
                }
            }
        } catch (e: Throwable) {
            // Viewer gets what we have; never crash on history read.
        }
        return result
    }

    @JvmStatic
    fun clear(account: Int, dialogId: Long) {
        try {
            if (dialogId != 0L) {
                db(account).delete("history", "dialog_id = ?", arrayOf(dialogId.toString()))
            } else {
                db(account).delete("history", null, null)
            }
        } catch (e: Throwable) {
            // Ignore: clearing is best-effort.
        }
    }

    // ---- internals ----

    private fun isCapturable(message: TLRPC.Message): Boolean {
        return message !is TLRPC.TL_messageEmpty && message !is TLRPC.TL_messageService
    }

    private fun readMessages(
        storage: MessagesStorage,
        sql: String
    ): List<Pair<Long, TLRPC.Message>> {
        val result = ArrayList<Pair<Long, TLRPC.Message>>()
        val cursor = storage.database.queryFinalized(sql)
        try {
            while (cursor.next()) {
                val uid = cursor.longValue(0)
                val data = cursor.byteBufferValue(1) ?: continue
                try {
                    val message = TLRPC.Message.TLdeserialize(
                        data, data.readInt32(false), false
                    )
                    if (message != null) {
                        result.add(uid to message)
                    }
                } finally {
                    data.reuse()
                }
            }
        } finally {
            cursor.dispose()
        }
        return result
    }

    private fun mediaId(message: TLRPC.Message): Long {
        val media = message.media ?: return 0
        return when {
            media.photo != null -> media.photo.id
            media.document != null -> media.document.id
            else -> 0
        }
    }

    private fun insert(
        account: Int,
        kind: String,
        dialogId: Long,
        message: TLRPC.Message,
        newText: String?,
        capturedAt: Int
    ) {
        val media = message.media
        var mediaKind: String? = null
        var mediaId = 0L
        var mediaName: String? = null
        var mediaMime: String? = null
        if (media != null && media !is TLRPC.TL_messageMediaEmpty) {
            when {
                media.photo != null -> {
                    mediaKind = "photo"
                    mediaId = media.photo.id
                }
                media.document != null -> {
                    mediaKind = "document"
                    mediaId = media.document.id
                    mediaMime = media.document.mime_type
                    mediaName = media.document.file_name
                        ?: media.document.attributes
                            ?.firstOrNull { it is TLRPC.TL_documentAttributeFilename }
                            ?.file_name
                }
                else -> mediaKind = media.javaClass.simpleName
            }
        }
        val values = ContentValues().apply {
            put("kind", kind)
            put("dialog_id", dialogId)
            put("message_id", message.id)
            put("sender_id", MessageObject.getPeerId(message.from_id))
            put("message_date", message.date)
            put("captured_at", capturedAt)
            put("text", message.message)
            put("new_text", newText)
            put("media_kind", mediaKind)
            put("media_id", mediaId)
            put("media_name", mediaName)
            put("media_mime", mediaMime)
            put("out", if (message.out) 1 else 0)
            put("grouped_id", message.grouped_id)
        }
        db(account).insert("history", null, values)
    }

    private fun prune(account: Int) {
        try {
            db(account).execSQL(
                "DELETE FROM history WHERE id NOT IN " +
                    "(SELECT id FROM history ORDER BY id DESC LIMIT $MAX_ROWS)"
            )
        } catch (e: Throwable) {
            // Pruning is best-effort.
        }
    }
}
