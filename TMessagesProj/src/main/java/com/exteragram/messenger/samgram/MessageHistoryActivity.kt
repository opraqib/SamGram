package com.exteragram.messenger.samgram

import android.content.Context
import android.graphics.Typeface
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.style.ForegroundColorSpan
import android.util.TypedValue
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import com.exteragram.messenger.preferences.BasePreferencesActivity
import org.telegram.messenger.AndroidUtilities
import org.telegram.messenger.ApplicationLoader
import org.telegram.messenger.MessagesController
import org.telegram.messenger.R
import org.telegram.ui.ActionBar.AlertDialog
import org.telegram.ui.ActionBar.Theme
import org.telegram.ui.Components.BulletinFactory
import org.telegram.ui.Components.UItem
import org.telegram.ui.Components.UniversalAdapter
import java.text.SimpleDateFormat
import java.util.ArrayList
import java.util.Date
import java.util.Locale

/**
 * SamGram: Message History viewer (slice 2, AyuGram-inspired).
 *
 * Global list of captured deleted/edited messages, newest first, with an
 * All/Deleted/Edited filter and a clear-history action. Capture/storage is
 * slice 1 ([MessageHistory]); design:
 * workspace/forks/samgram/message-history-design.md
 *
 * Rows are custom views inside the standard preferences list so message
 * text can wrap over multiple lines. Tap a row to copy its text.
 */
class MessageHistoryActivity : BasePreferencesActivity() {

    private var filter = FILTER_ALL

    override fun getTitle(): String = "Message History"

    override fun fillItems(items: ArrayList<UItem>, adapter: UniversalAdapter) {
        val all = MessageHistory.list(currentAccount, 0L, MAX_SHOWN)
        val shown = when (filter) {
            FILTER_DELETED -> all.filter { it.kind == MessageHistory.KIND_DELETED }
            FILTER_EDITED -> all.filter { it.kind == MessageHistory.KIND_EDITED }
            else -> all
        }

        items.add(
            UItem.asSlideView(arrayOf("All", "Deleted", "Edited"), filter) { index ->
                filter = index
                listView.adapter?.update(true)
            }
        )

        if (shown.isEmpty()) {
            items.add(
                UItem.asShadow(
                    if (all.isEmpty()) {
                        "Nothing here yet. Turn on \"Save deleted and edited messages\" in Chats settings, and messages other people delete or edit will appear here. Only messages already loaded on this device can be saved."
                    } else {
                        "No ${if (filter == FILTER_DELETED) "deleted" else "edited"} messages in history."
                    }
                )
            )
            return
        }

        val ctx = context ?: ApplicationLoader.applicationContext
        for (entry in shown) {
            // transparent: keep the row's own background (adapter nulls it otherwise)
            items.add(UItem.asCustom(entryRow(ctx, entry)).apply { transparent = true })
        }

        val total = MessageHistory.count(currentAccount)
        items.add(
            UItem.asShadow(
                "Showing ${shown.size} of $total saved ${if (total == 1) "message" else "messages"}, newest first. Tap a message to copy its text. History is stored only on this device."
            )
        )
        items.add(uButton(ID_CLEAR, "Clear message history", red = true, searchable = false))
        items.add(UItem.asShadow())
    }

    override fun onClick(item: UItem, view: View, position: Int, x: Float, y: Float) {
        if (item.id == ID_CLEAR) {
            confirmClear()
        }
    }

    private fun confirmClear() {
        val activity = parentActivity ?: return
        val total = MessageHistory.count(currentAccount)
        if (total == 0) return
        AlertDialog.Builder(activity, resourceProvider)
            .setTitle("Clear message history?")
            .setMessage("Delete all $total saved ${if (total == 1) "message" else "messages"} from this device? This cannot be undone.")
            .setPositiveButton("Clear") { _, _ ->
                MessageHistory.clear(currentAccount, 0L)
                listView.adapter?.update(true)
                BulletinFactory.of(this)
                    .createSimpleBulletin(R.raw.contact_check, "Message history cleared")
                    .show()
            }
            .setNegativeButton("Cancel", null)
            .create()
            .also { showDialog(it) }
    }

    private fun entryRow(ctx: Context, entry: MessageHistory.Entry): View {
        val deleted = entry.kind == MessageHistory.KIND_DELETED
        val row = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(AndroidUtilities.dp(16f), AndroidUtilities.dp(10f), AndroidUtilities.dp(16f), AndroidUtilities.dp(10f))
            setBackgroundColor(getThemedColor(Theme.key_windowBackgroundWhite))
        }

        // Header: kind badge + sender + dialog
        val badge = if (deleted) "DELETED" else "EDITED"
        val header = SpannableStringBuilder(badge)
        header.setSpan(
            ForegroundColorSpan(
                getThemedColor(if (deleted) Theme.key_text_RedRegular else Theme.key_windowBackgroundWhiteBlueText)
            ),
            0, badge.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
        )
        val sender = peerName(entry.senderId)
        val dialog = peerName(entry.dialogId)
        val who = when {
            entry.out -> "You"
            sender != null -> sender
            else -> null
        }
        if (who != null) header.append("  ·  ").append(who)
        if (dialog != null && dialog != who) header.append("  ·  ").append(dialog)
        row.addView(TextView(ctx).apply {
            text = header
            setTextSize(TypedValue.COMPLEX_UNIT_DIP, 14f)
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(getThemedColor(Theme.key_windowBackgroundWhiteBlackText))
        })

        // Dates
        val dates = StringBuilder()
        if (entry.messageDate > 0) dates.append("Sent ").append(formatDate(entry.messageDate))
        if (entry.capturedAt > 0) {
            if (dates.isNotEmpty()) dates.append("  ·  ")
            dates.append(if (deleted) "Deleted " else "Edited ").append(formatDate(entry.capturedAt))
        }
        if (dates.isNotEmpty()) {
            row.addView(TextView(ctx).apply {
                text = dates.toString()
                setTextSize(TypedValue.COMPLEX_UNIT_DIP, 12f)
                setTextColor(getThemedColor(Theme.key_windowBackgroundWhiteGrayText))
            })
        }

        // Media reference (files are not copied, slice 1)
        if (entry.mediaKind != null) {
            val media = StringBuilder("[").append(entry.mediaKind)
            if (!entry.mediaName.isNullOrEmpty()) media.append(": ").append(entry.mediaName)
            media.append("]")
            row.addView(TextView(ctx).apply {
                text = media.toString()
                setTextSize(TypedValue.COMPLEX_UNIT_DIP, 13f)
                setTextColor(getThemedColor(Theme.key_windowBackgroundWhiteGrayText))
            })
        }

        // Text (edited: original -> new)
        val body = bodyText(entry)
        if (body.isNotEmpty()) {
            row.addView(TextView(ctx).apply {
                text = body
                setTextSize(TypedValue.COMPLEX_UNIT_DIP, 15f)
                setTextColor(getThemedColor(Theme.key_windowBackgroundWhiteBlackText))
                setPadding(0, AndroidUtilities.dp(2f), 0, 0)
            })
        }

        row.setOnClickListener {
            val copy = copyText(entry)
            if (copy.isNotEmpty() && AndroidUtilities.addToClipboard(copy)) {
                BulletinFactory.of(this)
                    .createCopyBulletin("Message copied")
                    .show()
            }
        }
        return row
    }

    private fun bodyText(entry: MessageHistory.Entry): String {
        val original = entry.text?.trim().orEmpty()
        return if (entry.kind == MessageHistory.KIND_EDITED) {
            val updated = entry.newText?.trim().orEmpty()
            when {
                original.isEmpty() -> updated
                updated.isEmpty() -> original
                else -> "$original\n→ $updated"
            }
        } else {
            original
        }
    }

    private fun copyText(entry: MessageHistory.Entry): String {
        // For edits copy the original text, which is what history preserves.
        return entry.text?.trim().orEmpty()
    }

    private fun peerName(peerId: Long): String? {
        if (peerId == 0L) return null
        return try {
            MessagesController.getInstance(currentAccount).getPeerName(peerId)
                ?.takeIf { it.isNotBlank() }
        } catch (e: Throwable) {
            null
        } ?: "ID $peerId"
    }

    private fun formatDate(unixSeconds: Int): String {
        return dateFormat.format(Date(unixSeconds * 1000L))
    }

    companion object {
        private const val FILTER_ALL = 0
        private const val FILTER_DELETED = 1
        private const val FILTER_EDITED = 2
        private const val MAX_SHOWN = 500
        private const val ID_CLEAR = 1

        private val dateFormat = SimpleDateFormat("d MMM yyyy, HH:mm", Locale.getDefault())
    }
}
