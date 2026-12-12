package com.encorelich;

import android.app.Activity;
import android.content.Intent;
import android.graphics.drawable.ColorDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.List;
import java.util.Locale;

/**
 * The calendar: a tear-off day page (one full screen) or a month grid with lunar dates, the day's events, and what
 * is coming up. "+" opens quick add; on the Q20 any letter typed opens it too, and the trackpad turns the days. On
 * the month, tapping the selected day again (or clicking the trackpad) opens its page. Minimised, the app shows
 * today's date as a big calendar leaf, so the BB10 active frame reads like a date icon.
 */
public final class MainActivity extends Activity {
    static final String EXTRA_DAY = "day";
    private static final int MAX_UPCOMING = 3;
    /** How far ahead "Sắp tới" looks. */
    private static final int UPCOMING_DAYS = 120;

    private final Handler handler = new Handler();
    private DayPage dayPage;
    private FrameLayout cover;
    private ScrollView scroll;
    private View topRow;
    private LinearLayout column, dayCard, upcoming, bloc;
    private Slide blocSlide, gridSlide;
    private TextView dayChip, monthChip, title, subtitle, countdown;
    private MonthView grid;
    /** Day page (tear-off calendar) or month grid; kept between launches. */
    private boolean dayMode;
    /** Set while opening one of the app's own screens, so pausing for it does not show the cover. */
    private boolean openingOwn;
    private int today, selected, viewMonth, viewYear;
    /** The look this screen was built with (Ui.stamp); a change in the settings rebuilds it. */
    private int look;

    @Override
    protected void onCreate(Bundle saved) {
        super.onCreate(saved);
        today = Reminders.todayJd();
        selected = getIntent().getIntExtra(EXTRA_DAY, today);
        build();
    }

    /**
     * Builds the whole screen in the current look. Called again in place after the look changes in the settings:
     * recreating the activity instead left BB10 showing the minimised cover with no way back.
     */
    private void build() {
        Ui.load(this);
        look = Ui.stamp(this);
        dayPage = new DayPage(this);
        dayMode = Store.dayView(this);
        getWindow().setBackgroundDrawable(new ColorDrawable(Ui.BG));
        FrameLayout root = new FrameLayout(this);
        scroll = new ScrollView(this);
        scroll.setOverScrollMode(View.OVER_SCROLL_NEVER);
        scroll.setVerticalScrollBarEnabled(false);
        column = new LinearLayout(this);
        column.setOrientation(LinearLayout.VERTICAL);
        column.setPadding(dp(10), dp(6), dp(10), dp(18));
        column.setClipChildren(false);
        scroll.addView(column);
        root.addView(scroll);
        cover = new FrameLayout(this);
        cover.setVisibility(View.GONE);
        cover.setClickable(true);
        cover.setOnClickListener(v -> hideCover());
        root.addView(cover, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT));
        setContentView(root);

        topBar();

        bloc = new LinearLayout(this);
        bloc.setOrientation(LinearLayout.VERTICAL);
        blocSlide = new Slide(this, bloc);
        blocSlide.setTurner(direction -> go(selected + direction));
        column.addView(blocSlide, Ui.fill(this, 6, 0));

        LinearLayout monthBox = new LinearLayout(this);
        monthBox.setOrientation(LinearLayout.VERTICAL);
        // Opaque, so the moving layer never shows clear pixels (BB10 drew them white).
        monthBox.setBackgroundColor(Ui.BG);
        monthBox.addView(monthHeader());
        grid = new MonthView(this);
        grid.setListener(new MonthView.Listener() {
            @Override
            public void onPick(int jd) {
                // A second tap on the selected day (or a double tap) opens its day page.
                if (jd == selected) setMode(true);
                else pick(jd);
            }

            @Override
            public void onSwipe(int direction) {
                slideMonth(direction);
            }
        });
        monthBox.addView(grid);
        gridSlide = new Slide(this, monthBox);
        gridSlide.setTurner(direction -> slideMonth(direction));
        column.addView(gridSlide, Ui.fill(this, 4, 0));

        dayCard = Ui.card(this);
        column.addView(dayCard, Ui.fill(this, 8, 0));
        LinearLayout upcomingHead = new LinearLayout(this);
        upcomingHead.setGravity(Gravity.BOTTOM);
        upcomingHead.addView(Ui.section(this, "Sắp tới"), new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        countdown = Ui.text(this, "", 12, Ui.LUNAR_MARK);
        countdown.setTypeface(Ui.BOLD);
        countdown.setPadding(0, 0, dp(2), dp(6));
        upcomingHead.addView(countdown);
        column.addView(upcomingHead);
        upcoming = Ui.card(this);
        column.addView(upcoming);

        // Once laid out, give the day page the height left below the top row, less a small gap, so every day has
        // the same full-frame page. Set on the page just built: after a colour change the page is new.
        root.post(() -> {
            int h = scroll.getHeight() - column.getPaddingTop() - topRow.getHeight() - dp(6) - dp(8);
            if (h > dp(240)) {
                bloc.setMinimumHeight(h);
                bloc.requestLayout();
            }
        });

        showMonthOf(selected);
        // Keep focus off the buttons on start, so the trackpad turns the days.
        column.setFocusableInTouchMode(true);
        column.requestFocus();
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        int day = intent.getIntExtra(EXTRA_DAY, -1);
        if (day > 0) {
            selected = day;
            showMonthOf(day);
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        openingOwn = false;
        hideCover();
        today = Reminders.todayJd();
        // The look was changed in the settings: build the screen again in the new colours (that also refreshes).
        if (Ui.stamp(this) != look) build();
        else refresh();
        Reminders.schedule(this);
    }

    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        // Back in front: never leave the cover up, even if BB10 skipped onResume.
        if (hasFocus) hideCover();
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (!isFinishing() && !openingOwn) showCover();
    }

    @Override
    public void startActivity(Intent intent) {
        openingOwn = true;
        super.startActivity(intent);
    }

    private int dp(float v) {
        return Ui.dp(this, v);
    }

    // ---- the cover ----

    private void showCover() {
        today = Reminders.todayJd();
        dayPage.fillCover(cover, today);
        cover.setVisibility(View.VISIBLE);
        // While minimised over midnight, turn the leaf to the new day.
        handler.removeCallbacks(coverTick);
        handler.postDelayed(coverTick, Math.max(1000, Reminders.midnight(today + 1) - System.currentTimeMillis() + 1000));
    }

    private void hideCover() {
        handler.removeCallbacks(coverTick);
        if (cover == null) return;
        cover.setVisibility(View.GONE);
        cover.removeAllViews();
    }

    private final Runnable coverTick = new Runnable() {
        @Override
        public void run() {
            if (cover.getVisibility() == View.VISIBLE) showCover();
        }
    };

    // ---- top bar and month header ----

    /** One low row: Ngày | Tháng, then Hôm nay, search, about, settings and +. */
    private void topBar() {
        LinearLayout r = new LinearLayout(this);
        r.setGravity(Gravity.CENTER_VERTICAL);
        dayChip = Ui.chip(this, "Ngày", v -> setMode(true));
        monthChip = Ui.chip(this, "Tháng", v -> setMode(false));
        TextView todayChip = Ui.chip(this, "Hôm nay", v -> go(today));
        // Three chips and four buttons only just fit the Q20's width: a little less padding leaves some room.
        for (TextView chip : new TextView[] {dayChip, monthChip, todayChip}) chip.setPadding(dp(8), 0, dp(8), 0);
        r.addView(dayChip, chipParams(0));
        r.addView(monthChip, chipParams(4));
        r.addView(new View(this), new LinearLayout.LayoutParams(0, 1, 1));
        r.addView(todayChip, chipParams(0));
        r.addView(Ui.icon(this, Ui.ICON_SEARCH, false, v -> startActivity(new Intent(this, EventsActivity.class))),
                square(4));
        r.addView(Ui.icon(this, Ui.ICON_INFO, false, v -> AboutDialog.show(this)), square(4));
        r.addView(Ui.icon(this, Ui.ICON_GEAR, false, v -> startActivity(new Intent(this, SettingsActivity.class))),
                square(4));
        r.addView(Ui.icon(this, Ui.ICON_PLUS, true, v -> quickAdd("")), square(4));
        column.addView(r);
        topRow = r;
    }

    private LinearLayout.LayoutParams chipParams(int leftDp) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(36));
        lp.leftMargin = dp(leftDp);
        return lp;
    }

    private LinearLayout.LayoutParams square(int leftDp) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(34), dp(36));
        lp.leftMargin = dp(leftDp);
        return lp;
    }

    /** ‹ Tháng 12 · 2026 › over the grid, with the lunar months it spans; it turns with the grid. */
    private View monthHeader() {
        LinearLayout r = new LinearLayout(this);
        r.setGravity(Gravity.CENTER_VERTICAL);
        r.addView(Ui.icon(this, Ui.ICON_PREV, false, v -> slideMonth(-1)), new LinearLayout.LayoutParams(dp(36), dp(36)));
        LinearLayout titles = new LinearLayout(this);
        titles.setOrientation(LinearLayout.VERTICAL);
        titles.setGravity(Gravity.CENTER_HORIZONTAL);
        title = Ui.text(this, "", 17, Ui.TEXT);
        title.setTypeface(Ui.LIGHT);
        title.setGravity(Gravity.CENTER);
        title.setSingleLine(true);
        subtitle = Ui.text(this, "", 11, Ui.MUTED);
        subtitle.setGravity(Gravity.CENTER);
        subtitle.setSingleLine(true);
        subtitle.setEllipsize(TextUtils.TruncateAt.END);
        titles.addView(title);
        titles.addView(subtitle);
        // The month's title opens "Đi tới": another month and year, or a lunar date over the coming years.
        titles.setClickable(true);
        titles.setBackground(Ui.press(this, 0x00000000, Ui.PRESSED, 12));
        titles.setOnClickListener(v -> goTo());
        r.addView(titles, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        r.addView(Ui.icon(this, Ui.ICON_NEXT, false, v -> slideMonth(1)), new LinearLayout.LayoutParams(dp(36), dp(36)));
        r.setPadding(0, 0, 0, dp(2));
        return r;
    }

    // ---- quick add ----

    private void quickAdd(String initial) {
        QuickAddDialog.show(this, today, selected, initial, e -> {
            Store.put(this, e);
            Reminders.schedule(this);
            Ui.toast(this, "Đã thêm «" + e.title + "»");
            int next = QuickAdd.nextOccurrence(e, Math.min(today, selected));
            if (next >= 0 && next != selected) go(next);
            else refresh();
        });
    }

    // ---- moving between days and months ----

    private void setMode(boolean day) {
        dayMode = day;
        Store.setDayView(this, day);
        refresh();
    }

    /** Moves to a day, turning the page (or the month) like a card when that changes what is shown. */
    private void go(final int jd) {
        if (jd == selected) {
            refresh();
            return;
        }
        int direction = jd > selected ? 1 : -1;
        int[] s = Lunar.date(jd);
        if (dayMode) blocSlide.slide(direction, () -> pick(jd));
        else if (s[1] != viewMonth || s[2] != viewYear) gridSlide.slide(direction, () -> pick(jd));
        else pick(jd);
    }

    /** "Đi tới": shows the chosen day (in its month on the grid, or its page). */
    private void goTo() {
        GoToDialog.show(this, today, selected, jd -> {
            if (dayMode) go(jd);
            else if (jd != selected) gridSlide.slide(jd > selected ? 1 : -1, () -> pick(jd));
        });
    }

    private void slideMonth(final int delta) {
        gridSlide.slide(delta, () -> moveMonth(delta));
    }

    private void showMonthOf(int jd) {
        int[] s = Lunar.date(jd);
        viewMonth = s[1];
        viewYear = s[2];
        refresh();
    }

    /** The month before or after; the same day of the month stays selected (or the month's last day). */
    private void moveMonth(int delta) {
        viewMonth += delta;
        if (viewMonth < 1) {
            viewMonth = 12;
            viewYear--;
        } else if (viewMonth > 12) {
            viewMonth = 1;
            viewYear++;
        }
        int day = Math.min(Lunar.date(selected)[0], Lunar.monthLength(viewMonth, viewYear));
        selected = Lunar.jd(day, viewMonth, viewYear);
        refresh();
    }

    private void pick(int jd) {
        int[] s = Lunar.date(jd);
        selected = jd;
        if (s[1] != viewMonth || s[2] != viewYear) {
            showMonthOf(jd);
        } else {
            grid.select(jd);
            if (dayMode) showPage();
            showDay();
        }
    }

    private void showPage() {
        int width = getResources().getDisplayMetrics().widthPixels - column.getPaddingLeft() - column.getPaddingRight();
        dayPage.fill(bloc, selected, today, width, new DayPage.Nav() {
            @Override
            public void by(int delta) {
                go(selected + delta);
            }

            @Override
            public void choose() {
                goTo();
            }
        });
    }

    // ---- what is shown ----

    private void refresh() {
        boolean monday = Store.mondayFirst(this);
        boolean holidays = Store.holidays(this);
        int first = Lunar.jd(1, viewMonth, viewYear);
        int lead = monday ? Days.weekday(first) : (Days.weekday(first) + 1) % 7;
        int start = first - lead;
        List<Event> all = Store.all(this);
        int[] marks = new int[42];
        for (int i = 0; i < 42; i++) {
            int jd = start + i;
            if (holidays && !Days.holidays(jd).isEmpty()) marks[i] |= Days.majorHoliday(jd) ? 5 : 1;
            for (Event e : all) {
                if (Days.occurs(e, jd)) {
                    marks[i] |= 2;
                    break;
                }
            }
        }
        grid.show(start, viewMonth, today, selected, monday, marks);
        Ui.chip(dayChip, dayMode);
        Ui.chip(monthChip, !dayMode);
        gridSlide.setVisibility(dayMode ? View.GONE : View.VISIBLE);
        blocSlide.setVisibility(dayMode ? View.VISIBLE : View.GONE);
        countdown.setText(Days.countdown(today, true));
        if (dayMode) showPage();
        title.setText("Tháng " + viewMonth + " · " + viewYear);
        Lunar.Date a = Days.lunar(first), b = Days.lunar(first + Lunar.monthLength(viewMonth, viewYear) - 1);
        subtitle.setText("Tháng " + a.month + (a.leap ? " nhuận" : "")
                + (a.month != b.month || a.leap != b.leap ? " – " + b.month + (b.leap ? " nhuận" : "") : "")
                + " âm · " + Lunar.yearName(b.year));
        showDay(all);
        showUpcoming(all, holidays);
    }

    private void showDay() {
        showDay(Store.all(this));
    }

    /** Under the page, the day's events (only when there are some); under the month, the day in words as well. */
    private void showDay(List<Event> all) {
        dayCard.removeAllViews();
        List<Event> events = Days.events(all, selected);
        if (dayMode) {
            dayCard.setVisibility(events.isEmpty() ? View.GONE : View.VISIBLE);
            if (!events.isEmpty()) {
                dayCard.addView(Ui.text(this, "Sự kiện", 14, Ui.TEXT));
                eventRows(events);
            }
            return;
        }
        dayCard.setVisibility(View.VISIBLE);
        int[] s = Lunar.date(selected);
        Lunar.Date l = Days.lunar(selected);
        String rel = selected == today ? " · Hôm nay" : selected == today + 1 ? " · Ngày mai" : "";
        dayCard.addView(Ui.text(this, QuickAdd.WEEKDAYS[Days.weekday(selected)] + ", " + s[0] + "/" + s[1] + "/" + s[2]
                + rel, 17, Ui.TEXT));
        TextView lunar = Ui.text(this, Lunar.spokenDay(l.day) + " tháng " + Lunar.monthWord(l.month)
                + (l.leap ? " nhuận" : "") + " năm " + Lunar.yearName(l.year), 14, Ui.LUNAR_MARK);
        lunar.setPadding(0, dp(2), 0, 0);
        dayCard.addView(lunar);
        dayCard.addView(Ui.text(this, "Ngày " + Lunar.dayName(selected) + " · tháng " + Lunar.monthName(l.month, l.year)
                + " · năm " + Lunar.yearName(l.year), 12, Ui.MUTED));
        String term = Lunar.termStarting(selected);
        if (term != null) dayCard.addView(Ui.text(this, "Bắt đầu tiết " + term, 12, Ui.MUTED));
        if (Store.holidays(this)) {
            for (String h : Days.holidays(selected)) {
                TextView t = Ui.text(this, h, 15, Ui.HOLIDAY);
                t.setTypeface(Ui.BOLD);
                t.setPadding(0, dp(8), 0, 0);
                dayCard.addView(t);
            }
        }
        eventRows(events);
    }

    private void eventRows(List<Event> events) {
        for (final Event e : events) {
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.VERTICAL);
            row.setBackground(Ui.press(this, Ui.SURFACE2, Ui.PRESSED, 12));
            row.setPadding(dp(12), dp(8), dp(12), dp(8));
            row.setClickable(true);
            row.setFocusable(true);
            row.setOnClickListener(v -> startActivity(EditActivity.forId(this, e.id)));
            row.addView(Ui.text(this, e.title, 15, Ui.TEXT));
            String r = QuickAdd.remindText(e);
            String repeat = e.repeat == Event.NONE ? "" : " · " + Event.REPEAT_NAMES[e.repeat].toLowerCase(new Locale("vi"))
                    + (e.lunar ? " theo âm lịch" : "");
            row.addView(Ui.text(this, e.time() + repeat + (r != null ? " · " + r : ""), 12, Ui.MUTED));
            dayCard.addView(row, Ui.fill(this, 8, 0));
        }
    }

    /** The next few major holidays and events from today on. */
    private void showUpcoming(List<Event> all, boolean holidays) {
        upcoming.removeAllViews();
        int shown = 0;
        for (int jd = today; jd < today + UPCOMING_DAYS && shown < MAX_UPCOMING; jd++) {
            if (holidays && Days.majorHoliday(jd)) {
                for (String h : Days.holidays(jd)) {
                    if (shown >= MAX_UPCOMING) break;
                    upcomingRow(jd, h, true);
                    shown++;
                }
            }
            for (Event e : Days.events(all, jd)) {
                if (shown >= MAX_UPCOMING) break;
                upcomingRow(jd, e.title + (e.allDay ? "" : " · " + e.time()), false);
                shown++;
            }
        }
        if (shown == 0) {
            upcoming.addView(Ui.text(this, "Chưa có gì trong 4 tháng tới. Bấm + để thêm sự kiện.", 13, Ui.MUTED));
        }
    }

    private void upcomingRow(final int jd, String name, boolean holiday) {
        LinearLayout r = new LinearLayout(this);
        r.setGravity(Gravity.CENTER_VERTICAL);
        r.setPadding(0, dp(5), 0, dp(5));
        r.setClickable(true);
        r.setOnClickListener(v -> go(jd));
        LinearLayout texts = new LinearLayout(this);
        texts.setOrientation(LinearLayout.VERTICAL);
        texts.addView(Ui.text(this, name, 14, holiday ? Ui.HOLIDAY : Ui.TEXT));
        Lunar.Date l = Days.lunar(jd);
        int[] s = Lunar.date(jd);
        texts.addView(Ui.text(this, QuickAdd.WEEKDAYS[Days.weekday(jd)] + " " + s[0] + "/" + s[1] + " · " + l.day + "/"
                + l.month + " âm", 12, Ui.MUTED));
        r.addView(texts, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        String left = jd == today ? "Hôm nay" : jd == today + 1 ? "Ngày mai" : "Còn " + (jd - today) + " ngày";
        TextView t = Ui.text(this, left, 12, jd - today <= 1 ? Ui.RED : Ui.MUTED);
        t.setTypeface(Ui.BOLD);
        r.addView(t);
        upcoming.addView(r);
    }

    // ---- keyboard and trackpad ----

    @Override
    public boolean dispatchKeyEvent(KeyEvent e) {
        if (e.getAction() == KeyEvent.ACTION_DOWN) {
            switch (e.getKeyCode()) {
                case KeyEvent.KEYCODE_DPAD_LEFT:
                    go(selected - 1);
                    return true;
                case KeyEvent.KEYCODE_DPAD_RIGHT:
                    go(selected + 1);
                    return true;
                case KeyEvent.KEYCODE_DPAD_UP:
                    go(selected - 7);
                    return true;
                case KeyEvent.KEYCODE_DPAD_DOWN:
                    go(selected + 7);
                    return true;
                case KeyEvent.KEYCODE_DPAD_CENTER:
                case KeyEvent.KEYCODE_ENTER:
                    // Clicking the trackpad on the month opens the selected day's page.
                    if (!dayMode && getCurrentFocus() == column) {
                        setMode(true);
                        return true;
                    }
                    break;
                default:
                    int c = e.getUnicodeChar();
                    if (e.isPrintingKey() && c != 0 && !Character.isWhitespace(c)) {
                        // Type anywhere: the letter opens quick add with it already typed.
                        quickAdd(String.valueOf((char) c));
                        return true;
                    }
            }
        }
        return super.dispatchKeyEvent(e);
    }
}
