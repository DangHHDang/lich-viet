package com.encorelich;

import android.app.Activity;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.text.SpannableString;
import android.text.TextUtils;
import android.text.style.RelativeSizeSpan;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.Locale;

/**
 * The tear-off day page and the cover shown while the app is minimised, each dressed for its day: the paper's
 * colours and a picture for the holiday, or the month's flower on an ordinary day. Builds views only; the
 * calendar screen decides which day to show.
 */
final class DayPage {
    /** What the page's band asks for: turn by a day (-1 back, 1 forward), or choose a day to go to. */
    interface Nav {
        void by(int delta);

        void choose();
    }

    // The day's dress.
    static final int T_PLAIN = 0, T_TET = 1, T_FLAG = 2, T_NOEL = 3, T_MOON = 4, T_FIREWORKS = 5, T_TAO = 6,
            T_GIAO_THUA = 7, T_GIO_TO = 8, T_RAM_GIENG = 9, T_PHAT_DAN = 10, T_DOAN_NGO = 11, T_VU_LAN = 12,
            T_VALENTINE = 13, T_WOMEN = 14, T_CHILDREN = 15, T_WOMEN_VN = 16, T_TEACHER = 17;

    /** The colours of a page. */
    static final class Paper {
        /** Paper, ink, softer ink, the band and its ink, the accent (red days, lunar day, holidays), rules. */
        final int paper, ink, soft, band, bandInk, accent, rule;

        Paper(int paper, int ink, int soft, int band, int bandInk, int accent, int rule) {
            this.paper = paper;
            this.ink = ink;
            this.soft = soft;
            this.band = band;
            this.bandInk = bandInk;
            this.accent = accent;
            this.rule = rule;
        }

        Paper withBand(int band) {
            return new Paper(paper, ink, soft, band, bandInk, accent, rule);
        }

        boolean night() {
            return paper == NIGHT.paper;
        }

        boolean red() {
            return paper == RED.paper;
        }
    }

    /** Cream paper with a vermilion band; the band takes the accent chosen in the settings. */
    private static final Paper PLAIN = new Paper(0xFFFBF6EC, 0xFF1F1B16, 0xFF6B5E50, 0xFFC8372D, 0xFFFFFFFF,
            0xFFC8372D, 0x22000000);
    /** Tết red with gold. */
    private static final Paper RED = new Paper(0xFFB91F17, 0xFFFFF0CF, 0xFFF7CFA0, 0xFF7E120C, 0xFFFFD76A, 0xFFFFD24D,
            0x40FFE7B0);
    /** Night blue for Christmas, mid-autumn, the lantern festival and New Year's fireworks. */
    private static final Paper NIGHT = new Paper(0xFF17213B, 0xFFF3F1EA, 0xFFAEB8CC, 0xFFC8372D, 0xFFFFFFFF,
            0xFFFFC857, 0x33FFFFFF);
    /** Pink for 14/2, 8/3 and 20/10. */
    private static final Paper ROSE = new Paper(0xFFFFF1F3, 0xFF2A1A1F, 0xFF7A5560, 0xFFD6336C, 0xFFFFFFFF, 0xFFC2255C,
            0x22000000);
    /** Sky blue for children's day. */
    private static final Paper SKY = new Paper(0xFFEEF6FF, 0xFF16222E, 0xFF4F6275, 0xFF2F7BDB, 0xFFFFFFFF, 0xFFC8372D,
            0x22000000);
    /** Warm ivory with a gold band for Phật đản. */
    private static final Paper LOTUS = new Paper(0xFFFFF6EA, 0xFF2A2118, 0xFF6F5A42, 0xFFB7791F, 0xFFFFFFFF,
            0xFFB4412E, 0x22000000);

    /** Each theme's paper, by T_ number. */
    private static final Paper[] PAPERS = {PLAIN, RED, PLAIN, NIGHT, NIGHT, NIGHT, RED, RED, PLAIN, NIGHT, LOTUS, PLAIN,
            PLAIN, ROSE, ROSE, SKY, ROSE, PLAIN};
    /** The picture in the top-right corner of the themes that have just one, by T_ number (0: none or drawn apart). */
    private static final int[] CORNER = {0, 0, 0, 0, 0, 0, 0, 0, R.drawable.decor_gio_to, R.drawable.decor_ram_gieng,
            R.drawable.decor_phat_dan, R.drawable.decor_doan_ngo, R.drawable.decor_vu_lan, R.drawable.decor_valentine,
            R.drawable.decor_phu_nu_83, R.drawable.decor_thieu_nhi, R.drawable.decor_phu_nu_vn, R.drawable.decor_nha_giao};
    /** Each solar month's flower (or taste) for ordinary days. */
    private static final int[] MONTH_ART = {R.drawable.decor_thang_01, R.drawable.decor_thang_02,
            R.drawable.decor_thang_03, R.drawable.decor_thang_04, R.drawable.decor_thang_05, R.drawable.decor_thang_06,
            R.drawable.decor_thang_07, R.drawable.decor_thang_08, R.drawable.decor_thang_09, R.drawable.decor_thang_10,
            R.drawable.decor_thang_11, R.drawable.decor_thang_12};

    // Serif for the digits only: Android 4.3's serif face may lack some Vietnamese marks.
    private static final Typeface SERIF = Typeface.create("serif", Typeface.BOLD);
    private static final Typeface ITALIC = Typeface.create("sans-serif", Typeface.ITALIC);
    private static final Locale VI = new Locale("vi");

    private final Activity a;

    DayPage(Activity a) {
        this.a = a;
    }

    private int dp(float v) {
        return Ui.dp(a, v);
    }

    /**
     * The day's dress: ông Táo (23 Chạp) with the carp, Giao thừa, Tết from 24 Chạp to mùng 7, New Year's fireworks,
     * Christmas week, Giỗ Tổ, the flag on 30/4, 1/5 and 2/9, mid-autumn (12–15/8 âm), the lunar festivals, and the
     * solar days for women, children and teachers. Days in a leap lunar month are never festivals.
     */
    static int theme(int jd) {
        int[] s = Lunar.date(jd);
        Lunar.Date l = Days.lunar(jd);
        boolean lunar = !l.leap;
        if (lunar && l.month == 12 && l.day == 23) return T_TAO;
        Lunar.Date next = Days.lunar(jd + 1);
        if (!next.leap && next.month == 1 && next.day == 1) return T_GIAO_THUA;
        if (lunar && ((l.month == 12 && l.day >= 24) || (l.month == 1 && l.day <= 7))) return T_TET;
        if ((s[1] == 12 && s[0] == 31) || (s[1] == 1 && s[0] == 1)) return T_FIREWORKS;
        if (s[1] == 12 && s[0] >= 20 && s[0] <= 26) return T_NOEL;
        if (lunar && l.month == 3 && l.day == 10) return T_GIO_TO;
        if ((s[1] == 4 && s[0] == 30) || (s[1] == 5 && s[0] == 1) || (s[1] == 9 && s[0] == 2)) return T_FLAG;
        if (lunar && l.month == 8 && l.day >= 12 && l.day <= 15) return T_MOON;
        if (lunar && l.month == 1 && l.day == 15) return T_RAM_GIENG;
        if (lunar && l.month == 4 && l.day == 15) return T_PHAT_DAN;
        if (lunar && l.month == 5 && l.day == 5) return T_DOAN_NGO;
        if (lunar && l.month == 7 && l.day == 15) return T_VU_LAN;
        if (s[1] == 2 && s[0] == 14) return T_VALENTINE;
        if (s[1] == 3 && s[0] == 8) return T_WOMEN;
        if (s[1] == 6 && s[0] == 1) return T_CHILDREN;
        if (s[1] == 10 && s[0] == 20) return T_WOMEN_VN;
        if (s[1] == 11 && s[0] == 20) return T_TEACHER;
        return T_PLAIN;
    }

    /** The theme's colours; the plain page's band takes the accent chosen in the settings. */
    static Paper paper(int theme) {
        return PAPERS[theme] == PLAIN ? PLAIN.withBand(Ui.RED) : PAPERS[theme];
    }

    private static int themeOf(Activity a, int jd) {
        return Store.holidays(a) ? theme(jd) : T_PLAIN;
    }

    /** Sundays and major holidays have a red number. */
    private static boolean redDay(Activity a, int jd) {
        return Days.weekday(jd) == 6 || (Store.holidays(a) && Days.majorHoliday(jd));
    }

    // ---- the page ----

    /**
     * Fills the page (a vertical LinearLayout of fixed height) for day jd: the band with arrows and month, the big
     * day, weekday, holidays, lunar day with its moon and can chi, and a saying at the foot. width is the page's
     * width in pixels, for the Christmas scene that spans it.
     */
    void fill(LinearLayout bloc, int jd, int today, int width, final Nav turn) {
        bloc.removeAllViews();
        int[] s = Lunar.date(jd);
        Lunar.Date l = Days.lunar(jd);
        int theme = themeOf(a, jd);
        Paper p = paper(theme);
        boolean red = redDay(a, jd);
        // The paper over the screen's colour, so the moving layer never flashes its corners white on BB10.
        bloc.setBackground(new CardBackground(a, p.paper, 18));

        LinearLayout top = new LinearLayout(a);
        top.setGravity(Gravity.CENTER_VERTICAL);
        top.setPadding(dp(4), 0, dp(4), 0);
        GradientDrawable band = new GradientDrawable();
        band.setColor(p.band);
        float r = dp(18);
        band.setCornerRadii(new float[] {r, r, r, r, 0, 0, 0, 0});
        top.setBackground(band);
        top.addView(Ui.icon(a, Ui.ICON_PREV, p.bandInk, v -> turn.by(-1)), new LinearLayout.LayoutParams(dp(40), dp(32)));
        TextView month = Ui.text(a, "THÁNG " + s[1] + " · " + s[2], 13, p.bandInk);
        month.setTypeface(Ui.BOLD);
        month.setGravity(Gravity.CENTER);
        month.setPadding(0, dp(7), 0, dp(7));
        // The month is a button too: it opens "Đi tới".
        month.setClickable(true);
        month.setOnClickListener(v -> turn.choose());
        top.addView(month, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        top.addView(Ui.icon(a, Ui.ICON_NEXT, p.bandInk, v -> turn.by(1)), new LinearLayout.LayoutParams(dp(40), dp(32)));
        bloc.addView(top);

        // The page under the band takes all the height left in the fixed-size page.
        FrameLayout page = new FrameLayout(a);
        bloc.addView(page, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        int foot = decorate(page, theme, s[1], width);
        LinearLayout body = new LinearLayout(a);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setGravity(Gravity.CENTER_HORIZONTAL);
        body.setPadding(dp(14), 0, dp(14), foot > 0 ? 0 : dp(10));
        page.addView(body, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT));

        TextView number = Ui.text(a, String.valueOf(s[0]), 66, red ? p.accent : p.ink);
        number.setTypeface(SERIF);
        number.setGravity(Gravity.CENTER);
        number.setIncludeFontPadding(false);
        number.setPadding(0, dp(4), 0, 0);
        // A soft shadow keeps the number clear of the bright moon and fireworks on the night pages.
        if (p.night()) number.setShadowLayer(dp(6), 0, dp(1), 0xCC0B1020);
        body.addView(number);
        TextView weekday = Ui.text(a, QuickAdd.WEEKDAYS[Days.weekday(jd)].toUpperCase(VI) + (jd == today ? " · HÔM NAY"
                : ""), 14, red ? p.accent : p.ink);
        weekday.setTypeface(Ui.BOLD);
        weekday.setGravity(Gravity.CENTER);
        body.addView(weekday);
        if (Store.holidays(a)) {
            for (String h : Days.holidays(jd)) {
                TextView t = Ui.text(a, h, 13, p.accent);
                t.setTypeface(Ui.BOLD);
                t.setGravity(Gravity.CENTER);
                t.setPadding(0, dp(2), 0, 0);
                body.addView(t);
            }
        }

        View rule = new View(a);
        rule.setBackgroundColor(p.rule);
        LinearLayout.LayoutParams rl = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                Math.max(1, dp(1)));
        rl.topMargin = dp(8);
        rl.bottomMargin = dp(6);
        body.addView(rule, rl);
        body.addView(lunarRow(jd, l, p));

        // The rest of the page is free space; the saying sits at its foot, so a longer one only grows upward.
        body.addView(new View(a), new LinearLayout.LayoutParams(1, 0, 1f));
        if (foot > 0) {
            // Christmas: keep the scene's height clear at the foot.
            body.addView(new View(a), new LinearLayout.LayoutParams(1, foot));
        } else {
            body.addView(saying(jd, p));
        }
    }

    /** Left: the lunar day with tonight's moon and the month's name; right: can chi of year, month, day and the term. */
    private View lunarRow(int jd, Lunar.Date l, Paper p) {
        LinearLayout row = new LinearLayout(a);
        row.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout left = new LinearLayout(a);
        left.setOrientation(LinearLayout.VERTICAL);
        left.setGravity(Gravity.CENTER_HORIZONTAL);
        TextView label = Ui.text(a, "ÂM LỊCH", 10, p.soft);
        label.setTypeface(Ui.BOLD);
        left.addView(label);
        LinearLayout moonRow = new LinearLayout(a);
        moonRow.setGravity(Gravity.CENTER_VERTICAL);
        int moonLit = p.night() ? 0xFFFFE7A3 : p.red() ? 0xFFFFD24D : 0xFFE9B23E;
        int ink = p.ink & 0x00FFFFFF;
        MoonView moon = new MoonView(a, l.day, moonLit, ink | (p.night() || p.red() ? 0x33000000 : 0x1F000000),
                ink | 0x40000000);
        LinearLayout.LayoutParams ml = new LinearLayout.LayoutParams(dp(22), dp(22));
        ml.rightMargin = dp(7);
        moonRow.addView(moon, ml);
        TextView day = Ui.text(a, String.valueOf(l.day), 30, p.accent);
        day.setTypeface(SERIF);
        day.setIncludeFontPadding(false);
        moonRow.addView(day);
        left.addView(moonRow);
        left.addView(Ui.text(a, "Tháng " + Lunar.monthFullName(l.month) + (l.leap ? " nhuận" : ""), 12, p.ink));
        row.addView(left, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));

        View split = new View(a);
        split.setBackgroundColor(p.rule);
        row.addView(split, new LinearLayout.LayoutParams(Math.max(1, dp(1)), dp(52)));
        LinearLayout right = new LinearLayout(a);
        right.setOrientation(LinearLayout.VERTICAL);
        right.setPadding(dp(12), 0, 0, 0);
        right.addView(Ui.text(a, "Năm " + Lunar.yearName(l.year), 12.5f, p.ink));
        right.addView(Ui.text(a, "Tháng " + Lunar.monthName(l.month, l.year), 12.5f, p.ink));
        right.addView(Ui.text(a, "Ngày " + Lunar.dayName(jd), 12.5f, p.ink));
        String term = Lunar.termStarting(jd);
        if (term != null) right.addView(Ui.text(a, "Tiết " + term, 12.5f, p.accent));
        row.addView(right, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1.3f));
        return row;
    }

    /** The day's saying, and where it comes from in smaller type; long ones a size smaller so the page still fits. */
    private TextView saying(int jd, Paper p) {
        String quote = "“" + Proverbs.forDay(jd) + "”", origin = Proverbs.originForDay(jd);
        SpannableString line = new SpannableString(quote + (origin.isEmpty() ? "" : "  — " + origin));
        if (!origin.isEmpty()) line.setSpan(new RelativeSizeSpan(0.85f), quote.length(), line.length(), 0);
        TextView t = Ui.text(a, "", line.length() > 80 ? 12 : 13, p.soft);
        t.setText(line);
        t.setTypeface(ITALIC);
        t.setGravity(Gravity.CENTER);
        t.setPadding(dp(4), dp(6), dp(4), 0);
        return t;
    }

    // ---- pictures ----

    /** A picture at the given width in pixels, its height kept in proportion, for a FrameLayout; params go to out[0]. */
    private ImageView picture(int res, int width, FrameLayout.LayoutParams[] out, int gravity) {
        Drawable dr = a.getResources().getDrawable(res);
        ImageView iv = new ImageView(a);
        iv.setImageDrawable(dr);
        iv.setScaleType(ImageView.ScaleType.FIT_XY);
        int height = Math.round(width * dr.getIntrinsicHeight() / (float) Math.max(1, dr.getIntrinsicWidth()));
        out[0] = new FrameLayout.LayoutParams(width, height, gravity);
        return iv;
    }

    /**
     * Lays the day's pictures behind the page's text. Returns the height to keep free at the page's foot (only the
     * Christmas scene sits there).
     */
    private int decorate(FrameLayout page, int theme, int solarMonth, int width) {
        FrameLayout.LayoutParams[] lp = new FrameLayout.LayoutParams[1];
        switch (theme) {
            case T_TET:
                page.addView(picture(R.drawable.decor_dao, dp(130), lp, Gravity.TOP | Gravity.LEFT), lp[0]);
                page.addView(picture(R.drawable.decor_mai, dp(130), lp, Gravity.TOP | Gravity.RIGHT), lp[0]);
                return 0;
            case T_TAO:
                page.addView(picture(R.drawable.decor_dao, dp(120), lp, Gravity.TOP | Gravity.LEFT), lp[0]);
                ImageView carp = picture(R.drawable.decor_cachep, dp(140), lp, Gravity.TOP | Gravity.RIGHT);
                lp[0].topMargin = dp(2);
                page.addView(carp, lp[0]);
                return 0;
            case T_GIAO_THUA:
                ImageView eve = picture(R.drawable.decor_fireworks, dp(260), lp, Gravity.TOP | Gravity.RIGHT);
                eve.setAlpha(0.85f);
                page.addView(eve, lp[0]);
                page.addView(picture(R.drawable.decor_dao, dp(120), lp, Gravity.TOP | Gravity.LEFT), lp[0]);
                return 0;
            case T_FLAG:
                ImageView flag = picture(R.drawable.decor_flag, dp(80), lp, Gravity.TOP | Gravity.RIGHT);
                lp[0].topMargin = dp(8);
                lp[0].rightMargin = dp(6);
                page.addView(flag, lp[0]);
                return 0;
            case T_MOON:
                page.addView(picture(R.drawable.decor_trungthu, dp(122), lp, Gravity.TOP | Gravity.RIGHT), lp[0]);
                return 0;
            case T_FIREWORKS:
                ImageView fireworks = picture(R.drawable.decor_fireworks, dp(300), lp,
                        Gravity.TOP | Gravity.CENTER_HORIZONTAL);
                // Softer, so the day number in front stays easy to read.
                fireworks.setAlpha(0.75f);
                page.addView(fireworks, lp[0]);
                return 0;
            case T_NOEL:
                // The scene is the page's foot, its bottom corners rounded like the page's. Its top third is faded
                // sky, so that much may sit behind the lunar lines.
                page.addView(picture(R.drawable.decor_noel, width, lp, Gravity.BOTTOM), lp[0]);
                return Math.max(0, lp[0].height - dp(40));
            case T_PLAIN:
                // An ordinary day: the month's flower, smaller and a little softer than a holiday's picture.
                ImageView flower = corner(MONTH_ART[solarMonth - 1], dp(116), dp(120), lp);
                flower.setAlpha(0.9f);
                lp[0].topMargin = dp(2);
                page.addView(flower, lp[0]);
                return 0;
            default:
                ImageView art = corner(CORNER[theme], dp(126), dp(132), lp);
                lp[0].topMargin = dp(4);
                lp[0].rightMargin = dp(2);
                page.addView(art, lp[0]);
                return 0;
        }
    }

    /** A top-right picture: wide ones 150dp wide, others at most maxWidth wide and about maxHeight high. */
    private ImageView corner(int res, int maxWidth, int maxHeight, FrameLayout.LayoutParams[] lp) {
        Drawable dr = a.getResources().getDrawable(res);
        float aspect = dr.getIntrinsicWidth() / (float) Math.max(1, dr.getIntrinsicHeight());
        int w = aspect > 1.25f ? dp(150) : Math.min(maxWidth, Math.round(maxHeight * aspect));
        return picture(res, w, lp, Gravity.TOP | Gravity.RIGHT);
    }

    // ---- the cover: what the BB10 active frame shows while the app is minimised ----

    /** Today as one big calendar leaf: weekday band, the day, the month, the lunar date and a holiday. */
    void fillCover(FrameLayout cover, int today) {
        cover.removeAllViews();
        int[] s = Lunar.date(today);
        Lunar.Date l = Days.lunar(today);
        Paper p = paper(themeOf(a, today));
        cover.setBackgroundColor(p.paper);
        LinearLayout leaf = new LinearLayout(a);
        leaf.setOrientation(LinearLayout.VERTICAL);
        leaf.setGravity(Gravity.CENTER_HORIZONTAL);
        TextView band = Ui.text(a, QuickAdd.WEEKDAYS[Days.weekday(today)].toUpperCase(VI), 30, p.bandInk);
        band.setTypeface(Ui.BOLD);
        band.setGravity(Gravity.CENTER);
        band.setBackgroundColor(p.band);
        band.setPadding(0, dp(12), 0, dp(12));
        leaf.addView(band, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT));
        TextView number = Ui.text(a, String.valueOf(s[0]), 150, redDay(a, today) ? p.accent : p.ink);
        number.setTypeface(SERIF);
        number.setIncludeFontPadding(false);
        number.setGravity(Gravity.CENTER);
        number.setPadding(0, dp(6), 0, 0);
        leaf.addView(number);
        TextView month = Ui.text(a, "Tháng " + s[1] + " · " + s[2], 22, p.soft);
        month.setTypeface(Ui.BOLD);
        leaf.addView(month);
        TextView lunar = Ui.text(a, l.day + "/" + l.month + (l.leap ? " nhuận" : "") + " âm · " + Lunar.yearName(l.year),
                24, p.accent);
        lunar.setTypeface(Ui.BOLD);
        lunar.setPadding(0, dp(4), 0, 0);
        leaf.addView(lunar);
        if (Store.holidays(a) && !Days.holidays(today).isEmpty()) {
            TextView h = Ui.text(a, Days.holidays(today).get(0), 20, p.accent);
            h.setGravity(Gravity.CENTER);
            h.setSingleLine(true);
            h.setEllipsize(TextUtils.TruncateAt.END);
            leaf.addView(h);
        }
        cover.addView(leaf, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.CENTER_VERTICAL));
    }
}
