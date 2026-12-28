package com.sergram;

import android.app.AlertDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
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
import org.telegram.messenger.UserConfig;
import org.telegram.messenger.UserObject;
import org.telegram.tgnet.TLRPC;
import org.telegram.ui.ActionBar.ActionBar;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.LayoutHelper;

/**
 * Unified Profile Customization Editor for SerGram.
 * Features a live profile preview card, Personal Local vs SerGram Shared mode toggle,
 * preset & custom hex color/gradient pickers, gradient angle selector, Custom Emoji picker
 * (integrated with SerGramCustomEmojiActivity), decorative badge editor, card style selector,
 * and versioned sgp1: share/import support.
 */
public class SerGramProfileEditorActivity extends BaseFragment {

    private long accountId;
    private long targetUserId;
    private String targetDisplayName = "My Profile";
    private SerGramProfileCustomization.ProfileStyle draft;

    private FrameLayout previewCard;
    private TextView previewName;
    private TextView previewBadge;
    private TextView previewModeTag;
    private TextView previewSub;
    private TextView modeBtn;
    private TextView angleBtn;
    private TextView cardStyleBtn;
    private TextView emojiBtn;
    private TextView badgeBtn;
    private TextView localNameBtn;
    private TextView localBioBtn;

    public SerGramProfileEditorActivity() {
        this(0L);
    }

    public SerGramProfileEditorActivity(long userId) {
        this.targetUserId = userId;
    }

    @Override
    public View createView(Context context) {
        accountId = UserConfig.getInstance(currentAccount).getClientUserId();
        if (targetUserId == 0L) {
            targetUserId = accountId;
        }
        TLRPC.User u = getMessagesController().getUser(targetUserId);
        if (u != null) {
            String name = UserObject.getUserName(u);
            if (!TextUtils.isEmpty(name)) targetDisplayName = name;
        }
        SerGramProfileCustomization.ProfileStyle existing = SerGramProfileCustomization.getEffectiveStyle(accountId, targetUserId);
        draft = existing != null ? existing.copy() : new SerGramProfileCustomization.ProfileStyle();

        boolean dark = Theme.isCurrentThemeDark();
        int bg = dark ? 0xFF0E141B : 0xFFF2F4F8;
        int card = dark ? 0xFF17212B : 0xFFFFFFFF;
        int text = dark ? 0xFFFFFFFF : 0xFF14181F;
        int sub = dark ? 0xFF8FA1B3 : 0xFF6B7280;

        actionBar.setBackButtonImage(android.R.drawable.ic_menu_revert);
        actionBar.setTitle("Profile Customization");
        actionBar.setBackgroundColor(card);
        actionBar.setTitleColor(text);
        actionBar.setItemsColor(text, false);
        actionBar.setActionBarMenuOnItemClick(new ActionBar.ActionBarMenuOnItemClick() {
            @Override
            public void onItemClick(int id) {
                if (id == -1) finishFragment();
            }
        });

        FrameLayout root = new FrameLayout(context);
        root.setBackgroundColor(bg);

        ScrollView scroll = new ScrollView(context);
        LinearLayout col = new LinearLayout(context);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(dp(14), dp(12), dp(14), dp(32));

        // 1) Live preview banner
        previewCard = new FrameLayout(context);
        previewCard.setPadding(dp(18), dp(22), dp(18), dp(22));
        LinearLayout pInner = new LinearLayout(context);
        pInner.setOrientation(LinearLayout.VERTICAL);
        pInner.setGravity(Gravity.CENTER_HORIZONTAL);

        TextView avatarCircle = new TextView(context);
        String initial = targetDisplayName.isEmpty() ? "S" : targetDisplayName.substring(0, 1).toUpperCase();
        avatarCircle.setText(initial);
        avatarCircle.setTextColor(0xFFFFFFFF);
        avatarCircle.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 28);
        avatarCircle.setTypeface(AndroidUtilities.bold());
        avatarCircle.setGravity(Gravity.CENTER);
        GradientDrawable avBg = new GradientDrawable();
        avBg.setShape(GradientDrawable.OVAL);
        avBg.setColor(0x33FFFFFF);
        avBg.setStroke(dp(2), 0x88FFFFFF);
        avatarCircle.setBackground(avBg);
        pInner.addView(avatarCircle, LayoutHelper.createLinear(68, 68, Gravity.CENTER_HORIZONTAL, 0, 0, 0, 10));

        previewName = new TextView(context);
        previewName.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 20);
        previewName.setTypeface(AndroidUtilities.bold());
        previewName.setGravity(Gravity.CENTER);
        pInner.addView(previewName, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));

        previewBadge = new TextView(context);
        previewBadge.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 12);
        previewBadge.setTypeface(AndroidUtilities.bold());
        previewBadge.setPadding(dp(10), dp(4), dp(10), dp(4));
        pInner.addView(previewBadge, LayoutHelper.createLinear(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT, Gravity.CENTER_HORIZONTAL, 0, 6, 0, 4));

        previewModeTag = new TextView(context);
        previewModeTag.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 11.5f);
        previewModeTag.setTextColor(0xCCFFFFFF);
        previewModeTag.setGravity(Gravity.CENTER);
        pInner.addView(previewModeTag, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 2, 0, 0));

        previewSub = new TextView(context);
        previewSub.setText("Preview only — does not alter real account Premium status");
        previewSub.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 11);
        previewSub.setTextColor(0x99FFFFFF);
        previewSub.setGravity(Gravity.CENTER);
        pInner.addView(previewSub, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 4, 0, 0));

        previewCard.addView(pInner, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));
        col.addView(previewCard, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 0, 0, 14));

        // 2) Mode & Preset Themes
        LinearLayout presetCard = makeCard(context, card);
        presetCard.addView(makeSectionTitle(context, "Mode & Color Themes", text));

        modeBtn = makeRowButton(context, "", sub, text, dark);
        modeBtn.setOnClickListener(v -> {
            draft.sharedMode = !draft.sharedMode;
            refreshPreview();
        });
        presetCard.addView(modeBtn, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 6, 0, 10));

        LinearLayout swatches1 = new LinearLayout(context);
        swatches1.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout swatches2 = new LinearLayout(context);
        swatches2.setOrientation(LinearLayout.HORIZONTAL);
        for (int i = 0; i < SerGramProfileCustomization.PRESETS.length; i++) {
            final SerGramProfileCustomization.ThemePreset p = SerGramProfileCustomization.PRESETS[i];
            View sw = new View(context);
            GradientDrawable gd = new GradientDrawable(GradientDrawable.Orientation.TL_BR, new int[]{p.bgStart, p.bgEnd});
            gd.setCornerRadius(dp(10));
            gd.setStroke(dp(2), p.accent);
            sw.setBackground(gd);
            sw.setOnClickListener(v -> {
                draft.accentColor = p.accent;
                draft.bgStartColor = p.bgStart;
                draft.bgEndColor = p.bgEnd;
                draft.nameColor = p.nameColor;
                draft.badgeColor = p.badgeColor;
                refreshPreview();
            });
            LinearLayout row = (i < 4) ? swatches1 : swatches2;
            row.addView(sw, LayoutHelper.createLinear(0, 40, 1f, 3, 3, 3, 3));
        }
        presetCard.addView(swatches1, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));
        presetCard.addView(swatches2, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 0, 0, 8));

        TextView hexBtn = makeRowButton(context, "Custom Hex Colors (Accent / Gradient / Name)", sub, text, dark);
        hexBtn.setOnClickListener(v -> showCustomColorsDialog(context));
        presetCard.addView(hexBtn, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 2, 0, 0));

        col.addView(presetCard, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 0, 0, 12));

        // 3) Gradient, Layout, Emoji & Badge
        LinearLayout detailCard = makeCard(context, card);
        detailCard.addView(makeSectionTitle(context, "Style, Emoji & Badge", text));

        angleBtn = makeRowButton(context, "", sub, text, dark);
        angleBtn.setOnClickListener(v -> {
            int[] angles = {0, 45, 90, 135, 180};
            String[] labels = {"0° Horizontal", "45° Diagonal ↗", "90° Vertical", "135° Diagonal ↘", "180° Reverse"};
            new AlertDialog.Builder(context)
                    .setTitle("Gradient Angle")
                    .setItems(labels, (d, idx) -> {
                        draft.gradientAngle = angles[idx];
                        refreshPreview();
                    }).show();
        });
        detailCard.addView(angleBtn, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 6, 0, 4));

        cardStyleBtn = makeRowButton(context, "", sub, text, dark);
        cardStyleBtn.setOnClickListener(v -> {
            String[] labels = {"Standard", "Compact", "Expressive Banner"};
            new AlertDialog.Builder(context)
                    .setTitle("Profile Card Style")
                    .setItems(labels, (d, idx) -> {
                        draft.cardStyle = idx;
                        refreshPreview();
                    }).show();
        });
        detailCard.addView(cardStyleBtn, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 2, 0, 4));

        emojiBtn = makeRowButton(context, "", sub, text, dark);
        emojiBtn.setOnClickListener(v -> presentFragment(new SerGramCustomEmojiActivity(entry -> {
            if (entry == null) {
                draft.customEmojiId = 0L;
                draft.customEmojiAlt = "";
            } else {
                draft.customEmojiId = entry.documentId;
                draft.customEmojiAlt = entry.alt;
            }
            refreshPreview();
        })));
        detailCard.addView(emojiBtn, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 2, 0, 4));

        badgeBtn = makeRowButton(context, "", sub, text, dark);
        badgeBtn.setOnClickListener(v -> showBadgeDialog(context));
        detailCard.addView(badgeBtn, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 2, 0, 4));

        localNameBtn = makeRowButton(context, "", sub, text, dark);
        localNameBtn.setOnClickListener(v -> showLocalNameDialog(context));
        detailCard.addView(localNameBtn, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 2, 0, 4));

        localBioBtn = makeRowButton(context, "", sub, text, dark);
        localBioBtn.setOnClickListener(v -> showLocalBioDialog(context));
        detailCard.addView(localBioBtn, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 2, 0, 0));

        col.addView(detailCard, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 0, 0, 12));

        // 4) Actions: Save, Copy sgp1:, Import sgp1:, Export/Import JSON v1, Reset
        TextView saveBtn = makePillButton(context, "Save Customization", 0xFF5EA8FF, 0xFFFFFFFF);
        saveBtn.setOnClickListener(v -> {
            SerGramProfileCustomization.saveLocalStyle(accountId, targetUserId, draft);
            Toast.makeText(context, draft.sharedMode ? "Saved (SerGram Shared — copy sgp1: tag)" : "Saved (Local Only)", Toast.LENGTH_SHORT).show();
        });
        col.addView(saveBtn, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, 46, 0, 0, 0, 8));

        LinearLayout shareRow = new LinearLayout(context);
        shareRow.setOrientation(LinearLayout.HORIZONTAL);
        TextView copyBtn = makePillButton(context, "Copy sgp1:", dark ? 0xFF233242 : 0xFFE6EEF8, text);
        copyBtn.setOnClickListener(v -> {
            String code = SerGramProfileCustomization.encodeShareCode(draft);
            ClipboardManager cm = (ClipboardManager) context.getSystemService(Context.CLIPBOARD_SERVICE);
            if (cm != null && !code.isEmpty()) {
                cm.setPrimaryClip(ClipData.newPlainText("SerGram Profile Style", code));
                Toast.makeText(context, "Copied sgp1: code! Paste in bio or share with SerGram users.", Toast.LENGTH_LONG).show();
            }
        });
        shareRow.addView(copyBtn, LayoutHelper.createLinear(0, 42, 1f, 0, 0, 5, 0));

        TextView importBtn = makePillButton(context, "Import sgp1:", dark ? 0xFF233242 : 0xFFE6EEF8, text);
        importBtn.setOnClickListener(v -> showImportDialog(context));
        shareRow.addView(importBtn, LayoutHelper.createLinear(0, 42, 1f, 5, 0, 0, 0));
        col.addView(shareRow, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 0, 0, 8));

        LinearLayout jsonRow = new LinearLayout(context);
        jsonRow.setOrientation(LinearLayout.HORIZONTAL);
        TextView expJsonBtn = makePillButton(context, "Export JSON (v1)", dark ? 0xFF233242 : 0xFFE6EEF8, text);
        expJsonBtn.setOnClickListener(v -> {
            String json = SerGramProfileCustomization.exportProfileEnvelopeJson(accountId);
            ClipboardManager cm = (ClipboardManager) context.getSystemService(Context.CLIPBOARD_SERVICE);
            if (cm != null && !json.isEmpty()) {
                cm.setPrimaryClip(ClipData.newPlainText("SerGram Profile Backup", json));
                Toast.makeText(context, "Copied sergram-profile v1 JSON", Toast.LENGTH_SHORT).show();
            } else {
                Toast.makeText(context, "No saved local profiles to export", Toast.LENGTH_SHORT).show();
            }
        });
        jsonRow.addView(expJsonBtn, LayoutHelper.createLinear(0, 42, 1f, 0, 0, 5, 0));

        TextView impJsonBtn = makePillButton(context, "Import JSON (v1)", dark ? 0xFF233242 : 0xFFE6EEF8, text);
        impJsonBtn.setOnClickListener(v -> showImportJsonDialog(context));
        jsonRow.addView(impJsonBtn, LayoutHelper.createLinear(0, 42, 1f, 5, 0, 0, 0));
        col.addView(jsonRow, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 0, 0, 8));

        TextView resetBtn = makePillButton(context, "Reset to Default Profile", 0x33FF5252, 0xFFFF6B6B);
        resetBtn.setOnClickListener(v -> {
            SerGramProfileCustomization.clearLocalStyle(accountId, targetUserId);
            draft = new SerGramProfileCustomization.ProfileStyle();
            refreshPreview();
            Toast.makeText(context, "Reset to default", Toast.LENGTH_SHORT).show();
        });
        col.addView(resetBtn, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, 42));

        scroll.addView(col);
        root.addView(scroll, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.MATCH_PARENT));

        fragmentView = root;
        refreshPreview();
        return fragmentView;
    }

    private void refreshPreview() {
        if (previewCard == null) return;
        float radius = draft.cardStyle == SerGramProfileCustomization.CARD_BANNER ? dp(24) : dp(16);
        previewCard.setBackground(SerGramProfileCustomization.buildGradient(draft, radius));
        int vPad = draft.cardStyle == SerGramProfileCustomization.CARD_COMPACT ? dp(14)
                : (draft.cardStyle == SerGramProfileCustomization.CARD_BANNER ? dp(28) : dp(22));
        previewCard.setPadding(dp(18), vPad, dp(18), vPad);

        String display = draft.overrideDisplayName && !TextUtils.isEmpty(draft.localDisplayName)
                ? draft.localDisplayName : targetDisplayName;
        if (!TextUtils.isEmpty(draft.customEmojiAlt)) {
            display = display + " " + draft.customEmojiAlt;
        }
        previewName.setText(display);
        previewName.setTextColor(draft.nameColor);

        String badgeLabel = !TextUtils.isEmpty(draft.badgeText)
                ? draft.badgeText
                : draft.getVisibility().getLabel();
        previewBadge.setText(badgeLabel);
        previewBadge.setTextColor(0xFFFFFFFF);
        GradientDrawable bgd = new GradientDrawable();
        bgd.setCornerRadius(dp(999));
        bgd.setColor((draft.badgeColor & 0x00FFFFFF) | 0x44000000);
        bgd.setStroke(dp(1), draft.accentColor);
        previewBadge.setBackground(bgd);

        previewModeTag.setText("Visibility: " + draft.getVisibility().getLabel()
                + (draft.sharedMode ? " (sgp1: v" + draft.version + ")" : ""));

        modeBtn.setText("Visibility: " + (draft.sharedMode ? "SerGram Shared (sgp1:)" : "Local Only"));
        angleBtn.setText("Gradient Angle: " + draft.gradientAngle + "°");
        cardStyleBtn.setText("Card Style: " + SerGramProfileCustomization.getCardStyleLabel(draft.cardStyle));
        emojiBtn.setText("Profile Custom Emoji: " + (TextUtils.isEmpty(draft.customEmojiAlt) ? "None" : draft.customEmojiAlt + " (ID " + draft.customEmojiId + ")"));
        badgeBtn.setText("Decorative Badge: " + (TextUtils.isEmpty(draft.badgeText) ? "None" : draft.badgeText));
        if (localNameBtn != null) {
            localNameBtn.setText("Local Display Name (Local Only): " + (draft.overrideDisplayName ? (draft.localDisplayName.isEmpty() ? "(cleared)" : draft.localDisplayName) : "Default"));
        }
        if (localBioBtn != null) {
            localBioBtn.setText("Local Bio (Local Only): " + (draft.overrideBio ? (draft.localBio.isEmpty() ? "(cleared)" : draft.localBio) : "Default"));
        }
    }

    private void showCustomColorsDialog(Context context) {
        LinearLayout form = new LinearLayout(context);
        form.setOrientation(LinearLayout.VERTICAL);
        form.setPadding(dp(20), dp(10), dp(20), dp(4));

        EditText accentIn = makeHexField(context, "Accent (#RRGGBB)", draft.accentColor);
        EditText bg1In = makeHexField(context, "Gradient Start (#RRGGBB)", draft.bgStartColor);
        EditText bg2In = makeHexField(context, "Gradient End (#RRGGBB)", draft.bgEndColor);
        EditText nameIn = makeHexField(context, "Name Color (#RRGGBB)", draft.nameColor);
        form.addView(accentIn);
        form.addView(bg1In);
        form.addView(bg2In);
        form.addView(nameIn);

        new AlertDialog.Builder(context)
                .setTitle("Custom Hex Colors")
                .setView(form)
                .setPositiveButton("Apply", (d, w) -> {
                    draft.accentColor = parseHex(accentIn.getText().toString(), draft.accentColor);
                    draft.bgStartColor = parseHex(bg1In.getText().toString(), draft.bgStartColor);
                    draft.bgEndColor = parseHex(bg2In.getText().toString(), draft.bgEndColor);
                    draft.nameColor = parseHex(nameIn.getText().toString(), draft.nameColor);
                    draft.badgeColor = draft.accentColor;
                    refreshPreview();
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void showBadgeDialog(Context context) {
        EditText input = new EditText(context);
        input.setHint("Badge label (max 16 chars, e.g. ✦ VIP)");
        input.setText(draft.badgeText);
        new AlertDialog.Builder(context)
                .setTitle("Decorative Badge (Local/Shared)")
                .setView(input)
                .setPositiveButton("Apply", (d, w) -> {
                    String s = input.getText().toString().trim();
                    if (s.length() > 16) s = s.substring(0, 16);
                    draft.badgeText = s;
                    refreshPreview();
                })
                .setNeutralButton("Clear", (d, w) -> {
                    draft.badgeText = "";
                    refreshPreview();
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void showImportDialog(Context context) {
        EditText input = new EditText(context);
        input.setHint("Paste sgp1:... code");
        new AlertDialog.Builder(context)
                .setTitle("Import Profile Style")
                .setView(input)
                .setPositiveButton("Import", (d, w) -> {
                    SerGramProfileCustomization.ProfileStyle parsed =
                            SerGramProfileCustomization.decodeShareCode(input.getText().toString());
                    if (parsed == null) {
                        Toast.makeText(context, "Invalid or unsupported sgp1: code", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    draft = parsed;
                    refreshPreview();
                    Toast.makeText(context, "Imported style v" + draft.version, Toast.LENGTH_SHORT).show();
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void showLocalNameDialog(Context context) {
        EditText input = new EditText(context);
        input.setHint("Local display name (max 64 chars)");
        input.setText(draft.overrideDisplayName ? draft.localDisplayName : "");
        new AlertDialog.Builder(context)
                .setTitle("Local Display Name (Local Only)")
                .setView(input)
                .setPositiveButton("Apply", (d, w) -> {
                    draft.overrideDisplayName = true;
                    String s = input.getText().toString().trim();
                    if (s.length() > 64) s = s.substring(0, 64);
                    draft.localDisplayName = s;
                    refreshPreview();
                })
                .setNeutralButton("Reset to Default", (d, w) -> {
                    draft.overrideDisplayName = false;
                    draft.localDisplayName = "";
                    refreshPreview();
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void showLocalBioDialog(Context context) {
        EditText input = new EditText(context);
        input.setHint("Local bio note (max 256 chars)");
        input.setText(draft.overrideBio ? draft.localBio : "");
        new AlertDialog.Builder(context)
                .setTitle("Local Bio (Local Only)")
                .setView(input)
                .setPositiveButton("Apply", (d, w) -> {
                    draft.overrideBio = true;
                    String s = input.getText().toString().trim();
                    if (s.length() > 256) s = s.substring(0, 256);
                    draft.localBio = s;
                    refreshPreview();
                })
                .setNeutralButton("Reset to Default", (d, w) -> {
                    draft.overrideBio = false;
                    draft.localBio = "";
                    refreshPreview();
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void showImportJsonDialog(Context context) {
        EditText input = new EditText(context);
        input.setHint("Paste sergram-profile v1 JSON");
        new AlertDialog.Builder(context)
                .setTitle("Import Local Profiles (JSON v1)")
                .setView(input)
                .setPositiveButton("Import", (d, w) -> {
                    int count = SerGramProfileCustomization.importProfileEnvelopeJson(accountId, input.getText().toString());
                    if (count < 0) {
                        Toast.makeText(context, "Invalid sergram-profile v1 JSON", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    SerGramProfileCustomization.ProfileStyle reloaded = SerGramProfileCustomization.getLocalStyle(accountId, targetUserId);
                    if (reloaded != null) {
                        draft = reloaded;
                        refreshPreview();
                    }
                    Toast.makeText(context, "Imported " + count + " profile override(s)", Toast.LENGTH_SHORT).show();
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private EditText makeHexField(Context context, String hint, int color) {
        EditText et = new EditText(context);
        et.setHint(hint);
        et.setText(String.format("#%06X", (color & 0xFFFFFF)));
        return et;
    }

    private int parseHex(String raw, int fallback) {
        try {
            String s = raw.trim();
            if (!s.startsWith("#")) s = "#" + s;
            return Color.parseColor(s) | 0xFF000000;
        } catch (Throwable ignored) {
            return fallback;
        }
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

    private TextView makeSectionTitle(Context context, String title, int color) {
        TextView tv = new TextView(context);
        tv.setText(title);
        tv.setTextColor(color);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 14.5f);
        tv.setTypeface(AndroidUtilities.bold());
        return tv;
    }

    private TextView makeRowButton(Context context, String label, int subColor, int textColor, boolean dark) {
        TextView tv = new TextView(context);
        tv.setText(label);
        tv.setTextColor(textColor);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 13.5f);
        tv.setPadding(dp(12), dp(11), dp(12), dp(11));
        GradientDrawable gd = new GradientDrawable();
        gd.setColor(dark ? 0xFF1F2D3B : 0xFFEEF2F7);
        gd.setCornerRadius(dp(12));
        tv.setBackground(gd);
        return tv;
    }

    private TextView makePillButton(Context context, String label, int bgColor, int fgColor) {
        TextView tv = new TextView(context);
        tv.setText(label);
        tv.setTextColor(fgColor);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 14);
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
