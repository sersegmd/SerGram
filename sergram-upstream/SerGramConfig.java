package com.sergram;

import android.content.Context;
import android.content.SharedPreferences;
import android.text.TextUtils;

import org.telegram.messenger.ApplicationLoader;

import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.Locale;

public final class SerGramConfig {

    private static final String PREFS_NAME = "sergram_prefs";

    public static final String KEY_GHOST_MODE = "ghost_mode";
    public static final String KEY_HIDE_READ = "hide_read_receipts";
    public static final String KEY_HIDE_TYPING = "hide_typing";
    public static final String KEY_HIDE_ONLINE = "hide_online";
    public static final String KEY_SEND_SILENT_GHOST = "send_silent_ghost";
    public static final String KEY_ANTI_DELETE = "anti_delete";
    public static final String KEY_BLOCK_SPONSORED = "block_sponsored";
    public static final String KEY_ALLOW_SCREENSHOTS = "allow_screenshots";
    public static final String KEY_BYPASS_NO_FORWARDS = "bypass_no_forwards";
    public static final String KEY_ZALGO_FILTER = "zalgo_filter";
    public static final String KEY_CALCULATOR = "calculator_enabled";

    private static SharedPreferences prefs() {
        return ApplicationLoader.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }

    public static boolean getBool(String key, boolean defaultValue) {
        try {
            return prefs().getBoolean(key, defaultValue);
        } catch (Throwable ignored) {
            return defaultValue;
        }
    }

    public static void setBool(String key, boolean value) {
        try {
            prefs().edit().putBoolean(key, value).apply();
        } catch (Throwable ignored) {
        }
    }

    public static boolean isGhostMode() {
        return getBool(KEY_GHOST_MODE, false);
    }

    public static boolean shouldHideRead() {
        return isGhostMode() && getBool(KEY_HIDE_READ, true);
    }

    public static boolean shouldHideTyping() {
        return isGhostMode() && getBool(KEY_HIDE_TYPING, true);
    }

    public static boolean shouldHideOnline() {
        return isGhostMode() && getBool(KEY_HIDE_ONLINE, true);
    }

    public static boolean shouldSendSilent() {
        return isGhostMode() && getBool(KEY_SEND_SILENT_GHOST, true);
    }

    public static boolean shouldKeepDeleted() {
        return getBool(KEY_ANTI_DELETE, true);
    }

    public static boolean shouldBlockAds() {
        return getBool(KEY_BLOCK_SPONSORED, true);
    }

    public static boolean isAllowScreenshots() {
        return getBool(KEY_ALLOW_SCREENSHOTS, true);
    }

    public static boolean shouldBypassNoForwards() {
        return getBool(KEY_BYPASS_NO_FORWARDS, true);
    }

    public static boolean isZalgoEnabled() {
        return getBool(KEY_ZALGO_FILTER, true);
    }

    public static boolean isCalculatorEnabled() {
        return getBool(KEY_CALCULATOR, true);
    }

    public static String processOutgoingText(String input) {
        if (input == null || input.isEmpty()) {
            return input;
        }
        String result = input;
        if (isCalculatorEnabled()) {
            result = tryCalculate(result);
        }
        if (isZalgoEnabled()) {
            result = cleanZalgo(result);
        }
        return result;
    }

    public static String cleanZalgo(String input) {
        if (TextUtils.isEmpty(input)) {
            return input;
        }
        StringBuilder sb = new StringBuilder(input.length());
        int combiningCount = 0;
        for (int i = 0; i < input.length(); ) {
            int cp = input.codePointAt(i);
            int type = Character.getType(cp);
            boolean isCombining = type == Character.NON_SPACING_MARK
                || type == Character.COMBINING_SPACING_MARK
                || type == Character.ENCLOSING_MARK;
            if (isCombining) {
                combiningCount++;
                if (combiningCount <= 1) {
                    sb.appendCodePoint(cp);
                }
            } else {
                combiningCount = 0;
                sb.appendCodePoint(cp);
            }
            i += Character.charCount(cp);
        }
        return sb.toString();
    }

    public static String tryCalculate(String input) {
        if (input == null) {
            return null;
        }
        String trimmed = input.trim();
        if (!trimmed.startsWith("=") || trimmed.length() < 2) {
            return input;
        }
        String expr = trimmed.substring(1).trim();
        if (expr.isEmpty()) {
            return input;
        }
        try {
            double value = new ExpressionParser(expr).parse();
            if (Double.isNaN(value) || Double.isInfinite(value)) {
                return input;
            }
            String formatted;
            if (Math.abs(value - Math.rint(value)) < 1e-10 && Math.abs(value) < 1e15) {
                formatted = String.valueOf(Math.round(value));
            } else {
                DecimalFormat df = new DecimalFormat("0.######", DecimalFormatSymbols.getInstance(Locale.US));
                formatted = df.format(value);
            }
            return expr + " = " + formatted;
        } catch (RuntimeException ignored) {
            return input;
        }
    }

    private static final class ExpressionParser {
        private final String s;
        private int pos = -1;
        private int ch;

        ExpressionParser(String expr) {
            this.s = expr.replace('×', '*').replace('÷', '/').replace(',', '.');
            nextChar();
        }

        private void nextChar() {
            ch = (++pos < s.length()) ? s.charAt(pos) : -1;
        }

        private boolean eat(int target) {
            while (ch == ' ') {
                nextChar();
            }
            if (ch == target) {
                nextChar();
                return true;
            }
            return false;
        }

        double parse() {
            double x = parseExpression();
            if (pos < s.length()) {
                throw new IllegalArgumentException("Unexpected char");
            }
            return x;
        }

        private double parseExpression() {
            double x = parseTerm();
            for (;;) {
                if (eat('+')) {
                    x += parseTerm();
                } else if (eat('-')) {
                    x -= parseTerm();
                } else {
                    return x;
                }
            }
        }

        private double parseTerm() {
            double x = parseFactor();
            for (;;) {
                if (eat('*')) {
                    x *= parseFactor();
                } else if (eat('/')) {
                    x /= parseFactor();
                } else if (eat('%')) {
                    x %= parseFactor();
                } else {
                    return x;
                }
            }
        }

        private double parseFactor() {
            if (eat('+')) {
                return parseFactor();
            }
            if (eat('-')) {
                return -parseFactor();
            }
            double x;
            int startPos = this.pos;
            if (eat('(')) {
                x = parseExpression();
                if (!eat(')')) {
                    throw new IllegalArgumentException("Missing paren");
                }
            } else if ((ch >= '0' && ch <= '9') || ch == '.') {
                while ((ch >= '0' && ch <= '9') || ch == '.') {
                    nextChar();
                }
                x = Double.parseDouble(s.substring(startPos, this.pos));
            } else {
                throw new IllegalArgumentException("Unexpected token");
            }
            if (eat('^')) {
                x = Math.pow(x, parseFactor());
            }
            return x;
        }
    }
}
