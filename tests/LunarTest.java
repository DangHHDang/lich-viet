package com.encorelich;

/** Checks Lunar against dates everyone in Vietnam knows. Run: see run-tests.ps1. */
public final class LunarTest {
    private static int failures;

    private static void check(String what, boolean ok) {
        System.out.println((ok ? "ok    " : "FAIL  ") + what);
        if (!ok) failures++;
    }

    private static void solarIs(String name, int ld, int lm, int ly, boolean leap, int d, int m, int y) {
        int jd = Lunar.toJd(ld, lm, ly, leap);
        int[] s = Lunar.date(jd);
        check(name + ": âm " + ld + "/" + lm + (leap ? " nhuận" : "") + "/" + ly + " = dương " + s[0] + "/" + s[1] + "/" + s[2]
                + " (mong " + d + "/" + m + "/" + y + ")", s[0] == d && s[1] == m && s[2] == y);
        Lunar.Date back = Lunar.fromSolar(d, m, y);
        check("  ngược lại " + d + "/" + m + "/" + y + " = âm " + back.day + "/" + back.month + (back.leap ? " nhuận" : "")
                + "/" + back.year, back.day == ld && back.month == lm && back.year == ly && back.leap == leap);
    }

    public static void main(String[] a) {
        solarIs("Tết Bính Ngọ", 1, 1, 2026, false, 17, 2, 2026);
        solarIs("Tết Đinh Mùi", 1, 1, 2027, false, 6, 2, 2027);
        solarIs("Tết Ất Tỵ", 1, 1, 2025, false, 29, 1, 2025);
        solarIs("Tết Giáp Thìn", 1, 1, 2024, false, 10, 2, 2024);
        solarIs("Giỗ Tổ 2026", 10, 3, 2026, false, 26, 4, 2026);
        solarIs("Trung thu 2026", 15, 8, 2026, false, 25, 9, 2026);
        solarIs("Trung thu 2025", 15, 8, 2025, false, 6, 10, 2025);
        // 2025 has a leap 6th month: 25/7/2025 is 1/6 nhuận Ất Tỵ.
        solarIs("Mùng 1 tháng 6 nhuận 2025", 1, 6, 2025, true, 25, 7, 2025);
        // 2023 had a leap 2nd month starting 22/3/2023.
        solarIs("Mùng 1 tháng 2 nhuận 2023", 1, 2, 2023, true, 22, 3, 2023);
        check("Năm 2026 là " + Lunar.yearName(2026), Lunar.yearName(2026).equals("Bính Ngọ"));
        check("Năm 2027 là " + Lunar.yearName(2027), Lunar.yearName(2027).equals("Đinh Mùi"));
        // 1/1/2000 was a Mậu Ngọ day.
        check("Ngày 1/1/2000 là " + Lunar.dayName(Lunar.jd(1, 1, 2000)), Lunar.dayName(Lunar.jd(1, 1, 2000)).equals("Mậu Ngọ"));
        check("Tháng Giêng Bính Ngọ là " + Lunar.monthName(1, 2026), Lunar.monthName(1, 2026).equals("Canh Dần"));
        int lapXuan = -1;
        for (int d = 1; d <= 10; d++) if ("Lập xuân".equals(Lunar.termStarting(Lunar.jd(d, 2, 2026)))) lapXuan = d;
        check("Lập xuân 2026 vào ngày " + lapXuan + "/2", lapXuan == 4);
        int dongChi = -1;
        for (int d = 18; d <= 25; d++) if ("Đông chí".equals(Lunar.termStarting(Lunar.jd(d, 12, 2026)))) dongChi = d;
        check("Đông chí 2026 vào ngày " + dongChi + "/12", dongChi == 22);
        // A Tý day: 6 days before 1/1/2000 (a Mậu Ngọ day).
        int ty = Lunar.jd(1, 1, 2000) - 6;
        check("Ngày " + Lunar.dayName(ty) + " là ngày Tý", Lunar.dayName(ty).endsWith("Tý"));
        check("Tháng 2/2026 có 28 ngày", Lunar.monthLength(2, 2026) == 28);
        check("Tháng 2/2028 có 29 ngày", Lunar.monthLength(2, 2028) == 29);
        check("Tháng 12 có 31 ngày", Lunar.monthLength(12, 2026) == 31);
        // A yearly lunar event set in leap month 6 of 2025 shows on that day, then each year in the plain month 6.
        Event leapEvent = new Event();
        leapEvent.lunar = true;
        leapEvent.leap = true;
        leapEvent.d = 10;
        leapEvent.m = 6;
        leapEvent.y = 2025;
        leapEvent.repeat = Event.YEARLY;
        int first = leapEvent.startJd();
        check("Giỗ 10/6 nhuận 2025 hiện đúng ngày đầu", Days.occurs(leapEvent, first));
        check("… và năm sau vào 10/6 thường", Days.occurs(leapEvent, Lunar.toJd(10, 6, 2026, false)));
        check("… không lặp lại trong tháng nhuận năm khác", !Days.occurs(leapEvent, first + 1));
        Lunar.Date today = Lunar.fromSolar(12, 12, 2026);
        System.out.println("12/12/2026 = âm " + today.day + "/" + today.month + "/" + today.year + " " + Lunar.yearName(today.year));
        System.out.println(failures == 0 ? "TẤT CẢ ĐÚNG" : failures + " LỖI");
        System.exit(failures == 0 ? 0 : 1);
    }
}
