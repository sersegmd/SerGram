package com.sergram;

import android.app.AlertDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.graphics.drawable.GradientDrawable;
import android.text.InputType;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.ui.ActionBar.ActionBar;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.LayoutHelper;

import java.util.List;

/**
 * Local Custom Emoji Library screen for SerGram.
 * Supports browsing harvested/added Custom Emoji documents, adding new entries by document_id,
 * copying tg://emoji?id=... links, removing items, or picking one directly for Profile Customization.
 */
public class SerGramCustomEmojiActivity extends BaseFragment {

    public interface OnEmojiSelectedListener {
        void onSelected(SerGramCustomEmoji.EmojiEntry entry);
    }

    private final OnEmojiSelectedListener selectListener;
    private LinearLayout listContainer;

    public SerGramCustomEmojiActivity() {
        this(null);
    }

    public SerGramCustomEmojiActivity(OnEmojiSelectedListener listener) {
        this.selectListener = listener;
    }

    @Override
    public View createView(Context context) {
        boolean dark = Theme.isCurrentThemeDark();
        int bg = dark ? 0xFF0E141B : 0xFFF2F4F8;
        int card = dark ? 0xFF17212B : 0xFFFFFFFF;
        int text = dark ? 0xFFFFFFFF : 0xFF14181F;
        int sub = dark ? 0xFF8FA1B3 : 0xFF6B7280;
        int accent = 0xFF5EA8FF;

        actionBar.setBackButtonImage(android.R.drawable.ic_menu_revert);
        actionBar.setTitle(selectListener != null ? "Pick Custom Emoji" : "Custom Emoji Library");
        actionBar.setBackgroundColor(card);
        actionBar.setTitleColor(text);
        actionBar.setItemsColor(text, false);
        actionBar.setActionBarMenuOnItemClick(new ActionBar.ActionBarMenuOnItemClick() {
            @Override
            public void onItemClick(int id) {
                if (id == -1) {
                    finishFragment();
                }
            }
        });

        FrameLayout root = new FrameLayout(context);
        root.setBackgroundColor(bg);

        ScrollView scroll = new ScrollView(context);
        LinearLayout col = new LinearLayout(context);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(dp(14), dp(12), dp(14), dp(28));

        // Status & compatibility notice card
        LinearLayout infoCard = makeCard(context, card);
        TextView infoTitle = new TextView(context);
        infoTitle.setText(SerGramConfig.shouldLocalCustomEmoji() ? "Local Custom Emoji: ON" : "Local Custom Emoji: OFF");
        infoTitle.setTextColor(accent);
        infoTitle.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 15);
        infoTitle.setTypeface(AndroidUtilities.bold());
        infoCard.addView(infoTitle);

        TextView infoSub = new TextView(context);
        infoSub.setText(SerGramCustomEmoji.getCompatibilityNote());
        infoSub.setTextColor(sub);
        infoSub.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 13);
        infoSub.setPadding(0, dp(4), 0, dp(8));
        infoCard.addView(infoSub);

        LinearLayout btnRow = new LinearLayout(context);
        btnRow.setOrientation(LinearLayout.HORIZONTAL);
        TextView toggleBtn = makePillButton(context, SerGramConfig.shouldLocalCustomEmoji() ? "Disable" : "Enable", accent, 0xFFFFFFFF);
        toggleBtn.setOnClickListener(v -> {
            boolean next = !SerGramConfig.shouldLocalCustomEmoji();
            SerGramConfig.setBool(SerGramConfig.KEY_LOCAL_CUSTOM_EMOJI, next);
            infoTitle.setText(next ? "Local Custom Emoji: ON" : "Local Custom Emoji: OFF");
            toggleBtn.setText(next ? "Disable" : "Enable");
        });
        btnRow.addView(toggleBtn, LayoutHelper.createLinear(0, 38, 1f, 0, 0, 6, 0));

        TextView addBtn = makePillButton(context, "+ Add ID", dark ? 0xFF233242 : 0xFFE6EEF8, text);
        addBtn.setOnClickListener(v -> showAddDialog(context));
        btnRow.addView(addBtn, LayoutHelper.createLinear(0, 38, 1f, 6, 0, 0, 0));
        infoCard.addView(btnRow);
        col.addView(infoCard, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 0, 0, 12));

        if (selectListener != null) {
            TextView noneBtn = makePillButton(context, "Clear Emoji Selection", dark ? 0xFF2B2022 : 0xFFFCE8EA, 0xFFFF6B6B);
            noneBtn.setOnClickListener(v -> {
                selectListener.onSelected(null);
                finishFragment();
            });
            col.addView(noneBtn, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, 42, 0, 0, 0, 12));
        }

        listContainer = new LinearLayout(context);
        listContainer.setOrientation(LinearLayout.VERTICAL);
        col.addView(listContainer, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));

        scroll.addView(col);
        root.addView(scroll, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.MATCH_PARENT));

        fragmentView = root;
        reloadList(context, card, text, sub, accent);
        return fragmentView;
    }

    private void reloadList(Context context, int cardColor, int textColor, int subColor, int accentColor) {
        if (listContainer == null) return;
        listContainer.removeAllViews();
        List<SerGramCustomEmoji.EmojiEntry> entries = SerGramCustomEmoji.getAll();
        if (entries.isEmpty()) {
            LinearLayout empty = makeCard(context, cardColor);
            TextView tv = new TextView(context);
            tv.setText("No saved Custom Emoji yet.\n\nCustom Emoji from messages you view are added automatically, or tap \"+ Add ID\" to save any document_id with its Unicode fallback.");
            tv.setTextColor(subColor);
            tv.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 13.5f);
            tv.setGravity(Gravity.CENTER);
            empty.addView(tv);
            listContainer.addView(empty, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));
            return;
        }

        for (SerGramCustomEmoji.EmojiEntry e : entries) {
            LinearLayout row = makeCard(context, cardColor);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);

            TextView glyph = new TextView(context);
            glyph.setText(e.alt);
            glyph.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 26);
            glyph.setGravity(Gravity.CENTER);
            row.addView(glyph, LayoutHelper.createLinear(44, 44, 0, 0, 10, 0));

            LinearLayout meta = new LinearLayout(context);
            meta.setOrientation(LinearLayout.VERTICAL);
            TextView title = new TextView(context);
            title.setText((!TextUtils.isEmpty(e.setTitle) ? e.setTitle : "Custom Emoji") + (e.animated ? " · Animated" : ""));
            title.setTextColor(textColor);
            title.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 15);
            title.setTypeface(AndroidUtilities.bold());
            meta.addView(title);

            TextView detail = new TextView(context);
            detail.setText("ID: " + e.documentId + "  ·  " + e.toEmojiLink());
            detail.setTextColor(subColor);
            detail.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 12);
            detail.setSingleLine(true);
            detail.setEllipsize(TextUtils.TruncateAt.END);
            meta.addView(detail);
            row.addView(meta, LayoutHelper.createLinear(0, LayoutHelper.WRAP_CONTENT, 1f));

            TextView act = new TextView(context);
            act.setText(selectListener != null ? "Select" : "Copy");
            act.setTextColor(accentColor);
            act.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 13);
            act.setPadding(dp(10), dp(6), dp(6), dp(6));
            row.addView(act);

            row.setOnClickListener(v -> {
                if (selectListener != null) {
                    selectListener.onSelected(e);
                    finishFragment();
                    return;
                }
                ClipboardManager cm = (ClipboardManager) context.getSystemService(Context.CLIPBOARD_SERVICE);
                if (cm != null) {
                    cm.setPrimaryClip(ClipData.newPlainText("Custom Emoji Link", e.toEmojiLink()));
                    Toast.makeText(context, "Copied: " + e.toEmojiLink(), Toast.LENGTH_SHORT).show();
                }
            });
            row.setOnLongClickListener(v -> {
                new AlertDialog.Builder(context)
                        .setTitle("Remove Custom Emoji?")
                        .setMessage(e.alt + " (ID " + e.documentId + ")")
                        .setPositiveButton("Remove", (d, w) -> {
                            SerGramCustomEmoji.remove(e.documentId);
                            reloadList(context, cardColor, textColor, subColor, accentColor);
                        })
                        .setNegativeButton("Cancel", null)
                        .show();
                return true;
            });

            listContainer.addView(row, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 0, 0, 8));
        }

        if (selectListener == null) {
            TextView clearAll = makePillButton(context, "Clear All Saved (" + entries.size() + ")", 0x33FF5252, 0xFFFF6B6B);
            clearAll.setOnClickListener(v -> new AlertDialog.Builder(context)
                    .setTitle("Clear Custom Emoji Library?")
                    .setMessage("This removes local saved references only. Telegram messages are not affected.")
                    .setPositiveButton("Clear", (d, w) -> {
                        SerGramCustomEmoji.clearAll();
                        reloadList(context, cardColor, textColor, subColor, accentColor);
                    })
                    .setNegativeButton("Cancel", null)
                    .show());
            listContainer.addView(clearAll, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, 42, 0, 8, 0, 0));
        }
    }

    private void showAddDialog(Context context) {
        LinearLayout form = new LinearLayout(context);
        form.setOrientation(LinearLayout.VERTICAL);
        form.setPadding(dp(20), dp(10), dp(20), dp(4));

        EditText idInput = new EditText(context);
        idInput.setHint("Document ID (e.g. 5368324170671202286)");
        idInput.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_SIGNED);
        form.addView(idInput);

        EditText altInput = new EditText(context);
        altInput.setHint("Unicode fallback emoji (e.g. 🔥)");
        form.addView(altInput);

        EditText setInput = new EditText(context);
        setInput.setHint("Pack label (optional)");
        form.addView(setInput);

        new AlertDialog.Builder(context)
                .setTitle("Add Local Custom Emoji")
                .setView(form)
                .setPositiveButton("Save", (d, w) -> {
                    long id;
                    try {
                        id = Long.parseLong(idInput.getText().toString().trim());
                    } catch (Throwable ignored) {
                        Toast.makeText(context, "Enter a valid numeric document_id", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    String alt = altInput.getText().toString().trim();
                    if (alt.isEmpty()) alt = "⭐";
                    String setTitle = setInput.getText().toString().trim();
                    SerGramCustomEmoji.saveOrUpdate(id, alt, setTitle, "", false);
                    boolean dark = Theme.isCurrentThemeDark();
                    reloadList(context, dark ? 0xFF17212B : 0xFFFFFFFF, dark ? 0xFFFFFFFF : 0xFF14181F, dark ? 0xFF8FA1B3 : 0xFF6B7280, 0xFF5EA8FF);
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private LinearLayout makeCard(Context context, int bgColor) {
        LinearLayout box = new LinearLayout(context);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(14), dp(12), dp(14), dp(12));
        GradientDrawable gd = new GradientDrawable();
        gd.setColor(bgColor);
        gd.setCornerRadius(dp(16));
        box.setBackground(gd);
        return box;
    }

    private TextView makePillButton(Context context, String label, int bgColor, int fgColor) {
        TextView tv = new TextView(context);
        tv.setText(label);
        tv.setTextColor(fgColor);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 13.5f);
        tv.setTypeface(AndroidUtilities.bold());
        tv.setGravity(Gravity.CENTER);
        GradientDrawable gd = new GradientDrawable();
        gd.setColor(bgColor);
        gd.setCornerRadius(dp(12));
        tv.setBackground(gd);
        return tv;
    }

    private static int dp(float v) {
        return AndroidUtilities.dp(v);
    }
}
