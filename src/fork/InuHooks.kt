package com.sersegmd.sergram

import android.content.Context
import android.content.Intent
import android.os.Build
import android.view.WindowManager
import com.sersegmd.sergram.helpers.CrashReporter
import com.sersegmd.sergram.helpers.LoginHelper
import com.sersegmd.sergram.helpers.SafeModeHelper
import com.sersegmd.sergram.helpers.ShortcutHelper
import com.sersegmd.sergram.helpers.SplashScreenHelper
import com.sersegmd.sergram.helpers.UrlCleanerHelper
import com.sersegmd.sergram.helpers.cloud.CloudSettingsHelper
import com.sersegmd.sergram.helpers.dialogs.DrawerHelper
import com.sersegmd.sergram.helpers.dialogs.LinkedChatsHelper
import com.sersegmd.sergram.helpers.font.FontHelper
import com.sersegmd.sergram.helpers.maps.MapsHelper
// #if PLUGINS
import com.sersegmd.sergram.helpers.plugins.PluginManager
import com.sersegmd.sergram.helpers.plugins.telegram.PluginCompose
import com.sersegmd.sergram.helpers.plugins.telegram.PluginSentFiles
import com.sersegmd.sergram.helpers.plugins.platform.PluginNotifications
import com.sersegmd.sergram.ui.settings.PluginReposActivity
// #endif
import com.sersegmd.sergram.helpers.security.PasscodeHelper
import com.sersegmd.sergram.helpers.theme.MonetHelper
import com.sersegmd.sergram.helpers.theme.NonIslandHelper
import com.sersegmd.sergram.helpers.update.ApkInstaller
import com.sersegmd.sergram.helpers.update.UpdateHelper
import org.telegram.SQLite.SQLiteDatabase
import org.telegram.messenger.AndroidUtilities
import org.telegram.messenger.ApplicationLoader
import org.telegram.messenger.BuildConfig
import org.telegram.messenger.FileLog
import org.telegram.messenger.FlagSecureReason
import org.telegram.messenger.LocaleController.getString
import org.telegram.messenger.MessageObject
import org.telegram.messenger.MessagesController
import org.telegram.messenger.MessagesStorage
import org.telegram.messenger.NotificationCenter
import org.telegram.messenger.R
import org.telegram.messenger.UserConfig
import org.telegram.messenger.Utilities
import org.telegram.tgnet.TLObject
import org.telegram.tgnet.tl.TL_update
import org.telegram.ui.ActionBar.BaseFragment
import org.telegram.ui.ActionBar.Theme
import org.telegram.ui.Components.AnimatedEmojiDrawable
import org.telegram.ui.Components.AnimatedFloat
import org.telegram.ui.Components.BulletinFactory
import org.telegram.ui.Components.ChatActivityEnterView
import org.telegram.ui.Components.GestureDetector2
import org.telegram.ui.Components.GestureDetectorFixDoubleTap
import org.telegram.ui.LaunchActivity
import org.telegram.ui.LauncherIconController
import java.util.concurrent.atomic.AtomicLongArray
import android.widget.Toast
import com.sersegmd.sergram.helpers.archive.ArchiveCache
import com.sersegmd.sergram.helpers.archive.ArchiveMediaHelper
import com.sersegmd.sergram.helpers.archive.BurnHelper
import com.sersegmd.sergram.helpers.archive.KeptMedia
import com.sersegmd.sergram.helpers.chat.BlockedMessagesHelper
import com.sersegmd.sergram.helpers.feed.FeedController
import com.sersegmd.sergram.helpers.chat.BookmarksHelper
import com.sersegmd.sergram.helpers.chat.ReadTimeHelper
import com.sersegmd.sergram.helpers.chat.SelfReactionWipeHelper
import com.sersegmd.sergram.helpers.chat.TranscribeHelper
import com.sersegmd.sergram.helpers.chat.TypingSpoofHelper
import com.sersegmd.sergram.helpers.chat.UserInfoSaverHelper
import com.sersegmd.sergram.helpers.dialogs.DialogEntriesHelper
import com.sersegmd.sergram.helpers.dialogs.FolderMembershipHelper
import com.sersegmd.sergram.helpers.dialogs.HiddenDialogsHelper
import com.sersegmd.sergram.helpers.dialogs.JoinedChannelRepair
import com.sersegmd.sergram.helpers.dialogs.PinHelper
import com.sersegmd.sergram.helpers.dialogs.RecentChatsHelper
import com.sersegmd.sergram.helpers.media.StoryAutoSaveHelper
import com.sersegmd.sergram.helpers.search.SearchFromHelper
import com.sersegmd.sergram.helpers.restrictions.RestrictedFeaturesHelper
import com.sersegmd.sergram.helpers.restrictions.RestrictedReferenceSender
import com.sersegmd.sergram.helpers.security.GhostHelper
import com.sersegmd.sergram.helpers.security.SavedLastSeen
import com.sersegmd.sergram.helpers.security.PresenceHelper


object InuHooks {
    private val generations = AtomicLongArray(UserConfig.MAX_ACCOUNT_COUNT)
    private val readyGenerations = AtomicLongArray(UserConfig.MAX_ACCOUNT_COUNT)
    private val loadingGenerations = LongArray(UserConfig.MAX_ACCOUNT_COUNT) { -1L }

    internal fun slotGeneration(account: Int): Long = generations.get(account)

    internal fun isCurrentSlot(account: Int, generation: Long): Boolean =
        slotGeneration(account) == generation

    internal fun isSlotReady(account: Int): Boolean =
        readyGenerations.get(account) == slotGeneration(account) + 1

    internal fun requireSlotReady(account: Int): Boolean {
        if (isSlotReady(account)) return true
        showSlotLoading(account)
        return false
    }

    internal fun showSlotLoading(account: Int) {
        AndroidUtilities.runOnUIThread {
            reloadSlot(account)
            Toast.makeText(ApplicationLoader.applicationContext, getString(R.string.Loading), Toast.LENGTH_SHORT).show()
        }
    }

    internal fun runSlotStorageAction(
        account: Int,
        onDone: ((Boolean) -> Unit)?,
        generation: Long = slotGeneration(account),
        action: (MessagesStorage, SQLiteDatabase) -> Unit,
    ) {
        fun finish(success: Boolean) {
            if (onDone != null) AndroidUtilities.runOnUIThread {
                onDone(success && isCurrentSlot(account, generation))
            }
        }
        if (!isCurrentSlot(account, generation) || !requireSlotReady(account)) {
            finish(false)
            return
        }
        val storage = MessagesStorage.getInstance(account)
        if (storage == null) {
            finish(false)
            return
        }
        storage.storageQueue.postRunnable {
            val db = storage.database
            if (db == null || !isCurrentSlot(account, generation)) {
                finish(false)
                return@postRunnable
            }
            val result = runCatching { action(storage, db) }.onFailure { FileLog.e(it) }
            finish(result.isSuccess)
        }
    }

    internal inline fun <T> readSlotCache(account: Int, name: String, read: () -> T): T? =
        try {
            read()
        } catch (error: Exception) {
            FileLog.e("Could not load $name for slot $account", error)
            null
        }

    private fun invalidateSlot(account: Int) {
        synchronized(ArchiveCache.cacheLock) {
            generations.incrementAndGet(account)
            ArchiveCache.invalidateSlot(account)
        }
        KeptMedia.invalidateSlot(account)
        PinHelper.resetSlot(account)
        HiddenDialogsHelper.resetSlot(account)
        FolderMembershipHelper.resetSlot(account)
        RecentChatsHelper.resetSlot(account)
        BookmarksHelper.resetSlot(account)
        SavedLastSeen.resetSlot(account)
        PresenceHelper.resetSlot(account)
        ReadTimeHelper.resetSlot(account)
        UserInfoSaverHelper.resetSlot(account)
        BlockedMessagesHelper.resetSlot(account)
        FeedController.resetSlot(account)
        DialogEntriesHelper.resetSlot(account)
        ArchiveMediaHelper.resetSlot(account)
        TypingSpoofHelper.resetSlot(account)
        GhostHelper.resetSlot(account)
        SearchFromHelper.resetSlot(account)
        StoryAutoSaveHelper.resetSlot(account)
        SelfReactionWipeHelper.resetSlot(account)
        TranscribeHelper.resetSlot(account)
        RestrictedReferenceSender.resetSlot(account)
        RestrictedFeaturesHelper.resetSlot(account)
        CloudSettingsHelper.resetSlot(account)
        // #if PLUGINS
        PluginCompose.resetSlot(account)
        PluginSentFiles.resetSlot(account)
        // #endif
    }

    private val slotObserver = NotificationCenter.NotificationCenterDelegate { id, account, _ ->
        when (id) {
            NotificationCenter.appDidLogout -> {
                invalidateSlot(account)
                BurnHelper.clearAccount(account)
            }
            NotificationCenter.onDatabaseReset -> {
                invalidateSlot(account)
                reloadSlot(account)
            }
            NotificationCenter.onDatabaseOpened -> reloadSlot(account)
            else -> Unit
        }
    }

    private fun reloadSlot(account: Int) {
        val generation = slotGeneration(account)
        val userId = UserConfig.getInstance(account).clientUserId
        if (userId == 0L || isSlotReady(account) || loadingGenerations[account] == generation) return
        val storage = MessagesStorage.getInstance(account) ?: return
        loadingGenerations[account] = generation

        PinHelper.load(account)
        HiddenDialogsHelper.load(account)
        FolderMembershipHelper.load(account)
        RecentChatsHelper.load(account)
        BookmarksHelper.load(account)
        SavedLastSeen.load(account)
        PresenceHelper.load(account)
        storage.storageQueue.postRunnable {
            AndroidUtilities.runOnUIThread {
                if (!isCurrentSlot(account, generation)) return@runOnUIThread
                loadingGenerations[account] = -1L
                if (UserConfig.getInstance(account).clientUserId != userId) return@runOnUIThread
                if (!PinHelper.isLoaded(account) || !HiddenDialogsHelper.isLoaded(account) ||
                    !FolderMembershipHelper.isLoaded(account) || !RecentChatsHelper.isLoaded(account) ||
                    !BookmarksHelper.isLoaded(account) || !PresenceHelper.isLoaded(account)
                ) return@runOnUIThread
                readyGenerations.set(account, generation + 1)
                ArchiveCache.onSlotReady(account, generation)
                MessagesController.getInstance(account).sortDialogs(null)
                val center = NotificationCenter.getInstance(account)
                center.postNotificationName(NotificationCenter.dialogsNeedReload)
                center.postNotificationName(NotificationCenter.dialogFiltersUpdated)
                RecentChatsHelper.notifyChanged()
                PresenceHelper.onSlotReady(account, generation)
                PresenceHelper.pruneIfNeeded(account)
                ArchiveCache.schedulePrune(account)
            }
        }
    }

    @JvmStatic
    fun preInit(context: Context) {
        com.sersegmd.sergram.helpers.FullWipeHelper.runIfRequested(context)
        CrashReporter.install()
        InuConfig.load(context)
        AndroidUtilities.inu_applyTabletMode(InuConfig.TABLET_MODE.value)
        SafeModeHelper.init(context)
        CrashReporter.collectNativeExit(context)
    }

    /**
     * Runs once `ApplicationLoader` has armed its main-thread handler: until it does,
     * [AndroidUtilities.runOnUIThread] drops what it is given instead of posting it.
     */
    @JvmStatic
    fun init(context: Context) {
        FontHelper.init(context)
        if (InuConfig.PILL_STACK_GHOST_UNTIL.value != 0L) com.sersegmd.sergram.helpers.pillstack.PillTimers.restoreGhost()
        syncDoubleTapDelay()
        if (InuConfig.ANIMATION_SPEED.value != 1f) syncAnimationSpeed()
        syncChatInputRowHeight()
        com.sersegmd.sergram.helpers.archive.ArchiveScope.init()
        (context.applicationContext as? android.app.Application)?.let { com.sersegmd.sergram.helpers.MemoryTrimHelper.init(it) }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            MonetHelper.registerOverlayChangeReceiver(context)
            MonetHelper.registerThemeReloadReceiver(context)
        }
        Utilities.globalQueue.postRunnable {
            UpdateHelper.clearPendingIfInstalled()
            ApkInstaller.dismissInstalledNotification()
        }
        Utilities.globalQueue.postRunnable {
            CloudSettingsHelper.syncAutoSyncListener()
            if (InuConfig.STRIP_TRACKING_PARAMS_ON_OPEN.value || InuConfig.STRIP_TRACKING_PARAMS_ON_PASTE.value) {
                UrlCleanerHelper.preload()
            }
        }
        if (BuildConfig.SERGRAM_BUILD_TYPE == "debug") SearchRegistry.verifySlugs()
        com.sersegmd.sergram.helpers.chat.ChannelPreviewHelper.leaveLeftovers()
        // #if PLUGINS
        PluginManager.init(context)
        // #endif
    }

    @JvmStatic
    fun resolveClockFormat(): Boolean = when (InuConfig.CLOCK_FORMAT.value) {
        InuConfig.ClockFormatItem.TWELVE_HOUR -> false
        InuConfig.ClockFormatItem.TWENTY_FOUR_HOUR -> true
        else -> android.text.format.DateFormat.is24HourFormat(
            org.telegram.messenger.ApplicationLoader.applicationContext.createConfigurationContext(
                android.content.res.Resources.getSystem().configuration
            )
        )
    }

    @JvmStatic
    fun syncClockFormat() {
        org.telegram.messenger.LocaleController.is24HourFormat = resolveClockFormat()
        org.telegram.messenger.LocaleController.getInstance().recreateFormatters()
    }

    private val newMessagesObserver = NotificationCenter.NotificationCenterDelegate { id, _, args ->
        if (id != NotificationCenter.didReceiveNewMessages) return@NotificationCenterDelegate
        @Suppress("UNCHECKED_CAST")
        val messages = args[1] as? ArrayList<MessageObject> ?: return@NotificationCenterDelegate
        for (msg in messages) msg.messageOwner?.let { UpdateHelper.onNewMessage(it) }
    }

    // sergram: re-assert presence on reconnect because stock resets connection-level online state
    private val connectionStateObserver = NotificationCenter.NotificationCenterDelegate { id, acc, _ ->
        if (id != NotificationCenter.didUpdateConnectionState) return@NotificationCenterDelegate
        if (org.telegram.tgnet.ConnectionsManager.getInstance(acc).connectionState
            != org.telegram.tgnet.ConnectionsManager.ConnectionStateConnected
        ) return@NotificationCenterDelegate
        GhostHelper.syncPresence(acc)
        JoinedChannelRepair.onConnected(acc)
    }

    @JvmStatic
    fun onAppBoot() {
        // #if PLUGINS
        PluginManager.onAppBoot()
        // #endif
    }

    @JvmStatic
    fun onMessagesControllerCreated(messagesController: MessagesController, account: Int) {
        MapsHelper.syncMapProvider(messagesController)
        if (slotGeneration(account) == 0L && UserConfig.getInstance(account).isClientActivated) {
            PinHelper.load(account)
            HiddenDialogsHelper.load(account)
        }
        JoinedChannelRepair.run(account)
        com.sersegmd.sergram.helpers.security.GhostHelper.syncPresence(account)
        com.sersegmd.sergram.helpers.badges.BadgeRegistry.init(account)
        AndroidUtilities.runOnUIThread {
            val nc = NotificationCenter.getInstance(account)
            // sergram: drop stale observers before adding because MessagesController can recreate without clearing them
            nc.removeObserver(newMessagesObserver, NotificationCenter.didReceiveNewMessages)
            nc.addObserver(newMessagesObserver, NotificationCenter.didReceiveNewMessages)
            nc.removeObserver(connectionStateObserver, NotificationCenter.didUpdateConnectionState)
            nc.addObserver(connectionStateObserver, NotificationCenter.didUpdateConnectionState)
            nc.addObserver(slotObserver, NotificationCenter.appDidLogout)
            nc.addObserver(slotObserver, NotificationCenter.onDatabaseReset)
            nc.addObserver(slotObserver, NotificationCenter.onDatabaseOpened)
            reloadSlot(account)
        }
    }

    @JvmStatic
    fun syncAnimationSpeed() {
        try {
            Class.forName("android.animation.ValueAnimator")
                .getMethod("setDurationScale", Float::class.javaPrimitiveType)
                .invoke(null, 1f / InuConfig.ANIMATION_SPEED.value)
        } catch (_: Throwable) {
        }
        AnimatedFloat.inu_multiplier = InuConfig.ANIMATION_SPEED.value
    }

    @JvmStatic
    fun onUpdate(update: TLObject?, account: Int) {
        if (update is TL_update.TL_updateUserStatus) {
            SavedLastSeen.record(account, update.user_id, update.status)
            com.sersegmd.sergram.helpers.security.PresenceHelper.onStatusUpdate(update, account)
        }
        LoginHelper.onUpdate(update, account)
    }

    @JvmStatic
    fun handleIntent(activity: LaunchActivity, intent: Intent?, restore: Boolean): Boolean {
        return PasscodeHelper.tryHandleDeepLink(activity, intent)
            || SearchRegistry.tryHandleDeepLink(activity, intent)
            || tryHandleUpdateDeepLink(activity, intent)
            // #if PLUGINS
            || com.sersegmd.sergram.helpers.plugins.market.MarketLinks.tryHandleDeepLink(activity, intent)
            || PluginReposActivity.tryHandleDeepLink(activity, intent)
            || PluginNotifications.tryHandleClick(intent, restore)
            // #endif
            || tryHandleFunDeepLink(activity, intent)
            || ShortcutHelper.handleAction(activity, intent)
    }

    private fun tryHandleUpdateDeepLink(activity: LaunchActivity, intent: Intent?): Boolean {
        val uri = intent?.data ?: return false
        if (uri.scheme != "tg") return false
        val host = uri.host ?: uri.schemeSpecificPart?.removePrefix("//")?.substringBefore('/')
        if (host != "update") return false
        UpdateHelper.checkForCustomUpdate(true) {
            if (UpdateHelper.pendingBetaUpdate != null) UpdateHelper.revealPendingUpdate()
        }
        return true
    }

    private fun tryHandleFunDeepLink(activity: LaunchActivity, intent: Intent?): Boolean {
        val uri = intent?.data ?: return false
        if (uri.scheme != "tg") return false
        val host = uri.host ?: uri.schemeSpecificPart?.removePrefix("//")?.substringBefore('/')
        val (emojiId, text) = when (host) {
            "nya" -> 6323275213672810256L to "meow~"
            "woof" -> 5776133475794950313L to "woof :3"
            else -> return false
        }
        val account = UserConfig.selectedAccount
        if (!UserConfig.getInstance(account).isClientActivated) return true
        AnimatedEmojiDrawable.getDocumentFetcher(account).fetchDocument(emojiId) { document ->
            val fragment = activity.actionBarLayout?.lastFragment ?: return@fetchDocument
            BulletinFactory.of(fragment).createEmojiBulletin(document, text).show()
        }
        return true
    }

    @JvmStatic
    fun onAuthSuccess(account: Int) {
        invalidateSlot(account)
        BurnHelper.clearAccount(account)
        PasscodeHelper.removeForAccount(account)
        com.sersegmd.sergram.helpers.accounts.BotAccountHelper.ensurePolling()
    }

    @JvmStatic
    fun onResume(launchActivity: LaunchActivity) {
        SplashScreenHelper.sync(launchActivity)
        if (InuConfig.PILL_STACK_GHOST_UNTIL.value != 0L) com.sersegmd.sergram.helpers.pillstack.PillTimers.restoreGhost()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            MonetHelper.refreshMonetThemeIfChanged()
        }
        val bg = Theme.getColor(Theme.key_windowBackgroundWhite)
        launchActivity.window.setBackgroundDrawable(android.graphics.drawable.ColorDrawable(bg))
        CrashReporter.maybeShowReportSheet(launchActivity)
        com.sersegmd.sergram.helpers.accounts.BotAccountHelper.ensurePolling()
        com.sersegmd.sergram.helpers.LogsHelper.trimIfNeeded()
        DrawerHelper.refreshUpdateState()
        com.sersegmd.sergram.helpers.security.GhostHelper.syncPresence(org.telegram.messenger.UserConfig.selectedAccount)
        // #if PLUGINS
        PluginManager.onAppInteractive()
        com.sersegmd.sergram.helpers.plugins.PluginCrashDialog.maybeShow(launchActivity)
        // #endif
    }

    @JvmStatic
    fun onFragmentResume(fragment: BaseFragment) {
        LinkedChatsHelper.onFragmentResume(fragment)
        if (InuConfig.ALLOW_SCREENSHOTS.value) {
            val window = fragment.parentActivity?.window
            if (window != null && window.attributes.flags and WindowManager.LayoutParams.FLAG_SECURE != 0) {
                FlagSecureReason.inu_update(window)
            }
        }
    }

    @JvmStatic
    fun onFragmentPause(fragment: BaseFragment) {
        LinkedChatsHelper.onFragmentPause(fragment)
    }

    @JvmStatic
    fun syncDoubleTapDelay() {
        val delay = InuConfig.DOUBLE_TAP_DELAY.value
        GestureDetectorFixDoubleTap.GestureDetectorCompatImplBase.DOUBLE_TAP_TIMEOUT = delay
        GestureDetector2.DOUBLE_TAP_TIMEOUT = delay
    }

    @JvmStatic
    fun syncChatInputRowHeight() {
        val height = NonIslandHelper.chatInputRowHeight()
        val delta = (height - 44) / 2
        ChatActivityEnterView.DEFAULT_HEIGHT = height
        ChatActivityEnterView.inu_FIELD_PADDING_TOP = 9 + delta
        ChatActivityEnterView.inu_FIELD_PADDING_BOTTOM = 10 + delta
        ChatActivityEnterView.inu_ICON_PADDING = 7.5f + delta
    }

    @JvmStatic
    fun getCurrentAppIconLicense(): CharSequence {
        val current = LauncherIconController.LauncherIcon.entries
            .firstOrNull { LauncherIconController.isEnabled(it) }
        val resId = when (current) {
            LauncherIconController.LauncherIcon.DEFAULT,
            LauncherIconController.LauncherIcon.OLD -> R.string.InuAppIconLicenseInugram
            else -> if (current?.concept == true) R.string.InuAppIconLicenseConcept else R.string.InuAppIconLicenseTelegram
        }
        return AndroidUtilities.replaceTags(getString(resId))
    }
}
