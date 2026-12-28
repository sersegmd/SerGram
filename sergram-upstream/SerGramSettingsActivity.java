package com.sergram;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.graphics.Color;
import android.graphics.PorterDuff;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.text.Editable;
import android.text.InputType;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.LayoutHelper;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * SerGram Settings — consumer-facing multi-page settings hub designed in a rounded dark-card layout.
 */
public class SerGramSettingsActivity extends BaseFragment {

    public static final String PAGE_MAIN = "main";
    public static final String PAGE_INTERFACE = "interface";
    public static final String PAGE_CHATS = "chats";
    public static final String PAGE_MEDIA_CALLS = "media_calls";
    public static final String PAGE_TRANSLATION = "translation";
    public static final String PAGE_PRIVACY = "privacy";
    public static final String PAGE_RESTRICTIONS = "restrictions";
    public static final String PAGE_NETWORK = "network";
    public static final String PAGE_SYSTEM = "system";
    public static final String PAGE_ABOUT = "about";

    // Interface sub-pages
    public static final String PAGE_IF_CHAT_LIST = "if_chat_list";
    public static final String PAGE_IF_FOLDERS = "if_folders";
    public static final String PAGE_IF_FEED = "if_feed";
    public static final String PAGE_IF_BOTTOM_BAR = "if_bottom_bar";
    public static final String PAGE_IF_SIDE_MENU = "if_side_menu";
    public static final String PAGE_IF_CHAT_HEADER = "if_chat_header";
    public static final String PAGE_IF_PROFILE = "if_profile";
    public static final String PAGE_IF_STYLE = "if_style";
    public static final String PAGE_IF_CLEANUP = "if_cleanup";

    // Chats sub-pages
    public static final String PAGE_CH_MESSAGES = "ch_messages";
    public static final String PAGE_CH_INPUT = "ch_input";
    public static final String PAGE_CH_MENUS = "ch_menus";
    public static final String PAGE_CH_FORWARD = "ch_forward";
    public static final String PAGE_CH_REACTIONS = "ch_reactions";
    public static final String PAGE_CH_LINKS = "ch_links";

    // Media & calls sub-pages
    public static final String PAGE_MC_PHOTOS = "mc_photos";
    public static final String PAGE_MC_CAMERA = "mc_camera";
    public static final String PAGE_MC_VOICE = "mc_voice";
    public static final String PAGE_MC_CALLS = "mc_calls";

    // Privacy sub-pages
    public static final String PAGE_PR_GHOST = "pr_ghost";
    public static final String PAGE_PR_DELETED = "pr_deleted";
    public static final String PAGE_PR_PASSCODE = "pr_passcode";
    public static final String PAGE_PR_ANONYMITY = "pr_anonymity";

    // Network sub-pages
    public static final String PAGE_NW_NOTIFS = "nw_notifs";
    public static final String PAGE_NW_DOWNLOADS = "nw_downloads";
    public static final String PAGE_NW_PROXY = "nw_proxy";

    // System sub-pages
    public static final String PAGE_SY_BACKUP = "sy_backup";
    public static final String PAGE_SY_CACHE = "sy_cache";
    public static final String PAGE_SY_PERF = "sy_perf";

    private static final int KIND_NAV = 0;
    private static final int KIND_TOGGLE = 1;
    private static final int KIND_ACTION = 2;
    private static final int KIND_VALUE = 3;

    private static final class SettingItem {
        final int kind;
        final int iconRes;
        final String title;
        final String subtitle;
        final String value;
        final String badge;
        final String key;
        final boolean defaultVal;
        final String targetPage;
        final String actionId;

        SettingItem(
            int kind, int iconRes, String title, String subtitle, String value,
            String badge, String key, boolean defaultVal, String targetPage, String actionId
        ) {
            this.kind = kind;
            this.iconRes = iconRes;
            this.title = title;
            this.subtitle = subtitle;
            this.value = value;
            this.badge = badge;
            this.key = key;
            this.defaultVal = defaultVal;
            this.targetPage = targetPage;
            this.actionId = actionId;
        }
    }

    private final String pageId;
    private Palette palette;
    private LinearLayout contentContainer;
    private LinearLayout searchBarContainer;
    private EditText searchInput;
    private TextView topTitleView;
    private ImageView searchBtn;
    private boolean searchActive = false;

    public SerGramSettingsActivity() {
        this(PAGE_MAIN);
    }

    public SerGramSettingsActivity(String pageId) {
        super();
        this.pageId = TextUtils.isEmpty(pageId) ? PAGE_MAIN : pageId;
    }

    private static final class Palette {
        final int bg;
        final int card;
        final int cardPressed;
        final int circleBtn;
        final int divider;
        final int textPrimary;
        final int textSecondary;
        final int iconTint;
        final int accent;
        final int badgeBg;
        final int badgeText;
        final int heroRed;
        final int switchTrackOn;
        final int switchTrackOff;
        final int switchStrokeOff;
        final int switchThumbOn;
        final int switchThumbOff;

        Palette(boolean dark) {
            if (dark) {
                bg = Color.parseColor("#0F1722");
                card = Color.parseColor("#18222F");
                cardPressed = Color.parseColor("#202D3D");
                circleBtn = Color.parseColor("#1F2A38");
                divider = Color.parseColor("#263241");
                textPrimary = Color.parseColor("#F1F5F9");
                textSecondary = Color.parseColor("#8A99AA");
                iconTint = Color.parseColor("#8B9CB0");
                accent = Color.parseColor("#64B5F6");
                badgeBg = Color.parseColor("#1E3A56");
                badgeText = Color.parseColor("#7CC4FF");
                heroRed = Color.parseColor("#8B3530");
                switchTrackOn = Color.parseColor("#5DA9E9");
                switchTrackOff = Color.parseColor("#263241");
                switchStrokeOff = Color.parseColor("#63758A");
                switchThumbOn = Color.parseColor("#18222F");
                switchThumbOff = Color.parseColor("#63758A");
            } else {
                bg = Color.parseColor("#F2F4F7");
                card = Color.parseColor("#FFFFFF");
                cardPressed = Color.parseColor("#ECEFF4");
                circleBtn = Color.parseColor("#FFFFFF");
                divider = Color.parseColor("#E4E8EE");
                textPrimary = Color.parseColor("#111827");
                textSecondary = Color.parseColor("#64748B");
                iconTint = Color.parseColor("#64748B");
                accent = Color.parseColor("#2481CC");
                badgeBg = Color.parseColor("#E3F2FD");
                badgeText = Color.parseColor("#1976D2");
                heroRed = Color.parseColor("#B53D37");
                switchTrackOn = Color.parseColor("#2481CC");
                switchTrackOff = Color.parseColor("#E2E8F0");
                switchStrokeOff = Color.parseColor("#94A3B8");
                switchThumbOn = Color.parseColor("#FFFFFF");
                switchThumbOff = Color.parseColor("#FFFFFF");
            }
        }
    }

    private static int dp(float v) {
        return AndroidUtilities.dp(v);
    }

    private int padV() {
        return SerGramConfig.getBool(SerGramConfig.KEY_COMPACT_SETTINGS, false) ? 8 : 13;
    }

    private boolean isDarkTheme() {
        try {
            return Theme.isCurrentThemeDark();
        } catch (Throwable ignored) {
            return true;
        }
    }

    private String pageTitle(String id) {
        switch (id) {
            case PAGE_MAIN: return "SerGram Settings";
            case PAGE_INTERFACE: return "Interface";
            case PAGE_CHATS: return "Chats";
            case PAGE_MEDIA_CALLS: return "Media and calls";
            case PAGE_TRANSLATION: return "Translation and AI";
            case PAGE_PRIVACY: return "Privacy";
            case PAGE_RESTRICTIONS: return "Restrictions bypass";
            case PAGE_NETWORK: return "Network and notifications";
            case PAGE_SYSTEM: return "System";
            case PAGE_ABOUT: return "About";
            case PAGE_IF_CHAT_LIST: return "Chat list";
            case PAGE_IF_FOLDERS: return "Folders";
            case PAGE_IF_FEED: return "Feed";
            case PAGE_IF_BOTTOM_BAR: return "Bottom bar";
            case PAGE_IF_SIDE_MENU: return "Side menu";
            case PAGE_IF_CHAT_HEADER: return "Chat header";
            case PAGE_IF_PROFILE: return "Profile";
            case PAGE_IF_STYLE: return "Style";
            case PAGE_IF_CLEANUP: return "Cleanup";
            case PAGE_CH_MESSAGES: return "Messages";
            case PAGE_CH_INPUT: return "Input bar";
            case PAGE_CH_MENUS: return "Menus and gestures";
            case PAGE_CH_FORWARD: return "Forwarding and replies";
            case PAGE_CH_REACTIONS: return "Reactions and stickers";
            case PAGE_CH_LINKS: return "Links, search, maps";
            case PAGE_MC_PHOTOS: return "Photos and video";
            case PAGE_MC_CAMERA: return "Camera and rounds";
            case PAGE_MC_VOICE: return "Voice and music";
            case PAGE_MC_CALLS: return "Calls";
            case PAGE_PR_GHOST: return "Ghost Mode";
            case PAGE_PR_DELETED: return "Deleted and edited";
            case PAGE_PR_PASSCODE: return "Passcodes and biometrics";
            case PAGE_PR_ANONYMITY: return "Anonymity";
            case PAGE_NW_NOTIFS: return "Notifications";
            case PAGE_NW_DOWNLOADS: return "Downloads";
            case PAGE_NW_PROXY: return "Proxy";
            case PAGE_SY_BACKUP: return "Backup & reset";
            case PAGE_SY_CACHE: return "Cache Management";
            case PAGE_SY_PERF: return "Performance and animations";
            default: return "SerGram";
        }
    }

    @Override
    public View createView(Context context) {
        if (actionBar != null) {
            actionBar.setAddToContainer(false);
        }
        palette = new Palette(isDarkTheme());

        FrameLayout root = new FrameLayout(context);
        root.setBackgroundColor(palette.bg);
        fragmentView = root;

        LinearLayout column = new LinearLayout(context);
        column.setOrientation(LinearLayout.VERTICAL);

        // Status-bar safe top padding
        int topInset = Math.max(AndroidUtilities.statusBarHeight, 0);
        column.setPadding(0, topInset, 0, 0);

        // Floating rounded-button top bar
        column.addView(buildTopBar(context), LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, 64));

        // Expandable search bar on main page
        if (PAGE_MAIN.equals(pageId)) {
            searchBarContainer = buildSearchBar(context);
            searchBarContainer.setVisibility(View.GONE);
            column.addView(searchBarContainer, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 16, 0, 16, 10));
        }

        ScrollView scroll = new ScrollView(context);
        scroll.setVerticalScrollBarEnabled(false);
        scroll.setClipToPadding(false);

        contentContainer = new LinearLayout(context);
        contentContainer.setOrientation(LinearLayout.VERTICAL);
        contentContainer.setPadding(dp(16), dp(4), dp(16), dp(36));

        scroll.addView(contentContainer, new FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        ));
        column.addView(scroll, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, 0, 1f));

        root.addView(column, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.MATCH_PARENT));

        rebuildContent(context);
        if (PAGE_MAIN.equals(pageId) && getParentActivity() != null) {
            SerGramConfig.maybeAutoCheckForUpdate(getParentActivity());
        }
        return fragmentView;
    }

    @Override
    public void onResume() {
        super.onResume();
        if (contentContainer != null && getContext() != null && !searchActive) {
            rebuildContent(getContext());
        }
    }

    private View buildTopBar(Context context) {
        FrameLayout bar = new FrameLayout(context);
        bar.setPadding(dp(14), dp(8), dp(14), dp(8));

        ImageView backBtn = createCircleButton(context, R.drawable.ic_ab_back, "Back");
        backBtn.setOnClickListener(v -> {
            if (searchActive) {
                toggleSearch(context, false);
            } else {
                finishFragment();
            }
        });
        bar.addView(backBtn, LayoutHelper.createFrame(44, 44, Gravity.START | Gravity.CENTER_VERTICAL));

        topTitleView = new TextView(context);
        topTitleView.setText(pageTitle(pageId));
        topTitleView.setTextColor(palette.textPrimary);
        topTitleView.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 18);
        topTitleView.setTypeface(Typeface.DEFAULT_BOLD);
        topTitleView.setSingleLine(true);
        topTitleView.setEllipsize(TextUtils.TruncateAt.END);
        topTitleView.setGravity(Gravity.CENTER);
        bar.addView(topTitleView, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, Gravity.CENTER, 60, 0, 60, 0));

        if (PAGE_MAIN.equals(pageId)) {
            searchBtn = createCircleButton(context, R.drawable.outline_header_search, "Search settings");
            searchBtn.setOnClickListener(v -> toggleSearch(context, !searchActive));
            bar.addView(searchBtn, LayoutHelper.createFrame(44, 44, Gravity.END | Gravity.CENTER_VERTICAL));
        }
        return bar;
    }

    private ImageView createCircleButton(Context context, int iconRes, String contentDesc) {
        ImageView btn = new ImageView(context);
        GradientDrawable bg = new GradientDrawable();
        bg.setShape(GradientDrawable.OVAL);
        bg.setColor(palette.circleBtn);
        btn.setBackground(bg);
        btn.setImageResource(iconRes);
        btn.setColorFilter(palette.textPrimary, PorterDuff.Mode.SRC_IN);
        btn.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
        btn.setPadding(dp(11), dp(11), dp(11), dp(11));
        btn.setContentDescription(contentDesc);
        return btn;
    }

    private LinearLayout buildSearchBar(Context context) {
        LinearLayout wrap = new LinearLayout(context);
        wrap.setOrientation(LinearLayout.HORIZONTAL);
        wrap.setGravity(Gravity.CENTER_VERTICAL);
        wrap.setBackground(roundedRect(palette.card, 14, 0, 0));
        wrap.setPadding(dp(14), dp(4), dp(10), dp(4));

        ImageView icon = new ImageView(context);
        icon.setImageResource(R.drawable.outline_header_search);
        icon.setColorFilter(palette.iconTint, PorterDuff.Mode.SRC_IN);
        wrap.addView(icon, LayoutHelper.createLinear(20, 20, 0, 0, 10, 0));

        searchInput = new EditText(context);
        searchInput.setHint("Search SerGram settings...");
        searchInput.setHintTextColor(palette.textSecondary);
        searchInput.setTextColor(palette.textPrimary);
        searchInput.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 15);
        searchInput.setBackgroundColor(Color.TRANSPARENT);
        searchInput.setSingleLine(true);
        searchInput.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                if (searchActive) {
                    renderSearchResults(context, s != null ? s.toString() : "");
                }
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });
        wrap.addView(searchInput, LayoutHelper.createLinear(0, 44, 1f));
        return wrap;
    }

    private void toggleSearch(Context context, boolean enable) {
        searchActive = enable;
        if (searchBarContainer != null) {
            searchBarContainer.setVisibility(enable ? View.VISIBLE : View.GONE);
        }
        if (enable) {
            if (searchInput != null) {
                searchInput.requestFocus();
                InputMethodManager imm = (InputMethodManager) context.getSystemService(Context.INPUT_METHOD_SERVICE);
                if (imm != null) {
                    imm.showSoftInput(searchInput, InputMethodManager.SHOW_IMPLICIT);
                }
            }
            renderSearchResults(context, searchInput != null && searchInput.getText() != null ? searchInput.getText().toString() : "");
        } else {
            if (searchInput != null) {
                searchInput.setText("");
                InputMethodManager imm = (InputMethodManager) context.getSystemService(Context.INPUT_METHOD_SERVICE);
                if (imm != null) {
                    imm.hideSoftInputFromWindow(searchInput.getWindowToken(), 0);
                }
            }
            rebuildContent(context);
        }
    }

    private GradientDrawable roundedRect(int fill, float radiusDp, int strokeWidthPx, int strokeColor) {
        GradientDrawable gd = new GradientDrawable();
        gd.setShape(GradientDrawable.RECTANGLE);
        gd.setCornerRadius(dp(radiusDp));
        gd.setColor(fill);
        if (strokeWidthPx > 0) {
            gd.setStroke(strokeWidthPx, strokeColor);
        }
        return gd;
    }

    private void rebuildContent(Context context) {
        if (contentContainer == null) {
            return;
        }
        contentContainer.removeAllViews();

        switch (pageId) {
            case PAGE_MAIN:
                renderMainHub(context);
                break;
            case PAGE_INTERFACE:
                renderInterface(context);
                break;
            case PAGE_CHATS:
                renderChats(context);
                break;
            case PAGE_MEDIA_CALLS:
                renderMediaCalls(context);
                break;
            case PAGE_TRANSLATION:
                renderTranslation(context);
                break;
            case PAGE_PRIVACY:
                renderPrivacy(context);
                break;
            case PAGE_RESTRICTIONS:
                renderRestrictions(context);
                break;
            case PAGE_NETWORK:
                renderNetwork(context);
                break;
            case PAGE_SYSTEM:
                renderSystem(context);
                break;
            case PAGE_ABOUT:
                renderAbout(context);
                break;
            default:
                renderLeafPage(context, pageId);
                break;
        }
    }

    private void addHeroHeader(Context context, boolean compact) {
        LinearLayout hero = new LinearLayout(context);
        hero.setOrientation(LinearLayout.HORIZONTAL);
        hero.setGravity(Gravity.CENTER);
        hero.setPadding(dp(12), dp(compact ? 10 : 12), dp(12), dp(compact ? 18 : 22));

        FrameLayout emblem = new FrameLayout(context);
        GradientDrawable circle = new GradientDrawable();
        circle.setShape(GradientDrawable.OVAL);
        circle.setColor(palette.heroRed);
        emblem.setBackground(circle);

        ImageView icon = new ImageView(context);
        icon.setImageResource(R.drawable.settings_features);
        icon.setColorFilter(Color.WHITE, PorterDuff.Mode.SRC_IN);
        icon.setScaleType(ImageView.ScaleType.FIT_CENTER);
        emblem.addView(icon, LayoutHelper.createFrame(32, 32, Gravity.CENTER));

        hero.addView(emblem, LayoutHelper.createLinear(62, 62, 0, 0, 16, 0));

        LinearLayout texts = new LinearLayout(context);
        texts.setOrientation(LinearLayout.VERTICAL);

        TextView name = new TextView(context);
        name.setText("SerGram");
        name.setTextColor(palette.textPrimary);
        name.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 20);
        name.setTypeface(Typeface.DEFAULT_BOLD);
        texts.addView(name);

        TextView ver = new TextView(context);
        ver.setText(SerGramConfig.APP_VERSION_LABEL);
        ver.setTextColor(palette.textSecondary);
        ver.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 14);
        texts.addView(ver);

        hero.addView(texts, LayoutHelper.createLinear(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT));
        contentContainer.addView(hero, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));
    }

    private void addCard(Context context, String sectionTitle, List<SettingItem> items) {
        if (items == null || items.isEmpty()) {
            return;
        }
        LinearLayout card = new LinearLayout(context);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackground(roundedRect(palette.card, 18, 0, 0));

        if (!TextUtils.isEmpty(sectionTitle)) {
            TextView header = new TextView(context);
            header.setText(sectionTitle);
            header.setTextColor(palette.accent);
            header.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 14);
            header.setTypeface(Typeface.DEFAULT_BOLD);
            header.setPadding(dp(20), dp(14), dp(20), dp(6));
            card.addView(header);
        }

        for (int i = 0; i < items.size(); i++) {
            SettingItem item = items.get(i);
            card.addView(buildRowView(context, item));
            if (i < items.size() - 1) {
                View div = new View(context);
                div.setBackgroundColor(palette.divider);
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    Math.max(1, dp(0.6f))
                );
                lp.leftMargin = dp(item.iconRes != 0 ? 58 : 20);
                lp.rightMargin = dp(18);
                card.addView(div, lp);
            }
        }

        LinearLayout.LayoutParams cardLp = LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT);
        cardLp.bottomMargin = dp(SerGramConfig.getBool(SerGramConfig.KEY_COMPACT_SETTINGS, false) ? 9 : 14);
        contentContainer.addView(card, cardLp);
    }

    private void addFooterNote(Context context, String text) {
        TextView tv = new TextView(context);
        tv.setText(text);
        tv.setTextColor(palette.textSecondary);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 13);
        tv.setPadding(dp(14), 0, dp(14), dp(14));
        contentContainer.addView(tv);
    }

    private View buildRowView(Context context, SettingItem item) {
        LinearLayout row = new LinearLayout(context);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setMinimumHeight(dp(SerGramConfig.getBool(SerGramConfig.KEY_COMPACT_SETTINGS, false) ? 46 : 56));
        row.setPadding(dp(18), dp(padV()), dp(18), dp(padV()));

        if (item.iconRes != 0) {
            ImageView icon = new ImageView(context);
            icon.setImageResource(item.iconRes);
            icon.setColorFilter(palette.iconTint, PorterDuff.Mode.SRC_IN);
            icon.setScaleType(ImageView.ScaleType.FIT_CENTER);
            row.addView(icon, LayoutHelper.createLinear(24, 24, 0, 0, 16, 0));
        }

        LinearLayout middle = new LinearLayout(context);
        middle.setOrientation(LinearLayout.VERTICAL);

        LinearLayout titleLine = new LinearLayout(context);
        titleLine.setOrientation(LinearLayout.HORIZONTAL);
        titleLine.setGravity(Gravity.CENTER_VERTICAL);

        TextView titleView = new TextView(context);
        titleView.setText(item.title);
        titleView.setTextColor(palette.textPrimary);
        titleView.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 16);
        titleLine.addView(titleView, new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.WRAP_CONTENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        ));

        if (!TextUtils.isEmpty(item.badge)) {
            TextView pill = new TextView(context);
            pill.setText(item.badge);
            pill.setTextColor(palette.badgeText);
            pill.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 11);
            pill.setTypeface(Typeface.DEFAULT_BOLD);
            pill.setBackground(roundedRect(palette.badgeBg, 8, 0, 0));
            pill.setPadding(dp(7), dp(2), dp(7), dp(2));
            LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            );
            blp.leftMargin = dp(8);
            titleLine.addView(pill, blp);
        }
        middle.addView(titleLine);

        if (!TextUtils.isEmpty(item.subtitle)) {
            TextView sub = new TextView(context);
            sub.setText(item.subtitle);
            sub.setTextColor(palette.textSecondary);
            sub.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 13);
            sub.setPadding(0, dp(2), 0, 0);
            middle.addView(sub);
        }

        row.addView(middle, LayoutHelper.createLinear(0, LayoutHelper.WRAP_CONTENT, 1f, 0, 0, 12, 0));

        if (item.kind == KIND_NAV) {
            ImageView arrow = new ImageView(context);
            arrow.setImageResource(R.drawable.msg_arrowright);
            arrow.setColorFilter(palette.iconTint, PorterDuff.Mode.SRC_IN);
            row.addView(arrow, LayoutHelper.createLinear(18, 18));
            row.setOnClickListener(v -> handleClick(context, item, null));
        } else if (item.kind == KIND_TOGGLE) {
            boolean checked = SerGramConfig.getBool(item.key, item.defaultVal);
            SwitchPill toggle = new SwitchPill(context, checked);
            row.addView(toggle, LayoutHelper.createLinear(46, 26));
            row.setOnClickListener(v -> {
                boolean next = !SerGramConfig.getBool(item.key, item.defaultVal);
                SerGramConfig.setBool(item.key, next);
                toggle.setChecked(next);
                if (SerGramConfig.KEY_COMPACT_SETTINGS.equals(item.key)) {
                    rebuildContent(context);
                } else if (SerGramConfig.KEY_USE_SYSTEM_EMOJI.equals(item.key)) {
                    try {
                        org.telegram.messenger.SharedConfig.useSystemEmoji = next;
                        org.telegram.messenger.SharedConfig.saveConfig();
                    } catch (Throwable ignored) {
                    }
                    Toast.makeText(context, "Restart SerGram to apply emoji style everywhere", Toast.LENGTH_SHORT).show();
                } else if (SerGramConfig.KEY_LIVE_TYPING.equals(item.key)) {
                    SerGramLiveTyping.onToggleChanged(next);
                } else if (SerGramConfig.KEY_PROFILE_READ_SHARED.equals(item.key)) {
                    SerGramProfileCustomization.setReadSharedEnabled(next);
                }
            });
        } else if (item.kind == KIND_VALUE) {
            TextView valView = new TextView(context);
            valView.setText(item.value != null ? item.value : "");
            valView.setTextColor(palette.accent);
            valView.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 15);
            row.addView(valView, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ));
            row.setOnClickListener(v -> handleClick(context, item, null));
        } else {
            row.setOnClickListener(v -> handleClick(context, item, null));
        }

        row.setContentDescription(item.title);
        return row;
    }

    /** Crisp pill toggle matching the modern rounded-ring dark settings switch style. */
    private final class SwitchPill extends FrameLayout {
        private final View thumb;
        private boolean checked;

        SwitchPill(Context context, boolean initial) {
            super(context);
            this.checked = initial;
            thumb = new View(context);
            FrameLayout.LayoutParams tlp = new FrameLayout.LayoutParams(dp(18), dp(18), Gravity.CENTER_VERTICAL);
            addView(thumb, tlp);
            applyState();
        }

        void setChecked(boolean value) {
            if (this.checked != value) {
                this.checked = value;
                applyState();
            }
        }

        private void applyState() {
            GradientDrawable track = new GradientDrawable();
            track.setShape(GradientDrawable.RECTANGLE);
            track.setCornerRadius(dp(13));
            if (checked) {
                track.setColor(palette.switchTrackOn);
            } else {
                track.setColor(palette.switchTrackOff);
                track.setStroke(dp(2), palette.switchStrokeOff);
            }
            setBackground(track);

            GradientDrawable circle = new GradientDrawable();
            circle.setShape(GradientDrawable.OVAL);
            circle.setColor(checked ? palette.switchThumbOn : palette.switchThumbOff);
            thumb.setBackground(circle);

            FrameLayout.LayoutParams lp = (FrameLayout.LayoutParams) thumb.getLayoutParams();
            lp.gravity = Gravity.CENTER_VERTICAL | (checked ? Gravity.END : Gravity.START);
            lp.leftMargin = checked ? 0 : dp(4);
            lp.rightMargin = checked ? dp(4) : 0;
            thumb.setLayoutParams(lp);
        }
    }

    private SettingItem nav(int icon, String title, String subtitle, String badge, String page) {
        return new SettingItem(KIND_NAV, icon, title, subtitle, null, badge, null, false, page, null);
    }

    private SettingItem toggle(int icon, String title, String subtitle, String badge, String key, boolean def) {
        return new SettingItem(KIND_TOGGLE, icon, title, subtitle, null, badge, key, def, null, null);
    }

    private SettingItem action(int icon, String title, String subtitle, String actionId) {
        return new SettingItem(KIND_ACTION, icon, title, subtitle, null, null, null, false, null, actionId);
    }

    private SettingItem valueRow(int icon, String title, String value, String actionId) {
        return new SettingItem(KIND_VALUE, icon, title, null, value, null, null, false, null, actionId);
    }

    // ---- Pages ----

    private void renderMainHub(Context context) {
        addHeroHeader(context, false);

        List<SettingItem> top = new ArrayList<>();
        top.add(new SettingItem(KIND_NAV, R.drawable.settings_features, "What's new", null, null, "new", null, false, null, "whats_new"));
        addCard(context, null, top);

        List<SettingItem> core = new ArrayList<>();
        core.add(nav(R.drawable.msg_theme, "Interface", null, null, PAGE_INTERFACE));
        core.add(nav(R.drawable.settings_chat, "Chats", null, null, PAGE_CHATS));
        core.add(nav(R.drawable.msg_calls, "Media and calls", null, null, PAGE_MEDIA_CALLS));
        core.add(nav(R.drawable.msg_translate, "Translation and AI", null, null, PAGE_TRANSLATION));
        addCard(context, null, core);

        List<SettingItem> security = new ArrayList<>();
        security.add(nav(R.drawable.settings_privacy, "Privacy", null, null, PAGE_PRIVACY));
        security.add(nav(R.drawable.msg2_secret, "Restrictions bypass", null, null, PAGE_RESTRICTIONS));
        addCard(context, null, security);

        List<SettingItem> meta = new ArrayList<>();
        meta.add(nav(R.drawable.msg_notifications, "Network and notifications", null, null, PAGE_NETWORK));
        meta.add(nav(R.drawable.msg_settings, "System", null, null, PAGE_SYSTEM));
        meta.add(nav(R.drawable.msg_info, "About", null, null, PAGE_ABOUT));
        addCard(context, null, meta);
    }

    private void renderInterface(Context context) {
        List<SettingItem> layout = new ArrayList<>();
        layout.add(nav(R.drawable.settings_chat, "Chat list", null, null, PAGE_IF_CHAT_LIST));
        layout.add(nav(R.drawable.settings_folders, "Folders", null, null, PAGE_IF_FOLDERS));
        layout.add(nav(R.drawable.msg_stats, "Feed", null, null, PAGE_IF_FEED));
        layout.add(nav(R.drawable.settings_devices, "Bottom bar", null, null, PAGE_IF_BOTTOM_BAR));
        layout.add(nav(R.drawable.settings_account, "Side menu", null, null, PAGE_IF_SIDE_MENU));
        addCard(context, "Layout", layout);

        List<SettingItem> design = new ArrayList<>();
        design.add(nav(R.drawable.msg_topics, "Chat header", null, null, PAGE_IF_CHAT_HEADER));
        design.add(nav(R.drawable.settings_account, "Profile", null, null, PAGE_IF_PROFILE));
        design.add(nav(R.drawable.msg_theme, "Style", null, null, PAGE_IF_STYLE));
        design.add(nav(R.drawable.msg_delete, "Cleanup", null, null, PAGE_IF_CLEANUP));
        addCard(context, "Design", design);
    }

    private void renderChats(Context context) {
        List<SettingItem> list = new ArrayList<>();
        list.add(nav(R.drawable.settings_chat, "Messages", null, null, PAGE_CH_MESSAGES));
        list.add(nav(R.drawable.msg_edit, "Input bar", null, null, PAGE_CH_INPUT));
        list.add(nav(R.drawable.msg_topics, "Menus and gestures", null, null, PAGE_CH_MENUS));
        list.add(nav(R.drawable.msg_forward, "Forwarding and replies", null, null, PAGE_CH_FORWARD));
        list.add(nav(R.drawable.settings_features, "Reactions and stickers", null, null, PAGE_CH_REACTIONS));
        list.add(nav(R.drawable.msg_link, "Links, search, maps", null, null, PAGE_CH_LINKS));
        list.add(action(R.drawable.msg_search, "Filters", "Manage hidden words and promos", "open_filters"));
        addCard(context, null, list);
    }

    private void renderMediaCalls(Context context) {
        List<SettingItem> list = new ArrayList<>();
        list.add(nav(R.drawable.msg_photos, "Photos and video", null, null, PAGE_MC_PHOTOS));
        list.add(nav(R.drawable.msg_video, "Camera and rounds", null, null, PAGE_MC_CAMERA));
        list.add(nav(R.drawable.msg_silent, "Voice and music", null, null, PAGE_MC_VOICE));
        list.add(nav(R.drawable.msg_calls, "Calls", null, null, PAGE_MC_CALLS));
        addCard(context, null, list);
    }

    private void renderTranslation(Context context) {
        List<SettingItem> list = new ArrayList<>();
        list.add(toggle(R.drawable.msg_translate, "Quick translator", "Translate drafts and latest incoming messages", null, SerGramConfig.KEY_QUICK_TRANSLATE, true));
        list.add(valueRow(R.drawable.settings_language, "Target language", SerGramConfig.getTranslateLang().toUpperCase(Locale.US), "pick_lang"));
        list.add(action(R.drawable.msg_search, "Manage filters & language", null, "open_filters"));
        addCard(context, "Translator", list);

        List<SettingItem> smart = new ArrayList<>();
        smart.add(toggle(R.drawable.settings_features, "Built-in calculator", "Type =2+2 and send to compute instantly", null, SerGramConfig.KEY_CALCULATOR, true));
        smart.add(toggle(R.drawable.msg_edit, "Clean distorted text", "Strip excessive combining characters automatically", null, SerGramConfig.KEY_ZALGO_FILTER, true));
        addCard(context, "Smart Tools", smart);
    }

    private void renderPrivacy(Context context) {
        List<SettingItem> list = new ArrayList<>();
        list.add(nav(R.drawable.msg_silent, "Ghost Mode", null, null, PAGE_PR_GHOST));
        list.add(nav(R.drawable.msg2_autodelete, "Deleted and edited", null, null, PAGE_PR_DELETED));
        list.add(nav(R.drawable.msg2_permissions, "Passcodes and biometrics", null, null, PAGE_PR_PASSCODE));
        list.add(nav(R.drawable.msg2_secret, "Anonymity", null, null, PAGE_PR_ANONYMITY));
        addCard(context, null, list);
    }

    private void renderRestrictions(Context context) {
        List<SettingItem> content = new ArrayList<>();
        content.add(toggle(0, "Protected chats", "Forward, copy and save messages and media from restricted chats and channels", null, SerGramConfig.KEY_BYPASS_NO_FORWARDS, false));
        content.add(toggle(0, "Save any story", "Allow saving and screenshotting stories even when restricted", "new", SerGramConfig.KEY_SAVE_ANY_STORY, false));
        content.add(toggle(0, "Allow screenshots", "Allow screenshots and screen recording in secret chats and protected media", null, SerGramConfig.KEY_ALLOW_SCREENSHOTS, false));
        addCard(context, "Content Protection", content);

        List<SettingItem> unlock = new ArrayList<>();
        unlock.add(toggle(0, "Local SerGram Premium", "Unlock client-side Premium perks on this device (cloud limits remain server-side)", "new", SerGramConfig.KEY_LOCAL_PREMIUM, false));
        unlock.add(toggle(0, "Unlimited favorite stickers & GIFs", "Raise local caps on favorite stickers, recent stickers, and recent GIFs", null, SerGramConfig.KEY_UNLIMITED_FAV_STICKERS, false));
        addCard(context, "Limits & Perks", unlock);

        List<SettingItem> ads = new ArrayList<>();
        ads.add(toggle(0, "Hide sponsored ads", "Remove sponsored message banners from public channels", null, SerGramConfig.KEY_BLOCK_SPONSORED, false));
        ads.add(toggle(0, "Hide proxy sponsor chat", "Hide pinned proxy sponsor channels from the chat list", null, SerGramConfig.KEY_HIDE_PROXY_SPONSOR, false));
        ads.add(toggle(0, "Hide all Premium promos", "Remove Premium upsells, gifts, and purchase prompts across the interface", null, SerGramConfig.KEY_HIDE_PREMIUM, false));
        ads.add(toggle(0, "Hide Stories bar", "Keep the top of your chat list clean by hiding Stories", null, SerGramConfig.KEY_HIDE_STORIES, false));
        addCard(context, "Ads & Promos", ads);

        List<SettingItem> sharing = new ArrayList<>();
        sharing.add(toggle(0, "Forward without sender name", "Forward messages and media directly without quoting the original author", null, SerGramConfig.KEY_FORWARD_NO_QUOTE, false));
        sharing.add(toggle(0, "Remove photo metadata (EXIF)", "Strip GPS, camera, and timestamp details from JPEG photos before sending", null, SerGramConfig.KEY_STRIP_EXIF, true));
        sharing.add(toggle(0, "Clean tracking links", "Remove tracking parameters when opening or sending web links", null, SerGramConfig.KEY_CLEAN_URLS, true));
        addCard(context, "Sharing & Media", sharing);

        addFooterNote(context, "Optional privacy settings are turned off by default so you decide what to enable.");
    }

    private void renderNetwork(Context context) {
        List<SettingItem> list = new ArrayList<>();
        list.add(nav(R.drawable.msg_notifications, "Notifications", null, null, PAGE_NW_NOTIFS));
        list.add(nav(R.drawable.settings_data, "Downloads", null, null, PAGE_NW_DOWNLOADS));
        list.add(nav(R.drawable.msg_link2, "Proxy", null, null, PAGE_NW_PROXY));
        addCard(context, null, list);
    }

    private void renderSystem(Context context) {
        List<SettingItem> list = new ArrayList<>();
        list.add(nav(R.drawable.settings_data, "Backup & reset", null, null, PAGE_SY_BACKUP));
        list.add(nav(R.drawable.msg_delete, "Cache Management", null, null, PAGE_SY_CACHE));
        list.add(nav(R.drawable.settings_power, "Performance and animations", null, null, PAGE_SY_PERF));
        addCard(context, null, list);
    }

    private void renderAbout(Context context) {
        addHeroHeader(context, true);

        List<SettingItem> links = new ArrayList<>();
        links.add(valueRow(R.drawable.settings_account, "Developer", SerGramConfig.DEVELOPER_NAME, "developer_info"));
        links.add(valueRow(R.drawable.msg_forward, "Contact developer", SerGramConfig.CONTACT_HANDLE, "open_contact"));
        links.add(valueRow(R.drawable.msg_forward, "Updates channel", SerGramConfig.CHANNEL_HANDLE, "open_channel"));
        addCard(context, null, links);

        List<SettingItem> changelog = new ArrayList<>();
        changelog.add(new SettingItem(KIND_NAV, R.drawable.settings_features, "What's new", "See highlights in this release", null, null, null, false, null, "whats_new"));
        addCard(context, null, changelog);

        List<SettingItem> updates = new ArrayList<>();
        updates.add(toggle(0, "Automatically check for updates", null, null, SerGramConfig.KEY_AUTO_CHECK_UPDATES, true));
        updates.add(action(0, "Check now", null, "check_updates"));
        addCard(context, "Updates", updates);

        addFooterNote(context, SerGramConfig.getLastUpdateCheckLabel() + "\n© SerGram · Independently developed by " + SerGramConfig.DEVELOPER_NAME + ".");
    }

    private void renderLeafPage(Context context, String id) {
        List<SettingItem> items = new ArrayList<>();
        String header = null;
        String note = null;

        switch (id) {
            case PAGE_IF_CHAT_LIST:
                header = "Chat List";
                items.add(toggle(0, "Hide Stories bar", "Remove Stories strip from the top of chats", null, SerGramConfig.KEY_HIDE_STORIES, false));
                items.add(toggle(0, "Hide locked chat previews", "Mask last message text for locked chats", null, SerGramConfig.KEY_HIDE_LOCKED_PREVIEW, true));
                items.add(toggle(0, "Hide sponsored ads", "Keep public channels free of sponsored banners", null, SerGramConfig.KEY_BLOCK_SPONSORED, false));
                items.add(toggle(0, "Hide all Premium promos", "Hide Premium upsell banners and purchase prompts", "new", SerGramConfig.KEY_HIDE_PREMIUM, false));
                break;
            case PAGE_IF_FOLDERS:
                header = "Folders & Filters";
                items.add(toggle(0, "Enable message filters", "Apply custom hide, blur, or remove rules", null, SerGramConfig.KEY_FILTERS_ENABLED, true));
                items.add(action(R.drawable.msg_search, "Manage filters", "Add or remove custom filter phrases", "open_filters"));
                break;
            case PAGE_IF_FEED:
                header = "Feed";
                items.add(toggle(0, "Clean distorted text", "Remove stacked glitch characters automatically", null, SerGramConfig.KEY_ZALGO_FILTER, true));
                items.add(toggle(0, "Hide sponsored ads", "Hide promotional banners in channels", null, SerGramConfig.KEY_BLOCK_SPONSORED, false));
                break;
            case PAGE_IF_BOTTOM_BAR:
                header = "Navigation Bar";
                items.add(toggle(0, "Compact settings spacing", "Show more options on screen at once", null, SerGramConfig.KEY_COMPACT_SETTINGS, false));
                items.add(toggle(0, "Hide all Premium promos", "Keep settings and menus free of Premium prompts", null, SerGramConfig.KEY_HIDE_PREMIUM, false));
                break;
            case PAGE_IF_SIDE_MENU:
                header = "Menu & Privacy";
                items.add(toggle(0, "Hide phone number", "Show \"Mobile hidden\" instead of your number", null, SerGramConfig.KEY_HIDE_PHONE, false));
                items.add(toggle(0, "Compact card layout", "Use tighter padding in SerGram screens", null, SerGramConfig.KEY_COMPACT_SETTINGS, false));
                break;
            case PAGE_IF_CHAT_HEADER:
                header = "Chat Header & Menu";
                items.add(toggle(0, "Ghost icon in chat header", "Show a ghost badge beside chat names when Ghost Mode is on", null, SerGramConfig.KEY_GHOST_HEADER_BADGE, true));
                items.add(toggle(0, "Quick translate action", "Show draft and latest-message translation actions", null, SerGramConfig.KEY_QUICK_TRANSLATE, true));
                items.add(toggle(0, "Auto re-lock chats", "Lock chats again when leaving the app", null, SerGramConfig.KEY_AUTO_RELOCK_CHATS, true));
                break;
            case PAGE_IF_PROFILE:
                header = "Profile & Design";
                items.add(action(R.drawable.settings_account, "Profile Customization", "Local & shared gradients, colors, emoji & badges", "open_profile_editor"));
                items.add(toggle(0, "Read shared profile styles (sgp1:)", "Render SerGram Shared customization tags from user bios", null, SerGramConfig.KEY_PROFILE_READ_SHARED, true));
                items.add(toggle(0, "Show account info row", "Display ID, creation estimate, DC & country inside profiles", null, SerGramConfig.KEY_SHOW_ACCOUNT_INFO, true));
                items.add(valueRow(0, "Show ID in profile", SerGramConfig.getProfileIdFormatLabel(), "pick_id_format"));
                items.add(toggle(0, "Show registration date & DC", "Estimate account creation date and data center from ID", null, SerGramConfig.KEY_SHOW_REG_DATE_DC, true));
                items.add(toggle(0, "Show country under phone number", "Detect country flag and name when phone is visible", null, SerGramConfig.KEY_SHOW_PHONE_COUNTRY, true));
                items.add(toggle(0, "Hide phone number", "Display \"Mobile hidden\" in your Settings profile", null, SerGramConfig.KEY_HIDE_PHONE, false));
                items.add(toggle(0, "Hide Gift action button", "Remove gift button from profile and chat menus", null, SerGramConfig.KEY_HIDE_GIFT_BUTTON, false));
                items.add(toggle(0, "Hide wallet balance", "Hide Stars & TON balance rows in Settings profile", null, SerGramConfig.KEY_HIDE_WALLET_BALANCE, false));
                items.add(toggle(0, "Stay offline in Ghost Mode", "Appear offline when Ghost Mode is enabled", null, SerGramConfig.KEY_HIDE_ONLINE, false));
                break;
            case PAGE_IF_STYLE:
                header = "Appearance";
                items.add(toggle(0, "Compact card spacing", "Fit more rows per screen with slimmer padding", null, SerGramConfig.KEY_COMPACT_SETTINGS, false));
                items.add(toggle(0, "Hide all Premium promos", "Remove Premium badges, gifts, and purchase prompts", null, SerGramConfig.KEY_HIDE_PREMIUM, false));
                break;
            case PAGE_IF_CLEANUP:
                header = "Cleanup";
                items.add(toggle(0, "Clean tracking links", "Strip tracking parameters from shared links", null, SerGramConfig.KEY_CLEAN_URLS, true));
                items.add(toggle(0, "Clean distorted text", "Remove excessive zalgo/combining marks", null, SerGramConfig.KEY_ZALGO_FILTER, true));
                items.add(toggle(0, "Remove photo EXIF details", "Strip GPS and camera metadata before sending", null, SerGramConfig.KEY_STRIP_EXIF, true));
                break;

            case PAGE_CH_MESSAGES:
                header = "Messages & Formatting";
                items.add(toggle(0, "Live Typing", "Share and preview live message drafts while typing (both sides must enable it)", null, SerGramConfig.KEY_LIVE_TYPING, false));
                items.add(action(R.drawable.msg_info, "Live Typing Status", SerGramLiveTyping.getDiagnosticSummary() + " (tap to reset fallback cache)", "reset_live_typing"));
                items.add(toggle(0, "Keep deleted messages", "Prevent messages from disappearing when deleted", null, SerGramConfig.KEY_ANTI_DELETE, false));
                items.add(toggle(0, "Show styled Deleted badge", "Mark deleted messages with a customizable pill badge", null, SerGramConfig.KEY_DELETED_BADGE, false));
                items.add(toggle(0, "Semi-transparent deleted messages", "Dim preserved deleted messages to spot them easily", null, SerGramConfig.KEY_SEMI_TRANSPARENT_DELETED, false));
                items.add(toggle(0, "Compact edit indicator", "Show compact ✎ icon instead of full \"edited\" label", null, SerGramConfig.KEY_COMPACT_EDIT_LABEL, false));
                items.add(toggle(0, "Hide online dot", "Hide the green online indicator dot in the chat list", null, SerGramConfig.KEY_HIDE_ONLINE_DOT, false));
                items.add(toggle(0, "Show media size in Details", "Include resolution, duration & file size in Message Details", null, SerGramConfig.KEY_SHOW_MEDIA_SIZE, true));
                items.add(toggle(0, "Disable number rounding", "Display exact counts (1,234 instead of 1.2K)", null, SerGramConfig.KEY_DISABLE_NUMBER_ROUNDING, false));
                items.add(valueRow(0, "Clock format (Details & History)", SerGramConfig.getClockFormatLabel(), "pick_clock_format"));
                items.add(toggle(0, "Show seconds in Details & History", "Include :ss in timestamps across Details, History & Last Seen", null, SerGramConfig.KEY_SHOW_SECONDS, true));
                items.add(toggle(0, "Save edit history", "Record previous versions before edits with word diff", null, SerGramConfig.KEY_TRACK_EDITS, false));
                items.add(toggle(0, "Clean distorted text", "Automatically tidy glitchy incoming text", null, SerGramConfig.KEY_ZALGO_FILTER, true));
                items.add(action(R.drawable.msg2_autodelete, "Open Edit & Deleted History", "Search, filter, copy, and translate saved entries", "open_history"));
                break;
            case PAGE_CH_INPUT:
                header = "Input Bar & Sending";
                items.add(valueRow(0, "Chat input text size", SerGramConfig.getChatInputTextSize() + " dp", "pick_input_text_size"));
                items.add(valueRow(0, "Chat input max lines", SerGramConfig.getChatInputMaxLines() + " lines", "pick_input_max_lines"));
                items.add(toggle(0, "Built-in calculator (=2+2)", "Evaluate math expressions before sending", null, SerGramConfig.KEY_CALCULATOR, true));
                items.add(toggle(0, "Disable link previews", "Don't generate webpage previews when sending links", null, SerGramConfig.KEY_DISABLE_LINK_PREVIEWS, false));
                items.add(toggle(0, "Send silently in Ghost Mode", "Deliver messages without ringing the recipient", null, SerGramConfig.KEY_SEND_SILENT_GHOST, false));
                items.add(toggle(0, "Send as scheduled in Ghost Mode", "Delay outgoing messages ~12s so you stay hidden online", null, SerGramConfig.KEY_SEND_SCHEDULED_GHOST, false));
                items.add(toggle(0, "Clean outgoing links", "Remove tracking parameters before sending URLs", null, SerGramConfig.KEY_CLEAN_URLS_PASTE, true));
                items.add(toggle(0, "Confirm before stickers", "Ask before sending a sticker by tap", null, SerGramConfig.KEY_CONFIRM_STICKER, false));
                items.add(toggle(0, "Confirm before GIFs", "Ask before sending a GIF by tap", null, SerGramConfig.KEY_CONFIRM_GIF, false));
                note = "Input text size and max lines take effect when opening a chat.";
                break;
            case PAGE_CH_MENUS:
                header = "Quick Actions";
                items.add(toggle(0, "Quick translate shortcuts", "Enable translate options in chat menu", null, SerGramConfig.KEY_QUICK_TRANSLATE, true));
                items.add(valueRow(R.drawable.settings_language, "Translate language", SerGramConfig.getTranslateLang().toUpperCase(Locale.US), "pick_lang"));
                items.add(action(R.drawable.msg2_permissions, "Re-lock all chats now", SerGramConfig.getLockedChatIds().size() + " chat(s) locked", "relock_chats"));
                break;
            case PAGE_CH_FORWARD:
                header = "Forwarding";
                items.add(toggle(0, "Forward without sender name", "Remove the original author header when forwarding", null, SerGramConfig.KEY_FORWARD_NO_QUOTE, false));
                items.add(toggle(0, "Save & forward protected content", "Bypass forwarding locks in restricted chats", null, SerGramConfig.KEY_BYPASS_NO_FORWARDS, false));
                break;
            case PAGE_CH_REACTIONS:
                header = "Reactions, Emoji & Stickers";
                items.add(toggle(0, "Local Custom Emoji", "Send tg://emoji links on non-Premium & render original Custom Emoji in SerGram", null, SerGramConfig.KEY_LOCAL_CUSTOM_EMOJI, true));
                items.add(action(R.drawable.msg_photos, "Custom Emoji Library", SerGramCustomEmoji.exportSummary() + " · Browse, add & pick Custom Emoji", "open_custom_emoji"));
                items.add(toggle(0, "Use system emoji", "Render emojis with your device font instead of built-in style", null, SerGramConfig.KEY_USE_SYSTEM_EMOJI, false));
                items.add(toggle(0, "Hide trending stickers", "Stop loading promoted/featured sticker packs", null, SerGramConfig.KEY_HIDE_TRENDING_STICKERS, false));
                items.add(toggle(0, "Unlimited favorite stickers & GIFs", "Raise local caps for favorite/recent stickers and GIFs", null, SerGramConfig.KEY_UNLIMITED_FAV_STICKERS, false));
                items.add(toggle(0, "Hide reactions on messages", "Hide reaction chips under chat bubbles", null, SerGramConfig.KEY_HIDE_MSG_REACTIONS, false));
                items.add(toggle(0, "Confirm before sending stickers", "Prevent accidental sticker taps in chats", null, SerGramConfig.KEY_CONFIRM_STICKER, false));
                items.add(toggle(0, "Confirm before sending GIFs", "Prevent accidental GIF taps in chats", null, SerGramConfig.KEY_CONFIRM_GIF, false));
                break;
            case PAGE_CH_LINKS:
                header = "Links & Privacy";
                items.add(toggle(0, "Clean tracking links (opening)", "Strip utm_*, fbclid, igsh, si and similar tags", null, SerGramConfig.KEY_CLEAN_URLS, true));
                items.add(toggle(0, "Clean tracking links (sending)", "Strip tracking parameters from outgoing messages", null, SerGramConfig.KEY_CLEAN_URLS_PASTE, true));
                items.add(toggle(0, "Disable link previews", "Prevent webpage link preview cards when sending", null, SerGramConfig.KEY_DISABLE_LINK_PREVIEWS, false));
                items.add(toggle(0, "Prefer external browser", "Open web links outside the in-app viewer", null, SerGramConfig.KEY_EXTERNAL_LINKS, false));
                break;

            case PAGE_MC_PHOTOS:
                header = "Photos & Video";
                items.add(toggle(0, "Remove photo EXIF details", "Strip location, device, and time metadata from JPEGs", null, SerGramConfig.KEY_STRIP_EXIF, true));
                items.add(toggle(0, "Disable volume keys playing videos", "Don't start video playback with sound when pressing volume buttons", null, SerGramConfig.KEY_DISABLE_VOLUME_PLAY_VIDEO, false));
                items.add(toggle(0, "Save any story", "Allow saving and screenshotting stories even when restricted", null, SerGramConfig.KEY_SAVE_ANY_STORY, false));
                items.add(toggle(0, "Allow screenshots everywhere", "Capture screens in secret chats and protected media", null, SerGramConfig.KEY_ALLOW_SCREENSHOTS, false));
                items.add(toggle(0, "Save protected media", "Enable saving from restricted channels and groups", null, SerGramConfig.KEY_BYPASS_NO_FORWARDS, false));
                break;
            case PAGE_MC_CAMERA:
                header = "Camera & Media Privacy";
                items.add(toggle(0, "Remove photo metadata (EXIF)", "Automatically strip GPS and camera tags before sending JPEGs", null, SerGramConfig.KEY_STRIP_EXIF, true));
                items.add(toggle(0, "Allow screenshots everywhere", "Allow screen captures in protected chats and media", null, SerGramConfig.KEY_ALLOW_SCREENSHOTS, false));
                break;
            case PAGE_MC_VOICE:
                header = "Voice & Audio";
                items.add(toggle(0, "Silent send in Ghost Mode", "Send audio messages without notification sound", null, SerGramConfig.KEY_SEND_SILENT_GHOST, false));
                items.add(toggle(0, "Hide recording indicator", "Don't broadcast recording status while Ghost Mode is active", null, SerGramConfig.KEY_HIDE_TYPING, false));
                items.add(toggle(0, "Do not mark voice/video played", "Prevent played receipts on voice and video notes in Ghost Mode", null, SerGramConfig.KEY_HIDE_PLAYED_MEDIA, true));
                break;
            case PAGE_MC_CALLS:
                header = "Calls & IP Protection";
                items.add(toggle(0, "Force private relay (hide IP)", "Route calls through relay servers instead of direct peer-to-peer", null, SerGramConfig.KEY_FORCE_CALL_RELAY, false));
                items.add(toggle(0, "Confirm before placing calls", "Ask for confirmation before starting a call", null, SerGramConfig.KEY_CONFIRM_CALL, false));
                note = "Forcing relay servers helps protect your IP address during calls with contacts or strangers.";
                break;

            case PAGE_PR_GHOST:
                header = "Ghost Mode";
                items.add(toggle(0, "Enable Ghost Mode", "Master switch for all stealth options below", null, SerGramConfig.KEY_GHOST_MODE, false));
                items.add(toggle(0, "Do not send read receipts", "Keep chats unread until you mark them manually", null, SerGramConfig.KEY_HIDE_READ, false));
                items.add(toggle(0, "Do not mark voice & video played", "Keep voice messages and round videos unplayed", null, SerGramConfig.KEY_HIDE_PLAYED_MEDIA, true));
                items.add(toggle(0, "Do not send story views", "View stories anonymously without incrementing view count", null, SerGramConfig.KEY_HIDE_STORY_VIEWS, true));
                items.add(toggle(0, "Do not send post views", "Avoid adding channel posts to the view queue", null, SerGramConfig.KEY_HIDE_POST_VIEWS, false));
                items.add(toggle(0, "Hide typing & recording", "Don't broadcast typing or recording activity", null, SerGramConfig.KEY_HIDE_TYPING, false));
                items.add(toggle(0, "Stay offline", "Avoid showing online status automatically", null, SerGramConfig.KEY_HIDE_ONLINE, false));
                items.add(toggle(0, "Send silently", "Deliver messages quietly while Ghost Mode is active", null, SerGramConfig.KEY_SEND_SILENT_GHOST, false));
                items.add(toggle(0, "Send as scheduled", "Schedule outgoing messages ~12s ahead so you stay hidden", null, SerGramConfig.KEY_SEND_SCHEDULED_GHOST, false));
                items.add(toggle(0, "Show Ghost icon in chat header", "Display a ghost icon beside chat names while active", null, SerGramConfig.KEY_GHOST_HEADER_BADGE, true));
                items.add(valueRow(0, "Per-chat overrides", SerGramConfig.getGhostOverrideCountLabel(), "ghost_overrides"));
                note = "Enable the master Ghost Mode switch first. You can exclude any chat from Ghost read-hiding inside its top-right menu.";
                break;
            case PAGE_PR_DELETED:
                header = "Deleted & Edited Messages";
                items.add(toggle(0, "Keep deleted messages", "Retain messages removed by the sender", null, SerGramConfig.KEY_ANTI_DELETE, false));
                items.add(toggle(0, "Semi-transparent deleted messages", "Slightly dim preserved deleted messages in chat", null, SerGramConfig.KEY_SEMI_TRANSPARENT_DELETED, false));
                items.add(toggle(0, "Save my own deleted messages", "Also keep messages you deleted yourself", null, SerGramConfig.KEY_SAVE_MY_OWN_DELETED, true));
                items.add(toggle(0, "Show styled Deleted badge", "Render an inline pill badge on deleted messages", null, SerGramConfig.KEY_DELETED_BADGE, false));
                items.add(valueRow(0, "Deleted mark style", SerGramConfig.getDeletedMarkStyleLabel(), "pick_deleted_style"));
                items.add(valueRow(0, "Deleted mark color", SerGramConfig.DELETED_MARK_COLOR_LABELS[SerGramConfig.getDeletedMarkColorIndex()], "pick_deleted_color"));
                items.add(toggle(0, "Track edit history", "Save all message revisions (tap Edit history on any message)", null, SerGramConfig.KEY_TRACK_EDITS, false));
                items.add(toggle(0, "Highlight changes (diff)", "Underline added words and strike removed words in edit history", null, SerGramConfig.KEY_HIGHLIGHT_EDIT_DIFF, true));
                items.add(toggle(0, "Compact edit label", "Show compact ✎ icon beside edited message times", null, SerGramConfig.KEY_COMPACT_EDIT_LABEL, false));
                items.add(toggle(0, "Do not mark one-time media viewed", "Block read receipts when opening secret/one-time media", null, SerGramConfig.KEY_DONT_MARK_SECRET_VIEWED, false));
                items.add(toggle(0, "Save last seen", "Cache the last exact seen time shown on visited profiles", null, SerGramConfig.KEY_SAVE_LAST_SEEN, false));
                items.add(toggle(0, "Save user info history", "Log name, username and phone changes on visited profiles", null, SerGramConfig.KEY_SAVE_USER_INFO, false));
                items.add(action(R.drawable.msg2_autodelete, "View history", "Browse, search, copy, and translate saved entries", "open_history"));
                note = "Private chats and channels are tracked separately so message labels never collide.";
                break;
            case PAGE_PR_PASSCODE:
                header = "Locked Chats & Security";
                items.add(toggle(0, "Auto re-lock in background", "Require device unlock again after leaving SerGram", null, SerGramConfig.KEY_AUTO_RELOCK_CHATS, true));
                items.add(toggle(0, "Hide preview in chat list", "Show \"Locked chat · Message hidden\" in main list", null, SerGramConfig.KEY_HIDE_LOCKED_PREVIEW, true));
                items.add(toggle(0, "Hide content in notifications", "Keep message text hidden on lock screen alerts", null, SerGramConfig.KEY_HIDE_LOCKED_NOTIF, true));
                items.add(action(R.drawable.msg2_permissions, "Re-lock all unlocked chats", SerGramConfig.getLockedChatIds().size() + " protected chat(s)", "relock_chats"));
                note = "Open any chat menu and tap \"Lock / Unlock chat\" to protect it with your device PIN or biometrics.";
                break;
            case PAGE_PR_ANONYMITY:
                header = "Anonymity";
                items.add(toggle(0, "Hide phone number", "Show \"Mobile hidden\" in your Settings profile", null, SerGramConfig.KEY_HIDE_PHONE, false));
                items.add(toggle(0, "Hide account in system", "Prevent SerGram from creating an Android system account", null, SerGramConfig.KEY_HIDE_SYSTEM_ACCOUNT, false));
                items.add(toggle(0, "Streamer mode", "Block screen capture, hide phone number & mask locked alerts", "new", SerGramConfig.KEY_STREAMER_MODE, false));
                items.add(toggle(0, "Disable sensitive filter", "Bypass client-side blur and warning filters on sensitive content", null, SerGramConfig.KEY_DISABLE_SENSITIVE_FILTER, false));
                items.add(toggle(0, "Disable uploading drafts", "Keep message drafts local on this device only", null, SerGramConfig.KEY_DISABLE_UPLOAD_DRAFTS, false));
                items.add(toggle(0, "Remove photo metadata (EXIF)", "Strip location and device tags before upload", null, SerGramConfig.KEY_STRIP_EXIF, true));
                items.add(toggle(0, "Force private relay for calls", "Prevent direct peer-to-peer IP exposure", null, SerGramConfig.KEY_FORCE_CALL_RELAY, false));
                items.add(toggle(0, "Clean tracking links (opening)", "Remove referral and tracking tokens from opened URLs", null, SerGramConfig.KEY_CLEAN_URLS, true));
                items.add(toggle(0, "Clean tracking links (sending)", "Remove tracking parameters before sending URLs", null, SerGramConfig.KEY_CLEAN_URLS_PASTE, true));
                items.add(toggle(0, "Forward without sender name", "Forward content without quoting its source", null, SerGramConfig.KEY_FORWARD_NO_QUOTE, false));
                break;

            case PAGE_NW_NOTIFS:
                header = "Notification Privacy";
                items.add(toggle(0, "Hide locked chat notifications", "Replace locked chat alerts with generic text", null, SerGramConfig.KEY_HIDE_LOCKED_NOTIF, true));
                items.add(toggle(0, "Hide locked chat preview", "Mask previews directly inside the chat list", null, SerGramConfig.KEY_HIDE_LOCKED_PREVIEW, true));
                items.add(toggle(0, "Send silently in Ghost Mode", "Send outgoing messages without alert sound", null, SerGramConfig.KEY_SEND_SILENT_GHOST, false));
                break;
            case PAGE_NW_DOWNLOADS:
                header = "Links & Downloads";
                items.add(toggle(0, "Clean tracking links", "Strip tracking tokens before opening URLs", null, SerGramConfig.KEY_CLEAN_URLS, true));
                items.add(toggle(0, "Prefer external browser", "Open web links in your default browser", null, SerGramConfig.KEY_EXTERNAL_LINKS, false));
                break;
            case PAGE_NW_PROXY:
                header = "Call Privacy";
                items.add(toggle(0, "Force private relay for calls", "Hide your real IP during voice and video calls", null, SerGramConfig.KEY_FORCE_CALL_RELAY, false));
                note = "For full messaging proxy servers, use SerGram's built-in Data and Storage → Proxy Settings.";
                break;

            case PAGE_SY_BACKUP:
                header = "Backup & Restore";
                items.add(action(R.drawable.msg_copy, "Export backup (JSON)", "Copy or share all preferences, filters & locked chats", "export_backup"));
                items.add(action(R.drawable.msg_edit, "Restore backup (JSON)", "Paste a saved backup to restore everything", "import_backup"));
                items.add(action(R.drawable.msg_delete, "Reset all SerGram settings", "Return all toggles to their default state", "reset_all"));
                break;
            case PAGE_SY_CACHE:
                header = "Storage & Sessions";
                items.add(action(R.drawable.msg_delete, "Clear edit & deleted history", "Remove all locally saved edits and deleted markers", "clear_history"));
                items.add(action(R.drawable.msg2_permissions, "Clear unlocked chat sessions", "Lock all currently unlocked chats immediately", "relock_chats"));
                items.add(action(R.drawable.msg_search, "Manage message filters", "View or remove saved text filter rules", "open_filters"));
                break;
            case PAGE_SY_PERF:
                header = "Performance";
                items.add(toggle(0, "Auto-limit history size", "Keep saved edit & deleted history light and fast over time", null, SerGramConfig.KEY_AUTO_LIMIT_HISTORY, true));
                items.add(toggle(0, "Compact card spacing", "Use tighter list layout for quicker browsing", null, SerGramConfig.KEY_COMPACT_SETTINGS, false));
                break;

            default:
                break;
        }

        addCard(context, header, items);
        if (!TextUtils.isEmpty(note)) {
            addFooterNote(context, note);
        }
    }

    private void renderSearchResults(Context context, String rawQuery) {
        contentContainer.removeAllViews();
        String q = rawQuery != null ? rawQuery.trim().toLowerCase(Locale.US) : "";
        if (q.isEmpty()) {
            addFooterNote(context, "Type to search Ghost Mode, privacy, calls, links, backup, updates...");
            return;
        }
        List<SettingItem> matches = new ArrayList<>();
        for (SettingItem item : collectSearchableItems()) {
            String hay = (item.title + " " + (item.subtitle != null ? item.subtitle : "")).toLowerCase(Locale.US);
            if (hay.contains(q)) {
                matches.add(item);
            }
        }
        if (matches.isEmpty()) {
            addFooterNote(context, "No matching settings found for \"" + rawQuery.trim() + "\".");
            return;
        }
        addCard(context, "Search results (" + matches.size() + ")", matches);
    }

    private List<SettingItem> collectSearchableItems() {
        List<SettingItem> all = new ArrayList<>();
        all.add(toggle(R.drawable.msg_silent, "Ghost Mode", "Master stealth switch", null, SerGramConfig.KEY_GHOST_MODE, false));
        all.add(toggle(0, "Live Typing", "Mutual live draft preview bubble while typing", null, SerGramConfig.KEY_LIVE_TYPING, false));
        all.add(toggle(0, "Local Custom Emoji", "Use & render Custom Emoji locally without Premium", null, SerGramConfig.KEY_LOCAL_CUSTOM_EMOJI, true));
        all.add(action(R.drawable.msg_photos, "Custom Emoji Library", "Browse and add saved Custom Emoji", "open_custom_emoji"));
        all.add(action(R.drawable.settings_account, "Profile Customization", "Colors, gradients, emoji & badges editor", "open_profile_editor"));
        all.add(toggle(0, "Ghost icon in chat header", "Show ghost beside chat name in Ghost Mode", null, SerGramConfig.KEY_GHOST_HEADER_BADGE, true));
        all.add(toggle(0, "Hide read receipts", "Keep chats unread until marked manually", null, SerGramConfig.KEY_HIDE_READ, false));
        all.add(toggle(0, "Do not mark voice & video played", "Keep voice and video notes unplayed", null, SerGramConfig.KEY_HIDE_PLAYED_MEDIA, true));
        all.add(toggle(0, "Do not send story views", "View stories anonymously", null, SerGramConfig.KEY_HIDE_STORY_VIEWS, true));
        all.add(toggle(0, "Do not send post views", "Avoid sending channel post views", null, SerGramConfig.KEY_HIDE_POST_VIEWS, false));
        all.add(toggle(0, "Hide typing & recording", "Hide typing status", null, SerGramConfig.KEY_HIDE_TYPING, false));
        all.add(toggle(0, "Stay offline", "Avoid online status updates", null, SerGramConfig.KEY_HIDE_ONLINE, false));
        all.add(toggle(0, "Hide online dot", "Hide green dot in chat list", null, SerGramConfig.KEY_HIDE_ONLINE_DOT, false));
        all.add(toggle(0, "Send silently in Ghost Mode", "No notification sound", null, SerGramConfig.KEY_SEND_SILENT_GHOST, false));
        all.add(toggle(0, "Send as scheduled in Ghost Mode", "Delay messages ~12s to stay offline", null, SerGramConfig.KEY_SEND_SCHEDULED_GHOST, false));
        all.add(valueRow(0, "Per-chat Ghost overrides", SerGramConfig.getGhostOverrideCountLabel(), "ghost_overrides"));
        all.add(toggle(0, "Show account ID, date & country", "Display profile ID, creation estimate, DC & country", null, SerGramConfig.KEY_SHOW_ACCOUNT_INFO, true));
        all.add(valueRow(0, "Show ID in profile", SerGramConfig.getProfileIdFormatLabel(), "pick_id_format"));
        all.add(toggle(0, "Show registration date & DC", "Estimated creation date and data center", null, SerGramConfig.KEY_SHOW_REG_DATE_DC, true));
        all.add(toggle(0, "Show country under phone number", "Detect country from visible phone", null, SerGramConfig.KEY_SHOW_PHONE_COUNTRY, true));
        all.add(toggle(0, "Hide Gift action button", "Remove gift button from profiles and chats", null, SerGramConfig.KEY_HIDE_GIFT_BUTTON, false));
        all.add(toggle(0, "Hide wallet balance", "Hide Stars & TON balance rows", null, SerGramConfig.KEY_HIDE_WALLET_BALANCE, false));
        all.add(toggle(0, "Keep deleted messages", "Anti-delete protection", null, SerGramConfig.KEY_ANTI_DELETE, false));
        all.add(toggle(0, "Semi-transparent deleted messages", "Dim deleted messages in chats", null, SerGramConfig.KEY_SEMI_TRANSPARENT_DELETED, false));
        all.add(toggle(0, "Save my own deleted messages", "Keep messages you deleted yourself", null, SerGramConfig.KEY_SAVE_MY_OWN_DELETED, true));
        all.add(toggle(0, "Show styled Deleted badge", "Mark deleted messages cleanly", null, SerGramConfig.KEY_DELETED_BADGE, false));
        all.add(valueRow(0, "Deleted mark style", SerGramConfig.getDeletedMarkStyleLabel(), "pick_deleted_style"));
        all.add(valueRow(0, "Deleted mark color", SerGramConfig.DELETED_MARK_COLOR_LABELS[SerGramConfig.getDeletedMarkColorIndex()], "pick_deleted_color"));
        all.add(toggle(0, "Track edit history", "Save message edits before changes", null, SerGramConfig.KEY_TRACK_EDITS, false));
        all.add(toggle(0, "Highlight changes (diff)", "Underline added & strike removed words", null, SerGramConfig.KEY_HIGHLIGHT_EDIT_DIFF, true));
        all.add(toggle(0, "Compact edit label", "Show compact ✎ icon", null, SerGramConfig.KEY_COMPACT_EDIT_LABEL, false));
        all.add(toggle(0, "Do not mark one-time media viewed", "Keep secret media unviewed", null, SerGramConfig.KEY_DONT_MARK_SECRET_VIEWED, false));
        all.add(toggle(0, "Save last seen", "Cache last exact seen time", null, SerGramConfig.KEY_SAVE_LAST_SEEN, false));
        all.add(toggle(0, "Save user info history", "Log name, username & phone changes", null, SerGramConfig.KEY_SAVE_USER_INFO, false));
        all.add(action(R.drawable.msg2_autodelete, "Edit & Deleted History", "Browse saved messages", "open_history"));
        all.add(toggle(0, "Forward without sender name", "Forward without quote", null, SerGramConfig.KEY_FORWARD_NO_QUOTE, false));
        all.add(toggle(0, "Protected chats", "Save and forward restricted content", null, SerGramConfig.KEY_BYPASS_NO_FORWARDS, false));
        all.add(toggle(0, "Save any story", "Allow saving and screenshotting restricted stories", null, SerGramConfig.KEY_SAVE_ANY_STORY, false));
        all.add(toggle(0, "Allow screenshots", "Disable screenshot restriction", null, SerGramConfig.KEY_ALLOW_SCREENSHOTS, false));
        all.add(toggle(0, "Streamer mode", "Block screenshots, hide phone & mask alerts", null, SerGramConfig.KEY_STREAMER_MODE, false));
        all.add(toggle(0, "Hide account in system", "Skip Android system account sync", null, SerGramConfig.KEY_HIDE_SYSTEM_ACCOUNT, false));
        all.add(toggle(0, "Disable sensitive filter", "Bypass sensitive content blur", null, SerGramConfig.KEY_DISABLE_SENSITIVE_FILTER, false));
        all.add(toggle(0, "Disable uploading drafts", "Keep message drafts local", null, SerGramConfig.KEY_DISABLE_UPLOAD_DRAFTS, false));
        all.add(toggle(0, "Local SerGram Premium", "Client-side Premium perks", null, SerGramConfig.KEY_LOCAL_PREMIUM, false));
        all.add(toggle(0, "Unlimited favorite stickers & GIFs", "Raise local sticker/GIF caps", null, SerGramConfig.KEY_UNLIMITED_FAV_STICKERS, false));
        all.add(toggle(0, "Hide sponsored ads", "Remove channel ads", null, SerGramConfig.KEY_BLOCK_SPONSORED, false));
        all.add(toggle(0, "Hide proxy sponsor chat", "Hide pinned proxy sponsor channel", null, SerGramConfig.KEY_HIDE_PROXY_SPONSOR, false));
        all.add(toggle(0, "Hide all Premium promos", "Remove Premium upsells and purchase prompts", null, SerGramConfig.KEY_HIDE_PREMIUM, false));
        all.add(toggle(0, "Hide Stories bar", "Hide top Stories strip", null, SerGramConfig.KEY_HIDE_STORIES, false));
        all.add(toggle(0, "Hide phone number", "Show Mobile hidden", null, SerGramConfig.KEY_HIDE_PHONE, false));
        all.add(toggle(0, "Remove photo EXIF details", "Strip camera and GPS metadata", null, SerGramConfig.KEY_STRIP_EXIF, true));
        all.add(toggle(0, "Disable volume keys playing videos", "Prevent volume keys starting video sound", null, SerGramConfig.KEY_DISABLE_VOLUME_PLAY_VIDEO, false));
        all.add(toggle(0, "Force private relay for calls", "Hide IP address during calls", null, SerGramConfig.KEY_FORCE_CALL_RELAY, false));
        all.add(toggle(0, "Confirm before placing calls", "Call confirmation prompt", null, SerGramConfig.KEY_CONFIRM_CALL, false));
        all.add(toggle(0, "Confirm before stickers", "Sticker confirmation", null, SerGramConfig.KEY_CONFIRM_STICKER, false));
        all.add(toggle(0, "Confirm before GIFs", "GIF confirmation", null, SerGramConfig.KEY_CONFIRM_GIF, false));
        all.add(toggle(0, "Use system emoji", "Use device emoji font", null, SerGramConfig.KEY_USE_SYSTEM_EMOJI, false));
        all.add(toggle(0, "Hide trending stickers", "Hide featured sticker packs", null, SerGramConfig.KEY_HIDE_TRENDING_STICKERS, false));
        all.add(toggle(0, "Hide reactions on messages", "Hide reaction chips under bubbles", null, SerGramConfig.KEY_HIDE_MSG_REACTIONS, false));
        all.add(valueRow(0, "Chat input text size", SerGramConfig.getChatInputTextSize() + " dp", "pick_input_text_size"));
        all.add(valueRow(0, "Chat input max lines", SerGramConfig.getChatInputMaxLines() + " lines", "pick_input_max_lines"));
        all.add(toggle(0, "Disable link previews", "No webpage preview cards", null, SerGramConfig.KEY_DISABLE_LINK_PREVIEWS, false));
        all.add(toggle(0, "Disable number rounding", "Exact counts instead of K/M", null, SerGramConfig.KEY_DISABLE_NUMBER_ROUNDING, false));
        all.add(valueRow(0, "Clock format", SerGramConfig.getClockFormatLabel(), "pick_clock_format"));
        all.add(toggle(0, "Show seconds in Details & History", "Include seconds in timestamps", null, SerGramConfig.KEY_SHOW_SECONDS, true));
        all.add(toggle(0, "Show media size in Details", "Show file size and resolution", null, SerGramConfig.KEY_SHOW_MEDIA_SIZE, true));
        all.add(toggle(0, "Auto re-lock chats", "Re-lock in background", null, SerGramConfig.KEY_AUTO_RELOCK_CHATS, true));
        all.add(toggle(0, "Hide locked chat previews", "Hide preview in chat list", null, SerGramConfig.KEY_HIDE_LOCKED_PREVIEW, true));
        all.add(toggle(0, "Hide locked chat notifications", "Hide text on lock screen", null, SerGramConfig.KEY_HIDE_LOCKED_NOTIF, true));
        all.add(toggle(0, "Clean tracking links (opening)", "Strip utm_*, fbclid, igsh, si", null, SerGramConfig.KEY_CLEAN_URLS, true));
        all.add(toggle(0, "Clean tracking links (sending)", "Strip tracking params on send", null, SerGramConfig.KEY_CLEAN_URLS_PASTE, true));
        all.add(toggle(0, "Prefer external browser", "Open web links outside the in-app viewer", null, SerGramConfig.KEY_EXTERNAL_LINKS, false));
        all.add(toggle(0, "Clean distorted text", "Remove zalgo combining marks", null, SerGramConfig.KEY_ZALGO_FILTER, true));
        all.add(toggle(0, "Built-in calculator (=2+2)", "Compute math before sending", null, SerGramConfig.KEY_CALCULATOR, true));
        all.add(toggle(0, "Quick translator", "Translate drafts and messages", null, SerGramConfig.KEY_QUICK_TRANSLATE, true));
        all.add(valueRow(R.drawable.settings_language, "Target language", SerGramConfig.getTranslateLang().toUpperCase(Locale.US), "pick_lang"));
        all.add(action(R.drawable.msg_search, "Manage message filters", "Add or delete filter rules", "open_filters"));
        all.add(toggle(0, "Auto-limit history size", "Keep saved history light and fast", null, SerGramConfig.KEY_AUTO_LIMIT_HISTORY, true));
        all.add(toggle(0, "Compact card spacing", "Denser settings layout", null, SerGramConfig.KEY_COMPACT_SETTINGS, false));
        all.add(toggle(0, "Automatically check for updates", "Check for new SerGram releases daily", null, SerGramConfig.KEY_AUTO_CHECK_UPDATES, true));
        all.add(action(R.drawable.msg_copy, "Export backup (JSON)", "Save all settings", "export_backup"));
        all.add(action(R.drawable.msg_edit, "Restore backup (JSON)", "Import saved settings", "import_backup"));
        all.add(action(R.drawable.msg_delete, "Reset all SerGram settings", "Reset to defaults", "reset_all"));
        all.add(action(R.drawable.settings_features, "Check for updates", "Check latest SerGram release", "check_updates"));
        all.add(nav(R.drawable.msg_info, "About", "Developer: " + SerGramConfig.DEVELOPER_NAME + " (" + SerGramConfig.CONTACT_HANDLE + ")", null, PAGE_ABOUT));
        return all;
    }

    private void handleClick(Context context, SettingItem item, View anchor) {
        if (!TextUtils.isEmpty(item.targetPage)) {
            presentFragment(new SerGramSettingsActivity(item.targetPage));
            return;
        }
        String a = item.actionId;
        if (a == null) {
            return;
        }
        switch (a) {
            case "whats_new":
                showWhatsNewDialog(context);
                break;
            case "pick_lang":
                showLanguageDialog(context);
                break;
            case "pick_id_format":
                showSingleChoicePicker(context, "Profile ID format", SerGramConfig.PROFILE_ID_FORMAT_LABELS,
                    "raw".equals(SerGramConfig.getProfileIdFormat()) ? 1 : 0,
                    which -> SerGramConfig.setString(SerGramConfig.KEY_PROFILE_ID_FORMAT, SerGramConfig.PROFILE_ID_FORMAT_IDS[which]));
                break;
            case "pick_deleted_style": {
                String cur = SerGramConfig.getDeletedMarkStyle();
                int idx = 0;
                for (int i = 0; i < SerGramConfig.DELETED_MARK_STYLE_IDS.length; i++) {
                    if (SerGramConfig.DELETED_MARK_STYLE_IDS[i].equals(cur)) { idx = i; break; }
                }
                showSingleChoicePicker(context, "Deleted mark style", SerGramConfig.DELETED_MARK_STYLES, idx,
                    which -> SerGramConfig.setString(SerGramConfig.KEY_DELETED_MARK_STYLE, SerGramConfig.DELETED_MARK_STYLE_IDS[which]));
                break;
            }
            case "pick_deleted_color":
                showSingleChoicePicker(context, "Deleted mark color", SerGramConfig.DELETED_MARK_COLOR_LABELS,
                    SerGramConfig.getDeletedMarkColorIndex(),
                    SerGramConfig::setDeletedMarkColorIndex);
                break;
            case "pick_clock_format": {
                String cur = SerGramConfig.getClockFormat();
                int idx = 0;
                for (int i = 0; i < SerGramConfig.CLOCK_FORMAT_IDS.length; i++) {
                    if (SerGramConfig.CLOCK_FORMAT_IDS[i].equals(cur)) { idx = i; break; }
                }
                showSingleChoicePicker(context, "Clock format", SerGramConfig.CLOCK_FORMAT_LABELS, idx,
                    which -> SerGramConfig.setString(SerGramConfig.KEY_CLOCK_FORMAT, SerGramConfig.CLOCK_FORMAT_IDS[which]));
                break;
            }
            case "pick_input_text_size": {
                String[] opts = new String[13];
                for (int i = 0; i < opts.length; i++) opts[i] = (14 + i) + " dp";
                int idx = Math.max(0, Math.min(12, SerGramConfig.getChatInputTextSize() - 14));
                showSingleChoicePicker(context, "Chat input text size", opts, idx,
                    which -> SerGramConfig.setChatInputTextSize(14 + which));
                break;
            }
            case "pick_input_max_lines": {
                String[] opts = new String[10];
                for (int i = 0; i < opts.length; i++) opts[i] = (3 + i) + " lines";
                int idx = Math.max(0, Math.min(9, SerGramConfig.getChatInputMaxLines() - 3));
                showSingleChoicePicker(context, "Chat input max lines", opts, idx,
                    which -> SerGramConfig.setChatInputMaxLines(3 + which));
                break;
            }
            case "ghost_overrides":
                showGhostOverridesDialog(context);
                break;
            case "open_history":
                presentFragment(new SerGramHistoryActivity());
                break;
            case "open_custom_emoji":
                presentFragment(new SerGramCustomEmojiActivity());
                break;
            case "open_profile_editor":
                presentFragment(new SerGramProfileEditorActivity());
                break;
            case "reset_live_typing":
                SerGramLiveTyping.clearPeerRejectCache();
                Toast.makeText(context, SerGramLiveTyping.getDiagnosticSummary(), Toast.LENGTH_SHORT).show();
                rebuildContent(context);
                break;
            case "open_filters":
                presentFragment(new SerGramFiltersActivity());
                break;
            case "relock_chats":
                SerGramConfig.clearUnlockedSessions();
                Toast.makeText(context, "All protected chats are now locked again.", Toast.LENGTH_SHORT).show();
                rebuildContent(context);
                break;
            case "export_backup":
                showExportDialog(context);
                break;
            case "import_backup":
                showImportDialog(context);
                break;
            case "clear_history":
                confirmClearHistory(context);
                break;
            case "reset_all":
                confirmResetAll(context);
                break;
            case "check_updates":
                if (getParentActivity() != null) {
                    SerGramConfig.checkForUpdate(getParentActivity());
                    if (PAGE_ABOUT.equals(pageId)) {
                        rebuildContent(context);
                    }
                }
                break;
            case "open_contact":
                SerGramConfig.openExternalUrl(context, SerGramConfig.CONTACT_URL);
                break;
            case "open_channel":
                SerGramConfig.openExternalUrl(context, SerGramConfig.CHANNEL_URL);
                break;
            case "developer_info":
                new AlertDialog.Builder(context)
                    .setTitle("Developer")
                    .setMessage("SerGram is created and maintained by " + SerGramConfig.DEVELOPER_NAME + ".\n\nContact: " + SerGramConfig.CONTACT_HANDLE + "\nUpdates: " + SerGramConfig.CHANNEL_HANDLE)
                    .setPositiveButton("Open Channel", (d, w) -> SerGramConfig.openExternalUrl(context, SerGramConfig.CHANNEL_URL))
                    .setNeutralButton("Contact", (d, w) -> SerGramConfig.openExternalUrl(context, SerGramConfig.CONTACT_URL))
                    .setNegativeButton("Close", null)
                    .show();
                break;
            default:
                break;
        }
    }

    private interface IntCallback {
        void onPick(int index);
    }

    private void showSingleChoicePicker(Context context, String title, String[] labels, int current, IntCallback cb) {
        new AlertDialog.Builder(context)
            .setTitle(title)
            .setSingleChoiceItems(labels, current, (d, which) -> {
                cb.onPick(which);
                if (searchActive && searchInput != null) {
                    renderSearchResults(context, searchInput.getText() != null ? searchInput.getText().toString() : "");
                } else {
                    rebuildContent(context);
                }
                d.dismiss();
            })
            .setNegativeButton("Cancel", null)
            .show();
    }

    private void showGhostOverridesDialog(Context context) {
        java.util.Set<String> ids = SerGramConfig.getGhostOverrideIds();
        if (ids.isEmpty()) {
            new AlertDialog.Builder(context)
                .setTitle("Per-chat Ghost overrides")
                .setMessage("No chats excluded yet. Open any chat menu and tap \"Toggle Ghost override (this chat)\" to let that chat receive normal read receipts.")
                .setPositiveButton("OK", null)
                .show();
            return;
        }
        StringBuilder sb = new StringBuilder("Excluded chat IDs (normal read receipts allowed):\n\n");
        for (String id : ids) {
            sb.append("• ").append(id).append("\n");
        }
        new AlertDialog.Builder(context)
            .setTitle("Per-chat Ghost overrides (" + ids.size() + ")")
            .setMessage(sb.toString().trim())
            .setPositiveButton("Clear all", (d, w) -> {
                SerGramConfig.clearGhostOverrides();
                Toast.makeText(context, "Cleared all Ghost overrides", Toast.LENGTH_SHORT).show();
                rebuildContent(context);
            })
            .setNegativeButton("Close", null)
            .show();
    }

    private void showWhatsNewDialog(Context context) {
        String msg = "SerGram " + SerGramConfig.APP_VERSION_LABEL + "\n\n"
            + "• Animated SerGram logo intro splash screen on launch\n"
            + "• Complete SerGram branding across the interface\n"
            + "• Expanded Ghost Mode: hide story views, post views, played voice/video, scheduled ghost send & per-chat overrides\n"
            + "• Enhanced Deleted & Edited messages: word-by-word diff view, customizable mark styles & colors, dim deleted bubbles, save own deleted option, saved last seen & profile change log\n"
            + "• Profile upgrades: ID format picker, DC & registration date, phone country, hide Gift & wallet balance\n"
            + "• Anonymity & bypass: Streamer mode, hide system account, disable sensitive filter, local draft mode, save any story, local Premium, unlimited sticker/GIF caps & hide proxy sponsor\n"
            + "• Messages, Input & Media: input text size & max lines, disable link previews, exact numbers, clock format, system emoji, hide trending stickers, hide reactions, GIF confirmation & disable volume video play\n"
            + "• Direct developer contact in About: " + SerGramConfig.CONTACT_HANDLE;
        new AlertDialog.Builder(context)
            .setTitle("What's new")
            .setMessage(msg)
            .setPositiveButton("Great", null)
            .show();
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
            .setTitle("Target language")
            .setSingleChoiceItems(SerGramConfig.TRANSLATE_LANG_LABELS, current, (d, which) -> {
                SerGramConfig.setString(SerGramConfig.KEY_TRANSLATE_LANG, SerGramConfig.TRANSLATE_LANG_CODES[which]);
                rebuildContent(context);
                d.dismiss();
            })
            .setNegativeButton("Cancel", null)
            .show();
    }

    private void showExportDialog(Context context) {
        String json = SerGramConfig.exportBackupJson();
        new AlertDialog.Builder(context)
            .setTitle("SerGram Backup")
            .setMessage("Copy or share this backup to keep your preferences, filters, language, and locked chats safe.")
            .setPositiveButton("Copy", (d, w) -> SerGramConfig.copyToClipboard(context, json))
            .setNeutralButton("Share", (d, w) -> {
                Activity act = getParentActivity();
                if (act != null) {
                    SerGramConfig.shareText(act, "SerGram Settings Backup", json);
                }
            })
            .setNegativeButton("Close", null)
            .show();
    }

    private void showImportDialog(Context context) {
        LinearLayout box = new LinearLayout(context);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(20), dp(12), dp(20), dp(4));

        EditText input = new EditText(context);
        input.setHint("Paste SerGram backup here...");
        input.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE);
        input.setMinLines(4);
        input.setMaxLines(10);
        box.addView(input);

        new AlertDialog.Builder(context)
            .setTitle("Restore Backup")
            .setView(box)
            .setPositiveButton("Restore", (d, w) -> {
                String raw = input.getText() != null ? input.getText().toString() : "";
                int count = SerGramConfig.importBackupJson(raw);
                if (count < 0) {
                    Toast.makeText(context, "Invalid backup file", Toast.LENGTH_LONG).show();
                } else {
                    rebuildContent(context);
                    Toast.makeText(context, "Settings restored (" + count + " items)", Toast.LENGTH_LONG).show();
                }
            })
            .setNegativeButton("Cancel", null)
            .show();
    }

    private void confirmClearHistory(Context context) {
        new AlertDialog.Builder(context)
            .setTitle("Clear saved history?")
            .setMessage("All saved edits and deleted message markers will be permanently cleared.")
            .setPositiveButton("Clear", (d, w) -> {
                SerGramConfig.clearHistory();
                Toast.makeText(context, "History cleared", Toast.LENGTH_SHORT).show();
            })
            .setNegativeButton("Cancel", null)
            .show();
    }

    private void confirmResetAll(Context context) {
        new AlertDialog.Builder(context)
            .setTitle("Reset all SerGram settings?")
            .setMessage("This will restore every SerGram preference to its default value.")
            .setPositiveButton("Reset", (d, w) -> {
                SerGramConfig.resetAllSettings();
                rebuildContent(context);
                Toast.makeText(context, "SerGram settings reset", Toast.LENGTH_SHORT).show();
            })
            .setNegativeButton("Cancel", null)
            .show();
    }
}
