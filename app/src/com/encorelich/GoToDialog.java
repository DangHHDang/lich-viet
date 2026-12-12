package com.encorelich;

import android.app.Activity;
import android.app.Dialog;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/**
 * "Đi tới": jump straight to a month and year, or look up a lunar date (a death anniversary, say) to see which
 * solar day it falls on over the next five years; tap one to go there.
 */
final class GoToDialog {
    /** Shows the given day. */
    interface Go {
        void to(int jd);
    }

    private static final int YEARS = 5;

    private final Activity a;
    private final Go go;
    private final int today;
    private int month, year, lunarDay, lunarMonth;
    private Dialog dialog;
    private TextView monthValue, yearValue, lunarDayValue, lunarMonthValue;
    private LinearLayout results;

    private GoToDialog(Activity a, int today, int selected, Go go) {
        this.a = a;
        this.go = go;
        this.today = today;
        int[] s = Lunar.date(selected);
        month = s[1];
        year = s[2];
        Lunar.Date l = Days.lunar(selected);
        lunarDay = l.day;
        lunarMonth = l.month;
    }

    static void show(Activity a, int today, int selected, Go go) {
        new GoToDialog(a, today, selected, go).build();
    }

    private int dp(float v) {
        return Ui.dp(a, v);
    }

    private void build() {
        LinearLayout box = Ui.card(a);
        box.setPadding(dp(18), dp(16), dp(18), dp(14));
        box.addView(Ui.text(a, "Đi tới", 18, Ui.TEXT));

        LinearLayout body = new LinearLayout(a);
        body.setOrientation(LinearLayout.VERTICAL);
        body.addView(Ui.section(a, "Tháng dương lịch"));
        monthValue = stepper(body, d -> {
            month = (month - 1 + d + 12) % 12 + 1;
            showValues();
        });
        yearValue = stepper(body, d -> {
            year = Math.max(1900, Math.min(2199, year + d));
            showValues();
        });
        body.addView(Ui.button(a, "Xem tháng này", true, v -> {
            dialog.dismiss();
            go.to(Lunar.jd(1, month, year));
        }), Ui.fill(a, 8, 0));

        body.addView(Ui.section(a, "Tra ngày âm lịch"));
        lunarDayValue = stepper(body, d -> {
            lunarDay = (lunarDay - 1 + d + 30) % 30 + 1;
            showValues();
        });
        lunarMonthValue = stepper(body, d -> {
            lunarMonth = (lunarMonth - 1 + d + 12) % 12 + 1;
            showValues();
        });
        results = new LinearLayout(a);
        results.setOrientation(LinearLayout.VERTICAL);
        body.addView(results, Ui.fill(a, 4, 0));

        ScrollView scroll = new ScrollView(a);
        scroll.setVerticalScrollBarEnabled(false);
        scroll.addView(body);
        box.addView(scroll, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        box.addView(Ui.button(a, "Đóng", false, v -> dialog.dismiss()), Ui.fill(a, 10, 0));
        showValues();
        int height = a.getResources().getDisplayMetrics().heightPixels;
        dialog = Ui.dialog(a, box, Math.min(height - dp(24), dp(520)));
    }

    private interface Step {
        void by(int delta);
    }

    /** ‹ value › on one row. */
    private TextView stepper(LinearLayout parent, final Step step) {
        LinearLayout r = new LinearLayout(a);
        r.setGravity(Gravity.CENTER_VERTICAL);
        r.setPadding(0, dp(4), 0, 0);
        r.addView(Ui.icon(a, Ui.ICON_PREV, false, v -> step.by(-1)), new LinearLayout.LayoutParams(dp(48), dp(40)));
        TextView value = Ui.text(a, "", 18, Ui.TEXT);
        value.setGravity(Gravity.CENTER);
        r.addView(value, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        r.addView(Ui.icon(a, Ui.ICON_NEXT, false, v -> step.by(1)), new LinearLayout.LayoutParams(dp(48), dp(40)));
        parent.addView(r);
        return value;
    }

    private void showValues() {
        monthValue.setText("Tháng " + month);
        yearValue.setText("Năm " + year);
        lunarDayValue.setText(Lunar.spokenDay(lunarDay));
        lunarMonthValue.setText("Tháng " + Lunar.monthFullName(lunarMonth) + " âm");
        results.removeAllViews();
        int from = Days.lunar(today).year;
        for (int y = from; y < from + YEARS; y++) {
            int jd = Lunar.toJd(lunarDay, lunarMonth, y, false);
            boolean shortMonth = false;
            if (lunarDay == 30 && (jd < 0 || Days.lunar(jd).day != 30)) {
                // A month of 29 days: the 30th is kept on the 29th, as the calendar does for events.
                jd = Lunar.toJd(29, lunarMonth, y, false);
                shortMonth = true;
            }
            if (jd < 0) continue;
            final int day = jd;
            String text = y + " · " + Lunar.yearName(y) + ": " + QuickAdd.dayLabel(jd)
                    + (shortMonth ? " (tháng thiếu, lấy ngày 29)" : "") + (jd == today ? " · hôm nay" : "");
            TextView row = Ui.button(a, text, false, v -> {
                dialog.dismiss();
                go.to(day);
            });
            row.setTextSize(13);
            row.setGravity(Gravity.CENTER_VERTICAL | Gravity.LEFT);
            results.addView(row, Ui.fill(a, 6, 0));
        }
    }
}
