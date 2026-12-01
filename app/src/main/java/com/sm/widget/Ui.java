package com.sm.widget;

import android.app.Activity;
import android.content.Context;
import android.content.res.Configuration;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;

/** Small composition helpers for the programmatic Pulse UI, reusing Palette, Gfx and Shapes. */
final class Ui {
    static final int FG = ThemedTextView.FG, MUTE = ThemedTextView.MUTE,
            DIM = ThemedTextView.DIM, ACC = ThemedTextView.ACC;

    final Context c;
    Palette p;
    private final List<Applier> appliers = new ArrayList<>();

    interface Applier { void apply(Palette p); }

    Ui(Context c) {
        this.c = c;
        p = palette(c);
    }

    static boolean isNight(Context c) {
        return (c.getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK)
                == Configuration.UI_MODE_NIGHT_YES;
    }

    static Palette palette(Context c) {
        int mode = Prefs.themeMode(c);
        boolean light = mode == Prefs.MODE_LIGHT || (mode == Prefs.MODE_AUTO && !isNight(c));
        return Palette.of(Prefs.accent(c), light);
    }

    /** Re-tints every view built by this helper and notifies listeners. */
    void applyPalette(Palette np) {
        p = np;
        for (Applier a : new ArrayList<>(appliers)) a.apply(np);
    }

    void onPalette(Applier a) { appliers.add(a); a.apply(p); }

    int dp(float v) { return Gfx.dp(c, v); }

    LinearLayout.LayoutParams lp(int w, int h) { return new LinearLayout.LayoutParams(w, h); }
    static final int MP = ViewGroup.LayoutParams.MATCH_PARENT, WC = ViewGroup.LayoutParams.WRAP_CONTENT;

    static int roleColor(Palette p, int role) { return ThemedTextView.color(p, role); }

    Drawable glass(float radiusDp, boolean strong) { return Gfx.glass(c, p, radiusDp, strong); }

    /** Sets a glass background that follows later palette changes. */
    void glass(final View v, final float radiusDp, final boolean strong) {
        onPalette(np -> v.setBackground(Gfx.glass(c, np, radiusDp, strong)));
    }

    Drawable accentFill(float radiusDp) { return Shapes.fill(c, p.acc, radiusDp); }

    TextView text(String s, float sp, int role, boolean bold) {
        final TextView t = new TextView(c);
        t.setText(s);
        t.setTextSize(sp);
        if (bold) t.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        onPalette(np -> t.setTextColor(roleColor(np, role)));
        return t;
    }

    /** Text with a fixed color (e.g. over the widget preview wall). */
    TextView fixedText(String s, float sp, int color, boolean bold) {
        TextView t = new TextView(c);
        t.setText(s);
        t.setTextSize(sp);
        t.setTextColor(color);
        if (bold) t.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        return t;
    }

    TextView header(String s) {
        TextView t = text(s, 14, MUTE, true);
        t.setPadding(dp(4), dp(18), 0, dp(8));
        return t;
    }

    TextView button(String s, boolean filled) {
        final TextView b = text(s, 15, filled ? FG : ACC, true);
        b.setGravity(Gravity.CENTER);
        b.setPadding(dp(20), dp(12), dp(20), dp(12));
        onPalette(np -> {
            b.setTextColor(filled ? np.onAcc : np.acc);
            b.setBackground(filled ? Shapes.fill(c, np.acc, 100) : Gfx.glass(c, np, 100, false));
        });
        Gfx.pressScale(b, 0.96f);
        b.setClickable(true);
        return b;
    }

    interface Pick { void on(int i); }

    /** Row of pill choices, one selected; glass for the rest, accent for the selected one. */
    View chips(String[] labels, final Typeface[] faces, final int selected, final Pick pick) {
        HorizontalScrollView hs = new HorizontalScrollView(c);
        hs.setHorizontalScrollBarEnabled(false);
        final LinearLayout row = new LinearLayout(c);
        hs.addView(row);
        final List<TextView> items = new ArrayList<>();
        final int[] sel = {selected};
        for (int i = 0; i < labels.length; i++) {
            final TextView t = new TextView(c);
            t.setText(labels[i]);
            t.setTextSize(14);
            if (faces != null) t.setTypeface(faces[i]);
            t.setGravity(Gravity.CENTER);
            t.setPadding(dp(16), dp(9), dp(16), dp(9));
            LinearLayout.LayoutParams l = lp(WC, WC);
            l.rightMargin = dp(8);
            row.addView(t, l);
            items.add(t);
            final int idx = i;
            t.setOnClickListener(v -> {
                sel[0] = idx;
                styleChips(items, idx, p);
                pick.on(idx);
            });
        }
        styleChips(items, selected, p);
        onPalette(np -> styleChips(items, sel[0], np));
        return hs;
    }

    private void styleChips(List<TextView> items, int sel, Palette np) {
        for (int i = 0; i < items.size(); i++) {
            TextView t = items.get(i);
            boolean on = i == sel;
            t.setTextColor(on ? np.onAcc : np.fg);
            t.setBackground(on ? Shapes.fill(c, np.acc, 100) : Gfx.glass(c, np, 100, false));
        }
    }

    /** Row of color swatches. values: ARGB or Cfg.DYN1/DYN2, -100 = custom hex. */
    View swatches(final int[] values, final int[] shown, int selected, final Pick pick) {
        HorizontalScrollView hs = new HorizontalScrollView(c);
        hs.setHorizontalScrollBarEnabled(false);
        final LinearLayout row = new LinearLayout(c);
        row.setPadding(0, dp(2), 0, dp(2));
        hs.addView(row);
        final List<TextView> items = new ArrayList<>();
        int initial = -1;
        for (int i = 0; i < values.length; i++) {
            TextView t = new TextView(c);
            t.setGravity(Gravity.CENTER);
            t.setTextSize(12);
            int col = shown[i];
            float lum = (Color.red(col) * 0.299f + Color.green(col) * 0.587f + Color.blue(col) * 0.114f);
            t.setTextColor(lum > 150 ? Color.BLACK : Color.WHITE);
            if (values[i] == Cfg.DYN1 || values[i] == Cfg.DYN2) t.setText("You");
            if (values[i] == -100) { t.setText("#"); t.setTextSize(18); }
            t.setTag(col);
            LinearLayout.LayoutParams l = lp(dp(44), dp(44));
            l.rightMargin = dp(8);
            row.addView(t, l);
            items.add(t);
            if (values[i] == selected) initial = i;
        }
        final int[] sel = {initial};
        for (int i = 0; i < values.length; i++) {
            final int idx = i;
            items.get(i).setOnClickListener(v -> {
                if (values[idx] == -100) { pick.on(idx); return; }
                sel[0] = idx;
                markSwatches(items, values, idx, p);
                pick.on(idx);
            });
        }
        markSwatches(items, values, initial, p);
        onPalette(np -> markSwatches(items, values, sel[0], np));
        return hs;
    }

    private void markSwatches(List<TextView> items, int[] values, int sel, Palette np) {
        for (int i = 0; i < items.size(); i++) {
            GradientDrawable g = new GradientDrawable();
            g.setShape(GradientDrawable.OVAL);
            int col = (int) items.get(i).getTag();
            g.setColor(values[i] == -100 ? np.panelBgStrong : col);
            if (i == sel) g.setStroke(dp(3), np.acc);
            else g.setStroke(dp(1), np.withAlpha(np.fg, 20));
            items.get(i).setBackground(g);
            if (values[i] == -100) items.get(i).setTextColor(np.fg);
        }
    }


    static Typeface[] fontFaces() {
        Typeface[] f = new Typeface[Cfg.FONT_FAMILIES.length];
        for (int i = 0; i < f.length; i++) f[i] = Typeface.create(Cfg.FONT_FAMILIES[i], Typeface.NORMAL);
        return f;
    }

    /** Widget preview size in dp for a type. */
    static int[] previewSize(String type) {
        switch (type) {
            case "photo": return new int[]{170, 170};
            case "battery": case "countdown": return new int[]{160, 160};
            case "text": case "progress": return new int[]{320, 100};
            default: return new int[]{320, 150};
        }
    }

    // ---------- window ----------

    static void edgeToEdge(Activity a) {
        Window w = a.getWindow();
        w.setStatusBarColor(Color.TRANSPARENT);
        w.setNavigationBarColor(Color.TRANSPARENT);
        if (Build.VERSION.SDK_INT >= 29) w.setNavigationBarContrastEnforced(false);
        if (Build.VERSION.SDK_INT >= 30) {
            w.setDecorFitsSystemWindows(false);
        } else {
            w.getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                    | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                    | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION);
        }
    }

    static void bars(Window w, Palette p) {
        int mask = WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS
                | WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS;
        if (Build.VERSION.SDK_INT >= 30) {
            WindowInsetsController c = w.getInsetsController();
            if (c != null) c.setSystemBarsAppearance(p.light ? mask : 0, mask);
        } else {
            int flags = w.getDecorView().getSystemUiVisibility();
            if (p.light) flags |= View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR | View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR;
            else flags &= ~(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR | View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);
            w.getDecorView().setSystemUiVisibility(flags);
        }
    }

    /** Adds system-bar (and optionally IME) padding on top of the view's existing padding. */
    static void insetPadding(final View v, final boolean ime) {
        final int l0 = v.getPaddingLeft(), t0 = v.getPaddingTop(),
                r0 = v.getPaddingRight(), b0 = v.getPaddingBottom();
        v.setOnApplyWindowInsetsListener((view, ins) -> {
            int l, t, r, b;
            if (Build.VERSION.SDK_INT >= 30) {
                android.graphics.Insets s = ins.getInsets(WindowInsets.Type.systemBars()
                        | (ime ? WindowInsets.Type.ime() : 0));
                l = s.left; t = s.top; r = s.right; b = s.bottom;
            } else {
                l = ins.getSystemWindowInsetLeft();
                t = ins.getSystemWindowInsetTop();
                r = ins.getSystemWindowInsetRight();
                b = ins.getSystemWindowInsetBottom();
            }
            view.setPadding(l0 + l, t0 + t, r0 + r, b0 + b);
            return WindowInsets.CONSUMED;
        });
    }
}
