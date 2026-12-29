package com.exteragram.messenger.samgram

import org.telegram.messenger.AndroidUtilities
import org.telegram.messenger.ConnectionsManager
import org.telegram.messenger.MessagesController
import org.telegram.messenger.R
import org.telegram.messenger.UserConfig
import org.telegram.tgnet.TLRPC
import org.telegram.ui.ActionBar.AlertDialog
import org.telegram.ui.ActionBar.BaseFragment
import org.telegram.ui.Components.BulletinFactory

/**
 * SamGram: native port of the "Own Messages Deleter" plugin by Raqib
 * (originally by @bleizix). Searches the dialog for own messages, shows a
 * count-then-confirm dialog, then deletes them for everyone in chunks.
 * Fixes vs plugin: passes the real topicId to deleteMessages (plugin passed
 * reply_message_id), and strings are not duplicated RU/EN.
 */
object OwnMessagesDeleter {

    @JvmStatic
    fun start(fragment: BaseFragment, account: Int, dialogId: Long, topicId: Int) {
        val messagesController = MessagesController.getInstance(account)
        val peer = messagesController.getInputPeer(dialogId) ?: return
        val self = UserConfig.getInstance(account).currentUser ?: return
        val fromId = messagesController.getInputPeer(self) ?: return
        val before = ConnectionsManager.getInstance(account).currentTime
        val ids = ArrayList<Int>()
        searchPage(fragment, account, dialogId, topicId, peer, fromId, before, 0, ids)
    }

    private fun searchPage(
        fragment: BaseFragment, account: Int, dialogId: Long, topicId: Int,
        peer: TLRPC.InputPeer, fromId: TLRPC.InputPeer, before: Int,
        offsetId: Int, ids: ArrayList<Int>
    ) {
        val req = TLRPC.TL_messages_search().apply {
            this.peer = peer
            limit = 100
            offset_id = offsetId
            from_id = fromId
            flags = flags or 1
            filter = TLRPC.TL_inputMessagesFilterEmpty()
            if (topicId != 0) {
                top_msg_id = topicId
                flags = flags or 2
            }
        }
        ConnectionsManager.getInstance(account).sendRequest(req) { response, error ->
            AndroidUtilities.runOnUIThread {
                if (error != null) {
                    // Flood-wait / other errors: stop and report, delete nothing.
                    BulletinFactory.of(fragment)
                        .createSimpleBulletin(R.raw.contact_check, "Search failed: ${error.text}")
                        .show()
                    return@runOnUIThread
                }
                val messages = (response as? TLRPC.messages_Messages)?.messages.orEmpty()
                var minId = Int.MAX_VALUE
                for (message in messages) {
                    if (message.id < minId) minId = message.id
                    if (message.out && !message.post && message.date < before && message.id > 0) {
                        ids.add(message.id)
                    }
                }
                if (messages.size >= 100 && minId != Int.MAX_VALUE && minId != offsetId) {
                    searchPage(fragment, account, dialogId, topicId, peer, fromId, before, minId, ids)
                } else {
                    confirmAndDelete(fragment, account, dialogId, topicId, ids)
                }
            }
        }
    }

    private fun confirmAndDelete(
        fragment: BaseFragment, account: Int, dialogId: Long, topicId: Int,
        ids: ArrayList<Int>
    ) {
        val activity = fragment.parentActivity ?: return
        if (ids.isEmpty()) {
            BulletinFactory.of(fragment)
                .createSimpleBulletin(R.raw.contact_check, "No messages from you in this chat")
                .show()
            return
        }
        AlertDialog.Builder(activity, fragment.resourceProvider)
            .setTitle("Delete own messages?")
            .setMessage("Found ${ids.size} of your messages. Delete them for everyone? This cannot be undone.")
            .setPositiveButton("Delete") { _, _ ->
                val controller = MessagesController.getInstance(account)
                var deleted = 0
                for (chunk in ids.chunked(100)) {
                    controller.deleteMessages(
                        ArrayList(chunk), null, null, dialogId, topicId, true, 0
                    )
                    deleted += chunk.size
                }
                BulletinFactory.of(fragment)
                    .createSimpleBulletin(R.raw.contact_check, "Deleted $deleted of your messages")
                    .show()
            }
            .setNegativeButton("Cancel", null)
            .create()
            .also { fragment.showDialog(it) }
    }
}
