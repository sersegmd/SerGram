package com.sergram;

import android.app.AlertDialog;
import android.content.Context;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import org.telegram.ui.ActionBar.ActionBar;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Cells.HeaderCell;
import org.telegram.ui.Cells.TextCell;
import org.telegram.ui.Cells.TextInfoPrivacyCell;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.Components.RecyclerListView;

import java.util.ArrayList;
import java.util.List;

public class SerGramFiltersActivity extends BaseFragment {

    private static final int MENU_ADD = 1002;
    private static final int TYPE_HEADER = 0;
    private static final int TYPE_ITEM = 1;
    private static final int TYPE_INFO = 2;

    private List<String> filters = new ArrayList<>();
    private FiltersAdapter adapter;

    @Override
    public boolean onFragmentCreate() {
        super.onFragmentCreate();
        filters = SerGramConfig.getFilterLines();
        return true;
    }

    @Override
    public View createView(Context context) {
        actionBar.setBackButtonImage(org.telegram.messenger.R.drawable.ic_ab_back);
        actionBar.setTitle("Filters & Language");
        actionBar.createMenu().addItem(MENU_ADD, "+ Add");
        actionBar.setActionBarMenuOnItemClick(new ActionBar.ActionBarMenuOnItemClick() {
            @Override
            public void onItemClick(int id) {
                if (id == -1) {
                    finishFragment();
                } else if (id == MENU_ADD) {
                    showAddDialog(context);
                }
            }
        });

        FrameLayout frameLayout = new FrameLayout(context);
        frameLayout.setBackgroundColor(Theme.getColor(Theme.key_windowBackgroundGray));
        fragmentView = frameLayout;

        RecyclerListView listView = new RecyclerListView(context);
        listView.setLayoutManager(new LinearLayoutManager(context, LinearLayoutManager.VERTICAL, false));
        adapter = new FiltersAdapter(context);
        listView.setAdapter(adapter);
        listView.setOnItemClickListener((view, position) -> {
            if (position == 1) {
                showLanguageDialog(context);
            } else if (position >= 3 && position < 3 + filters.size()) {
                int idx = position - 3;
                new AlertDialog.Builder(context)
                    .setTitle("Remove filter?")
                    .setMessage(filters.get(idx))
                    .setPositiveButton("Remove", (d, w) -> {
                        filters.remove(idx);
                        SerGramConfig.saveFilterLines(filters);
                        adapter.notifyDataSetChanged();
                    })
                    .setNegativeButton("Cancel", null)
                    .show();
            }
        });

        frameLayout.addView(listView, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.MATCH_PARENT));
        return fragmentView;
    }

    private void showAddDialog(Context context) {
        LinearLayout box = new LinearLayout(context);
        box.setOrientation(LinearLayout.VERTICAL);
        int pad = 48;
        box.setPadding(pad, 24, pad, 12);

        EditText phraseInput = new EditText(context);
        phraseInput.setHint("Word or phrase (e.g. #sponsored)");
        box.addView(phraseInput);

        final String[] modes = {"HIDE", "BLUR", "REMOVE"};
        final int[] chosen = {0};

        new AlertDialog.Builder(context)
            .setTitle("New message filter")
            .setView(box)
            .setSingleChoiceItems(new String[]{"Hide whole message", "Blur matching text", "Remove matching words"}, 0, (d, which) -> chosen[0] = which)
            .setPositiveButton("Save", (d, w) -> {
                String phrase = phraseInput.getText().toString().trim();
                if (!phrase.isEmpty()) {
                    filters.add(phrase + "|" + modes[chosen[0]]);
                    SerGramConfig.saveFilterLines(filters);
                    adapter.notifyDataSetChanged();
                }
            })
            .setNegativeButton("Cancel", null)
            .show();
    }

    private void showLanguageDialog(Context context) {
        final String[] codes = {"ar", "en", "fr", "es", "tr", "ru", "uk"};
        final String[] labels = {"Arabic (ar)", "English (en)", "French (fr)", "Spanish (es)", "Turkish (tr)", "Russian (ru)", "Ukrainian (uk)"};
        int current = 0;
        String active = SerGramConfig.getTranslateLang();
        for (int i = 0; i < codes.length; i++) {
            if (codes[i].equals(active)) {
                current = i;
                break;
            }
        }
        new AlertDialog.Builder(context)
            .setTitle("Quick translate language")
            .setSingleChoiceItems(labels, current, (d, which) -> {
                SerGramConfig.setString(SerGramConfig.KEY_TRANSLATE_LANG, codes[which]);
                adapter.notifyDataSetChanged();
                d.dismiss();
            })
            .setNegativeButton("Cancel", null)
            .show();
    }

    private class FiltersAdapter extends RecyclerListView.SelectionAdapter {
        private final Context mContext;

        FiltersAdapter(Context context) {
            this.mContext = context;
        }

        @Override
        public int getItemCount() {
            return 4 + filters.size();
        }

        @Override
        public boolean isEnabled(RecyclerView.ViewHolder holder) {
            return holder.getItemViewType() == TYPE_ITEM;
        }

        @Override
        public int getItemViewType(int position) {
            if (position == 0 || position == 2) {
                return TYPE_HEADER;
            }
            if (position == 3 + filters.size()) {
                return TYPE_INFO;
            }
            return TYPE_ITEM;
        }

        @NonNull
        @Override
        public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View view;
            if (viewType == TYPE_HEADER) {
                view = new HeaderCell(mContext);
                view.setBackgroundColor(Theme.getColor(Theme.key_windowBackgroundWhite));
            } else if (viewType == TYPE_ITEM) {
                view = new TextCell(mContext);
                view.setBackgroundColor(Theme.getColor(Theme.key_windowBackgroundWhite));
            } else {
                view = new TextInfoPrivacyCell(mContext);
            }
            return new RecyclerListView.Holder(view);
        }

        @Override
        public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
            if (position == 0) {
                ((HeaderCell) holder.itemView).setText("Translation");
            } else if (position == 1) {
                ((TextCell) holder.itemView).setTextAndValue("Target language", SerGramConfig.getTranslateLang().toUpperCase(), false);
            } else if (position == 2) {
                ((HeaderCell) holder.itemView).setText("Active Message Filters");
            } else if (position == 3 + filters.size()) {
                ((TextInfoPrivacyCell) holder.itemView).setText("Tap + Add to filter out words or promos automatically. Tap any filter to remove it.");
            } else {
                int idx = position - 3;
                String line = filters.get(idx);
                String[] parts = line.split("\\|", 2);
                String phrase = parts[0];
                String mode = parts.length > 1 ? parts[1] : "HIDE";
                ((TextCell) holder.itemView).setTextAndValue(phrase, mode, idx < filters.size() - 1);
            }
        }
    }
}
