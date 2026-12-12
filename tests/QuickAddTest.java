package com.encorelich;

/** Prints how sample lines are read, taking 12/12/2026 (a Saturday) as today. */
public final class QuickAddTest {
    public static void main(String[] a) {
        int today = Lunar.jd(12, 12, 2026);
        String[] lines = {"Giỗ ông 12/3 âm", "Họp 9h thứ 3", "Khám răng mai 14h30", "Sinh nhật mẹ 20/10",
                "Rằm hằng tháng", "Mùng 1 cúng", "Ăn tối với An 7h tối thứ 6", "Nộp báo cáo 5/1/2027",
                "Đi chợ hôm nay", "Chạy bộ 6h sáng hằng ngày", "Giỗ bà nội mùng 10 tháng chạp", "Tết"};
        for (String s : lines) {
            QuickAdd.Result r = QuickAdd.parse(s, today);
            System.out.println(s + "\n    -> " + (r == null ? "null" : r.summary));
        }
        Event e = QuickAdd.parse("Giỗ cụ 30/11 âm", today).event;
        // Lunar month 11 of Bính Ngọ (from 9/12/2026) has 29 days or 30: the event must land on its last day.
        int hits = 0;
        for (int jd = today; jd < today + 60; jd++) if (Days.occurs(e, jd)) { hits++; System.out.println("Giỗ 30/11 âm rơi vào " + QuickAdd.dayLabel(jd) + " = âm " + Days.lunar(jd).day + "/" + Days.lunar(jd).month); }
        System.out.println(hits == 1 ? "ok: đúng 1 lần trong tháng 11 âm" : "FAIL: " + hits + " lần");
    }
}
