package com.millenium.presidentsim.ui;

import android.animation.ArgbEvaluator;
import android.animation.ValueAnimator;
import android.app.AlertDialog;
import android.content.Context;
import android.graphics.Color;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.animation.Animation;
import android.view.animation.AnimationUtils;
import android.widget.FrameLayout;
import android.widget.TextView;

import com.millenium.presidentsim.R;

public final class Decor {

    private static final String TAG_LAST_LONG = "decor_last_long";
    private static final String TAG_LAST_INT = "decor_last_int";
    private static final String TAG_LAST_STR = "decor_last_str";

    private Decor() {}

    /** Returns a styled CharSequence for use as an AlertDialog title: 1.3× emoji + bold body. */
    public static CharSequence dialogTitle(String emoji, String title) {
        String body = (emoji == null ? "" : emoji + "  ") + (title == null ? "" : title);
        android.text.SpannableString sp = new android.text.SpannableString(body);
        int emojiEnd = emoji == null ? 0 : emoji.length();
        if (emojiEnd > 0) sp.setSpan(new android.text.style.RelativeSizeSpan(1.3f), 0, emojiEnd, 0);
        sp.setSpan(new android.text.style.StyleSpan(android.graphics.Typeface.BOLD), 0, body.length(), 0);
        sp.setSpan(new android.text.style.ForegroundColorSpan(0xFFD4AF37), 0, body.length(), 0);
        return sp;
    }

    /** Returns a styled CharSequence for use as an AlertDialog message body: italic, lighter color. */
    public static CharSequence dialogMessage(String message) {
        if (message == null) return "";
        android.text.SpannableString sp = new android.text.SpannableString(message);
        sp.setSpan(new android.text.style.ForegroundColorSpan(0xFFE0E0E0), 0, message.length(), 0);
        sp.setSpan(new android.text.style.RelativeSizeSpan(1.05f), 0, message.length(), 0);
        return sp;
    }

    /** One-shot: build + style + show. Avoids the create/setOnShowListener/show boilerplate. */
    public static void themedShow(android.app.AlertDialog.Builder builder) {
        if (builder == null) return;
        android.app.AlertDialog dialog = builder.create();
        dialog.setOnShowListener(d -> applyDialogTheme(dialog));
        dialog.show();
    }

    /** Post-show theme application: tint title TextView, surround buttons with bg_gold_outline. */
    public static void applyDialogTheme(android.app.AlertDialog dialog) {
        if (dialog == null) return;
        try {
            android.widget.Button p = dialog.getButton(android.app.AlertDialog.BUTTON_POSITIVE);
            android.widget.Button n = dialog.getButton(android.app.AlertDialog.BUTTON_NEGATIVE);
            android.widget.Button u = dialog.getButton(android.app.AlertDialog.BUTTON_NEUTRAL);
            for (android.widget.Button b : new android.widget.Button[]{p, n, u}) {
                if (b == null) continue;
                b.setTextColor(0xFFD4AF37);
                b.setBackgroundResource(R.drawable.bg_gold_outline);
                b.setPadding(18, 10, 18, 10);
                b.setTypeface(b.getTypeface(), android.graphics.Typeface.BOLD);
            }
        } catch (Throwable ignored) {}
    }

    public static void animateMoney(TextView tv, long value) {
        Object tag = tv.getTag(R.id.treasury);
        long start = (tag instanceof Long) ? (Long) tag : value;
        tv.setTag(R.id.treasury, value);
        if (start == value) { tv.setText(Money.format(value)); return; }
        ValueAnimator va = ValueAnimator.ofFloat(0f, 1f);
        va.setDuration(550);
        va.addUpdateListener(a -> {
            float t = (float) a.getAnimatedValue();
            long shown = start + (long) ((value - start) * t);
            tv.setText(Money.format(shown));
        });
        va.start();
    }

    public static void tintApproval(TextView tv, int approval) {
        int target;
        if (approval >= 65) target = 0xFF3CB371;        // emerald
        else if (approval >= 35) target = 0xFFE5A53B;   // amber
        else target = 0xFFB22234;                       // crimson
        Object tag = tv.getTag(R.id.approval);
        int from = (tag instanceof Integer) ? (Integer) tag : target;
        tv.setTag(R.id.approval, target);
        if (from == target) { tv.setTextColor(target); tv.setText(approval + "%"); return; }
        ValueAnimator va = ValueAnimator.ofObject(new ArgbEvaluator(), from, target);
        va.setDuration(500);
        va.addUpdateListener(a -> tv.setTextColor((int) a.getAnimatedValue()));
        va.start();
        tv.setText(approval + "%");
    }

    public static void slideInIfChanged(TextView tv, String text) {
        Object tag = tv.getTag(R.id.news);
        String prev = (tag instanceof String) ? (String) tag : null;
        if (text == null || text.equals(prev)) { tv.setText(text); return; }
        tv.setTag(R.id.news, text);
        tv.setText(text);
        Animation a = AnimationUtils.loadAnimation(tv.getContext(), R.anim.slide_in_right);
        tv.startAnimation(a);
    }

    public static void startHeartbeat(android.view.View v) {
        if (v == null) return;
        Object t = v.getTag(R.id.btnNext);
        if (t instanceof Boolean && (Boolean) t) return;
        v.setTag(R.id.btnNext, Boolean.TRUE);
        Animation a = AnimationUtils.loadAnimation(v.getContext(), R.anim.heartbeat);
        v.startAnimation(a);
    }

    public static void shake(android.view.View v) {
        if (v == null) return;
        Animation a = AnimationUtils.loadAnimation(v.getContext(), R.anim.shake);
        v.startAnimation(a);
    }

    /** Apply a gold drop-shadow / glow on the TextView when condition is met, clear it otherwise. */
    public static void glow(TextView tv, boolean on, int color) {
        if (tv == null) return;
        if (on) tv.setShadowLayer(14f, 0f, 0f, color);
        else tv.setShadowLayer(0f, 0f, 0f, 0);
    }

    /** Stylized approval title — "BELOVED" / "DECENT" / "DISLIKED" / "HATED". */
    public static String approvalTitle(int approval) {
        if (approval >= 85) return "BELOVED";
        if (approval >= 65) return "POPULAR";
        if (approval >= 45) return "DECENT";
        if (approval >= 25) return "DISLIKED";
        return "HATED";
    }

    /** Education prefix emoji by tier. */
    public static String educationPrefix(int v) {
        if (v >= 85) return "🏆";
        if (v >= 60) return "🎓";
        if (v >= 30) return "📚";
        return "📖";
    }

    /** Healthcare prefix emoji by tier. */
    public static String healthcarePrefix(int v) {
        if (v >= 85) return "⚕";
        if (v >= 60) return "🏥";
        if (v >= 30) return "💊";
        return "🩹";
    }

    /** Anniversary cake emoji on the first month of the year. */
    public static String anniversaryEmoji(int monthOfYear) {
        return monthOfYear == 1 ? "🎂 " : "";
    }

    /** 10-cell term-progress bar (▰▱) showing fraction elapsed of total. */
    public static String termBar(int elapsed, int total) {
        if (total <= 0) return "";
        int filled = Math.max(0, Math.min(10, (int) Math.round(10.0 * elapsed / total)));
        StringBuilder sb = new StringBuilder(10);
        for (int i = 0; i < 10; i++) sb.append(i < filled ? '▰' : '▱');
        return sb.toString();
    }

    /** Once-per-game milestone celebration when two ints both clear a threshold. */
    public static void dualMilestone(android.view.View anchor, int a, int b, int threshold, int tagKey) {
        Object t = anchor.getTag(tagKey);
        boolean fired = t instanceof Boolean && (Boolean) t;
        if (!fired && a >= threshold && b >= threshold) {
            anchor.setTag(tagKey, Boolean.TRUE);
            celebrate(anchor);
        } else if (fired && (a < threshold - 5 || b < threshold - 5)) {
            // allow re-fire later if both drop and recover
            anchor.setTag(tagKey, Boolean.FALSE);
        }
    }

    /** Crash 🩸 / rally 🚀 indicator based on market delta. */
    public static String marketMoodEmoji(int delta) {
        if (delta <= -25) return "🩸 ";
        if (delta >= 25)  return "🚀 ";
        return "";
    }

    /** Italic + gilded styling for placeholder body (e.g. "🤫 Quiet on the home front."). */
    public static CharSequence italicDim(String body) {
        if (body == null) return "";
        android.text.SpannableString sp = new android.text.SpannableString(body);
        sp.setSpan(new android.text.style.StyleSpan(android.graphics.Typeface.ITALIC), 0, body.length(), 0);
        sp.setSpan(new android.text.style.ForegroundColorSpan(0x99D4AF37), 0, body.length(), 0);
        return sp;
    }

    /** Tourism upgrade emoji: 🌍 if very high, ✈ if moderate, 🏝 if low. */
    public static String tourismPrefix(long monthly) {
        if (monthly >= 10_000_000L) return "🌍";
        if (monthly >= 1_000_000L)  return "✈";
        return "🏝";
    }

    /** Compact treasury subtitle: "≈ 1.4B" for large values, used as an extra hint span. */
    public static String compactCurrency(long value) {
        long abs = Math.abs(value);
        if (abs >= 1_000_000_000_000L) return String.format(java.util.Locale.US, "≈ $%.1fT", value / 1_000_000_000_000.0);
        if (abs >= 1_000_000_000L) return String.format(java.util.Locale.US, "≈ $%.1fB", value / 1_000_000_000.0);
        return null;
    }

    /** Highest branch helper: returns "Army"/"Navy"/"Air" with the largest score. */
    public static String topBranch(int army, int navy, int air) {
        if (army >= navy && army >= air) return "Army";
        if (navy >= army && navy >= air) return "Navy";
        return "Air";
    }

    /** Inject a ⚜ crown directly before the named segment in a body string. */
    public static String crownSegment(String body, String segment) {
        if (body == null || segment == null) return body;
        int idx = body.indexOf(segment);
        if (idx < 0) return body;
        return body.substring(0, idx) + "⚜ " + body.substring(idx);
    }

    /** Fire confetti once per crossed GDP threshold (per-anchor tag remembered). */
    public static void gdpMilestone(android.view.View anchor, long gdp) {
        long[] levels = {500_000_000L, 1_000_000_000L, 5_000_000_000L, 10_000_000_000L, 100_000_000_000L, 1_000_000_000_000L};
        Object tag = anchor.getTag(R.id.btnParade);
        long last = (tag instanceof Long) ? (Long) tag : -1L;
        long highest = -1L;
        for (long lvl : levels) if (gdp >= lvl && lvl > highest) highest = lvl;
        if (highest > last) {
            anchor.setTag(R.id.btnParade, highest);
            celebrate(anchor);
        }
    }

    /** Colored status dot prefix: green ≥ healthy, amber ≥ ok, red below. */
    public static String statusDot(long value, long ok, long healthy) {
        if (value >= healthy) return "🟢 ";
        if (value >= ok)      return "🟡 ";
        return "🔴 ";
    }

    /** Bold the numeric value adjacent to the named segment in a body string. */
    public static CharSequence boldNumberAfter(String body, String segment) {
        if (body == null || segment == null) return "";
        android.text.SpannableStringBuilder sp = new android.text.SpannableStringBuilder(body);
        int idx = body.indexOf(segment);
        if (idx < 0) return sp;
        int scan = idx + segment.length();
        while (scan < body.length() && !Character.isDigit(body.charAt(scan))) scan++;
        int end = scan;
        while (end < body.length() && Character.isDigit(body.charAt(end))) end++;
        if (end > scan) sp.setSpan(new android.text.style.StyleSpan(android.graphics.Typeface.BOLD), scan, end, 0);
        return sp;
    }

    /** Wrap a body in bold + tint when condition is met (used for treasury > 1B feel). */
    public static CharSequence boldTint(String body, boolean on, int color) {
        if (!on) return body;
        android.text.SpannableString sp = new android.text.SpannableString(body);
        sp.setSpan(new android.text.style.StyleSpan(android.graphics.Typeface.BOLD), 0, body.length(), 0);
        sp.setSpan(new android.text.style.ForegroundColorSpan(color), 0, body.length(), 0);
        return sp;
    }

    /** Play a slide-in-from-right + fade animation once per view (idempotent via tag). */
    public static void firstAppearance(android.view.View v) {
        if (v == null) return;
        Object t = v.getTag(R.id.btnStrategy);
        if (t instanceof Boolean && (Boolean) t) return;
        v.setTag(R.id.btnStrategy, Boolean.TRUE);
        Animation a = AnimationUtils.loadAnimation(v.getContext(), R.anim.slide_in_right);
        v.startAnimation(a);
    }

    public static void bannerReveal(android.view.View v) {
        if (v == null) return;
        Animation a = AnimationUtils.loadAnimation(v.getContext(), R.anim.banner_reveal);
        v.startAnimation(a);
    }

    public static void wobble(android.view.View v) {
        if (v == null) return;
        Object t = v.getTag(R.id.flag);
        if (t instanceof Boolean && (Boolean) t) return;
        v.setTag(R.id.flag, Boolean.TRUE);
        Animation a = AnimationUtils.loadAnimation(v.getContext(), R.anim.wobble);
        v.startAnimation(a);
    }

    public static void blinkAlert(TextView tv, boolean on) {
        if (tv == null) return;
        Object t = tv.getTag(R.id.coupRisk);
        boolean active = t instanceof Boolean && (Boolean) t;
        if (on && !active) {
            tv.setTag(R.id.coupRisk, Boolean.TRUE);
            tv.setTextColor(0xFFB22234);
            Animation a = AnimationUtils.loadAnimation(tv.getContext(), R.anim.alert_blink);
            tv.startAnimation(a);
        } else if (!on && active) {
            tv.setTag(R.id.coupRisk, Boolean.FALSE);
            tv.clearAnimation();
            tv.setTextColor(0xFFFFFFFF);
        }
    }

    public static void shimmer(android.view.View v) {
        if (v == null) return;
        Object t = v.getTag(R.id.countryName);
        if (t instanceof Boolean && (Boolean) t) return;
        v.setTag(R.id.countryName, Boolean.TRUE);
        Animation a = AnimationUtils.loadAnimation(v.getContext(), R.anim.shimmer_pulse);
        v.startAnimation(a);
    }

    /** Floats a delta label (e.g. "+$3M" / "-$1M") above the given anchor view. */
    public static void deltaToast(android.view.View anchor, String text, boolean positive) {
        if (anchor == null) return;
        android.view.View root = anchor.getRootView();
        FrameLayout content = root == null ? null : (FrameLayout) root.findViewById(android.R.id.content);
        if (content == null) return;
        int[] loc = new int[2];
        anchor.getLocationInWindow(loc);
        int[] rootLoc = new int[2];
        content.getLocationInWindow(rootLoc);
        int x = loc[0] - rootLoc[0] + anchor.getWidth() / 2;
        int y = loc[1] - rootLoc[1];
        TextView t = new TextView(anchor.getContext());
        t.setText(text);
        t.setTextSize(16f);
        t.setTextColor(positive ? 0xFF3CB371 : 0xFFB22234);
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT);
        lp.leftMargin = Math.max(0, x - 32);
        lp.topMargin = Math.max(0, y - 24);
        content.addView(t, lp);
        Animation a = AnimationUtils.loadAnimation(anchor.getContext(), R.anim.delta_rise);
        a.setAnimationListener(new Animation.AnimationListener() {
            @Override public void onAnimationStart(Animation animation) {}
            @Override public void onAnimationRepeat(Animation animation) {}
            @Override public void onAnimationEnd(Animation animation) { content.removeView(t); }
        });
        t.startAnimation(a);
    }

    public static void bouncePress(android.view.View v) {
        Animation a = AnimationUtils.loadAnimation(v.getContext(), R.anim.scale_press);
        v.startAnimation(a);
    }

    /** Wrap the mood emoji in a 1.6× relative size span so it visually dominates the approval line. */
    public static CharSequence bigMood(int approval, String emoji, String percent) {
        String body = emoji + "  " + percent;
        android.text.SpannableString sp = new android.text.SpannableString(body);
        sp.setSpan(new android.text.style.RelativeSizeSpan(1.6f), 0, emoji.length(), 0);
        return sp;
    }

    /** Wrap a numeric value with a relative size span when condition is true (e.g. emphasize crisis-level inflation). */
    public static CharSequence emphasize(String body, boolean amplify) {
        if (!amplify) return body;
        android.text.SpannableString sp = new android.text.SpannableString(body);
        sp.setSpan(new android.text.style.RelativeSizeSpan(1.3f), 0, body.length(), 0);
        sp.setSpan(new android.text.style.StyleSpan(android.graphics.Typeface.BOLD), 0, body.length(), 0);
        return sp;
    }

    /** Color-code each faction segment within the faction line by group name. */
    public static CharSequence colorFactions(String body) {
        if (body == null) return "";
        android.text.SpannableString sp = new android.text.SpannableString(body);
        String[][] map = {
                {"Workers", "0xFF7DD37D"},
                {"Business", "0xFFD4AF37"},
                {"Military", "0xFFB22234"},
                {"Intellectuals", "0xFF7CC8FF"},
        };
        for (String[] pair : map) {
            int color = (int) Long.parseLong(pair[1].substring(2), 16);
            int idx = body.indexOf(pair[0]);
            if (idx >= 0) {
                sp.setSpan(new android.text.style.ForegroundColorSpan(color), idx, idx + pair[0].length(), 0);
                sp.setSpan(new android.text.style.StyleSpan(android.graphics.Typeface.BOLD), idx, idx + pair[0].length(), 0);
            }
        }
        return sp;
    }

    /** Returns mood emoji for an approval value. */
    public static String moodEmoji(int approval) {
        if (approval >= 80) return "😄";
        if (approval >= 60) return "🙂";
        if (approval >= 40) return "😐";
        if (approval >= 20) return "😟";
        return "😡";
    }

    /** Sets a trend arrow + color on a money TextView based on delta from last observation. */
    public static void trendMoney(TextView tv, long value) {
        Object tag = tv.getTag(R.id.gdp);
        long prev = (tag instanceof Long) ? (Long) tag : value;
        tv.setTag(R.id.gdp, value);
        String arrow;
        int color;
        if (value > prev) { arrow = "▲ "; color = 0xFF3CB371; }
        else if (value < prev) { arrow = "▼ "; color = 0xFFB22234; }
        else { arrow = "• "; color = (int) 0xB3FFFFFFL; }
        tv.setText(arrow + Money.format(value));
        tv.setTextColor(color);
    }

    /** Sets text color along a green→amber→crimson gradient based on a 0..100 metric (higher = worse). */
    public static void tintBad(TextView tv, int value) {
        int color;
        if (value <= 30) color = 0xFF3CB371;
        else if (value <= 60) color = 0xFFE5A53B;
        else color = 0xFFB22234;
        tv.setTextColor(color);
    }

    /** Inverse of tintBad — higher is better (green when high). */
    public static void tintGood(TextView tv, int value) {
        int color;
        if (value >= 70) color = 0xFF3CB371;
        else if (value >= 40) color = 0xFFE5A53B;
        else color = 0xFFB22234;
        tv.setTextColor(color);
    }

    /** Map a weather label string to an emoji prefix. */
    public static String weatherEmoji(String label) {
        if (label == null) return "🌤";
        String s = label.toLowerCase();
        if (s.contains("storm") || s.contains("hurricane") || s.contains("cyclone")) return "⛈";
        if (s.contains("rain") || s.contains("monsoon")) return "🌧";
        if (s.contains("snow") || s.contains("blizzard")) return "❄";
        if (s.contains("fog") || s.contains("haze") || s.contains("smog")) return "🌫";
        if (s.contains("heat") || s.contains("hot") || s.contains("sun") || s.contains("clear")) return "☀";
        if (s.contains("cloud") || s.contains("overcast")) return "☁";
        if (s.contains("wind")) return "💨";
        return "🌤";
    }

    /** Prepend an inflation trend arrow (↑/↓/→) and tint by direction. */
    public static void trendPercent(TextView tv, int value) {
        Object tag = tv.getTag(R.id.inflation);
        int prev = (tag instanceof Integer) ? (Integer) tag : value;
        tv.setTag(R.id.inflation, value);
        String arrow;
        int color;
        if (value > prev) { arrow = "↑ "; color = 0xFFB22234; }
        else if (value < prev) { arrow = "↓ "; color = 0xFF3CB371; }
        else { arrow = "→ "; color = (int) 0xB3FFFFFFL; }
        tv.setText(arrow + value + "%");
        tv.setTextColor(color);
    }

    /** Format a population/large int with comma separators. */
    public static String fmtCount(long n) {
        return String.format(java.util.Locale.US, "%,d", n);
    }

    /** Prefix a directional arrow on an int metric (e.g. market index) using a per-view tag for memory. */
    public static void trendInt(TextView tv, int value, String unit) {
        Object tag = tv.getTag(R.id.marketIndex);
        int prev = (tag instanceof Integer) ? (Integer) tag : value;
        tv.setTag(R.id.marketIndex, value);
        String arrow; int color;
        if (value > prev) { arrow = "▲ "; color = 0xFF3CB371; }
        else if (value < prev) { arrow = "▼ "; color = 0xFFB22234; }
        else { arrow = "• "; color = (int) 0xB3FFFFFFL; }
        tv.setText(arrow + value + (unit == null ? "" : unit));
        tv.setTextColor(color);
    }

    /** Render a coup-risk countdown as filled/empty dots, colored by severity. */
    public static CharSequence coupDots(int months, int max) {
        if (months <= 0) return "● STABLE";
        int safeMax = Math.max(max, months);
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < safeMax; i++) sb.append(i < months ? '●' : '○');
        android.text.SpannableString sp = new android.text.SpannableString(sb.toString());
        int color = months >= 4 ? 0xFFB22234 : (months >= 2 ? 0xFFE5A53B : 0xFFFFD27A);
        for (int i = 0; i < months; i++) {
            sp.setSpan(new android.text.style.ForegroundColorSpan(color), i, i + 1, 0);
        }
        return sp;
    }

    /** Return a SpannableString that highlights a "Q1"–"Q4" chip inside a longer line, tinted by season. */
    public static CharSequence highlightQuarter(String body) {
        if (body == null) return "";
        android.text.SpannableString sp = new android.text.SpannableString(body);
        for (int q = 1; q <= 4; q++) {
            String needle = "Q" + q;
            int idx = body.indexOf(needle);
            if (idx >= 0) {
                int color;
                switch (q) {
                    case 1:  color = 0xFF7CC8FF; break; // winter blue
                    case 2:  color = 0xFF7DD37D; break; // spring green
                    case 3:  color = 0xFFE5A53B; break; // summer amber
                    default: color = 0xFFD08FE5; break; // autumn violet
                }
                sp.setSpan(new android.text.style.ForegroundColorSpan(color), idx, idx + needle.length(), 0);
                sp.setSpan(new android.text.style.StyleSpan(android.graphics.Typeface.BOLD), idx, idx + needle.length(), 0);
                break;
            }
        }
        return sp;
    }

    /** Choose an emoji prefix for inflation: hot if rising/high, cold if deflation, normal otherwise. */
    public static String inflationEmoji(int value) {
        if (value >= 10) return "🔥 ";
        if (value <= 0)  return "❄ ";
        return "";
    }

    /** Choose an emoji prefix for pollution by severity. */
    public static String pollutionEmoji(int value) {
        if (value >= 99) return "☠ ";
        if (value >= 95) return "🪦 ";
        if (value >= 70) return "🏭 ";
        if (value >= 40) return "🌫 ";
        return "🌿 ";
    }

    /** Average value across an int history; returns -1 for empty. */
    public static int averageHistory(int[] history) {
        if (history == null || history.length == 0) return -1;
        long sum = 0;
        for (int v : history) sum += v;
        return (int) (sum / history.length);
    }

    /** Highest value in an int history; returns -1 for empty. */
    public static int maxHistory(int[] history) {
        if (history == null || history.length == 0) return -1;
        int m = history[0];
        for (int v : history) if (v > m) m = v;
        return m;
    }

    /** Lowest value in an int history; returns -1 for empty. */
    public static int minHistory(int[] history) {
        if (history == null || history.length == 0) return -1;
        int m = history[0];
        for (int v : history) if (v < m) m = v;
        return m;
    }

    /** Compute mean-of-first-half vs mean-of-second-half to derive a trend arrow for a series. */
    public static String trendArrow(int[] history) {
        if (history == null || history.length < 4) return "";
        int mid = history.length / 2;
        long firstSum = 0, secondSum = 0;
        for (int i = 0; i < mid; i++) firstSum += history[i];
        for (int i = mid; i < history.length; i++) secondSum += history[i];
        double firstAvg = firstSum / (double) mid;
        double secondAvg = secondSum / (double) (history.length - mid);
        double d = secondAvg - firstAvg;
        if (d > 3) return "  📈";
        if (d < -3) return "  📉";
        return "  ➖";
    }

    /** Underline + bold + 1.2× scale the first line of a body string (for headers like "🗞 NEWS"). */
    public static CharSequence underlineFirstLine(CharSequence body) {
        if (body == null) return "";
        String plain = body.toString();
        int nl = plain.indexOf('\n');
        int end = nl < 0 ? plain.length() : nl;
        android.text.SpannableStringBuilder sp = new android.text.SpannableStringBuilder(body);
        sp.setSpan(new android.text.style.UnderlineSpan(), 0, end, 0);
        sp.setSpan(new android.text.style.StyleSpan(android.graphics.Typeface.BOLD), 0, end, 0);
        sp.setSpan(new android.text.style.RelativeSizeSpan(1.2f), 0, end, 0);
        return sp;
    }

    /** Replace plain "•" separators with a more decorative diamond glyph. */
    public static String diamondify(String body) {
        if (body == null) return "";
        return body.replace("  •  ", "  ✦  ");
    }

    /** Bump first line of a body to a larger size + bold for game-over banner emphasis. */
    public static CharSequence bumpFirstLine(String body) {
        if (body == null) return "";
        int nl = body.indexOf('\n');
        int end = nl < 0 ? body.length() : nl;
        android.text.SpannableString sp = new android.text.SpannableString(body);
        sp.setSpan(new android.text.style.RelativeSizeSpan(1.45f), 0, end, 0);
        sp.setSpan(new android.text.style.StyleSpan(android.graphics.Typeface.BOLD), 0, end, 0);
        return sp;
    }

    /** Fire confetti once per crossed population threshold (in millions). */
    public static void populationMilestone(android.view.View anchor, long millions) {
        long[] levels = {100L, 250L, 500L, 1000L, 2000L};
        Object tag = anchor.getTag(R.id.btnCabinet);
        long last = (tag instanceof Long) ? (Long) tag : -1L;
        long highest = -1L;
        for (long lvl : levels) if (millions >= lvl && lvl > highest) highest = lvl;
        if (highest > last) {
            anchor.setTag(R.id.btnCabinet, highest);
            celebrate(anchor);
        }
    }

    /** Rotating motivational quote of the turn, deterministic on month so it persists across rebinds. */
    public static String quoteOfTurn(int month) {
        String[] quotes = {
                "✨ \"The mandate is renewed every dawn.\"",
                "🪶 \"History rewards the patient and the bold.\"",
                "📜 \"Every signature shapes a generation.\"",
                "🕊 \"Peace is harder than war, and lasts longer.\"",
                "🏛 \"Build for those who will only know its shadow.\"",
                "⚖ \"Justice is the slow weight of small choices.\"",
                "🌅 \"A nation rises with its weakest neighbour.\"",
                "🎼 \"Leadership is a chorus, not a solo.\"",
                "🔥 \"Crises remember leaders who were already ready.\"",
                "🪙 \"Treasure spent on tomorrow returns twice over.\""
        };
        return quotes[Math.floorMod(month, quotes.length)];
    }

    /** Apply an UnderlineSpan + bold to a body string. */
    public static CharSequence underlineBold(String body) {
        if (body == null) return "";
        android.text.SpannableString sp = new android.text.SpannableString(body);
        sp.setSpan(new android.text.style.UnderlineSpan(), 0, body.length(), 0);
        sp.setSpan(new android.text.style.StyleSpan(android.graphics.Typeface.BOLD), 0, body.length(), 0);
        return sp;
    }

    /** "👑 MEGA" / "💎 ULTRA" decorations for ultra-rich treasury subtitles. */
    public static String richTier(long treasury) {
        if (treasury >= 100_000_000_000L) return "  💎 ULTRA";
        if (treasury >= 10_000_000_000L)  return "  👑 MEGA";
        return "";
    }

    /** Population tier emoji: 🏙 ≥ 500M, 🏘 ≥ 50M, 🏡 below. */
    public static String populationEmoji(long millions) {
        if (millions >= 500) return "🏙";
        if (millions >= 50)  return "🏘";
        return "🏡";
    }

    /** Tints any "Lv N" suffix gold when N > 0 and embeds it as bold. Preserves prior spans. */
    public static CharSequence highlightLevels(CharSequence body) {
        if (body == null) return "";
        android.text.SpannableStringBuilder sp = new android.text.SpannableStringBuilder(body);
        String plain = body.toString();
        java.util.regex.Matcher m = java.util.regex.Pattern.compile("Lv\\s*(\\d+)").matcher(plain);
        while (m.find()) {
            int level = Integer.parseInt(m.group(1));
            if (level <= 0) continue;
            int color = level >= 5 ? 0xFFD4AF37 : (level >= 3 ? 0xFFE5A53B : 0xFF7DD37D);
            sp.setSpan(new android.text.style.ForegroundColorSpan(color), m.start(), m.end(), 0);
            sp.setSpan(new android.text.style.StyleSpan(android.graphics.Typeface.BOLD), m.start(), m.end(), 0);
        }
        return sp;
    }

    /** Prefix a 📰 BREAKING tag on any news line containing crisis keywords. */
    public static String tagBreakingNews(String body) {
        if (body == null) return body;
        String[] hot = {"scandal", "missile", "war", "crisis", "assassin", "coup", "outbreak", "collapse", "default", "invasion"};
        String[] lines = body.split("\n");
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < lines.length; i++) {
            String low = lines[i].toLowerCase();
            boolean breaking = false;
            for (String k : hot) if (low.contains(k)) { breaking = true; break; }
            if (breaking && !lines[i].contains("📰")) out.append("📰 ").append(lines[i]);
            else out.append(lines[i]);
            if (i < lines.length - 1) out.append('\n');
        }
        return out.toString();
    }

    /** Long, persistent trend arrow + delta on a population-style int. */
    public static void trendPopulation(TextView tv, long popMillions, String suffix) {
        Object tag = tv.getTag(R.id.btnPropaganda);
        long prev = (tag instanceof Long) ? (Long) tag : popMillions;
        tv.setTag(R.id.btnPropaganda, popMillions);
        String arrow;
        if (popMillions > prev) arrow = "▲";
        else if (popMillions < prev) arrow = "▼";
        else arrow = "•";
        tv.setText(populationEmoji(popMillions) + " " + fmtCount(popMillions) + suffix + " " + arrow);
    }

    /** Prefix the most-recent news line with a 🕒 'latest' badge inside the body string. */
    public static String tagLatestNews(String body) {
        if (body == null || body.isEmpty()) return body;
        int last = body.lastIndexOf('\n');
        if (last < 0) return "🕒 " + body;
        return body.substring(0, last + 1) + "🕒 " + body.substring(last + 1);
    }

    /** Coup risk one-word label by severity, paired with coupDots. */
    public static String coupLabel(int months) {
        if (months <= 0) return "  STABLE";
        if (months <= 1) return "  CALM";
        if (months <= 2) return "  TENSE";
        if (months <= 3) return "  ⚠ STRAINED";
        if (months <= 4) return "  🔥 CRITICAL";
        return "  💥 IMMINENT";
    }

    /** Big-delta treasury celebration when delta is large. */
    public static void treasuryBigDelta(android.view.View anchor, long delta) {
        if (Math.abs(delta) < 10_000_000L) return;
        if (delta > 0) celebrate(anchor);
    }

    /** Brief scale bump when value rises above a per-view tag. Used for approval. */
    public static void bumpOnRise(android.view.View v, int value, int minDelta) {
        Object tag = v.getTag(R.id.btnDiplomacy);
        int prev = (tag instanceof Integer) ? (Integer) tag : value;
        v.setTag(R.id.btnDiplomacy, value);
        if (value - prev >= minDelta) {
            Animation a = AnimationUtils.loadAnimation(v.getContext(), R.anim.confetti_pop);
            v.startAnimation(a);
        }
    }

    /** Shake a view when its int value has shifted by at least the threshold since last call. */
    public static void shakeOnSwing(android.view.View v, int value, int threshold) {
        Object tag = v.getTag(R.id.btnSummit);
        int prev = (tag instanceof Integer) ? (Integer) tag : value;
        v.setTag(R.id.btnSummit, value);
        if (Math.abs(value - prev) >= threshold) shake(v);
    }

    /** Seasonal emoji for the date prefix, derived from in-game month-of-year (1..12). */
    public static String seasonEmoji(int monthOfYear) {
        if (monthOfYear == 12 || monthOfYear <= 2) return "❄";
        if (monthOfYear <= 5)  return "🌷";
        if (monthOfYear <= 8)  return "☀";
        return "🍂";
    }

    /** Fire confetti once per crossed tourism revenue threshold (per-anchor tag remembered). */
    public static void tourismMilestone(android.view.View anchor, long monthly) {
        long[] levels = {2_500_000L, 5_000_000L, 10_000_000L, 25_000_000L};
        Object tag = anchor.getTag(R.id.btnQuiz);
        long last = (tag instanceof Long) ? (Long) tag : -1L;
        long highest = -1L;
        for (long lvl : levels) if (monthly >= lvl && lvl > highest) highest = lvl;
        if (highest > last) {
            anchor.setTag(R.id.btnQuiz, highest);
            celebrate(anchor);
        }
    }

    /** Wrap the last newline-delimited line in bold + brighter color so the freshest news pops. */
    public static CharSequence emphasizeLatest(CharSequence body) {
        if (body == null) return "";
        String plain = body.toString();
        int lastBreak = plain.lastIndexOf('\n');
        if (lastBreak < 0) return body;
        android.text.SpannableStringBuilder sp = new android.text.SpannableStringBuilder(body);
        sp.setSpan(new android.text.style.StyleSpan(android.graphics.Typeface.BOLD), lastBreak + 1, plain.length(), 0);
        sp.setSpan(new android.text.style.ForegroundColorSpan(0xFFFFFFFF), lastBreak + 1, plain.length(), 0);
        return sp;
    }

    /** Fire confetti once each time the value crosses one of the configured milestone thresholds. */
    public static void legacyMilestones(android.view.View anchor, int value) {
        int[] levels = {50, 100, 150, 200, 250, 300};
        Object tag = anchor.getTag(R.id.btnSettings);
        int last = (tag instanceof Integer) ? (Integer) tag : -1;
        int highest = -1;
        for (int lvl : levels) if (value >= lvl && lvl > highest) highest = lvl;
        if (highest > last) {
            anchor.setTag(R.id.btnSettings, highest);
            celebrate(anchor);
        }
    }

    /** Briefly tints the activity content frame crimson then fades, signalling a critical event. */
    public static void flashRoot(android.view.View anchor) {
        if (anchor == null) return;
        android.view.View root = anchor.getRootView();
        FrameLayout content = root == null ? null : (FrameLayout) root.findViewById(android.R.id.content);
        if (content == null) return;
        android.view.View overlay = new android.view.View(anchor.getContext());
        overlay.setBackgroundColor(0x66B22234);
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT);
        content.addView(overlay, lp);
        ValueAnimator va = ValueAnimator.ofFloat(1f, 0f);
        va.setDuration(700);
        va.addUpdateListener(a -> overlay.setAlpha((float) a.getAnimatedValue()));
        va.addListener(new android.animation.AnimatorListenerAdapter() {
            @Override public void onAnimationEnd(android.animation.Animator animation) {
                content.removeView(overlay);
            }
        });
        va.start();
    }

    /** Brief flash animation: shows a quick scale pulse on a view (used on stat changes). */
    public static void flashChange(android.view.View v) {
        if (v == null) return;
        Animation a = AnimationUtils.loadAnimation(v.getContext(), R.anim.scale_press);
        v.startAnimation(a);
    }

    /** Re-color news bullets based on positive/negative emoji in each line. */
    public static CharSequence colorNewsBullets(String body) {
        if (body == null || body.isEmpty()) return body;
        android.text.SpannableString sp = new android.text.SpannableString(body);
        int start = 0;
        for (int i = 0; i <= body.length(); i++) {
            if (i == body.length() || body.charAt(i) == '\n') {
                if (i > start) {
                    String line = body.substring(start, i);
                    int dot = line.indexOf('•');
                    if (dot >= 0) {
                        int color = sentimentColor(line);
                        sp.setSpan(new android.text.style.ForegroundColorSpan(color),
                                start + dot, start + dot + 1, 0);
                    }
                }
                start = i + 1;
            }
        }
        return sp;
    }

    private static int sentimentColor(String line) {
        if (containsAny(line, new String[]{"✅","🏆","🎉","🥇","😄","🌟","🎊","✨","🕊"})) return 0xFF3CB371;
        if (containsAny(line, new String[]{"📉","🚨","💥","💸","☠","🔥","⚠","💀","🛑"})) return 0xFFB22234;
        return 0xFFD4AF37;
    }

    private static boolean containsAny(String line, String[] needles) {
        for (String n : needles) if (line.contains(n)) return true;
        return false;
    }

    /** Render an approval-history string as a colored SpannableString: cells tinted per value, last bar bold. */
    public static CharSequence colorApprovalChart(String chart, int[] history) {
        if (chart == null) return "";
        if (history == null || history.length == 0) return chart;
        android.text.SpannableString sp = new android.text.SpannableString(chart);
        int h = 0;
        int lastBarIdx = -1;
        for (int i = 0; i < chart.length() && h < history.length; i++) {
            char c = chart.charAt(i);
            if (c == ' ' || c == '\n' || c == '|') continue;
            int v = history[h++];
            int color;
            if (v >= 65) color = 0xFF3CB371;
            else if (v >= 35) color = 0xFFE5A53B;
            else color = 0xFFB22234;
            sp.setSpan(new android.text.style.ForegroundColorSpan(color), i, i + 1, 0);
            lastBarIdx = i;
        }
        if (lastBarIdx >= 0) {
            sp.setSpan(new android.text.style.StyleSpan(android.graphics.Typeface.BOLD), lastBarIdx, lastBarIdx + 1, 0);
            sp.setSpan(new android.text.style.RelativeSizeSpan(1.25f), lastBarIdx, lastBarIdx + 1, 0);
        }
        return sp;
    }

    /** Apply bold red emphasis to a TextView when value exceeds threshold. */
    public static void emphasizeHigh(TextView tv, int value, int threshold) {
        if (value >= threshold) {
            tv.setTextColor(0xFFB22234);
            tv.setTypeface(tv.getTypeface(), android.graphics.Typeface.BOLD);
        } else {
            tv.setTextColor(0xFFFFFFFF);
            tv.setTypeface(android.graphics.Typeface.create(tv.getTypeface(), android.graphics.Typeface.NORMAL));
        }
    }

    /** Renders a 5-cell mini bar (▰/▱) for a 0..100 metric. */
    public static String miniBar(int value) {
        int filled = Math.max(0, Math.min(5, (value + 10) / 20));
        StringBuilder sb = new StringBuilder(5);
        for (int i = 0; i < 5; i++) sb.append(i < filled ? '▰' : '▱');
        return sb.toString();
    }

    /** Treasury milestone celebration — fires confetti once per crossed level (100M, 500M, 1B, 5B, 10B). */
    public static void treasuryMilestone(android.view.View anchor, long value) {
        long[] levels = {100_000_000L, 500_000_000L, 1_000_000_000L, 5_000_000_000L, 10_000_000_000L};
        Object tag = anchor.getTag(R.id.btnStock);
        long lastReported = (tag instanceof Long) ? (Long) tag : -1L;
        long highestCrossed = -1L;
        for (long lvl : levels) if (value >= lvl && lvl > highestCrossed) highestCrossed = lvl;
        if (highestCrossed > lastReported) {
            anchor.setTag(R.id.btnStock, highestCrossed);
            celebrate(anchor);
        }
    }

    /** Confetti burst centered over the activity's content frame. */
    public static void celebrate(android.view.View anchor) {
        if (anchor == null) return;
        android.view.View root = anchor.getRootView();
        FrameLayout content = root == null ? null : (FrameLayout) root.findViewById(android.R.id.content);
        if (content == null) return;
        attachBurst(anchor.getContext(), content);
    }

    /**
     * Show a brief confetti emoji burst overlaid on the active dialog window.
     * Posts the overlay attach to the next frame so it lands after dialog.show().
     */
    public static void confettiBurst(AlertDialog dialog) {
        if (dialog == null || dialog.getWindow() == null) return;
        Context ctx = dialog.getContext();
        new Handler(Looper.getMainLooper()).postDelayed(() -> {
            android.view.View decor = dialog.getWindow().getDecorView();
            if (!(decor instanceof FrameLayout) && !(decor.getRootView() instanceof FrameLayout)) {
                FrameLayout root = (FrameLayout) decor.findViewById(android.R.id.content);
                if (root == null) return;
                attachBurst(ctx, root);
                return;
            }
            FrameLayout root = (FrameLayout) decor.findViewById(android.R.id.content);
            if (root != null) attachBurst(ctx, root);
        }, 50);
    }

    private static void attachBurst(Context ctx, FrameLayout root) {
        TextView t = new TextView(ctx);
        t.setText("🎉✨🎊");
        t.setTextSize(48f);
        t.setTextColor(Color.WHITE);
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.WRAP_CONTENT,
                FrameLayout.LayoutParams.WRAP_CONTENT);
        lp.gravity = Gravity.CENTER;
        root.addView(t, lp);
        Animation a = AnimationUtils.loadAnimation(ctx, R.anim.confetti_pop);
        a.setAnimationListener(new Animation.AnimationListener() {
            @Override public void onAnimationStart(Animation animation) {}
            @Override public void onAnimationRepeat(Animation animation) {}
            @Override public void onAnimationEnd(Animation animation) { root.removeView(t); }
        });
        t.startAnimation(a);
    }
}
