package com.sm.widget;

import android.app.Activity;
import android.appwidget.AppWidgetManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.DecelerateInterpolator;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

public class MainActivity extends Activity {
    Ui ui;
    LinearLayout mine;
    BgView bg, settingsBg;
    FadeView fade, settingsFade;
    SwipePanel settings;
    ScrollView settingsScroll;
    FrameLayout root;
    boolean settingsOpen;

    static final int[] ACCENTS = {0xFF45E0D4, 0xFF7C6BFF, 0xFF4F8DFF, 0xFF6BE38A,
            0xFFFFC247, 0xFFFF7A45, 0xFFFF6B9D, 0xFF9B6BFF};
    static final int[] THEME_MODES = {Prefs.MODE_AUTO, Prefs.MODE_LIGHT, Prefs.MODE_DARK};

    static final String[] DESC = {
            "Твоє фото у формі серця, кола, арки... Можна кілька - будуть гортатись",
            "Час і дата, які оновлюються самі",
            "Цитата, ім'я, нагадування - будь-що",
            "Кільце заряду з відсотками",
            "Скільки пройшло від дня, тижня, місяця, року",
            "Скільки днів до події"};

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        Ui.edgeToEdge(this);
        Shapes.load(this);
        ui = new Ui(this);
        Ui.bars(getWindow(), ui.p);

        root = new FrameLayout(this);
        bg = new BgView(this);
        bg.setPalette(ui.p);
        bg.setEffect(Prefs.effect(this));
        root.addView(bg, new FrameLayout.LayoutParams(Ui.MP, Ui.MP));

        fade = new FadeView(this);
        fade.setPalette(ui.p);
        FrameLayout.LayoutParams fl = new FrameLayout.LayoutParams(Ui.MP, ui.dp(110));
        fl.gravity = Gravity.TOP;
        root.addView(fade, fl);

        FrameLayout main = new FrameLayout(this);
        Ui.insetPadding(main, false);
        root.addView(main, new FrameLayout.LayoutParams(Ui.MP, Ui.MP));

        ScrollView sv = new ScrollView(this);
        sv.setFillViewport(true);
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        int pad = ui.dp(18);
        col.setPadding(pad, pad, pad, pad);
        sv.addView(col);
        main.addView(sv, new FrameLayout.LayoutParams(Ui.MP, Ui.MP));

        col.addView(ui.text("SM Widget", 34, Ui.FG, true));
        TextView sub = ui.text("Декоративні віджети для робочого столу.\nБез інтернету. Без реклами.", 15, Ui.MUTE, false);
        sub.setPadding(0, ui.dp(4), 0, ui.dp(6));
        col.addView(sub);

        mine = new LinearLayout(this);
        mine.setOrientation(LinearLayout.VERTICAL);
        col.addView(mine);

        col.addView(ui.header("Створити віджет"));
        for (int i = 0; i < Cfg.TYPES.length; i++) col.addView(card(Cfg.TYPES[i], DESC[i]));

        TextView tip = ui.text("Порада: віджет можна додати й так - довго натисни на робочий стіл → Віджети → SM Widget. "
                + "Щоб змінити віджет, просто торкнись його на екрані.", 13, Ui.MUTE, false);
        tip.setPadding(ui.dp(4), ui.dp(16), ui.dp(4), ui.dp(8));
        col.addView(tip);

        final GlassIconView gear = new GlassIconView(this, Icons.SETTINGS, 11,
                GlassIconView.CIRCLE, GlassIconView.ACCENT);
        ui.onPalette(gear::applyPalette);
        gear.setOnClickListener(v -> openSettings());
        FrameLayout.LayoutParams gl = new FrameLayout.LayoutParams(ui.dp(46), ui.dp(46));
        gl.gravity = Gravity.TOP | Gravity.END;
        gl.topMargin = ui.dp(10);
        gl.rightMargin = ui.dp(10);
        main.addView(gear, gl);

        bg.setGlassRoot(main);

        buildSettings();
        root.addView(settings, new FrameLayout.LayoutParams(Ui.MP, Ui.MP));
        settings.setVisibility(View.GONE);

        setContentView(root);
        refreshWidgets();
    }

    // ---------- main screen ----------

    View card(String type, String desc) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        ui.glass(card, 24, false);
        int p = ui.dp(16);
        card.setPadding(p, p, p, p);
        LinearLayout.LayoutParams l = ui.lp(Ui.MP, Ui.WC);
        l.bottomMargin = ui.dp(12);
        card.setLayoutParams(l);

        FrameLayout stage = new FrameLayout(this);
        GradientDrawable wall = new GradientDrawable(GradientDrawable.Orientation.TL_BR, new int[]{0xFF3A4A6B, 0xFF6B4A6B, 0xFF2D5B5B});
        wall.setCornerRadius(ui.dp(16));
        stage.setBackground(wall);
        stage.setPadding(ui.dp(12), ui.dp(12), ui.dp(12), ui.dp(12));
        int[] sz = Ui.previewSize(type);
        FrameLayout.LayoutParams wl = new FrameLayout.LayoutParams(type.equals("battery") || type.equals("countdown") || type.equals("photo") ? ui.dp(sz[0] * 0.8f) : Ui.MP, ui.dp(sz[1] * 0.8f));
        wl.gravity = Gravity.CENTER;
        try {
            Cfg d = Cfg.def(type);
            if (type.equals("photo")) d.shape = 3;
            View w = Render.build(this, d, -1).apply(this, stage);
            stage.addView(w, wl);
        } catch (Exception ignored) {}
        card.addView(stage, ui.lp(Ui.MP, Ui.WC));

        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(ui.dp(4), ui.dp(12), 0, 0);
        LinearLayout texts = new LinearLayout(this);
        texts.setOrientation(LinearLayout.VERTICAL);
        texts.addView(ui.text(Render.title(type), 18, Ui.FG, true));
        texts.addView(ui.text(desc, 13, Ui.MUTE, false));
        LinearLayout.LayoutParams tl = new LinearLayout.LayoutParams(0, Ui.WC, 1);
        tl.rightMargin = ui.dp(8);
        row.addView(texts, tl);
        TextView btn = ui.button("Створити", true);
        btn.setOnClickListener(v -> startActivity(new Intent(this, ConfigActivity.class).putExtra("type", type)));
        row.addView(btn);
        card.addView(row);
        return card;
    }

    @Override protected void onResume() {
        super.onResume();
        if (bg != null) bg.start();
        if (settingsOpen && settingsBg != null) settingsBg.start();
        Render.updateAll(this);
        new Thread(() -> Photos.gc(this)).start();
        refreshWidgets();
    }

    @Override protected void onPause() {
        super.onPause();
        if (bg != null) bg.stop();
        if (settingsBg != null) settingsBg.stop();
    }

    /** Rebuilds the "on the desktop" list; plain views so palette changes simply rebuild it. */
    void refreshWidgets() {
        if (mine == null) return;
        mine.removeAllViews();
        AppWidgetManager m = AppWidgetManager.getInstance(this);
        boolean any = false;
        for (String t : Cfg.TYPES) {
            for (int id : m.getAppWidgetIds(new ComponentName(this, Render.provider(t)))) {
                if (!any) {
                    TextView h = new TextView(this);
                    h.setText("На робочому столі");
                    h.setTextSize(14);
                    h.setTextColor(ui.p.fgMute);
                    h.setTypeface(android.graphics.Typeface.create("sans-serif-medium", android.graphics.Typeface.NORMAL));
                    h.setPadding(ui.dp(4), ui.dp(18), 0, ui.dp(8));
                    mine.addView(h);
                    any = true;
                }
                LinearLayout r = new LinearLayout(this);
                r.setGravity(Gravity.CENTER_VERTICAL);
                r.setBackground(Gfx.glass(this, ui.p, 18, false));
                r.setPadding(ui.dp(16), ui.dp(10), ui.dp(10), ui.dp(10));
                LinearLayout.LayoutParams l = ui.lp(Ui.MP, Ui.WC);
                l.bottomMargin = ui.dp(8);
                Cfg cfg = Cfg.load(this, id, t);
                String extra = t.equals("photo") ? " · " + cfg.photos.size() + " фото" : t.equals("text") || t.equals("countdown") ? (cfg.text1.isEmpty() ? "" : " · " + cfg.text1) : "";
                TextView name = new TextView(this);
                name.setText(Render.title(t) + extra);
                name.setTextSize(15);
                name.setTextColor(ui.p.fg);
                name.setSingleLine(true);
                name.setEllipsize(TextUtils.TruncateAt.END);
                r.addView(name, new LinearLayout.LayoutParams(0, Ui.WC, 1));
                TextView e = new TextView(this);
                e.setText("Змінити");
                e.setTextSize(15);
                e.setTextColor(ui.p.acc);
                e.setTypeface(android.graphics.Typeface.create("sans-serif-medium", android.graphics.Typeface.NORMAL));
                e.setGravity(Gravity.CENTER);
                e.setPadding(ui.dp(16), ui.dp(8), ui.dp(16), ui.dp(8));
                e.setBackground(Gfx.glass(this, ui.p, 100, false));
                final int wid = id;
                e.setOnClickListener(v -> startActivity(new Intent(this, ConfigActivity.class)
                        .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, wid)));
                r.addView(e);
                mine.addView(r, l);
            }
        }
    }

    // ---------- settings overlay ----------

    void buildSettings() {
        settings = new SwipePanel(this);
        settings.setBackgroundColor(ui.p.screenBg);
        settingsBg = new BgView(this);
        settingsBg.setPalette(ui.p);
        settingsBg.setEffect(Prefs.effect(this));
        settings.addView(settingsBg, new FrameLayout.LayoutParams(Ui.MP, Ui.MP));

        settingsFade = new FadeView(this);
        settingsFade.setPalette(ui.p);
        FrameLayout.LayoutParams fl = new FrameLayout.LayoutParams(Ui.MP, ui.dp(110));
        fl.gravity = Gravity.TOP;
        settings.addView(settingsFade, fl);

        settingsScroll = new ScrollView(this);
        settingsScroll.setFillViewport(true);
        Ui.insetPadding(settingsScroll, false);
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        int pad = ui.dp(16);
        col.setPadding(pad, pad, pad, pad);
        settingsScroll.addView(col);
        settings.addView(settingsScroll, new FrameLayout.LayoutParams(Ui.MP, Ui.MP));
        settingsBg.setGlassRoot(settingsScroll);

        LinearLayout head = new LinearLayout(this);
        head.setGravity(Gravity.CENTER_VERTICAL);
        TextView title = ui.text("Налаштування", 28, Ui.FG, true);
        head.addView(title, new LinearLayout.LayoutParams(0, Ui.WC, 1));
        final GlassIconView close = new GlassIconView(this, Icons.CLOSE, 11,
                GlassIconView.CIRCLE, GlassIconView.FG_DIM);
        ui.onPalette(close::applyPalette);
        close.setOnClickListener(v -> closeSettings());
        head.addView(close, new LinearLayout.LayoutParams(ui.dp(46), ui.dp(46)));
        col.addView(head);

        // theme
        LinearLayout themePanel = panel();
        themePanel.addView(ui.header("Тема"));
        themePanel.addView(ui.chips(new String[]{"Авто", "Світла", "Темна"}, null,
                selectedTheme(), i -> {
                    Prefs.setThemeMode(this, THEME_MODES[i]);
                    applyTheme();
                }));
        col.addView(themePanel);

        // accent
        LinearLayout accentPanel = panel();
        accentPanel.addView(ui.header("Акцент"));
        final HsvPickerView picker = new HsvPickerView(this);
        accentPanel.addView(ui.swatches(ACCENTS, ACCENTS, Prefs.accent(this), i -> {
            Prefs.setAccent(this, ACCENTS[i]);
            picker.setColor(ACCENTS[i]);
            applyTheme();
        }));
        picker.setColor(Prefs.accent(this));
        LinearLayout.LayoutParams pl = new LinearLayout.LayoutParams(Ui.MP, Ui.WC);
        pl.topMargin = ui.dp(10);
        accentPanel.addView(picker, pl);
        picker.setListener(color -> {
            Prefs.setAccent(this, color);
            applyTheme();
        });
        col.addView(accentPanel);

        // background effect
        LinearLayout effectPanel = panel();
        effectPanel.addView(ui.header("Фоновий ефект"));
        effectPanel.addView(ui.chips(Effects.NAMES, null, Prefs.effect(this), i -> {
            Prefs.setEffect(this, i);
            bg.setEffect(i);
            settingsBg.setEffect(i);
        }));
        col.addView(effectPanel);

        // corners
        LinearLayout cornerPanel = panel();
        cornerPanel.addView(ui.header("Кути"));
        final SliderView slider = new SliderView(this);
        final TextView radiusLabel = ui.text("Радіус: " + Math.round(Shapes.scale / Shapes.MAX_SCALE * 100) + "%", 13, Ui.MUTE, false);
        cornerPanel.addView(radiusLabel);
        cornerPanel.addView(ui.chips(new String[]{"Заокруглені", "Зрізані"}, null,
                Shapes.style == Shapes.CUT ? 1 : 0, i -> {
                    Shapes.style = i == 1 ? Shapes.CUT : Shapes.ROUND;
                    Prefs.setCornerStyle(this, Shapes.style);
                    refreshShapes();
                }));
        slider.setValue(Shapes.scale / Shapes.MAX_SCALE);
        slider.setListener(v -> {
            Shapes.scale = v * Shapes.MAX_SCALE;
            Prefs.setCornerScale(this, Shapes.scale);
            radiusLabel.setText("Радіус: " + Math.round(v * 100) + "%");
            refreshShapes();
        });
        ui.onPalette(slider::applyPalette);
        LinearLayout.LayoutParams sl = new LinearLayout.LayoutParams(Ui.MP, Ui.WC);
        sl.topMargin = ui.dp(8);
        cornerPanel.addView(slider, sl);
        col.addView(cornerPanel);

        settings.setSwipeListener(this::closeSettings);
    }

    int selectedTheme() {
        int mode = Prefs.themeMode(this);
        for (int i = 0; i < THEME_MODES.length; i++) if (THEME_MODES[i] == mode) return i;
        return 0;
    }

    LinearLayout panel() {
        LinearLayout p = new LinearLayout(this);
        p.setOrientation(LinearLayout.VERTICAL);
        ui.glass(p, 22, false);
        p.setPadding(ui.dp(12), ui.dp(6), ui.dp(12), ui.dp(12));
        LinearLayout.LayoutParams l = ui.lp(Ui.MP, Ui.WC);
        l.bottomMargin = ui.dp(12);
        p.setLayoutParams(l);
        return p;
    }

    void openSettings() {
        if (settingsOpen) return;
        settingsOpen = true;
        settings.setVisibility(View.VISIBLE);
        int w = root.getWidth() > 0 ? root.getWidth() : getResources().getDisplayMetrics().widthPixels;
        settings.setTranslationX(w);
        settings.animate().translationX(0f).setDuration(280)
                .setInterpolator(new DecelerateInterpolator()).start();
        settingsBg.start();
        bg.stop();
    }

    void closeSettings() {
        if (!settingsOpen) return;
        settingsOpen = false;
        int w = settings.getWidth() > 0 ? settings.getWidth() : getResources().getDisplayMetrics().widthPixels;
        settings.animate().translationX(w).setDuration(240)
                .setInterpolator(new DecelerateInterpolator())
                .withEndAction(() -> {
                    settings.setVisibility(View.GONE);
                    settingsBg.stop();
                    if (!isFinishing()) bg.start();
                }).start();
    }

    @Override public void onBackPressed() {
        if (settingsOpen) closeSettings();
        else super.onBackPressed();
    }

    void applyTheme() {
        Palette np = Ui.palette(this);
        ui.applyPalette(np);
        bg.setPalette(np);
        settingsBg.setPalette(np);
        settings.setBackgroundColor(np.screenBg);
        fade.setPalette(np);
        settingsFade.setPalette(np);
        Ui.bars(getWindow(), np);
        refreshWidgets();
    }

    void refreshShapes() {
        bg.refreshShapes();
        settingsBg.refreshShapes();
        root.invalidate();
    }

    /** Full-screen side sheet that closes on a right swipe, except on sliders/pickers. */
    static class SwipePanel extends FrameLayout {
        interface Listener { void onSwipeClose(); }
        private Listener listener;
        private float downX, downY;
        private boolean armed;

        SwipePanel(Context c) { super(c); }

        void setSwipeListener(Listener l) { listener = l; }

        @Override public boolean dispatchTouchEvent(MotionEvent e) {
            int a = e.getActionMasked();
            if (a == MotionEvent.ACTION_DOWN) {
                downX = e.getX();
                downY = e.getY();
                armed = !interactiveAt(this, e.getX(), e.getY());
            } else if ((a == MotionEvent.ACTION_UP || a == MotionEvent.ACTION_CANCEL) && armed) {
                float dx = e.getX() - downX, dy = e.getY() - downY;
                armed = false;
                if (dx > Gfx.dpf(getContext(), 72) && dx > Math.abs(dy) * 1.5f && listener != null) {
                    listener.onSwipeClose();
                }
            }
            return super.dispatchTouchEvent(e);
        }

        private static boolean interactiveAt(View root, float x, float y) {
            int[] loc = new int[2];
            root.getLocationOnScreen(loc);
            float sx = loc[0] + x, sy = loc[1] + y;
            return hits(root, sx, sy);
        }

        private static boolean hits(View v, float sx, float sy) {
            if (v.getVisibility() != VISIBLE || !v.isShown()) return false;
            int[] loc = new int[2];
            v.getLocationOnScreen(loc);
            if (sx < loc[0] || sy < loc[1] || sx >= loc[0] + v.getWidth() || sy >= loc[1] + v.getHeight()) return false;
            if (v instanceof SliderView || v instanceof HsvPickerView) return true;
            if (v instanceof ViewGroup) {
                ViewGroup g = (ViewGroup) v;
                for (int i = 0; i < g.getChildCount(); i++) {
                    if (hits(g.getChildAt(i), sx, sy)) return true;
                }
            }
            return false;
        }
    }
}
