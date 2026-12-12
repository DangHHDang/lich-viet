package com.encorelich;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;

/**
 * What falls on a day: the user's events (solar or lunar repeats) and Vietnamese holidays. Lunar dates are cached
 * per day, since each takes a few astronomical sums. Pure Java, no Android, so it runs in tests.
 */
final class Days {
    /** One holiday, by solar or lunar date. */
    static final class Holiday {
        final String name;
        final boolean lunar, major;
        final int d, m;

        Holiday(String name, boolean lunar, int d, int m, boolean major) {
            this.name = name;
            this.lunar = lunar;
            this.d = d;
            this.m = m;
            this.major = major;
        }
    }

    static final Holiday[] HOLIDAYS = {
            new Holiday("Tết Dương lịch", false, 1, 1, true),
            new Holiday("Lễ Tình nhân", false, 14, 2, false),
            new Holiday("Quốc tế Phụ nữ", false, 8, 3, false),
            new Holiday("Giải phóng miền Nam", false, 30, 4, true),
            new Holiday("Quốc tế Lao động", false, 1, 5, true),
            new Holiday("Quốc tế Thiếu nhi", false, 1, 6, false),
            new Holiday("Quốc khánh", false, 2, 9, true),
            new Holiday("Phụ nữ Việt Nam", false, 20, 10, false),
            new Holiday("Nhà giáo Việt Nam", false, 20, 11, false),
            new Holiday("Đêm Giáng sinh", false, 24, 12, false),
            new Holiday("Giáng sinh", false, 25, 12, false),
            new Holiday("Tết Nguyên đán", true, 1, 1, true),
            new Holiday("Mùng 2 Tết", true, 2, 1, true),
            new Holiday("Mùng 3 Tết", true, 3, 1, true),
            new Holiday("Rằm tháng Giêng", true, 15, 1, false),
            new Holiday("Giỗ Tổ Hùng Vương", true, 10, 3, true),
            new Holiday("Lễ Phật đản", true, 15, 4, false),
            new Holiday("Tết Đoan ngọ", true, 5, 5, false),
            new Holiday("Lễ Vu Lan", true, 15, 7, false),
            new Holiday("Tết Trung thu", true, 15, 8, false),
            new Holiday("Ông Công ông Táo", true, 23, 12, false),
    };

    private static final HashMap<Integer, Lunar.Date> LUNAR = new HashMap<>();

    private Days() { }

    static synchronized Lunar.Date lunar(int jd) {
        Lunar.Date l = LUNAR.get(jd);
        if (l == null) {
            if (LUNAR.size() > 3000) LUNAR.clear();
            l = Lunar.fromJd(jd);
            LUNAR.put(jd, l);
        }
        return l;
    }

    /** Monday 0 … Sunday 6. */
    static int weekday(int jd) {
        return jd % 7;
    }

    static boolean occurs(Event e, int jd) {
        int start = e.startJd();
        if (jd < start) return false;
        switch (e.repeat) {
            case Event.NONE:
                return jd == start;
            case Event.DAILY:
                return true;
            case Event.WEEKLY:
                return (jd - start) % 7 == 0;
            case Event.MONTHLY:
                return e.lunar ? lunarDay(e.d, jd) : Lunar.date(jd)[0] == e.d;
            case Event.YEARLY:
                if (e.lunar) {
                    // Later years repeat in the plain month; the first one may be in a leap month.
                    Lunar.Date l = lunar(jd);
                    return jd == start || (l.month == e.m && !l.leap && lunarDay(e.d, jd));
                }
                int[] s = Lunar.date(jd);
                return s[1] == e.m && s[0] == e.d;
            default:
                return false;
        }
    }

    /** The lunar day matches; a 30th falls on the 29th in a month that has only 29 days. */
    private static boolean lunarDay(int want, int jd) {
        Lunar.Date l = lunar(jd);
        if (l.day == want) return true;
        return want == 30 && l.day == 29 && lunar(jd + 1).day == 1;
    }

    static List<Event> events(List<Event> all, int jd) {
        List<Event> out = new ArrayList<>();
        for (Event e : all) if (occurs(e, jd)) out.add(e);
        // Timed events by time, all-day ones first.
        java.util.Collections.sort(out, (a, b) -> (a.allDay ? -1 : a.minute) - (b.allDay ? -1 : b.minute));
        return out;
    }

    static List<String> holidays(int jd) {
        List<String> out = new ArrayList<>();
        int[] s = Lunar.date(jd);
        Lunar.Date l = lunar(jd);
        for (Holiday h : HOLIDAYS) if (falls(h, s, l)) out.add(h.name);
        // New Year's Eve is the last day of month 12, the 29th or the 30th.
        Lunar.Date next = lunar(jd + 1);
        if (next.day == 1 && next.month == 1 && !next.leap) out.add("Giao thừa");
        return out;
    }

    static boolean majorHoliday(int jd) {
        int[] s = Lunar.date(jd);
        Lunar.Date l = lunar(jd);
        for (Holiday h : HOLIDAYS) if (h.major && falls(h, s, l)) return true;
        return false;
    }

    /** The holiday falls on the day with solar date s and lunar date l; lunar ones never in a leap month. */
    private static boolean falls(Holiday h, int[] s, Lunar.Date l) {
        return h.lunar ? !l.leap && l.month == h.m && l.day == h.d : s[1] == h.m && s[0] == h.d;
    }

    /** "Còn 55 ngày đến Tết" (with the year's name when withYear), or a New Year wish from mùng 1 to mùng 7. */
    static String countdown(int today, boolean withYear) {
        Lunar.Date now = lunar(today);
        if (!now.leap && now.month == 1 && now.day <= 7) return "Chúc mừng năm mới " + Lunar.yearName(now.year) + "!";
        int tet = nextTet(today);
        return "Còn " + (tet - today) + " ngày đến Tết" + (withYear ? " " + Lunar.yearName(lunar(tet).year) : "");
    }

    /** Julian day of the next Lunar New Year on or after jd. */
    static int nextTet(int jd) {
        Lunar.Date l = lunar(jd);
        if (l.day == 1 && l.month == 1 && !l.leap) return jd;
        return Lunar.toJd(1, 1, l.year + 1, false);
    }
}
