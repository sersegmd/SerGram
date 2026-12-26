package com.sergram;

import android.app.AlertDialog;
import android.content.Context;
import android.graphics.Color;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import org.telegram.ui.ActionBar.ActionBar;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Cells.TextCell;
import org.telegram.ui.Cells.TextInfoPrivacyCell;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.Components.RecyclerListView;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class SerGramHistoryActivity extends BaseFragment {

    private static final int MENU_CLEAR = 1001;
    private static final int FILTER_ALL = 0;
    private static final int FILTER_EDITED = 1;
    private static final int FILTER_DELETED = 2;

    private static final int TYPE_ENTRY = 0;
    private static final int TYPE_INFO = 1;

    private List<SerGramConfig.HistoryEntry> allEntries = new ArrayList<>();
    private final List<SerGramConfig.HistoryEntry> visibleEntries = new ArrayList<>();
    private int activeFilter = FILTER_ALL;
    private String searchQuery = "";
    private HistoryAdapter adapter;
    private TextView countView;
    private Button btnAll;
    private Button btnEdited;
    private Button btnDeleted;

    @Override
    public boolean onFragmentCreate() {
        super.onFragmentCreate();
        allEntries = SerGramConfig.getHistoryEntries();
        applyFilter();
        return true;
    }

    private void applyFilter() {
        visibleEntries.clear();
        String q = searchQuery != null ? searchQuery.trim().toLowerCase(Locale.US) : "";
        for (SerGramConfig.HistoryEntry e : allEntries) {
            if (activeFilter == FILTER_EDITED && e.isDeleted()) {
                continue;
            }
            if (activeFilter == FILTER_DELETED && !e.isDeleted()) {
                continue;
            }
            if (!q.isEmpty()) {
                String hay = (e.title + " " + e.body + " " + e.key + " " + e.oldText + " " + e.newText).toLowerCase(Locale.US);
                if (!hay.contains(q)) {
                    continue;
                }
            }
            visibleEntries.add(e);
        }
        if (countView != null) {
            countView.setText(visibleEntries.size() + " / " + allEntries.size() + " entries");
        }
        if (adapter != null) {
            adapter.notifyDataSetChanged();
        }
    }

    private void updateFilterButtons() {
        styleFilterButton(btnAll, activeFilter == FILTER_ALL);
        styleFilterButton(btnEdited, activeFilter == FILTER_EDITED);
        styleFilterButton(btnDeleted, activeFilter == FILTER_DELETED);
    }

    private void styleFilterButton(Button btn, boolean selected) {
        if (btn == null) {
            return;
        }
        if (selected) {
            btn.setBackgroundColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlueButton));
            btn.setTextColor(Color.WHITE);
        } else {
            btn.setBackgroundColor(Theme.getColor(Theme.key_windowBackgroundWhite));
            btn.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText));
        }
    }

    private void showEntryDialog(Context context, SerGramConfig.HistoryEntry entry) {
        String message = entry.isDeleted()
            ? entry.body
            : ("Before:\n" + entry.oldText + (entry.newText.isEmpty() ? "" : "\n\nAfter:\n" + entry.newText));
        AlertDialog.Builder b = new AlertDialog.Builder(context)
            .setTitle(entry.title)
            .setMessage(message)
            .setNegativeButton("Close", null);
        if (!entry.isDeleted() && !entry.oldText.isEmpty()) {
            b.setPositiveButton("Copy old text", (d, w) -> SerGramConfig.copyToClipboard(context, entry.oldText));
            b.setNeutralButton("Translate old", (d, w) -> SerGramConfig.openQuickTranslate(context, entry.oldText));
        } else {
            b.setPositiveButton("Copy", (d, w) -> SerGramConfig.copyToClipboard(context, entry.title + "\n" + entry.body));
        }
        b.show();
    }

    @Override
    public View createView(Context context) {
        actionBar.setBackButtonImage(org.telegram.messenger.R.drawable.ic_ab_back);
        actionBar.setTitle("Edit & Deleted History");
        actionBar.createMenu().addItem(MENU_CLEAR, "Clear");
        actionBar.setActionBarMenuOnItemClick(new ActionBar.ActionBarMenuOnItemClick() {
            @Override
            public void onItemClick(int id) {
                if (id == -1) {
                    finishFragment();
                } else if (id == MENU_CLEAR && getParentActivity() != null) {
                    new AlertDialog.Builder(getParentActivity())
                        .setTitle("Clear saved history?")
                        .setMessage("All recorded edits and deleted message markers will be removed.")
                        .setPositiveButton("Clear", (d, w) -> {
                            SerGramConfig.clearHistory();
                            allEntries = new ArrayList<>();
                            applyFilter();
                        })
                        .setNegativeButton("Cancel", null)
                        .show();
                }
            }
        });

        LinearLayout container = new LinearLayout(context);
        container.setOrientation(LinearLayout.VERTICAL);
        container.setBackgroundColor(Theme.getColor(Theme.key_windowBackgroundGray));
        fragmentView = container;

        EditText searchInput = new EditText(context);
        searchInput.setHint("Search text, chat ID, or message ID...");
        searchInput.setSingleLine(true);
        searchInput.setBackgroundColor(Theme.getColor(Theme.key_windowBackgroundWhite));
        searchInput.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText));
        searchInput.setHintTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteGrayText));
        searchInput.setPadding(36, 28, 36, 28);
        searchInput.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                searchQuery = s != null ? s.toString() : "";
                applyFilter();
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });
        container.addView(searchInput, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));

        LinearLayout filterRow = new LinearLayout(context);
        filterRow.setOrientation(LinearLayout.HORIZONTAL);
        filterRow.setGravity(Gravity.CENTER_VERTICAL);
        filterRow.setPadding(16, 12, 16, 8);

        btnAll = new Button(context);
        btnAll.setText("All");
        btnAll.setAllCaps(false);
        btnAll.setOnClickListener(v -> {
            activeFilter = FILTER_ALL;
            updateFilterButtons();
            applyFilter();
        });
        filterRow.addView(btnAll, LayoutHelper.createLinear(0, 40, 1f, 4, 0, 4, 0));

        btnEdited = new Button(context);
        btnEdited.setText("Edited");
        btnEdited.setAllCaps(false);
        btnEdited.setOnClickListener(v -> {
            activeFilter = FILTER_EDITED;
            updateFilterButtons();
            applyFilter();
        });
        filterRow.addView(btnEdited, LayoutHelper.createLinear(0, 40, 1f, 4, 0, 4, 0));

        btnDeleted = new Button(context);
        btnDeleted.setText("Deleted");
        btnDeleted.setAllCaps(false);
        btnDeleted.setOnClickListener(v -> {
            activeFilter = FILTER_DELETED;
            updateFilterButtons();
            applyFilter();
        });
        filterRow.addView(btnDeleted, LayoutHelper.createLinear(0, 40, 1f, 4, 0, 4, 0));

        updateFilterButtons();
        container.addView(filterRow, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));

        countView = new TextView(context);
        countView.setTextSize(12f);
        countView.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteGrayText));
        countView.setPadding(36, 4, 36, 12);
        countView.setText(visibleEntries.size() + " / " + allEntries.size() + " entries");
        container.addView(countView, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));

        FrameLayout listHost = new FrameLayout(context);
        RecyclerListView listView = new RecyclerListView(context);
        listView.setLayoutManager(new LinearLayoutManager(context, LinearLayoutManager.VERTICAL, false));
        adapter = new HistoryAdapter(context);
        listView.setAdapter(adapter);
        listView.setOnItemClickListener((view, position) -> {
            if (position >= 0 && position < visibleEntries.size()) {
                showEntryDialog(context, visibleEntries.get(position));
            }
        });
        listHost.addView(listView, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.MATCH_PARENT));
        container.addView(listHost, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, 0, 1f));
        return fragmentView;
    }

    private class HistoryAdapter extends RecyclerListView.SelectionAdapter {
        private final Context mContext;

        HistoryAdapter(Context context) {
            this.mContext = context;
        }

        @Override
        public int getItemCount() {
            return visibleEntries.isEmpty() ? 1 : visibleEntries.size();
        }

        @Override
        public boolean isEnabled(RecyclerView.ViewHolder holder) {
            return holder.getItemViewType() == TYPE_ENTRY;
        }

        @Override
        public int getItemViewType(int position) {
            return visibleEntries.isEmpty() ? TYPE_INFO : TYPE_ENTRY;
        }

        @NonNull
        @Override
        public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View view;
            if (viewType == TYPE_INFO) {
                view = new TextInfoPrivacyCell(mContext);
            } else {
                view = new TextCell(mContext);
                view.setBackgroundColor(Theme.getColor(Theme.key_windowBackgroundWhite));
            }
            return new RecyclerListView.Holder(view);
        }

        @Override
        public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
            if (holder.getItemViewType() == TYPE_INFO) {
                TextInfoPrivacyCell cell = (TextInfoPrivacyCell) holder.itemView;
                cell.setText(allEntries.isEmpty()
                    ? "No saved edits or deleted messages yet. History is automatically capped to keep storage light."
                    : "No entries match the current search or filter.");
            } else {
                SerGramConfig.HistoryEntry entry = visibleEntries.get(position);
                TextCell cell = (TextCell) holder.itemView;
                String preview = entry.isDeleted() ? entry.title : (entry.title + "\n" + entry.oldText);
                cell.setTextAndValue(preview, entry.isDeleted() ? "DELETED" : "COPY", position < visibleEntries.size() - 1);
            }
        }
    }
}
