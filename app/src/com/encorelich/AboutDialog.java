package com.encorelich;

import android.app.Activity;
import android.app.Dialog;
import android.view.Gravity;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/** "Giới thiệu": what the app is and does, a few tips, where the lunar dates come from, and the version. */
final class AboutDialog {
    private AboutDialog() { }

    static void show(Activity a) {
        LinearLayout box = Ui.card(a);
        box.setPadding(Ui.dp(a, 18), Ui.dp(a, 16), Ui.dp(a, 18), Ui.dp(a, 14));

        LinearLayout head = new LinearLayout(a);
        head.setGravity(Gravity.CENTER_VERTICAL);
        ImageView logo = new ImageView(a);
        logo.setImageResource(R.drawable.ic_launcher);
        head.addView(logo, new LinearLayout.LayoutParams(Ui.dp(a, 52), Ui.dp(a, 52)));
        LinearLayout names = new LinearLayout(a);
        names.setOrientation(LinearLayout.VERTICAL);
        names.setPadding(Ui.dp(a, 12), 0, 0, 0);
        TextView name = Ui.text(a, a.getString(R.string.app_name), 20, Ui.TEXT);
        name.setTypeface(Ui.BOLD);
        names.addView(name);
        names.addView(Ui.text(a, "Phiên bản " + Ui.version(a), 12, Ui.MUTED));
        head.addView(names);
        box.addView(head);

        LinearLayout text = new LinearLayout(a);
        text.setOrientation(LinearLayout.VERTICAL);
        text.addView(line(a, "Lịch âm dương Việt Nam cho BlackBerry 10. Chạy hoàn toàn trên máy, không cần mạng.", 14,
                Ui.SOFT, 12));
        text.addView(Ui.section(a, "Có gì"));
        text.addView(line(a, "• Ngày âm, can chi năm tháng ngày, tiết khí\n"
                + "• Ngày lễ Việt Nam, mỗi dịp một hình riêng\n"
                + "• Sự kiện lặp theo âm lịch: giỗ, rằm, mùng 1\n"
                + "• Nhắc lịch qua Hub, lời chúc lúc 7:00 sáng ngày lễ\n"
                + "• Nhập và xuất lịch bằng file .ics\n"
                + "• " + Proverbs.count() + " câu ca dao, tục ngữ, danh ngôn, mỗi ngày một câu", 13, Ui.SOFT, 0));
        text.addView(Ui.section(a, "Mẹo"));
        text.addView(line(a, "• Vuốt ngang tờ lịch hoặc dùng trackpad để lật ngày\n"
                + "• Ở lịch tháng, nhấn đúp một ngày để mở tờ lịch ngày đó\n"
                + "• Gõ phím bất kỳ để thêm nhanh: \"Giỗ ông 12/3 âm\", \"họp 9h thứ 2\"\n"
                + "• Vuốt app lên để thu nhỏ: khung thu nhỏ hiện ngày hôm nay", 13, Ui.SOFT, 0));
        text.addView(line(a, "Lịch âm tính theo thuật toán thiên văn của Hồ Ngọc Đức, giờ Việt Nam (UTC+7). "
                + "Dữ liệu của bạn chỉ nằm trên máy này.", 12, Ui.MUTED, 12));
        ScrollView scroll = new ScrollView(a);
        scroll.setVerticalScrollBarEnabled(false);
        scroll.addView(text);
        LinearLayout.LayoutParams sp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f);
        sp.topMargin = Ui.dp(a, 4);
        box.addView(scroll, sp);

        final Dialog[] d = new Dialog[1];
        box.addView(Ui.button(a, "Đóng", true, v -> d[0].dismiss()), Ui.fill(a, 12, 0));
        int height = a.getResources().getDisplayMetrics().heightPixels;
        d[0] = Ui.dialog(a, box, Math.min(height - Ui.dp(a, 24), Ui.dp(a, 460)));
    }

    private static TextView line(Activity a, String s, float sp, int color, int topDp) {
        TextView t = Ui.text(a, s, sp, color);
        t.setPadding(0, Ui.dp(a, topDp), 0, 0);
        return t;
    }
}
