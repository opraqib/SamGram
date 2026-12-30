/*

 This is the source code of exteraGram for Android.

 We do not and cannot prevent the use of our code,
 but be respectful and credit the original author.

 Copyright @exteraGram, 2022-2026

 Licensed under the GNU GPL v. 3 or later, with the additional terms
 in ADDITIONAL_TERMS.md at the root of the repository.

*/

package com.exteragram.messenger.preferences

import android.app.Activity
import android.content.Intent
import android.view.View
import com.exteragram.messenger.*
import com.exteragram.messenger.drawer.DrawerBackgroundController
import com.exteragram.messenger.samgram.MessageHistoryActivity
import org.telegram.messenger.NotificationCenter
import org.telegram.messenger.R
import org.telegram.ui.Components.UItem
import org.telegram.ui.Components.UniversalAdapter
import java.util.ArrayList

// SamGram: dedicated section gathering every SamGram-added feature in one
// place. All rows mirror the same ExteraConfig preference keys used by the
// original locations (Chats / Appearance / App navigation / player settings),
// which stay where they are; nothing is renamed and no default changes.
class SamGramPreferencesActivity : BasePreferencesActivity() {

    companion object {
        private const val REQUEST_DRAWER_BG_IMAGE = 42072
        private const val REQUEST_DRAWER_BG_VIDEO = 42073
    }

    enum class Item {
        // Ghost Mode
        GHOST_MODE,
        GHOST_HIDE_ONLINE,
        GHOST_HIDE_TYPING,
        GHOST_HIDE_READ_RECEIPTS,
        GHOST_HIDE_STORY_VIEWS,
        // Message History
        MESSAGE_HISTORY_ENABLED,
        MESSAGE_HISTORY_DELETED,
        MESSAGE_HISTORY_EDITED,
        MESSAGE_HISTORY_VIEW,
        // Download Speed & ETA
        DOWNLOAD_ETA_ENABLED,
        DOWNLOAD_ETA_SHOW_SPEED,
        DOWNLOAD_ETA_SHOW_ETA,
        // Media Peek (iPhonePeek)
        MEDIA_PEEK_ENABLED,
        MEDIA_PEEK_CLOSE_ON_RELEASE,
        // Own Messages Deleter
        SHOW_DELETE_OWN_MESSAGES,
        // NoForwardLimit
        NO_FORWARD_LIMIT,
        SELECTION_SCROLL_SPEED,
        // Appearance
        IOS_HEADER_GLASS,
        NAVIGATION_DRAWER,
        DRAWER_BG_IMAGE,
        DRAWER_BG_VIDEO,
        DRAWER_BG_REMOVE,
        DRAWER_BG_DIM,
        DRAWER_BG_FADE,
        DRAWER_BG_FILL,
        DRAWER_BG_MUTE_VIDEO,
        DRAWER_BG_MUTE_MUSIC,
        DRAWER_BG_POWER_SAVE,
        // Player & lyrics
        PLAYER_SKIN,
        LYRICS_ONLINE,
        LYRICS_AMLL,
        LYRICS_KARALYR,
        // LiteGram
        LITE_HIDE_BOTTOM_GIFT,
        LITE_HIDE_GREETING,
        LITE_HIDE_GROUP_STICKERS,
        LITE_HIDE_STARS_RATING,
        LITE_HIDE_TODO,
        LITE_HIDE_WALLET,
        LITE_HIDE_ARTICLES_EDITOR,
        LITE_HIDE_PREMIUM_ROW,
        LITE_HIDE_STARS_ROW,
        LITE_HIDE_WALLET_ROW,
        LITE_HIDE_BUSINESS_ROW,
        LITE_HIDE_SEND_GIFT_ROW,
        LITE_HIDE_HELP_SECTION,
        LITE_HIDE_ACTION_BAR_BOOST,
        LITE_HIDE_ACTION_BAR_REPORT,
        LITE_HIDE_ACTION_BAR_SHORTCUT,
        LITE_HIDE_ACTION_BAR_CLEAR_HISTORY,
        LITE_HIDE_CHAT_SEND_MONEY,
        LITE_HIDE_PROFILE_GIFT_BUTTON,
        LITE_HIDE_PROFILE_STORIES_BUTTON,
        LITE_HIDE_PROFILE_STREAM_BUTTON,
        LITE_HIDE_STORIES_TAB,
        LITE_HIDE_GIFTS_TAB,
        LITE_HIDE_PROFILE_MUSIC,
        LITE_HIDE_PROFILE_BALANCE,
        LITE_HIDE_PROFILE_SEND_MONEY,
        LITE_HIDE_PROFILE_BUSINESS,
        LITE_HIDE_PROFILE_BG_EMOJI,
        LITE_HIDE_BOT_VERIFICATION,
        LITE_HIDE_PROFILE_COLORFUL_BG,
        LITE_HIDE_PROFILE_PINNED_GIFTS,
        LITE_HIDE_PREMIUM_BADGE,
        LITE_HIDE_COLLECTIBLE_STATUS,
        LITE_HIDE_COMMUNITIES_BADGES,
        LITE_HIDE_COMMUNITIES_PROFILE,
        LITE_HIDE_PREMIUM_STICKERS_RECENT,
        LITE_HIDE_PREMIUM_STICKERS_SEARCH,
        LITE_HIDE_PREMIUM_STICKERS_GRID,
        LITE_HIDE_PREMIUM_SEARCH,
        LITE_HIDE_PREMIUM_SUGGESTIONS,
        LITE_HIDE_EMOJI_SEARCH_CATEGORIES
    }

    override fun getTitle(): String = "SamGram"

    override fun fillItems(items: ArrayList<UItem>, adapter: UniversalAdapter) {
        // SamGram: Ghost Mode (AyuGram-inspired)
        items.add(UItem.asHeader("Ghost Mode"))
        items.add(uCheck(Item.GHOST_MODE, "Ghost Mode", ghostMode))
        items.add(uCheck(Item.GHOST_HIDE_ONLINE, "Hide online status", ghostHideOnline))
        items.add(uCheck(Item.GHOST_HIDE_TYPING, "Hide typing and recording", ghostHideTyping))
        items.add(uCheck(Item.GHOST_HIDE_READ_RECEIPTS, "Hide read receipts", ghostHideReadReceipts))
        items.add(uCheck(Item.GHOST_HIDE_STORY_VIEWS, "Hide story views", ghostHideStoryViews))
        items.add(UItem.asShadow("Turning Ghost Mode on enables all four signals; turn any back off to show that signal again. Chats still look read on this device, and unread counts on your other devices will not clear until you open them there. Sending a message still shows you were active."))

        // SamGram: Message History (AyuGram-inspired)
        items.add(UItem.asHeader("Message History"))
        items.add(uCheck(Item.MESSAGE_HISTORY_ENABLED, "Save deleted and edited messages", messageHistoryEnabled))
        items.add(uCheck(Item.MESSAGE_HISTORY_DELETED, "Save deleted messages", messageHistoryDeleted))
        items.add(uCheck(Item.MESSAGE_HISTORY_EDITED, "Save edited messages (original text)", messageHistoryEdited))
        items.add(uButton(Item.MESSAGE_HISTORY_VIEW, "View message history"))
        items.add(UItem.asShadow("Keeps a local copy of messages other people delete or edit, on this device only. Nothing is uploaded. Only messages already loaded on this device can be saved, and media files are not copied."))

        // SamGram: Download Speed & ETA (native port, credit @Nedomyzekant)
        items.add(UItem.asHeader("Download Speed & ETA"))
        items.add(uCheck(Item.DOWNLOAD_ETA_ENABLED, "Show download speed & ETA", downloadEtaEnabled))
        items.add(uCheck(Item.DOWNLOAD_ETA_SHOW_SPEED, "Show speed", downloadEtaShowSpeed))
        items.add(uCheck(Item.DOWNLOAD_ETA_SHOW_ETA, "Show time remaining", downloadEtaShowEta))
        items.add(UItem.asShadow("Replaces the progress label under downloading files with percent, speed and time remaining."))

        // SamGram: iPhonePeek (native port, credit Raqib / @lunaref)
        items.add(UItem.asHeader("Media Peek"))
        items.add(uCheck(Item.MEDIA_PEEK_ENABLED, "Long-press media to peek", mediaPeekEnabled))
        items.add(uCheck(Item.MEDIA_PEEK_CLOSE_ON_RELEASE, "Close peek on release", mediaPeekCloseOnRelease))
        items.add(UItem.asShadow("In shared media, long-pressing a photo or video peeks at it instead of starting selection."))

        // SamGram: Own Messages Deleter (native port, credit Raqib)
        items.add(UItem.asHeader("Own Messages Deleter"))
        items.add(uCheck(Item.SHOW_DELETE_OWN_MESSAGES, "Show \"Delete own messages\" in chat menu", showDeleteOwnMessages))
        items.add(UItem.asShadow("Adds a chat menu item that deletes all your own messages in a chat, after a count confirmation."))

        // SamGram: NoForwardLimit subset (native port, credit @zwylair)
        items.add(UItem.asHeader("NoForwardLimit"))
        items.add(uCheck(Item.NO_FORWARD_LIMIT, "Remove 100-message selection limit", noForwardLimitEnabled))
        items.add(uButton(Item.SELECTION_SCROLL_SPEED, "Selection scroll speed", value = "${selectionScrollSpeed / 10.0}x"))
        items.add(UItem.asShadow("Select, forward and delete more than 100 messages at once, in paced chunks. Restricted (noforwards) content is still respected."))

        // SamGram: iOS Experience header glass (native port, credit @itsRin / @rPlugin)
        // + NavDrawerBackground (native port, credit @ka1Plugins)
        items.add(UItem.asHeader("Appearance"))
        items.add(uCheck(Item.IOS_HEADER_GLASS, "Liquid glass chat header", iosHeaderGlass, "Stronger liquid-glass capsule preset for the chat header. Off is the stock header."))
        items.add(uCheck(Item.NAVIGATION_DRAWER, "Navigation drawer", navigationDrawer, "Drawer background below needs the navigation drawer."))
        items.add(uButton(Item.DRAWER_BG_IMAGE, "Drawer background: choose image", icon = R.drawable.msg_photos))
        items.add(uButton(Item.DRAWER_BG_VIDEO, "Drawer background: choose video", icon = R.drawable.msg_videocall))
        if (drawerBgType != 0) {
            items.add(uButton(Item.DRAWER_BG_REMOVE, "Drawer background: remove", icon = R.drawable.msg_delete))
            items.add(uButton(Item.DRAWER_BG_DIM, "Drawer background dim", value = "$drawerBgDim%"))
            items.add(uCheck(Item.DRAWER_BG_FADE, "Drawer background fade", drawerBgFade))
            items.add(uCheck(Item.DRAWER_BG_FILL, "Drawer background fill (crop)", drawerBgFill))
            items.add(uCheck(Item.DRAWER_BG_MUTE_VIDEO, "Mute drawer background video", drawerBgMuteVideo))
            items.add(uCheck(Item.DRAWER_BG_MUTE_MUSIC, "Pause drawer video while music plays", drawerBgMuteMusic))
            items.add(uButton(Item.DRAWER_BG_POWER_SAVE, "Pause drawer video below battery", value = if (drawerBgPowerSave > 0) "$drawerBgPowerSave%" else "Off"))
        }
        items.add(UItem.asShadow("Custom image or looping video behind the drawer account card."))

        // SamGram: Player Skins (native port, credit Raqib / @op_raqib)
        // + Lyrics Sources providers (credit @idkwhatlhavetodotobewithyou & @meeownnews)
        items.add(UItem.asHeader("Player & Lyrics"))
        items.add(uButton(Item.PLAYER_SKIN, "Player skin", value = playerSkinName()))
        items.add(uCheck(Item.LYRICS_ONLINE, "Online lyrics", lyricsOnline))
        items.add(uCheck(Item.LYRICS_AMLL, "AMLL TTML lyrics provider", lyricsProviders.contains("amll")))
        items.add(uCheck(Item.LYRICS_KARALYR, "Karalyr lyrics provider", lyricsProviders.contains("karalyr")))
        items.add(UItem.asShadow("Glass: dark two-tone player tinted by the cover colours. LastWave: soft shapes, cover melts into a dark tint of itself, pastel accent and bold seek. AMLL and Karalyr are extra word-synced lyrics sources, tried after the built-in providers."))

        // SamGram: LiteGram subset (native port, credit @nonPlugins / @wepinek)
        items.add(UItem.asHeader("LiteGram: chat input & attach menu"))
        items.add(uCheck(Item.LITE_HIDE_BOTTOM_GIFT, "Hide gift button in chat input", liteHideBottomGiftButton))
        items.add(uCheck(Item.LITE_HIDE_GREETING, "Hide greeting info", liteHideGreetingButton))
        items.add(uCheck(Item.LITE_HIDE_GROUP_STICKERS, "Hide group sticker set", liteHideGroupStickers))
        items.add(uCheck(Item.LITE_HIDE_STARS_RATING, "Hide stars rating", liteHideStarsRating))
        items.add(uCheck(Item.LITE_HIDE_TODO, "Hide to-do button in attach menu", liteHideTodoButton))
        items.add(uCheck(Item.LITE_HIDE_WALLET, "Hide wallet in attach menu", liteHideWalletAttach))
        items.add(uCheck(Item.LITE_HIDE_ARTICLES_EDITOR, "Hide article editor in attach menu", liteHideArticlesEditor))
        items.add(UItem.asShadow(null))
        items.add(UItem.asHeader("LiteGram: settings rows"))
        items.add(uCheck(Item.LITE_HIDE_PREMIUM_ROW, "Hide Telegram Premium row in settings", liteHidePremiumRow))
        items.add(uCheck(Item.LITE_HIDE_STARS_ROW, "Hide My Stars row in settings", liteHideStarsRow))
        items.add(uCheck(Item.LITE_HIDE_WALLET_ROW, "Hide Wallet row in settings", liteHideWalletRow))
        items.add(uCheck(Item.LITE_HIDE_BUSINESS_ROW, "Hide Telegram Business row in settings", liteHideBusinessRow))
        items.add(uCheck(Item.LITE_HIDE_SEND_GIFT_ROW, "Hide Send a Gift row in settings", liteHideSendGiftRow))
        items.add(uCheck(Item.LITE_HIDE_HELP_SECTION, "Hide Help section in settings", liteHideHelpSection))
        items.add(UItem.asShadow(null))
        items.add(UItem.asHeader("LiteGram: chat menu"))
        items.add(uCheck(Item.LITE_HIDE_ACTION_BAR_BOOST, "Hide Boost in chat menu", liteHideActionBarBoost))
        items.add(uCheck(Item.LITE_HIDE_ACTION_BAR_REPORT, "Hide Report in chat menu", liteHideActionBarReport))
        items.add(uCheck(Item.LITE_HIDE_ACTION_BAR_SHORTCUT, "Hide Add to Home Screen in chat menu", liteHideActionBarShortcut))
        items.add(uCheck(Item.LITE_HIDE_ACTION_BAR_CLEAR_HISTORY, "Hide Clear History in chat menu", liteHideActionBarClearHistory))
        items.add(uCheck(Item.LITE_HIDE_CHAT_SEND_MONEY, "Hide Send Money in chat menu", liteHideChatSendMoney))
        items.add(UItem.asShadow(null))
        items.add(UItem.asHeader("LiteGram: profile"))
        items.add(uCheck(Item.LITE_HIDE_PROFILE_GIFT_BUTTON, "Hide gift button in profile", liteHideProfileGiftButton))
        items.add(uCheck(Item.LITE_HIDE_PROFILE_STORIES_BUTTON, "Hide stories button in profile", liteHideProfileStoriesButton))
        items.add(uCheck(Item.LITE_HIDE_PROFILE_STREAM_BUTTON, "Hide live stream button in profile", liteHideProfileStreamButton))
        items.add(uCheck(Item.LITE_HIDE_STORIES_TAB, "Hide stories tab in profile", liteHideStoriesTab))
        items.add(uCheck(Item.LITE_HIDE_GIFTS_TAB, "Hide gifts tab in profile", liteHideGiftsTab))
        items.add(uCheck(Item.LITE_HIDE_PROFILE_MUSIC, "Hide music in profile", liteHideProfileMusic))
        items.add(uCheck(Item.LITE_HIDE_PROFILE_BALANCE, "Hide balance in profile", liteHideProfileBalance))
        items.add(uCheck(Item.LITE_HIDE_PROFILE_SEND_MONEY, "Hide send money in profile menu", liteHideProfileSendMoney))
        items.add(uCheck(Item.LITE_HIDE_PROFILE_BUSINESS, "Hide business info in profile", liteHideProfileBusiness))
        items.add(uCheck(Item.LITE_HIDE_PROFILE_BG_EMOJI, "Hide profile background emoji", liteHideProfileBackgroundEmoji))
        items.add(uCheck(Item.LITE_HIDE_BOT_VERIFICATION, "Hide bot verification badge", liteHideBotVerification))
        items.add(uCheck(Item.LITE_HIDE_PROFILE_COLORFUL_BG, "Hide colorful profile background", liteHideProfileColorfulBackground))
        items.add(uCheck(Item.LITE_HIDE_PROFILE_PINNED_GIFTS, "Hide gifts around profile avatar", liteHideProfilePinnedGifts))
        items.add(uCheck(Item.LITE_HIDE_PREMIUM_BADGE, "Hide Premium badge in profile", liteHidePremiumBadge))
        items.add(uCheck(Item.LITE_HIDE_COLLECTIBLE_STATUS, "Hide collectible status in profile", liteHideCollectibleStatus))
        items.add(uCheck(Item.LITE_HIDE_COMMUNITIES_BADGES, "Hide community badge in profile", liteHideCommunitiesBadges))
        items.add(uCheck(Item.LITE_HIDE_COMMUNITIES_PROFILE, "Hide linked community in profile", liteHideCommunitiesProfile))
        items.add(UItem.asShadow(null))
        items.add(UItem.asHeader("LiteGram: premium & emoji"))
        items.add(uCheck(Item.LITE_HIDE_PREMIUM_STICKERS_RECENT, "Hide premium stickers in recents", liteHidePremiumStickersRecent))
        items.add(uCheck(Item.LITE_HIDE_PREMIUM_STICKERS_SEARCH, "Hide premium stickers in search", liteHidePremiumStickersSearch))
        items.add(uCheck(Item.LITE_HIDE_PREMIUM_STICKERS_GRID, "Hide premium sticker packs in picker", liteHidePremiumStickersGrid))
        items.add(uCheck(Item.LITE_HIDE_PREMIUM_SEARCH, "Hide premium emoji in search", liteHidePremiumSearch))
        items.add(uCheck(Item.LITE_HIDE_PREMIUM_SUGGESTIONS, "Hide premium emoji suggestions", liteHidePremiumSuggestions))
        items.add(uCheck(Item.LITE_HIDE_EMOJI_SEARCH_CATEGORIES, "Hide emoji search categories", liteHideEmojiSearchCategories))
        items.add(UItem.asShadow(null))
        items.add(UItem.asShadow("LiteGram: remove paid and bloated UI elements. SamGram is a fork of exteraGram with AyuGram-inspired ghost mode and message history; native feature credits are in the README."))
    }

    private fun playerSkinName(): String = when (playerSkinStyle) {
        1 -> "Glass"
        2 -> "LastWave"
        else -> "Off"
    }

    override fun onClick(item: UItem, view: View, position: Int, x: Float, y: Float) {
        if (item.id <= 0 || item.id > Item.entries.size) return
        when (Item.entries[item.id - 1]) {
            Item.GHOST_MODE -> {
                toggleBooleanSettingAndRefresh(item) {
                    ghostMode = it
                    if (it) {
                        ghostHideOnline = true
                        ghostHideTyping = true
                        ghostHideReadReceipts = true
                        ghostHideStoryViews = true
                    }
                }
                listView.adapter?.update(true)
            }
            Item.GHOST_HIDE_ONLINE -> toggleBooleanSettingAndRefresh(item) { ghostHideOnline = it }
            Item.GHOST_HIDE_TYPING -> toggleBooleanSettingAndRefresh(item) { ghostHideTyping = it }
            Item.GHOST_HIDE_READ_RECEIPTS -> toggleBooleanSettingAndRefresh(item) { ghostHideReadReceipts = it }
            Item.GHOST_HIDE_STORY_VIEWS -> toggleBooleanSettingAndRefresh(item) { ghostHideStoryViews = it }
            Item.MESSAGE_HISTORY_ENABLED -> toggleBooleanSettingAndRefresh(item) { messageHistoryEnabled = it }
            Item.MESSAGE_HISTORY_DELETED -> toggleBooleanSettingAndRefresh(item) { messageHistoryDeleted = it }
            Item.MESSAGE_HISTORY_EDITED -> toggleBooleanSettingAndRefresh(item) { messageHistoryEdited = it }
            Item.MESSAGE_HISTORY_VIEW -> presentFragment(MessageHistoryActivity())
            Item.DOWNLOAD_ETA_ENABLED -> toggleBooleanSettingAndRefresh(item) { downloadEtaEnabled = it }
            Item.DOWNLOAD_ETA_SHOW_SPEED -> toggleBooleanSettingAndRefresh(item) { downloadEtaShowSpeed = it }
            Item.DOWNLOAD_ETA_SHOW_ETA -> toggleBooleanSettingAndRefresh(item) { downloadEtaShowEta = it }
            Item.MEDIA_PEEK_ENABLED -> toggleBooleanSettingAndRefresh(item) { mediaPeekEnabled = it }
            Item.MEDIA_PEEK_CLOSE_ON_RELEASE -> toggleBooleanSettingAndRefresh(item) { mediaPeekCloseOnRelease = it }
            Item.SHOW_DELETE_OWN_MESSAGES -> toggleBooleanSettingAndRefresh(item) { showDeleteOwnMessages = it }
            Item.NO_FORWARD_LIMIT -> toggleBooleanSettingAndRefresh(item) { noForwardLimitEnabled = it }
            Item.SELECTION_SCROLL_SPEED -> {
                val speeds: Array<CharSequence> = arrayOf("1.0x", "1.5x", "2.0x", "2.5x", "3.0x", "4.0x", "5.0x", "6.0x")
                val values = intArrayOf(10, 15, 20, 25, 30, 40, 50, 60)
                val selected = values.indexOf(selectionScrollSpeed).coerceAtLeast(0)
                showListDialog(item, speeds, "Selection scroll speed", selected) { selectionScrollSpeed = values[it] }
            }
            Item.IOS_HEADER_GLASS -> toggleBooleanSettingAndRefresh(item) { iosHeaderGlass = it }
            Item.NAVIGATION_DRAWER -> {
                toggleBooleanSettingAndRefresh(item) { navigationDrawer = it }
                notificationCenter.postNotificationName(NotificationCenter.mainUserInfoChanged)
                listView.adapter?.update(true)
                parentLayout.rebuildFragments(0)
            }
            Item.DRAWER_BG_IMAGE -> pickDrawerBackground(false)
            Item.DRAWER_BG_VIDEO -> pickDrawerBackground(true)
            Item.DRAWER_BG_REMOVE -> {
                drawerBgType = 0
                drawerBgPath = ""
                notificationCenter.postNotificationName(NotificationCenter.mainUserInfoChanged)
                listView.adapter?.update(true)
            }
            Item.DRAWER_BG_DIM -> {
                val labels: Array<CharSequence> = arrayOf("0%", "10%", "20%", "35%", "50%", "70%")
                val values = intArrayOf(0, 10, 20, 35, 50, 70)
                val selected = values.indexOf(drawerBgDim).coerceAtLeast(0)
                showListDialog(item, labels, "Drawer background dim", selected) { drawerBgDim = values[it] }
            }
            Item.DRAWER_BG_FADE -> toggleBooleanSettingAndRefresh(item) { drawerBgFade = it }
            Item.DRAWER_BG_FILL -> toggleBooleanSettingAndRefresh(item) { drawerBgFill = it }
            Item.DRAWER_BG_MUTE_VIDEO -> toggleBooleanSettingAndRefresh(item) { drawerBgMuteVideo = it }
            Item.DRAWER_BG_MUTE_MUSIC -> toggleBooleanSettingAndRefresh(item) { drawerBgMuteMusic = it }
            Item.DRAWER_BG_POWER_SAVE -> {
                val labels: Array<CharSequence> = arrayOf("Off", "10%", "20%", "30%", "50%")
                val values = intArrayOf(0, 10, 20, 30, 50)
                val selected = values.indexOf(drawerBgPowerSave).coerceAtLeast(0)
                showListDialog(item, labels, "Pause drawer video below battery", selected) { drawerBgPowerSave = values[it] }
            }
            Item.PLAYER_SKIN -> {
                val skins: Array<CharSequence> = arrayOf("Off", "Glass", "LastWave")
                showListDialog(item, skins, "Player skin", playerSkinStyle.coerceIn(0, 2)) { playerSkinStyle = it }
            }
            Item.LYRICS_ONLINE -> toggleBooleanSettingAndRefresh(item) { lyricsOnline = it }
            Item.LYRICS_AMLL -> toggleLyricsProvider(item, "amll")
            Item.LYRICS_KARALYR -> toggleLyricsProvider(item, "karalyr")
            Item.LITE_HIDE_BOTTOM_GIFT -> toggleBooleanSettingAndRefresh(item) { liteHideBottomGiftButton = it }
            Item.LITE_HIDE_GREETING -> toggleBooleanSettingAndRefresh(item) { liteHideGreetingButton = it }
            Item.LITE_HIDE_GROUP_STICKERS -> toggleBooleanSettingAndRefresh(item) { liteHideGroupStickers = it }
            Item.LITE_HIDE_STARS_RATING -> toggleBooleanSettingAndRefresh(item) { liteHideStarsRating = it }
            Item.LITE_HIDE_TODO -> toggleBooleanSettingAndRefresh(item) { liteHideTodoButton = it }
            Item.LITE_HIDE_WALLET -> toggleBooleanSettingAndRefresh(item) { liteHideWalletAttach = it }
            Item.LITE_HIDE_ARTICLES_EDITOR -> toggleBooleanSettingAndRefresh(item) { liteHideArticlesEditor = it }
            Item.LITE_HIDE_PREMIUM_ROW -> toggleBooleanSettingAndRefresh(item) { liteHidePremiumRow = it }
            Item.LITE_HIDE_STARS_ROW -> toggleBooleanSettingAndRefresh(item) { liteHideStarsRow = it }
            Item.LITE_HIDE_WALLET_ROW -> toggleBooleanSettingAndRefresh(item) { liteHideWalletRow = it }
            Item.LITE_HIDE_BUSINESS_ROW -> toggleBooleanSettingAndRefresh(item) { liteHideBusinessRow = it }
            Item.LITE_HIDE_SEND_GIFT_ROW -> toggleBooleanSettingAndRefresh(item) { liteHideSendGiftRow = it }
            Item.LITE_HIDE_HELP_SECTION -> toggleBooleanSettingAndRefresh(item) { liteHideHelpSection = it }
            Item.LITE_HIDE_ACTION_BAR_BOOST -> toggleBooleanSettingAndRefresh(item) { liteHideActionBarBoost = it }
            Item.LITE_HIDE_ACTION_BAR_REPORT -> toggleBooleanSettingAndRefresh(item) { liteHideActionBarReport = it }
            Item.LITE_HIDE_ACTION_BAR_SHORTCUT -> toggleBooleanSettingAndRefresh(item) { liteHideActionBarShortcut = it }
            Item.LITE_HIDE_ACTION_BAR_CLEAR_HISTORY -> toggleBooleanSettingAndRefresh(item) { liteHideActionBarClearHistory = it }
            Item.LITE_HIDE_CHAT_SEND_MONEY -> toggleBooleanSettingAndRefresh(item) { liteHideChatSendMoney = it }
            Item.LITE_HIDE_PROFILE_GIFT_BUTTON -> toggleBooleanSettingAndRefresh(item) { liteHideProfileGiftButton = it }
            Item.LITE_HIDE_PROFILE_STORIES_BUTTON -> toggleBooleanSettingAndRefresh(item) { liteHideProfileStoriesButton = it }
            Item.LITE_HIDE_PROFILE_STREAM_BUTTON -> toggleBooleanSettingAndRefresh(item) { liteHideProfileStreamButton = it }
            Item.LITE_HIDE_STORIES_TAB -> toggleBooleanSettingAndRefresh(item) { liteHideStoriesTab = it }
            Item.LITE_HIDE_GIFTS_TAB -> toggleBooleanSettingAndRefresh(item) { liteHideGiftsTab = it }
            Item.LITE_HIDE_PROFILE_MUSIC -> toggleBooleanSettingAndRefresh(item) { liteHideProfileMusic = it }
            Item.LITE_HIDE_PROFILE_BALANCE -> toggleBooleanSettingAndRefresh(item) { liteHideProfileBalance = it }
            Item.LITE_HIDE_PROFILE_SEND_MONEY -> toggleBooleanSettingAndRefresh(item) { liteHideProfileSendMoney = it }
            Item.LITE_HIDE_PROFILE_BUSINESS -> toggleBooleanSettingAndRefresh(item) { liteHideProfileBusiness = it }
            Item.LITE_HIDE_PROFILE_BG_EMOJI -> toggleBooleanSettingAndRefresh(item) { liteHideProfileBackgroundEmoji = it }
            Item.LITE_HIDE_BOT_VERIFICATION -> toggleBooleanSettingAndRefresh(item) { liteHideBotVerification = it }
            Item.LITE_HIDE_PROFILE_COLORFUL_BG -> toggleBooleanSettingAndRefresh(item) { liteHideProfileColorfulBackground = it }
            Item.LITE_HIDE_PROFILE_PINNED_GIFTS -> toggleBooleanSettingAndRefresh(item) { liteHideProfilePinnedGifts = it }
            Item.LITE_HIDE_PREMIUM_BADGE -> toggleBooleanSettingAndRefresh(item) { liteHidePremiumBadge = it }
            Item.LITE_HIDE_COLLECTIBLE_STATUS -> toggleBooleanSettingAndRefresh(item) { liteHideCollectibleStatus = it }
            Item.LITE_HIDE_COMMUNITIES_BADGES -> toggleBooleanSettingAndRefresh(item) { liteHideCommunitiesBadges = it }
            Item.LITE_HIDE_COMMUNITIES_PROFILE -> toggleBooleanSettingAndRefresh(item) { liteHideCommunitiesProfile = it }
            Item.LITE_HIDE_PREMIUM_STICKERS_RECENT -> toggleBooleanSettingAndRefresh(item) { liteHidePremiumStickersRecent = it }
            Item.LITE_HIDE_PREMIUM_STICKERS_SEARCH -> toggleBooleanSettingAndRefresh(item) { liteHidePremiumStickersSearch = it }
            Item.LITE_HIDE_PREMIUM_STICKERS_GRID -> toggleBooleanSettingAndRefresh(item) { liteHidePremiumStickersGrid = it }
            Item.LITE_HIDE_PREMIUM_SEARCH -> toggleBooleanSettingAndRefresh(item) { liteHidePremiumSearch = it }
            Item.LITE_HIDE_PREMIUM_SUGGESTIONS -> toggleBooleanSettingAndRefresh(item) { liteHidePremiumSuggestions = it }
            Item.LITE_HIDE_EMOJI_SEARCH_CATEGORIES -> toggleBooleanSettingAndRefresh(item) { liteHideEmojiSearchCategories = it }
        }
    }

    private fun toggleLyricsProvider(item: UItem, providerId: String) {
        val providers = lyricsProviders.toMutableSet()
        if (providers.contains(providerId)) {
            if (providers.size <= 1) return
            providers.remove(providerId)
        } else {
            providers.add(providerId)
        }
        lyricsProviders = providers
        item.setChecked(providers.contains(providerId))
        listView.adapter?.update(true)
    }

    // SamGram: NavDrawerBackground file picking (native, no global hook)
    private fun pickDrawerBackground(video: Boolean) {
        val intent = Intent(Intent.ACTION_GET_CONTENT).apply {
            type = if (video) "video/*" else "image/*"
            addCategory(Intent.CATEGORY_OPENABLE)
        }
        startActivityForResult(intent, if (video) REQUEST_DRAWER_BG_VIDEO else REQUEST_DRAWER_BG_IMAGE)
    }

    override fun onActivityResultFragment(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResultFragment(requestCode, resultCode, data)
        if (resultCode != Activity.RESULT_OK || data?.data == null) return
        val video = requestCode == REQUEST_DRAWER_BG_VIDEO
        if (!video && requestCode != REQUEST_DRAWER_BG_IMAGE) return
        val path = DrawerBackgroundController.importMedia(context, data.data!!, video) ?: return
        drawerBgPath = path
        drawerBgType = if (video) 2 else 1
        notificationCenter.postNotificationName(NotificationCenter.mainUserInfoChanged)
        listView.adapter?.update(true)
    }
}
