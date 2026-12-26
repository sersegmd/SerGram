package com.sergram;

import android.content.Context;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import org.telegram.ui.ActionBar.ActionBar;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Cells.HeaderCell;
import org.telegram.ui.Cells.TextCell;
import org.telegram.ui.Cells.TextCheckCell;
import org.telegram.ui.Cells.TextInfoPrivacyCell;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.Components.RecyclerListView;

public class SerGramSettingsActivity extends BaseFragment {

    private static final int TYPE_HEADER = 0;
    private static final int TYPE_CHECK = 1;
    private static final int TYPE_INFO = 2;
    private static final int TYPE_ACTION = 3;

    private int rowCount;
    private int ghostHeaderRow, ghostModeRow, hideReadRow, hideTypingRow, hideOnlineRow, sendSilentRow, ghostInfoRow;
    private int privacyHeaderRow, antiDeleteRow, deletedBadgeRow, trackEditsRow, forwardNoQuoteRow, stripExifRow, hidePhoneRow, relayCallsRow, allowScreenshotsRow, bypassNoForwardsRow, privacyInfoRow;
    private int chatHeaderRow, blockAdsRow, filtersEnabledRow, confirmCallRow, confirmVoiceRow, confirmStickerRow, quickTranslateRow, hideStoriesRow, hidePremiumRow, chatInfoRow;
    private int toolsHeaderRow, zalgoFilterRow, calculatorRow, historyRow, filtersPageRow, lockResetRow, updateCheckRow, toolsInfoRow;

    @Override
    public boolean onFragmentCreate() {
        super.onFragmentCreate();
        updateRows();
        return true;
    }

    private void updateRows() {
        rowCount = 0;

        ghostHeaderRow = rowCount++;
        ghostModeRow = rowCount++;
        hideReadRow = rowCount++;
        hideTypingRow = rowCount++;
        hideOnlineRow = rowCount++;
        sendSilentRow = rowCount++;
        ghostInfoRow = rowCount++;

        privacyHeaderRow = rowCount++;
        antiDeleteRow = rowCount++;
        deletedBadgeRow = rowCount++;
        trackEditsRow = rowCount++;
        forwardNoQuoteRow = rowCount++;
        stripExifRow = rowCount++;
        hidePhoneRow = rowCount++;
        relayCallsRow = rowCount++;
        allowScreenshotsRow = rowCount++;
        bypassNoForwardsRow = rowCount++;
        privacyInfoRow = rowCount++;

        chatHeaderRow = rowCount++;
        blockAdsRow = rowCount++;
        filtersEnabledRow = rowCount++;
        confirmCallRow = rowCount++;
        confirmVoiceRow = rowCount++;
        confirmStickerRow = rowCount++;
        quickTranslateRow = rowCount++;
        hideStoriesRow = rowCount++;
        hidePremiumRow = rowCount++;
        chatInfoRow = rowCount++;

        toolsHeaderRow = rowCount++;
        zalgoFilterRow = rowCount++;
        calculatorRow = rowCount++;
        historyRow = rowCount++;
        filtersPageRow = rowCount++;
        lockResetRow = rowCount++;
        updateCheckRow = rowCount++;
        toolsInfoRow = rowCount++;
    }

    @Override
    public View createView(Context context) {
        actionBar.setBackButtonImage(org.telegram.messenger.R.drawable.ic_ab_back);
        actionBar.setTitle("SerGram Settings");
        actionBar.setActionBarMenuOnItemClick(new ActionBar.ActionBarMenuOnItemClick() {
            @Override
            public void onItemClick(int id) {
                if (id == -1) {
                    finishFragment();
                }
            }
        });

        FrameLayout frameLayout = new FrameLayout(context);
        frameLayout.setBackgroundColor(Theme.getColor(Theme.key_windowBackgroundGray));
        fragmentView = frameLayout;

        RecyclerListView listView = new RecyclerListView(context);
        listView.setLayoutManager(new LinearLayoutManager(context, LinearLayoutManager.VERTICAL, false));
        listView.setVerticalScrollBarEnabled(false);
        listView.setAdapter(new ListAdapter(context));
        listView.setOnItemClickListener((view, position) -> {
            if (position == ghostModeRow) toggle(view, SerGramConfig.KEY_GHOST_MODE, false);
            else if (position == hideReadRow) toggle(view, SerGramConfig.KEY_HIDE_READ, true);
            else if (position == hideTypingRow) toggle(view, SerGramConfig.KEY_HIDE_TYPING, true);
            else if (position == hideOnlineRow) toggle(view, SerGramConfig.KEY_HIDE_ONLINE, true);
            else if (position == sendSilentRow) toggle(view, SerGramConfig.KEY_SEND_SILENT_GHOST, true);
            else if (position == antiDeleteRow) toggle(view, SerGramConfig.KEY_ANTI_DELETE, true);
            else if (position == deletedBadgeRow) toggle(view, SerGramConfig.KEY_DELETED_BADGE, true);
            else if (position == trackEditsRow) toggle(view, SerGramConfig.KEY_TRACK_EDITS, true);
            else if (position == forwardNoQuoteRow) toggle(view, SerGramConfig.KEY_FORWARD_NO_QUOTE, false);
            else if (position == stripExifRow) toggle(view, SerGramConfig.KEY_STRIP_EXIF, true);
            else if (position == hidePhoneRow) toggle(view, SerGramConfig.KEY_HIDE_PHONE, false);
            else if (position == relayCallsRow) toggle(view, SerGramConfig.KEY_FORCE_CALL_RELAY, false);
            else if (position == allowScreenshotsRow) toggle(view, SerGramConfig.KEY_ALLOW_SCREENSHOTS, true);
            else if (position == bypassNoForwardsRow) toggle(view, SerGramConfig.KEY_BYPASS_NO_FORWARDS, true);
            else if (position == blockAdsRow) toggle(view, SerGramConfig.KEY_BLOCK_SPONSORED, true);
            else if (position == filtersEnabledRow) toggle(view, SerGramConfig.KEY_FILTERS_ENABLED, true);
            else if (position == confirmCallRow) toggle(view, SerGramConfig.KEY_CONFIRM_CALL, true);
            else if (position == confirmVoiceRow) toggle(view, SerGramConfig.KEY_CONFIRM_VOICE, false);
            else if (position == confirmStickerRow) toggle(view, SerGramConfig.KEY_CONFIRM_STICKER, false);
            else if (position == quickTranslateRow) toggle(view, SerGramConfig.KEY_QUICK_TRANSLATE, true);
            else if (position == hideStoriesRow) toggle(view, SerGramConfig.KEY_HIDE_STORIES, false);
            else if (position == hidePremiumRow) toggle(view, SerGramConfig.KEY_HIDE_PREMIUM_PROMO, false);
            else if (position == zalgoFilterRow) toggle(view, SerGramConfig.KEY_ZALGO_FILTER, true);
            else if (position == calculatorRow) toggle(view, SerGramConfig.KEY_CALCULATOR, true);
            else if (position == historyRow) presentFragment(new SerGramHistoryActivity());
            else if (position == filtersPageRow) presentFragment(new SerGramFiltersActivity());
            else if (position == lockResetRow) {
                SerGramConfig.clearUnlockedSessions();
                Toast.makeText(context, "Locked chats will ask for unlock again", Toast.LENGTH_SHORT).show();
            } else if (position == updateCheckRow && getParentActivity() != null) {
                SerGramConfig.checkForUpdate(getParentActivity());
            }
        });

        frameLayout.addView(listView, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.MATCH_PARENT));
        return fragmentView;
    }

    private void toggle(View view, String key, boolean defaultValue) {
        boolean next = !SerGramConfig.getBool(key, defaultValue);
        SerGramConfig.setBool(key, next);
        if (view instanceof TextCheckCell) {
            ((TextCheckCell) view).setChecked(next);
        }
    }

    private class ListAdapter extends RecyclerListView.SelectionAdapter {
        private final Context mContext;

        ListAdapter(Context context) {
            this.mContext = context;
        }

        @Override
        public int getItemCount() {
            return rowCount;
        }

        @Override
        public boolean isEnabled(RecyclerView.ViewHolder holder) {
            int t = holder.getItemViewType();
            return t == TYPE_CHECK || t == TYPE_ACTION;
        }

        @Override
        public int getItemViewType(int position) {
            if (position == ghostHeaderRow || position == privacyHeaderRow || position == chatHeaderRow || position == toolsHeaderRow) {
                return TYPE_HEADER;
            }
            if (position == ghostInfoRow || position == privacyInfoRow || position == chatInfoRow || position == toolsInfoRow) {
                return TYPE_INFO;
            }
            if (position == historyRow || position == filtersPageRow || position == lockResetRow || position == updateCheckRow) {
                return TYPE_ACTION;
            }
            return TYPE_CHECK;
        }

        @NonNull
        @Override
        public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View view;
            if (viewType == TYPE_HEADER) {
                view = new HeaderCell(mContext);
                view.setBackgroundColor(Theme.getColor(Theme.key_windowBackgroundWhite));
            } else if (viewType == TYPE_CHECK) {
                view = new TextCheckCell(mContext);
                view.setBackgroundColor(Theme.getColor(Theme.key_windowBackgroundWhite));
            } else if (viewType == TYPE_ACTION) {
                view = new TextCell(mContext);
                view.setBackgroundColor(Theme.getColor(Theme.key_windowBackgroundWhite));
            } else {
                view = new TextInfoPrivacyCell(mContext);
            }
            return new RecyclerListView.Holder(view);
        }

        @Override
        public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
            int type = holder.getItemViewType();
            if (type == TYPE_HEADER) {
                HeaderCell cell = (HeaderCell) holder.itemView;
                if (position == ghostHeaderRow) cell.setText("Ghost Mode");
                else if (position == privacyHeaderRow) cell.setText("Advanced Privacy & Security");
                else if (position == chatHeaderRow) cell.setText("Smart Chat Experience");
                else if (position == toolsHeaderRow) cell.setText("Tools, History & Updates");
            } else if (type == TYPE_CHECK) {
                TextCheckCell cell = (TextCheckCell) holder.itemView;
                if (position == ghostModeRow) cell.setTextAndCheck("Ghost mode", SerGramConfig.isGhostMode(), true);
                else if (position == hideReadRow) cell.setTextAndCheck("Hide read receipts", SerGramConfig.getBool(SerGramConfig.KEY_HIDE_READ, true), true);
                else if (position == hideTypingRow) cell.setTextAndCheck("Hide typing status", SerGramConfig.getBool(SerGramConfig.KEY_HIDE_TYPING, true), true);
                else if (position == hideOnlineRow) cell.setTextAndCheck("Stay offline", SerGramConfig.getBool(SerGramConfig.KEY_HIDE_ONLINE, true), true);
                else if (position == sendSilentRow) cell.setTextAndCheck("Send silently in Ghost mode", SerGramConfig.getBool(SerGramConfig.KEY_SEND_SILENT_GHOST, true), false);
                else if (position == antiDeleteRow) cell.setTextAndCheck("Keep deleted messages", SerGramConfig.shouldKeepDeleted(), true);
                else if (position == deletedBadgeRow) cell.setTextAndCheck("Mark deleted messages clearly", SerGramConfig.getBool(SerGramConfig.KEY_DELETED_BADGE, true), true);
                else if (position == trackEditsRow) cell.setTextAndCheck("Save edit history", SerGramConfig.shouldTrackEdits(), true);
                else if (position == forwardNoQuoteRow) cell.setTextAndCheck("Forward without sender name", SerGramConfig.shouldForwardNoQuote(), true);
                else if (position == stripExifRow) cell.setTextAndCheck("Remove photo details before sending", SerGramConfig.shouldStripExif(), true);
                else if (position == hidePhoneRow) cell.setTextAndCheck("Hide phone number in app", SerGramConfig.shouldHidePhone(), true);
                else if (position == relayCallsRow) cell.setTextAndCheck("Force private relay for calls", SerGramConfig.shouldForceCallRelay(), true);
                else if (position == allowScreenshotsRow) cell.setTextAndCheck("Allow screenshots everywhere", SerGramConfig.isAllowScreenshots(), true);
                else if (position == bypassNoForwardsRow) cell.setTextAndCheck("Save & forward protected content", SerGramConfig.shouldBypassNoForwards(), false);
                else if (position == blockAdsRow) cell.setTextAndCheck("Block sponsored ads", SerGramConfig.shouldBlockAds(), true);
                else if (position == filtersEnabledRow) cell.setTextAndCheck("Custom message filters", SerGramConfig.areFiltersEnabled(), true);
                else if (position == confirmCallRow) cell.setTextAndCheck("Confirm before calls", SerGramConfig.shouldConfirmCall(), true);
                else if (position == confirmVoiceRow) cell.setTextAndCheck("Confirm before voice messages", SerGramConfig.shouldConfirmVoice(), true);
                else if (position == confirmStickerRow) cell.setTextAndCheck("Confirm before sending stickers", SerGramConfig.shouldConfirmSticker(), true);
                else if (position == quickTranslateRow) cell.setTextAndCheck("Quick translate button", SerGramConfig.isQuickTranslateEnabled(), true);
                else if (position == hideStoriesRow) cell.setTextAndCheck("Hide Stories bar", SerGramConfig.shouldHideStories(), true);
                else if (position == hidePremiumRow) cell.setTextAndCheck("Hide Premium prompts", SerGramConfig.shouldHidePremiumPromo(), false);
                else if (position == zalgoFilterRow) cell.setTextAndCheck("Clean distorted text", SerGramConfig.isZalgoEnabled(), true);
                else if (position == calculatorRow) cell.setTextAndCheck("Built-in calculator (=2+2)", SerGramConfig.isCalculatorEnabled(), false);
            } else if (type == TYPE_ACTION) {
                TextCell cell = (TextCell) holder.itemView;
                if (position == historyRow) cell.setText("Edit & Deleted History", true);
                else if (position == filtersPageRow) cell.setText("Manage Filters & Language", true);
                else if (position == lockResetRow) cell.setTextAndValue("Re-lock sensitive chats", SerGramConfig.getLockedChatIds().size() + " locked", true);
                else if (position == updateCheckRow) cell.setText("Check for updates", false);
            } else if (type == TYPE_INFO) {
                TextInfoPrivacyCell cell = (TextInfoPrivacyCell) holder.itemView;
                if (position == ghostInfoRow) cell.setText("Reads stay private even after opening a chat. Use Mark chat read inside any chat to send a receipt manually.");
                else if (position == privacyInfoRow) cell.setText("Preserve removed messages with a [Deleted] tag, record edits, remove camera/location tags from photos, mask your phone number, and route calls through relay servers.");
                else if (position == chatInfoRow) cell.setText("Prevent accidental calls or sends, filter promo phrases, hide Stories and Premium prompts, and open quick translations.");
                else if (position == toolsInfoRow) cell.setText("Open any chat menu to lock or unlock it with your device screen lock. Update checks only compare against official SerGram releases.");
            }
        }
    }
}
