package com.exteragram.messenger.samgram

import android.os.Bundle
import org.telegram.messenger.AndroidUtilities
import org.telegram.messenger.ConnectionsManager
import org.telegram.messenger.MessageObject
import org.telegram.messenger.MessagesController
import org.telegram.messenger.MessagesStorage
import org.telegram.messenger.R
import org.telegram.messenger.SendMessagesHelper
import org.telegram.tgnet.TLRPC
import org.telegram.ui.ActionBar.AlertDialog
import org.telegram.ui.ActionBar.BaseFragment
import org.telegram.ui.Components.BulletinFactory
import org.telegram.ui.DialogsActivity
import org.telegram.ui.TopicsFragment

/**
 * SamGram: native port of NoForwardLimit's "Forward all messages" by @zwylair.
 * Counts the chat, asks to confirm (with or without quote), lets the user pick
 * a destination chat, then pages history and forwards it in paced chunks.
 *
 * Restricted content is respected, not bypassed: the caller hides the menu
 * item when the peer is noforwards, and individual noforwards / service
 * messages are skipped here.
 */
object ForwardAllMessages {

    @JvmStatic
    fun start(fragment: BaseFragment, account: Int, dialogId: Long, topicId: Int) {
        val peer = MessagesController.getInstance(account).getInputPeer(dialogId) ?: return
        val req = TLRPC.TL_messages_search().apply {
            this.peer = peer
            limit = 1
            filter = TLRPC.TL_inputMessagesFilterEmpty()
            if (topicId != 0) {
                top_msg_id = topicId
                flags = flags or 2
            }
        }
        ConnectionsManager.getInstance(account).sendRequest(req) { response, error ->
            AndroidUtilities.runOnUIThread {
                if (error != null) {
                    bulletin(fragment, "Count failed: ${error.text}")
                    return@runOnUIThread
                }
                val result = response as? TLRPC.messages_Messages
                val count = if (result != null && result.count > 0) result.count
                    else result?.messages?.size ?: 0
                if (count == 0) {
                    bulletin(fragment, "No messages to forward")
                    return@runOnUIThread
                }
                confirm(fragment, account, dialogId, topicId, count)
            }
        }
    }

    private fun confirm(
        fragment: BaseFragment, account: Int, dialogId: Long, topicId: Int, count: Int
    ) {
        val activity = fragment.parentActivity ?: return
        AlertDialog.Builder(activity, fragment.resourceProvider)
            .setTitle("Forward all messages?")
            .setMessage(
                "Forward $count messages from this chat? " +
                    "Large chats are sent in paced batches and can take a while."
            )
            .setPositiveButton("Forward") { _, _ ->
                pickDestination(fragment, account, dialogId, topicId, noQuote = false)
            }
            .setNeutralButton("Without quote") { _, _ ->
                pickDestination(fragment, account, dialogId, topicId, noQuote = true)
            }
            .setNegativeButton("Cancel", null)
            .create()
            .also { fragment.showDialog(it) }
    }

    private fun pickDestination(
        fragment: BaseFragment, account: Int, dialogId: Long, topicId: Int, noQuote: Boolean
    ) {
        val args = Bundle().apply {
            putBoolean("onlySelect", true)
            putInt("dialogsType", DialogsActivity.DIALOGS_TYPE_FORWARD)
            putBoolean("canSelectTopics", true)
        }
        val picker = DialogsActivity(args)
        picker.setDelegate(object : DialogsActivity.DialogsActivityDelegate {
            override fun didSelectDialogs(
                pickerFragment: DialogsActivity,
                dids: ArrayList<MessagesStorage.TopicKey>,
                message: CharSequence?,
                param: Boolean,
                notify: Boolean,
                scheduleDate: Int,
                scheduleRepeatPeriod: Int,
                topicsFragment: TopicsFragment?
            ): Boolean {
                pickerFragment.finishFragment()
                val target = dids.firstOrNull() ?: return true
                collectAndForward(
                    fragment, account, dialogId, topicId,
                    target.dialogId, noQuote
                )
                return true
            }
        })
        fragment.presentFragment(picker)
    }

    private fun collectAndForward(
        fragment: BaseFragment, account: Int, dialogId: Long, topicId: Int,
        targetDialogId: Long, noQuote: Boolean
    ) {
        val peer = MessagesController.getInstance(account).getInputPeer(dialogId) ?: return
        val state = State()
        val activity = fragment.parentActivity
        if (activity != null) {
            val progress = AlertDialog.Builder(activity, fragment.resourceProvider)
                .setTitle("Forwarding all messages")
                .setMessage("Collecting messages…")
                .setNegativeButton("Cancel") { _, _ -> state.cancelled = true }
                .create()
            fragment.showDialog(progress)
            state.progress = progress
        }
        collectPage(
            fragment, account, topicId, peer, targetDialogId, noQuote,
            offsetId = 0, collected = ArrayList(), state = state
        )
    }

    private class State {
        var cancelled = false
        var finished = false
        var progress: AlertDialog? = null
    }

    private fun collectPage(
        fragment: BaseFragment, account: Int, topicId: Int,
        peer: TLRPC.InputPeer, targetDialogId: Long, noQuote: Boolean,
        offsetId: Int, collected: ArrayList<MessageObject>, state: State
    ) {
        if (state.cancelled) {
            finish(fragment, state, "Forwarding cancelled")
            return
        }
        val req = TLRPC.TL_messages_search().apply {
            this.peer = peer
            limit = 100
            offset_id = offsetId
            filter = TLRPC.TL_inputMessagesFilterEmpty()
            if (topicId != 0) {
                top_msg_id = topicId
                flags = flags or 2
            }
        }
        ConnectionsManager.getInstance(account).sendRequest(req) { response, error ->
            AndroidUtilities.runOnUIThread {
                if (state.cancelled) {
                    finish(fragment, state, "Forwarding cancelled")
                    return@runOnUIThread
                }
                if (error != null) {
                    // Flood-wait / other errors: stop, forward nothing collected so far.
                    finish(fragment, state, "Forwarding stopped: ${error.text}")
                    return@runOnUIThread
                }
                val messages = (response as? TLRPC.messages_Messages)?.messages.orEmpty()
                var minId = Int.MAX_VALUE
                for (message in messages) {
                    if (message.id < minId) minId = message.id
                    // Respect restrictions: skip service and noforwards messages.
                    if (message.id > 0 && message.action == null && !message.noforwards) {
                        collected.add(MessageObject(account, message, false, true))
                    }
                }
                if (messages.size >= 100 && minId != Int.MAX_VALUE && minId != offsetId) {
                    collectPage(
                        fragment, account, topicId, peer, targetDialogId, noQuote,
                        minId, collected, state
                    )
                } else {
                    // Search returns newest first; forward oldest first.
                    collected.reverse()
                    forwardChunks(fragment, account, targetDialogId, noQuote, collected, state)
                }
            }
        }
    }

    private fun forwardChunks(
        fragment: BaseFragment, account: Int, targetDialogId: Long, noQuote: Boolean,
        messages: ArrayList<MessageObject>, state: State
    ) {
        if (messages.isEmpty()) {
            finish(fragment, state, "No messages to forward")
            return
        }
        val chunks = messages.chunked(100)
        var sent = 0
        chunks.forEachIndexed { index, chunk ->
            AndroidUtilities.runOnUIThread({
                if (state.cancelled) {
                    finish(fragment, state, "Forwarding cancelled after $sent messages")
                    return@runOnUIThread
                }
                SendMessagesHelper.getInstance(account).sendMessage(
                    ArrayList(chunk), targetDialogId, noQuote, false, true, 0, 0L
                )
                sent += chunk.size
                if (index == chunks.lastIndex) {
                    finish(fragment, state, "Forwarded $sent messages")
                }
            }, index * 1000L)
        }
    }

    private fun finish(fragment: BaseFragment, state: State, text: String) {
        if (state.finished) return
        state.finished = true
        try {
            state.progress?.dismiss()
        } catch (ignored: Exception) {
        }
        bulletin(fragment, text)
    }

    private fun bulletin(fragment: BaseFragment, text: String) {
        BulletinFactory.of(fragment)
            .createSimpleBulletin(R.raw.contact_check, text)
            .show()
    }
}
