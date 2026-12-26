package com.sergram;

import android.app.AlertDialog;
import android.content.Context;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;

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

public class SerGramHistoryActivity extends BaseFragment {

    private static final int MENU_CLEAR = 1001;
    private static final int TYPE_ENTRY = 0;
    private static final int TYPE_INFO = 1;

    private List<String> entries = new ArrayList<>();
    private HistoryAdapter adapter;

    @Override
    public boolean onFragmentCreate() {
        super.onFragmentCreate();
        entries = SerGramConfig.getAllHistoryEntries();
        return true;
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
                            entries = new ArrayList<>();
                            if (adapter != null) {
                                adapter.notifyDataSetChanged();
                            }
                        })
                        .setNegativeButton("Cancel", null)
                        .show();
                }
            }
        });

        FrameLayout frameLayout = new FrameLayout(context);
        frameLayout.setBackgroundColor(Theme.getColor(Theme.key_windowBackgroundGray));
        fragmentView = frameLayout;

        RecyclerListView listView = new RecyclerListView(context);
        listView.setLayoutManager(new LinearLayoutManager(context, LinearLayoutManager.VERTICAL, false));
        adapter = new HistoryAdapter(context);
        listView.setAdapter(adapter);
        listView.setOnItemClickListener((view, position) -> {
            if (position >= 0 && position < entries.size()) {
                SerGramConfig.copyToClipboard(context, entries.get(position));
            }
        });

        frameLayout.addView(listView, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.MATCH_PARENT));
        return fragmentView;
    }

    private class HistoryAdapter extends RecyclerListView.SelectionAdapter {
        private final Context mContext;

        HistoryAdapter(Context context) {
            this.mContext = context;
        }

        @Override
        public int getItemCount() {
            return entries.isEmpty() ? 1 : entries.size();
        }

        @Override
        public boolean isEnabled(RecyclerView.ViewHolder holder) {
            return holder.getItemViewType() == TYPE_ENTRY;
        }

        @Override
        public int getItemViewType(int position) {
            return entries.isEmpty() ? TYPE_INFO : TYPE_ENTRY;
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
                cell.setText("No saved edits or deleted messages yet. When someone edits or deletes a message, it appears here automatically.");
            } else {
                TextCell cell = (TextCell) holder.itemView;
                cell.setText(entries.get(position), position < entries.size() - 1);
            }
        }
    }
}
