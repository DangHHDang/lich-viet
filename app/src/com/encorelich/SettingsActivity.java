package com.encorelich;

import android.app.Activity;
import android.app.Dialog;
import android.content.Intent;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.io.File;
import java.util.List;

/** Holidays on or off, first day of the week, .ics import and export, the Encore family, version. */
public final class SettingsActivity extends Activity {
    private static final String FAMILY_URL = "https://danghhdang.github.io/";

    private LinearLayout column;
    private TextView holidaysOn, holidaysOff, monday, sunday, briefOn, briefOff;

    @Override
    protected void onCreate(Bundle saved) {
        super.onCreate(saved);
        Ui.load(this);
        getWindow().setBackgroundDrawable(new ColorDrawable(Ui.BG));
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
        TextView heading = Ui.text(this, "Cài đặt", 21, Ui.TEXT);
        heading.setTypeface(Ui.LIGHT);
        heading.setPadding(dp(10), 0, 0, 0);
        top.addView(heading);
        column.addView(top);

        column.addView(Ui.section(this, "Giao diện"));
        LinearLayout r = new LinearLayout(this);
        TextView dark = Ui.chip(this, "Tối", v -> setLook(false, Store.accent(this)));
        TextView light = Ui.chip(this, "Sáng", v -> setLook(true, Store.accent(this)));
        Ui.chip(dark, !Store.light(this));
        Ui.chip(light, Store.light(this));
        r.addView(dark, Ui.weight(this, 3));
        r.addView(light, Ui.weight(this, 3));
        column.addView(r);

        column.addView(Ui.section(this, "Màu chủ đạo · " + Ui.ACCENT_NAMES[Store.accent(this)]));
        r = new LinearLayout(this);
        r.setGravity(Gravity.CENTER_VERTICAL);
        for (int i = 0; i < Ui.ACCENTS.length; i++) {
            final int index = i;
            View swatch = new View(this);
            GradientDrawable dot = new GradientDrawable();
            dot.setShape(GradientDrawable.OVAL);
            dot.setColor(Ui.ACCENTS[i][0]);
            if (i == Store.accent(this)) dot.setStroke(dp(3), Ui.TEXT);
            swatch.setBackground(dot);
            swatch.setClickable(true);
            swatch.setFocusable(true);
            swatch.setContentDescription(Ui.ACCENT_NAMES[i]);
            swatch.setOnClickListener(v -> setLook(Store.light(this), index));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, dp(40), 1);
            lp.leftMargin = dp(5);
            lp.rightMargin = dp(5);
            FrameLayout cell = new FrameLayout(this);
            cell.addView(swatch, new FrameLayout.LayoutParams(dp(38), dp(38), Gravity.CENTER));
            r.addView(cell, lp);
        }
        column.addView(r);

        column.addView(Ui.section(this, "Ngày lễ Việt Nam"));
        r = new LinearLayout(this);
        holidaysOn = Ui.chip(this, "Hiện", v -> set(Store.K_HOLIDAYS, true));
        holidaysOff = Ui.chip(this, "Ẩn", v -> set(Store.K_HOLIDAYS, false));
        r.addView(holidaysOn, Ui.weight(this, 3));
        r.addView(holidaysOff, Ui.weight(this, 3));
        column.addView(r);

        column.addView(Ui.section(this, "Thông báo buổi sáng"));
        TextView briefAbout = Ui.text(this, "7:00 sáng những ngày có lễ, mùng 1, rằm hoặc sự kiện của bạn, Hub báo ngày "
                + "âm, ngày lễ, các sự kiện trong ngày, kèm một lời chúc đầu ngày.", 13, Ui.MUTED);
        briefAbout.setPadding(dp(4), 0, dp(4), dp(6));
        column.addView(briefAbout);
        r = new LinearLayout(this);
        briefOn = Ui.chip(this, "Bật", v -> setBrief(true));
        briefOff = Ui.chip(this, "Tắt", v -> setBrief(false));
        r.addView(briefOn, Ui.weight(this, 3));
        r.addView(briefOff, Ui.weight(this, 3));
        column.addView(r);
        // Dev build only, like the test reminder in the event editor: post today's note now.
        if (Ui.dev(this)) {
            column.addView(Ui.button(this, "Xem thử thông báo hôm nay", false, v -> {
                Reminders.brief(this, true);
                Ui.toast(this, "Đã gửi vào Hub");
            }), Ui.fill(this, 8, 4));
        }

        column.addView(Ui.section(this, "Tuần bắt đầu từ"));
        r = new LinearLayout(this);
        monday = Ui.chip(this, "Thứ Hai", v -> set(Store.K_MONDAY, true));
        sunday = Ui.chip(this, "Chủ Nhật", v -> set(Store.K_MONDAY, false));
        r.addView(monday, Ui.weight(this, 3));
        r.addView(sunday, Ui.weight(this, 3));
        column.addView(r);

        column.addView(Ui.section(this, "Chuyển lịch"));
        TextView about = Ui.text(this, "Ứng dụng trên BB10 không đọc được lịch của máy. Để mang lịch cũ sang, xuất file .ics "
                + "từ Google Lịch trên máy tính, chép vào thẻ nhớ hoặc thư mục Download của máy, rồi bấm Nhập.", 13, Ui.MUTED);
        about.setPadding(dp(4), 0, dp(4), dp(6));
        column.addView(about);
        column.addView(Ui.button(this, "Nhập từ file .ics", false, v -> chooseIcs()), Ui.fill(this, 4, 4));
        column.addView(Ui.button(this, "Xuất ra file .ics", false, v -> export()), Ui.fill(this, 4, 4));

        column.addView(Ui.section(this, "Họ Encore"));
        column.addView(Ui.button(this, "Ứng dụng khác cùng họ Encore", false, v -> {
            try {
                startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(FAMILY_URL)));
            } catch (RuntimeException e) {
                Ui.toast(this, "Không mở được trình duyệt");
            }
        }), Ui.fill(this, 4, 4));

        TextView foot = Ui.text(this, getString(R.string.app_name) + " " + Ui.version(this)
                + " · dữ liệu chỉ nằm trên máy này", 11, Ui.FAINT);
        foot.setGravity(Gravity.CENTER);
        foot.setPadding(0, dp(18), 0, 0);
        column.addView(foot);
        show();
    }

    private int dp(float v) {
        return Ui.dp(this, v);
    }

    private void set(String key, boolean value) {
        Store.prefs(this).edit().putBoolean(key, value).apply();
        show();
    }

    /** Saves the look and rebuilds this screen in it; the calendar rebuilds itself when it comes back. */
    private void setLook(boolean light, int accent) {
        Store.prefs(this).edit().putBoolean(Store.K_LIGHT, light).putInt(Store.K_ACCENT, accent).apply();
        Ui.load(this);
        recreate();
    }

    private void setBrief(boolean on) {
        Store.prefs(this).edit().putBoolean(Store.K_BRIEF, on).apply();
        if (!on) Reminders.cancelBrief(this);
        Reminders.schedule(this);
        show();
    }

    private void show() {
        Ui.chip(briefOn, Store.brief(this));
        Ui.chip(briefOff, !Store.brief(this));
        Ui.chip(holidaysOn, Store.holidays(this));
        Ui.chip(holidaysOff, !Store.holidays(this));
        Ui.chip(monday, Store.mondayFirst(this));
        Ui.chip(sunday, !Store.mondayFirst(this));
    }

    private void chooseIcs() {
        final List<File> files = Ics.find();
        if (files.isEmpty()) {
            Ui.ask(this, "Không thấy file .ics", "Chép file .ics vào thư mục Download hoặc thư mục gốc của thẻ nhớ, "
                    + "rồi thử lại.", "Đóng", null, null);
            return;
        }
        final Dialog[] d = new Dialog[1];
        LinearLayout box = Ui.card(this);
        box.addView(Ui.text(this, "Chọn file để nhập", 18, Ui.TEXT));
        for (final File f : files) {
            TextView t = Ui.button(this, f.getName(), false, v -> {
                d[0].dismiss();
                importFile(f);
            });
            t.setGravity(Gravity.CENTER_VERTICAL);
            box.addView(t, Ui.fill(this, 8, 0));
        }
        d[0] = Ui.dialog(this, box, ViewGroup.LayoutParams.WRAP_CONTENT);
    }

    private void importFile(final File f) {
        Ui.toast(this, "Đang nhập " + f.getName() + "…");
        new Thread(() -> {
            String msg;
            try {
                int[] n = Ics.importFile(this, f);
                msg = "Đã nhập " + n[0] + " sự kiện" + (n[1] > 0 ? ", bỏ qua " + n[1] + " sự kiện đã có." : ".");
            } catch (Exception e) {
                msg = "Không đọc được file: " + e.getMessage();
            }
            final String m = msg;
            runOnUiThread(() -> Ui.ask(this, "Nhập lịch", m, "Đóng", null, null));
        }, "ics-import").start();
    }

    private void export() {
        new Thread(() -> {
            String msg;
            try {
                File f = Ics.export(this);
                msg = "Đã lưu lịch vào " + f.getPath() + ". Mở file này trên máy tính để đưa vào Google Lịch.";
            } catch (Exception e) {
                msg = "Không lưu được file: " + e.getMessage();
            }
            final String m = msg;
            runOnUiThread(() -> Ui.ask(this, "Xuất lịch", m, "Đóng", null, null));
        }, "ics-export").start();
    }
}
