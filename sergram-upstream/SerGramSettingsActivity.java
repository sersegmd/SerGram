package com.sergram;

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
import org.telegram.ui.Cells.HeaderCell;
import org.telegram.ui.Cells.TextCheckCell;
import org.telegram.ui.Cells.TextInfoPrivacyCell;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.Components.RecyclerListView;

public class SerGramSettingsActivity extends BaseFragment {

    private static final int TYPE_HEADER = 0;
    private static final int TYPE_CHECK = 1;
    private static final int TYPE_INFO = 2;

    private RecyclerListView listView;
    private ListAdapter adapter;

    private int rowCount;
    private int ghostHeaderRow;
    private int ghostModeRow;
    private int hideReadRow;
    private int hideTypingRow;
    private int hideOnlineRow;
    private int sendSilentRow;
    private int ghostInfoRow;

    private int freedomHeaderRow;
    private int antiDeleteRow;
    private int blockAdsRow;
    private int allowScreenshotsRow;
    private int bypassNoForwardsRow;
    private int freedomInfoRow;

    private int toolsHeaderRow;
    private int zalgoFilterRow;
    private int calculatorRow;
    private int toolsInfoRow;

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

        freedomHeaderRow = rowCount++;
        antiDeleteRow = rowCount++;
        blockAdsRow = rowCount++;
        allowScreenshotsRow = rowCount++;
        bypassNoForwardsRow = rowCount++;
        freedomInfoRow = rowCount++;

        toolsHeaderRow = rowCount++;
        zalgoFilterRow = rowCount++;
        calculatorRow = rowCount++;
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

        listView = new RecyclerListView(context);
        listView.setLayoutManager(new LinearLayoutManager(context, LinearLayoutManager.VERTICAL, false));
        listView.setVerticalScrollBarEnabled(false);
        adapter = new ListAdapter(context);
        listView.setAdapter(adapter);
        listView.setOnItemClickListener((view, position) -> {
            if (position == ghostModeRow) {
                toggle(view, SerGramConfig.KEY_GHOST_MODE, false);
            } else if (position == hideReadRow) {
                toggle(view, SerGramConfig.KEY_HIDE_READ, true);
            } else if (position == hideTypingRow) {
                toggle(view, SerGramConfig.KEY_HIDE_TYPING, true);
            } else if (position == hideOnlineRow) {
                toggle(view, SerGramConfig.KEY_HIDE_ONLINE, true);
            } else if (position == sendSilentRow) {
                toggle(view, SerGramConfig.KEY_SEND_SILENT_GHOST, true);
            } else if (position == antiDeleteRow) {
                toggle(view, SerGramConfig.KEY_ANTI_DELETE, true);
            } else if (position == blockAdsRow) {
                toggle(view, SerGramConfig.KEY_BLOCK_SPONSORED, true);
            } else if (position == allowScreenshotsRow) {
                toggle(view, SerGramConfig.KEY_ALLOW_SCREENSHOTS, true);
            } else if (position == bypassNoForwardsRow) {
                toggle(view, SerGramConfig.KEY_BYPASS_NO_FORWARDS, true);
            } else if (position == zalgoFilterRow) {
                toggle(view, SerGramConfig.KEY_ZALGO_FILTER, true);
            } else if (position == calculatorRow) {
                toggle(view, SerGramConfig.KEY_CALCULATOR, true);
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
            return holder.getItemViewType() == TYPE_CHECK;
        }

        @Override
        public int getItemViewType(int position) {
            if (position == ghostHeaderRow || position == freedomHeaderRow || position == toolsHeaderRow) {
                return TYPE_HEADER;
            }
            if (position == ghostInfoRow || position == freedomInfoRow || position == toolsInfoRow) {
                return TYPE_INFO;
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
                if (position == ghostHeaderRow) {
                    cell.setText("Ghost Mode");
                } else if (position == freedomHeaderRow) {
                    cell.setText("Privacy & Freedom");
                } else if (position == toolsHeaderRow) {
                    cell.setText("Smart Tools");
                }
            } else if (type == TYPE_CHECK) {
                TextCheckCell cell = (TextCheckCell) holder.itemView;
                if (position == ghostModeRow) {
                    cell.setTextAndCheck("Ghost mode", SerGramConfig.isGhostMode(), true);
                } else if (position == hideReadRow) {
                    cell.setTextAndCheck("Hide read receipts", SerGramConfig.getBool(SerGramConfig.KEY_HIDE_READ, true), true);
                } else if (position == hideTypingRow) {
                    cell.setTextAndCheck("Hide typing status", SerGramConfig.getBool(SerGramConfig.KEY_HIDE_TYPING, true), true);
                } else if (position == hideOnlineRow) {
                    cell.setTextAndCheck("Stay offline", SerGramConfig.getBool(SerGramConfig.KEY_HIDE_ONLINE, true), true);
                } else if (position == sendSilentRow) {
                    cell.setTextAndCheck("Send silently in Ghost mode", SerGramConfig.getBool(SerGramConfig.KEY_SEND_SILENT_GHOST, true), false);
                } else if (position == antiDeleteRow) {
                    cell.setTextAndCheck("Keep deleted messages", SerGramConfig.shouldKeepDeleted(), true);
                } else if (position == blockAdsRow) {
                    cell.setTextAndCheck("Block sponsored ads", SerGramConfig.shouldBlockAds(), true);
                } else if (position == allowScreenshotsRow) {
                    cell.setTextAndCheck("Allow screenshots everywhere", SerGramConfig.isAllowScreenshots(), true);
                } else if (position == bypassNoForwardsRow) {
                    cell.setTextAndCheck("Save & forward protected content", SerGramConfig.shouldBypassNoForwards(), false);
                } else if (position == zalgoFilterRow) {
                    cell.setTextAndCheck("Clean distorted text", SerGramConfig.isZalgoEnabled(), true);
                } else if (position == calculatorRow) {
                    cell.setTextAndCheck("Built-in calculator (=2+2)", SerGramConfig.isCalculatorEnabled(), false);
                }
            } else if (type == TYPE_INFO) {
                TextInfoPrivacyCell cell = (TextInfoPrivacyCell) holder.itemView;
                if (position == ghostInfoRow) {
                    cell.setText("When Ghost mode is active, SerGram keeps your reads, typing indicator, and online status private according to the options above.");
                } else if (position == freedomInfoRow) {
                    cell.setText("Preserve messages removed by others, hide sponsored channel posts, take screenshots freely, and save or forward protected media.");
                } else if (position == toolsInfoRow) {
                    cell.setText("Type expressions like =15*4 to calculate automatically before sending, and clean excessive decorative symbols in text.");
                }
            }
        }
    }
}
