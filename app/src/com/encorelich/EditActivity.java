package com.encorelich;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.graphics.drawable.ColorDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import org.json.JSONException;
import org.json.JSONObject;

import java.util.Locale;

/** Adds or edits one event: name, note, solar or lunar date, time, repeat, reminder. */
public final class EditActivity extends Activity {
    private static final String EXTRA_ID = "id", EXTRA_DAY = "day", EXTRA_EVENT = "event";

    private Event e;
    private boolean existing;
    private LinearLayout column;
    private EditText name, note;
    private TextView dayValue, monthValue, yearValue, hourValue, minuteValue, converted;
    private TextView solarChip, lunarChip, leapChip, allDayChip, timedChip;
    private LinearLayout timeRows;
    private final TextView[] repeatChips = new TextView[Event.REPEAT_NAMES.length];
    private final TextView[] remindChips = new TextView[Event.REMINDS.length];

    static Intent forId(Context c, long id) {
        return new Intent(c, EditActivity.class).putExtra(EXTRA_ID, id);
    }

    static Intent forDay(Context c, int jd) {
        return new Intent(c, EditActivity.class).putExtra(EXTRA_DAY, jd);
    }

    /** A new event filled in by quick add, to adjust before saving. */
    static Intent forEvent(Context c, Event e) {
        Intent i = new Intent(c, EditActivity.class);
        try {
            i.putExtra(EXTRA_EVENT, e.json().toString());
        } catch (JSONException ignored) {
            // opens empty instead
        }
        return i;
    }

    @Override
    protected void onCreate(Bundle saved) {
        super.onCreate(saved);
        Ui.load(this);
        getWindow().setBackgroundDrawable(new ColorDrawable(Ui.BG));
        long id = getIntent().getLongExtra(EXTRA_ID, 0);
        if (id > 0) e = Store.get(this, id);
        existing = e != null;
        if (e == null && getIntent().hasExtra(EXTRA_EVENT)) {
            try {
                e = Event.from(new JSONObject(getIntent().getStringExtra(EXTRA_EVENT)));
            } catch (JSONException ignored) {
                // falls through to a blank event
            }
        }
        if (e == null) {
            e = new Event();
            int[] s = Lunar.date(getIntent().getIntExtra(EXTRA_DAY, Reminders.todayJd()));
            e.d = s[0];
            e.m = s[1];
            e.y = s[2];
            e.remind = 0;
        }

        ScrollView scroll = new ScrollView(this);
        scroll.setOverScrollMode(View.OVER_SCROLL_NEVER);
        column = new LinearLayout(this);
        column.setOrientation(LinearLayout.VERTICAL);
        column.setPadding(dp(14), dp(12), dp(14), dp(24));
        scroll.addView(column);
        setContentView(scroll);

        LinearLayout top = new LinearLayout(this);
        top.setGravity(Gravity.CENTER_VERTICAL);
        top.addView(Ui.icon(this, Ui.ICON_PREV, false, v -> finish()), new LinearLayout.LayoutParams(dp(44), dp(44)));
        TextView heading = Ui.text(this, existing ? "Sửa sự kiện" : "Sự kiện mới", 21, Ui.TEXT);
        heading.setTypeface(Ui.LIGHT);
        heading.setPadding(dp(10), 0, 0, 0);
        top.addView(heading);
        column.addView(top);

        column.addView(Ui.section(this, "Nội dung"));
        name = Ui.field(this, "Tên, ví dụ: Giỗ ông nội", e.title);
        name.setSingleLine(true);
        column.addView(name);
        note = Ui.field(this, "Ghi chú (không bắt buộc)", e.note);
        column.addView(note, Ui.fill(this, 8, 0));

        column.addView(Ui.section(this, "Ngày"));
        LinearLayout kinds = new LinearLayout(this);
        solarChip = Ui.chip(this, "Dương lịch", v -> switchKind(false));
        lunarChip = Ui.chip(this, "Âm lịch", v -> switchKind(true));
        leapChip = Ui.chip(this, "Tháng nhuận", v -> {
            e.leap = !e.leap;
            showDate();
        });
        kinds.addView(solarChip, Ui.weight(this, 3));
        kinds.addView(lunarChip, Ui.weight(this, 3));
        kinds.addView(leapChip, Ui.weight(this, 3));
        column.addView(kinds);
        dayValue = stepper("Ngày", v -> stepDate(0, v));
        monthValue = stepper("Tháng", v -> stepDate(1, v));
        yearValue = stepper("Năm", v -> stepDate(2, v));
        converted = Ui.text(this, "", 13, Ui.LUNAR_MARK);
        converted.setPadding(dp(4), dp(6), 0, 0);
        column.addView(converted);

        column.addView(Ui.section(this, "Giờ"));
        LinearLayout times = new LinearLayout(this);
        allDayChip = Ui.chip(this, "Cả ngày", v -> {
            e.allDay = true;
            showTime();
        });
        timedChip = Ui.chip(this, "Có giờ", v -> {
            e.allDay = false;
            showTime();
        });
        times.addView(allDayChip, Ui.weight(this, 3));
        times.addView(timedChip, Ui.weight(this, 3));
        column.addView(times);
        timeRows = new LinearLayout(this);
        timeRows.setOrientation(LinearLayout.VERTICAL);
        column.addView(timeRows);
        LinearLayout saveColumn = column;
        column = timeRows;
        hourValue = stepper("Giờ", v -> {
            e.minute = (e.minute + v * 60 + 1440) % 1440;
            showTime();
        });
        minuteValue = stepper("Phút", v -> {
            int h = e.minute / 60, m = e.minute % 60;
            m = ((m / 5) * 5 + v * 5 + 60) % 60;
            e.minute = h * 60 + m;
            showTime();
        });
        column = saveColumn;

        column.addView(Ui.section(this, "Lặp lại"));
        column.addView(chipRows(Event.REPEAT_NAMES, repeatChips, i -> {
            e.repeat = i;
            showChoices();
        }));
        column.addView(Ui.section(this, "Nhắc"));
        column.addView(chipRows(Event.REMIND_NAMES, remindChips, i -> {
            e.remind = Event.REMINDS[i];
            showChoices();
        }));
        TextView remindNote = Ui.text(this, "Nhắc hiện trong Hub, kêu và nháy đèn theo cài đặt thông báo của máy. "
                + "Sự kiện cả ngày được nhắc lúc 8:00.", 12, Ui.MUTED);
        remindNote.setPadding(dp(4), dp(6), 0, 0);
        column.addView(remindNote);

        column.addView(Ui.button(this, "Lưu", true, v -> save()), Ui.fill(this, 20, 6));
        // Dev build only: send this event's reminder to the Hub now, to see how it looks without waiting for it.
        if (Ui.dev(this)) {
            column.addView(Ui.button(this, "Gửi thử thông báo nhắc", false, v -> testReminder()), Ui.fill(this, 0, 6));
        }
        if (existing) {
            TextView del = Ui.button(this, "Xóa sự kiện", false, v -> Ui.ask(this, "Xóa sự kiện này?", "«" + e.title
                    + "» sẽ bị xóa, kể cả mọi lần lặp.", "Xóa", () -> {
                        Store.remove(this, e.id);
                        Reminders.schedule(this);
                        finish();
                    }, "Thôi"));
            del.setTextColor(Ui.HOLIDAY);
            column.addView(del, Ui.fill(this, 0, 0));
        }
        showDate();
        showTime();
        showChoices();
    }

    private int dp(float v) {
        return Ui.dp(this, v);
    }

    private interface Step {
        void by(int delta);
    }

    private interface Pick {
        void at(int index);
    }

    /** "Ngày   [−]  12  [+]" */
    private TextView stepper(String label, final Step step) {
        LinearLayout r = new LinearLayout(this);
        r.setGravity(Gravity.CENTER_VERTICAL);
        r.setPadding(0, dp(6), 0, 0);
        r.addView(Ui.text(this, label, 14, Ui.MUTED), new LinearLayout.LayoutParams(dp(64),
                ViewGroup.LayoutParams.WRAP_CONTENT));
        r.addView(Ui.button(this, "−", false, v -> step.by(-1)), new LinearLayout.LayoutParams(dp(52), dp(42)));
        TextView value = Ui.text(this, "", 22, Ui.TEXT);
        value.setTypeface(Ui.LIGHT);
        value.setGravity(Gravity.CENTER);
        r.addView(value, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        r.addView(Ui.button(this, "+", false, v -> step.by(1)), new LinearLayout.LayoutParams(dp(52), dp(42)));
        column.addView(r);
        return value;
    }

    /** Chips that wrap onto rows of three. */
    private LinearLayout chipRows(String[] names, TextView[] out, final Pick pick) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        LinearLayout row = null;
        for (int i = 0; i < names.length; i++) {
            if (i % 3 == 0) {
                row = new LinearLayout(this);
                box.addView(row, Ui.fill(this, 3, 3));
            }
            final int index = i;
            out[i] = Ui.chip(this, names[i], v -> pick.at(index));
            row.addView(out[i], Ui.weight(this, 3));
        }
        if (names.length % 3 != 0) {
            for (int i = names.length % 3; i < 3; i++) row.addView(new View(this), Ui.weight(this, 3));
        }
        return box;
    }

    // ---- date ----

    private void switchKind(boolean toLunar) {
        if (toLunar == e.lunar) return;
        int jd = e.startJd();
        if (toLunar) {
            Lunar.Date l = Days.lunar(jd);
            e.d = l.day;
            e.m = l.month;
            e.y = l.year;
            e.leap = l.leap;
            if (e.repeat == Event.NONE) e.repeat = Event.YEARLY;
        } else {
            int[] s = Lunar.date(jd);
            e.d = s[0];
            e.m = s[1];
            e.y = s[2];
            e.leap = false;
        }
        e.lunar = toLunar;
        showDate();
        showChoices();
    }

    /** part 0 day, 1 month, 2 year. */
    private void stepDate(int part, int delta) {
        if (part == 0) {
            int max = e.lunar ? 30 : Lunar.monthLength(e.m, e.y);
            e.d = (e.d - 1 + delta + max) % max + 1;
        } else if (part == 1) {
            e.m = (e.m - 1 + delta + 12) % 12 + 1;
        } else {
            e.y = Math.max(1900, Math.min(2199, e.y + delta));
        }
        if (!e.lunar) e.d = Math.min(e.d, Lunar.monthLength(e.m, e.y));
        showDate();
    }

    private void showDate() {
        Ui.chip(solarChip, !e.lunar);
        Ui.chip(lunarChip, e.lunar);
        leapChip.setVisibility(e.lunar ? View.VISIBLE : View.INVISIBLE);
        Ui.chip(leapChip, e.lunar && e.leap);
        dayValue.setText(String.valueOf(e.d));
        monthValue.setText(e.lunar ? Lunar.monthWord(e.m) + (e.leap ? " nhuận" : "") : String.valueOf(e.m));
        yearValue.setText(e.lunar ? e.y + " · " + Lunar.yearName(e.y) : String.valueOf(e.y));
        if (e.lunar) {
            int jd = Lunar.toJd(e.d, e.m, e.y, e.leap);
            if (jd < 0) {
                converted.setText("Năm " + Lunar.yearName(e.y) + " không có tháng " + e.m + " nhuận.");
            } else if (e.d == 30 && Days.lunar(jd).day != 30) {
                converted.setText("Tháng " + e.m + " năm này chỉ có 29 ngày; sự kiện ngày 30 sẽ rơi vào ngày 29.");
            } else {
                converted.setText("= Dương lịch " + QuickAdd.dayLabel(jd));
            }
        } else {
            int jd = e.startJd();
            Lunar.Date l = Days.lunar(jd);
            converted.setText("= " + QuickAdd.WEEKDAYS[Days.weekday(jd)] + " · âm lịch " + l.day + "/" + l.month
                    + (l.leap ? " nhuận" : "") + " năm " + Lunar.yearName(l.year));
        }
    }

    private void showTime() {
        Ui.chip(allDayChip, e.allDay);
        Ui.chip(timedChip, !e.allDay);
        timeRows.setVisibility(e.allDay ? View.GONE : View.VISIBLE);
        hourValue.setText(String.format(Locale.US, "%02d", e.minute / 60));
        minuteValue.setText(String.format(Locale.US, "%02d", e.minute % 60));
    }

    private void showChoices() {
        for (int i = 0; i < repeatChips.length; i++) Ui.chip(repeatChips[i], e.repeat == i);
        for (int i = 0; i < remindChips.length; i++) Ui.chip(remindChips[i], e.remind == Event.REMINDS[i]);
    }

    /** Posts the reminder of the event as it is filled in now, for the date set (today if that date is impossible). */
    private void testReminder() {
        Event t = e.copy();
        t.title = name.getText().toString().trim();
        if (t.title.isEmpty()) t.title = "Thử nhắc";
        t.note = note.getText().toString().trim();
        int jd = t.lunar && Lunar.toJd(t.d, t.m, t.y, t.leap) < 0 ? Reminders.todayJd() : t.startJd();
        Reminders.notify(this, t, jd);
        Ui.toast(this, "Đã gửi thông báo thử vào Hub");
    }

    private void save() {
        e.title = name.getText().toString().trim();
        e.note = note.getText().toString().trim();
        if (e.title.isEmpty()) {
            Ui.toast(this, "Nhập tên sự kiện");
            name.requestFocus();
            return;
        }
        if (e.lunar && Lunar.toJd(e.d, e.m, e.y, e.leap) < 0) {
            Ui.toast(this, "Năm này không có tháng " + e.m + " nhuận. Bỏ chọn «Tháng nhuận» hoặc đổi năm.");
            return;
        }
        Store.put(this, e);
        Reminders.schedule(this);
        finish();
    }
}
