package com.sergram;

import android.app.AlertDialog;
import android.content.Context;
import android.text.InputType;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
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

import java.util.ArrayList;
import java.util.List;

/**
 * Only displays controls whose underlying hook actually matched in the compiled Telegram-Android source.
 */
public class SerGramSettingsActivity extends BaseFragment {

    private static final int TYPE_HEADER = 0;
    private static final int TYPE_CHECK = 1;
    private static final int TYPE_INFO = 2;
    private static final int TYPE_ACTION = 3;

    private static final class Row {
        final int type;
        final String key;
        final String title;
        final String value;
        final boolean defaultVal;

        Row(int type, String key, String title, String value, boolean defaultVal) {
            this.type = type;
            this.key = key;
            this.title = title;
            this.value = value;
            this.defaultVal = defaultVal;
        }
    }

    private final List<Row> rows = new ArrayList<>();
    private ListAdapter adapter;

    @Override
    public boolean onFragmentCreate() {
        super.onFragmentCreate();
        buildRows();
        return true;
    }

    private void buildRows() {
        rows.clear();
        rows.add(new Row(TYPE_INFO, null, "Optional privacy overrides (Ghost Mode, Anti-Delete, Sponsored Ad hiding, Protected Content bypass) are OFF by default and may conflict with Telegram usage terms. Only active hooks compiled into this build appear below.", null, false));

        // Ghost Mode
        boolean anyGhost = SerGramBuildFeatures.HAS_HIDE_READ
            || SerGramBuildFeatures.HAS_HIDE_TYPING
            || SerGramBuildFeatures.HAS_HIDE_ONLINE
            || SerGramBuildFeatures.HAS_SEND_HOOK;
        if (anyGhost) {
            rows.add(new Row(TYPE_HEADER, null, "Ghost Mode (Opt-in)", null, false));
            rows.add(new Row(TYPE_CHECK, SerGramConfig.KEY_GHOST_MODE, "Ghost mode", null, false));
            if (SerGramBuildFeatures.HAS_HIDE_READ) {
                rows.add(new Row(TYPE_CHECK, SerGramConfig.KEY_HIDE_READ, "Hide read receipts", null, false));
            }
            if (SerGramBuildFeatures.HAS_HIDE_TYPING) {
                rows.add(new Row(TYPE_CHECK, SerGramConfig.KEY_HIDE_TYPING, "Hide typing status", null, false));
            }
            if (SerGramBuildFeatures.HAS_HIDE_ONLINE) {
                rows.add(new Row(TYPE_CHECK, SerGramConfig.KEY_HIDE_ONLINE, "Stay offline", null, false));
            }
            if (SerGramBuildFeatures.HAS_SEND_HOOK) {
                rows.add(new Row(TYPE_CHECK, SerGramConfig.KEY_SEND_SILENT_GHOST, "Send silently in Ghost mode", null, false));
            }
        }

        // Privacy & Protection
        boolean anyPrivacy = SerGramBuildFeatures.HAS_ANTI_DELETE
            || SerGramBuildFeatures.HAS_TRACK_EDITS
            || SerGramBuildFeatures.HAS_FORWARD_NO_QUOTE
            || SerGramBuildFeatures.HAS_SEND_HOOK
            || SerGramBuildFeatures.HAS_CLEAN_URLS_OPEN
            || SerGramBuildFeatures.HAS_HIDE_PHONE
            || SerGramBuildFeatures.HAS_FORCE_RELAY
            || SerGramBuildFeatures.HAS_ALLOW_SCREENSHOTS
            || SerGramBuildFeatures.HAS_BYPASS_NOFORWARDS
            || SerGramBuildFeatures.HAS_CHAT_LOCK
            || SerGramBuildFeatures.HAS_LOCK_PREVIEW
            || SerGramBuildFeatures.HAS_LOCK_NOTIF;
        if (anyPrivacy) {
            rows.add(new Row(TYPE_HEADER, null, "Privacy & Protection", null, false));
            if (SerGramBuildFeatures.HAS_ANTI_DELETE) {
                rows.add(new Row(TYPE_CHECK, SerGramConfig.KEY_ANTI_DELETE, "Keep deleted messages", null, false));
                if (SerGramBuildFeatures.HAS_MSG_TEXT_HOOK) {
                    rows.add(new Row(TYPE_CHECK, SerGramConfig.KEY_DELETED_BADGE, "Mark deleted messages with [Deleted]", null, false));
                }
            }
            if (SerGramBuildFeatures.HAS_TRACK_EDITS) {
                rows.add(new Row(TYPE_CHECK, SerGramConfig.KEY_TRACK_EDITS, "Save edit history (before & after)", null, false));
            }
            if (SerGramBuildFeatures.HAS_FORWARD_NO_QUOTE) {
                rows.add(new Row(TYPE_CHECK, SerGramConfig.KEY_FORWARD_NO_QUOTE, "Forward without sender name", null, false));
            }
            if (SerGramBuildFeatures.HAS_CLEAN_URLS_OPEN || SerGramBuildFeatures.HAS_SEND_HOOK) {
                rows.add(new Row(TYPE_CHECK, SerGramConfig.KEY_CLEAN_URLS, "Clean tracking links (Clean URLs)", null, true));
            }
            if (SerGramBuildFeatures.HAS_SEND_HOOK) {
                rows.add(new Row(TYPE_CHECK, SerGramConfig.KEY_STRIP_EXIF, "Remove photo details (EXIF) before sending", null, true));
            }
            if (SerGramBuildFeatures.HAS_HIDE_PHONE) {
                rows.add(new Row(TYPE_CHECK, SerGramConfig.KEY_HIDE_PHONE, "Hide phone number in menu drawer", null, false));
            }
            if (SerGramBuildFeatures.HAS_FORCE_RELAY) {
                rows.add(new Row(TYPE_CHECK, SerGramConfig.KEY_FORCE_CALL_RELAY, "Force private relay for calls (hide IP)", null, false));
            }
            if (SerGramBuildFeatures.HAS_ALLOW_SCREENSHOTS) {
                rows.add(new Row(TYPE_CHECK, SerGramConfig.KEY_ALLOW_SCREENSHOTS, "Allow screenshots everywhere", null, false));
            }
            if (SerGramBuildFeatures.HAS_BYPASS_NOFORWARDS) {
                rows.add(new Row(TYPE_CHECK, SerGramConfig.KEY_BYPASS_NO_FORWARDS, "Save & forward protected content", null, false));
            }
            if (SerGramBuildFeatures.HAS_CHAT_LOCK) {
                rows.add(new Row(TYPE_CHECK, SerGramConfig.KEY_AUTO_RELOCK_CHATS, "Auto re-lock chats in background", null, true));
            }
            if (SerGramBuildFeatures.HAS_LOCK_PREVIEW) {
                rows.add(new Row(TYPE_CHECK, SerGramConfig.KEY_HIDE_LOCKED_PREVIEW, "Hide locked chat preview in chat list", null, true));
            }
            if (SerGramBuildFeatures.HAS_LOCK_NOTIF) {
                rows.add(new Row(TYPE_CHECK, SerGramConfig.KEY_HIDE_LOCKED_NOTIF, "Hide locked chat content in notifications", null, true));
            }
        }

        // Verified Action Confirmations
        boolean anyConfirm = SerGramBuildFeatures.HAS_CONFIRM_CALL
            || SerGramBuildFeatures.HAS_CONFIRM_VOICE
            || SerGramBuildFeatures.HAS_CONFIRM_STICKER;
        if (anyConfirm) {
            rows.add(new Row(TYPE_HEADER, null, "Action Confirmations", null, false));
            if (SerGramBuildFeatures.HAS_CONFIRM_CALL) {
                rows.add(new Row(TYPE_CHECK, SerGramConfig.KEY_CONFIRM_CALL, "Confirm before placing calls", null, false));
            }
            if (SerGramBuildFeatures.HAS_CONFIRM_VOICE) {
                rows.add(new Row(TYPE_CHECK, SerGramConfig.KEY_CONFIRM_VOICE, "Confirm before sending voice notes", null, false));
            }
            if (SerGramBuildFeatures.HAS_CONFIRM_STICKER) {
                rows.add(new Row(TYPE_CHECK, SerGramConfig.KEY_CONFIRM_STICKER, "Confirm before sending stickers", null, false));
            }
        }

        // Chat Experience & Tools
        rows.add(new Row(TYPE_HEADER, null, "Chat & Tools", null, false));
        if (SerGramBuildFeatures.HAS_BLOCK_ADS) {
            rows.add(new Row(TYPE_CHECK, SerGramConfig.KEY_BLOCK_SPONSORED, "Hide sponsored ads", null, false));
        }
        if (SerGramBuildFeatures.HAS_MSG_TEXT_HOOK) {
            rows.add(new Row(TYPE_CHECK, SerGramConfig.KEY_FILTERS_ENABLED, "Custom message filters", null, true));
        }
        if (SerGramBuildFeatures.HAS_HIDE_STORIES) {
            rows.add(new Row(TYPE_CHECK, SerGramConfig.KEY_HIDE_STORIES, "Hide Stories bar", null, false));
        }
        if (SerGramBuildFeatures.HAS_CHAT_ACTIONS) {
            rows.add(new Row(TYPE_CHECK, SerGramConfig.KEY_QUICK_TRANSLATE, "Quick translate (draft & incoming)", null, true));
        }
        rows.add(new Row(TYPE_ACTION, "pick_lang", "Translate language", SerGramConfig.getTranslateLangLabel(SerGramConfig.getTranslateLang()), false));
        if (SerGramBuildFeatures.HAS_SEND_HOOK || SerGramBuildFeatures.HAS_MSG_TEXT_HOOK) {
            rows.add(new Row(TYPE_CHECK, SerGramConfig.KEY_ZALGO_FILTER, "Clean distorted text", null, true));
        }
        if (SerGramBuildFeatures.HAS_SEND_HOOK) {
            rows.add(new Row(TYPE_CHECK, SerGramConfig.KEY_CALCULATOR, "Built-in calculator (=2+2)", null, true));
        }

        if (SerGramBuildFeatures.HAS_ANTI_DELETE || SerGramBuildFeatures.HAS_TRACK_EDITS) {
            rows.add(new Row(TYPE_ACTION, "open_history", "Edit & Deleted History", null, false));
        }
        rows.add(new Row(TYPE_ACTION, "open_filters", "Manage Filters & Language", null, false));
        if (SerGramBuildFeatures.HAS_CHAT_LOCK) {
            rows.add(new Row(TYPE_ACTION, "relock_chats", "Re-lock sensitive chats", SerGramConfig.getLockedChatIds().size() + " locked", false));
        }

        // Backup & Updates
        rows.add(new Row(TYPE_HEADER, null, "Backup & Updates", null, false));
        rows.add(new Row(TYPE_ACTION, "export_backup", "Export settings backup (JSON)", null, false));
        rows.add(new Row(TYPE_ACTION, "import_backup", "Restore settings from JSON backup", null, false));
        rows.add(new Row(TYPE_ACTION, "check_updates", "Check for updates", null, false));

        rows.add(new Row(
            TYPE_INFO,
            null,
            "Active hooks in this build: " + SerGramBuildFeatures.PATCHED_COUNT + "/" + SerGramBuildFeatures.TOTAL_COUNT
                + " (Telegram source: " + SerGramBuildFeatures.UPSTREAM_REF + ")",
            null,
            false
        ));
    }

    private void refreshList() {
        buildRows();
        if (adapter != null) {
            adapter.notifyDataSetChanged();
        }
    }

    private void showLanguageDialog(Context context) {
        String active = SerGramConfig.getTranslateLang();
        int current = 0;
        for (int i = 0; i < SerGramConfig.TRANSLATE_LANG_CODES.length; i++) {
            if (SerGramConfig.TRANSLATE_LANG_CODES[i].equalsIgnoreCase(active)) {
                current = i;
                break;
            }
        }
        new AlertDialog.Builder(context)
            .setTitle("Translate language")
            .setSingleChoiceItems(SerGramConfig.TRANSLATE_LANG_LABELS, current, (d, which) -> {
                SerGramConfig.setString(SerGramConfig.KEY_TRANSLATE_LANG, SerGramConfig.TRANSLATE_LANG_CODES[which]);
                refreshList();
                d.dismiss();
            })
            .setNegativeButton("Cancel", null)
            .show();
    }

    private void showExportDialog(Context context) {
        String json = SerGramConfig.exportBackupJson();
        new AlertDialog.Builder(context)
            .setTitle("SerGram Backup (JSON)")
            .setMessage("Copy or share this backup to restore your preferences, filters, language, and locked chats later.")
            .setPositiveButton("Copy JSON", (d, w) -> SerGramConfig.copyToClipboard(context, json))
            .setNeutralButton("Share", (d, w) -> {
                if (getParentActivity() != null) {
                    SerGramConfig.shareText(getParentActivity(), "SerGram Settings Backup", json);
                }
            })
            .setNegativeButton("Close", null)
            .show();
    }

    private void showImportDialog(Context context) {
        LinearLayout box = new LinearLayout(context);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(48, 24, 48, 12);

        EditText input = new EditText(context);
        input.setHint("Paste SerGram JSON backup here...");
        input.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE);
        input.setMinLines(4);
        input.setMaxLines(10);
        box.addView(input);

        new AlertDialog.Builder(context)
            .setTitle("Restore SerGram Backup")
            .setView(box)
            .setPositiveButton("Restore", (d, w) -> {
                String raw = input.getText() != null ? input.getText().toString() : "";
                int count = SerGramConfig.importBackupJson(raw);
                if (count < 0) {
                    Toast.makeText(context, "Invalid backup JSON", Toast.LENGTH_LONG).show();
                } else {
                    refreshList();
                    Toast.makeText(context, "Restored " + count + " setting item(s)", Toast.LENGTH_LONG).show();
                }
            })
            .setNegativeButton("Cancel", null)
            .show();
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
        adapter = new ListAdapter(context);
        listView.setAdapter(adapter);
        listView.setOnItemClickListener((view, position) -> {
            if (position < 0 || position >= rows.size()) {
                return;
            }
            Row r = rows.get(position);
            if (r.type == TYPE_CHECK && r.key != null) {
                boolean next = !SerGramConfig.getBool(r.key, r.defaultVal);
                SerGramConfig.setBool(r.key, next);
                if (view instanceof TextCheckCell) {
                    ((TextCheckCell) view).setChecked(next);
                }
            } else if (r.type == TYPE_ACTION && r.key != null) {
                if ("pick_lang".equals(r.key)) {
                    showLanguageDialog(context);
                } else if ("open_history".equals(r.key)) {
                    presentFragment(new SerGramHistoryActivity());
                } else if ("open_filters".equals(r.key)) {
                    presentFragment(new SerGramFiltersActivity());
                } else if ("relock_chats".equals(r.key)) {
                    SerGramConfig.clearUnlockedSessions();
                    Toast.makeText(context, "Locked chats will ask for unlock again", Toast.LENGTH_SHORT).show();
                } else if ("export_backup".equals(r.key)) {
                    showExportDialog(context);
                } else if ("import_backup".equals(r.key)) {
                    showImportDialog(context);
                } else if ("check_updates".equals(r.key) && getParentActivity() != null) {
                    SerGramConfig.checkForUpdate(getParentActivity());
                }
            }
        });

        frameLayout.addView(listView, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.MATCH_PARENT));
        return fragmentView;
    }

    private class ListAdapter extends RecyclerListView.SelectionAdapter {
        private final Context mContext;

        ListAdapter(Context context) {
            this.mContext = context;
        }

        @Override
        public int getItemCount() {
            return rows.size();
        }

        @Override
        public boolean isEnabled(RecyclerView.ViewHolder holder) {
            int t = holder.getItemViewType();
            return t == TYPE_CHECK || t == TYPE_ACTION;
        }

        @Override
        public int getItemViewType(int position) {
            return rows.get(position).type;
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
            Row r = rows.get(position);
            boolean divider = position + 1 < rows.size() && rows.get(position + 1).type == r.type;
            if (r.type == TYPE_HEADER) {
                ((HeaderCell) holder.itemView).setText(r.title);
            } else if (r.type == TYPE_CHECK) {
                ((TextCheckCell) holder.itemView).setTextAndCheck(r.title, SerGramConfig.getBool(r.key, r.defaultVal), divider);
            } else if (r.type == TYPE_ACTION) {
                TextCell cell = (TextCell) holder.itemView;
                if (r.value != null) {
                    cell.setTextAndValue(r.title, r.value, divider);
                } else {
                    cell.setText(r.title, divider);
                }
            } else {
                ((TextInfoPrivacyCell) holder.itemView).setText(r.title);
            }
        }
    }
}
