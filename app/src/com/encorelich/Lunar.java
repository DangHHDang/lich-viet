package com.encorelich;

/**
 * The Vietnamese lunar calendar, computed astronomically for UTC+7 (Hồ Ngọc Đức's well-known algorithm: new moons
 * from Jean Meeus' formulas, the month containing the winter solstice is month 11, a leap month is the first one
 * without a major solar term). Plus can chi and the 24 solar terms. Pure Java, no Android, so it runs in tests.
 */
final class Lunar {
    static final double TZ = 7.0;
    static final String[] CAN = {"Giáp", "Ất", "Bính", "Đinh", "Mậu", "Kỷ", "Canh", "Tân", "Nhâm", "Quý"};
    static final String[] CHI = {"Tý", "Sửu", "Dần", "Mão", "Thìn", "Tỵ", "Ngọ", "Mùi", "Thân", "Dậu", "Tuất", "Hợi"};
    /** Solar terms by the sun's longitude, from 0° (spring equinox) in 15° steps. */
    static final String[] TERMS = {"Xuân phân", "Thanh minh", "Cốc vũ", "Lập hạ", "Tiểu mãn", "Mang chủng", "Hạ chí",
            "Tiểu thử", "Đại thử", "Lập thu", "Xử thử", "Bạch lộ", "Thu phân", "Hàn lộ", "Sương giáng", "Lập đông",
            "Tiểu tuyết", "Đại tuyết", "Đông chí", "Tiểu hàn", "Đại hàn", "Lập xuân", "Vũ thủy", "Kinh trập"};

    /** A lunar date. */
    static final class Date {
        final int day, month, year;
        final boolean leap;

        Date(int day, int month, int year, boolean leap) {
            this.day = day;
            this.month = month;
            this.year = year;
            this.leap = leap;
        }
    }

    private Lunar() { }

    /** Julian day number of a Gregorian date. */
    static int jd(int dd, int mm, int yy) {
        int a = (14 - mm) / 12, y = yy + 4800 - a, m = mm + 12 * a - 3;
        int jd = dd + (153 * m + 2) / 5 + 365 * y + y / 4 - y / 100 + y / 400 - 32045;
        if (jd < 2299161) jd = dd + (153 * m + 2) / 5 + 365 * y + y / 4 - 32083;
        return jd;
    }

    /** Gregorian {day, month, year} of a Julian day number. */
    static int[] date(int jd) {
        int a, b, c;
        if (jd > 2299160) {
            a = jd + 32044;
            b = (4 * a + 3) / 146097;
            c = a - (b * 146097) / 4;
        } else {
            b = 0;
            c = jd + 32082;
        }
        int d = (4 * c + 3) / 1461, e = c - (1461 * d) / 4, m = (5 * e + 2) / 153;
        return new int[] {e - (153 * m + 2) / 5 + 1, m + 3 - 12 * (m / 10), b * 100 + d - 4800 + m / 10};
    }

    /** Day of the k-th new moon after 1900-01-01, local time. */
    static int newMoon(int k) {
        double t = k / 1236.85, t2 = t * t, t3 = t2 * t, dr = Math.PI / 180;
        double jd1 = 2415020.75933 + 29.53058868 * k + 0.0001178 * t2 - 0.000000155 * t3;
        jd1 += 0.00033 * Math.sin((166.56 + 132.87 * t - 0.009173 * t2) * dr);
        double m = 359.2242 + 29.10535608 * k - 0.0000333 * t2 - 0.00000347 * t3;
        double mpr = 306.0253 + 385.81691806 * k + 0.0107306 * t2 + 0.00001236 * t3;
        double f = 21.2964 + 390.67050646 * k - 0.0016528 * t2 - 0.00000239 * t3;
        double c1 = (0.1734 - 0.000393 * t) * Math.sin(m * dr) + 0.0021 * Math.sin(2 * dr * m);
        c1 = c1 - 0.4068 * Math.sin(mpr * dr) + 0.0161 * Math.sin(dr * 2 * mpr);
        c1 = c1 - 0.0004 * Math.sin(dr * 3 * mpr);
        c1 = c1 + 0.0104 * Math.sin(dr * 2 * f) - 0.0051 * Math.sin(dr * (m + mpr));
        c1 = c1 - 0.0074 * Math.sin(dr * (m - mpr)) + 0.0004 * Math.sin(dr * (2 * f + m));
        c1 = c1 - 0.0004 * Math.sin(dr * (2 * f - m)) - 0.0006 * Math.sin(dr * (2 * f + mpr));
        c1 = c1 + 0.0010 * Math.sin(dr * (2 * f - mpr)) + 0.0005 * Math.sin(dr * (2 * mpr + m));
        double deltat = t < -11
                ? 0.001 + 0.000839 * t + 0.0002261 * t2 - 0.00000845 * t3 - 0.000000081 * t * t3
                : -0.000278 + 0.000265 * t + 0.000262 * t2;
        return (int) Math.floor(jd1 + c1 - deltat + 0.5 + TZ / 24);
    }

    /** The sun's longitude in degrees, 0 to 360, at local midnight starting day jdn. */
    static double sunLongitude(int jdn) {
        double t = (jdn - 2451545.5 - TZ / 24) / 36525, t2 = t * t, dr = Math.PI / 180;
        double m = 357.52910 + 35999.05030 * t - 0.0001559 * t2 - 0.00000048 * t * t2;
        double l0 = 280.46645 + 36000.76983 * t + 0.0003032 * t2;
        double dl = (1.914600 - 0.004817 * t - 0.000014 * t2) * Math.sin(dr * m);
        dl = dl + (0.019993 - 0.000101 * t) * Math.sin(dr * 2 * m) + 0.000290 * Math.sin(dr * 3 * m);
        double l = (l0 + dl) % 360;
        return l < 0 ? l + 360 : l;
    }

    /** Which 30° major term the sun is in, 0 to 11. */
    private static int majorTerm(int jdn) {
        return (int) Math.floor(sunLongitude(jdn) / 30);
    }

    /** Start of lunar month 11 (the month with the winter solstice) of a Gregorian year. */
    private static int month11(int yy) {
        double off = jd(31, 12, yy) - 2415021;
        int k = (int) Math.floor(off / 29.530588853);
        int nm = newMoon(k);
        if (majorTerm(nm) >= 9) nm = newMoon(k - 1);
        return nm;
    }

    /** Position of the leap month counted from month 11, in a 13-month lunar year starting at a11. */
    private static int leapOffset(int a11) {
        int k = (int) Math.floor((a11 - 2415021.076998695) / 29.530588853 + 0.5);
        int last, i = 1, arc = majorTerm(newMoon(k + i));
        do {
            last = arc;
            i++;
            arc = majorTerm(newMoon(k + i));
        } while (arc != last && i < 14);
        return i - 1;
    }

    static Date fromSolar(int dd, int mm, int yy) {
        return fromJd(jd(dd, mm, yy));
    }

    static Date fromJd(int dayNumber) {
        int yy = date(dayNumber)[2];
        int k = (int) Math.floor((dayNumber - 2415021.076998695) / 29.530588853);
        int monthStart = newMoon(k + 1);
        if (monthStart > dayNumber) monthStart = newMoon(k);
        int a11 = month11(yy), b11 = a11, lunarYear;
        if (a11 >= monthStart) {
            lunarYear = yy;
            a11 = month11(yy - 1);
        } else {
            lunarYear = yy + 1;
            b11 = month11(yy + 1);
        }
        int lunarDay = dayNumber - monthStart + 1;
        int diff = (int) Math.floor((monthStart - a11) / 29.0);
        boolean leap = false;
        int lunarMonth = diff + 11;
        if (b11 - a11 > 365) {
            int leapDiff = leapOffset(a11);
            if (diff >= leapDiff) {
                lunarMonth = diff + 10;
                if (diff == leapDiff) leap = true;
            }
        }
        if (lunarMonth > 12) lunarMonth -= 12;
        if (lunarMonth >= 11 && diff < 4) lunarYear -= 1;
        return new Date(lunarDay, lunarMonth, lunarYear, leap);
    }

    /** Julian day of a lunar date, or -1 if there is no such date (a leap flag on a month that is not leap). */
    static int toJd(int lunarDay, int lunarMonth, int lunarYear, boolean leap) {
        int a11, b11;
        if (lunarMonth < 11) {
            a11 = month11(lunarYear - 1);
            b11 = month11(lunarYear);
        } else {
            a11 = month11(lunarYear);
            b11 = month11(lunarYear + 1);
        }
        int k = (int) Math.floor(0.5 + (a11 - 2415021.076998695) / 29.530588853);
        int off = lunarMonth - 11;
        if (off < 0) off += 12;
        if (b11 - a11 > 365) {
            int leapOff = leapOffset(a11);
            int leapMonth = leapOff - 2;
            if (leapMonth < 0) leapMonth += 12;
            if (leap && lunarMonth != leapMonth) return -1;
            if (leap || off >= leapOff) off += 1;
        } else if (leap) {
            return -1;
        }
        return newMoon(k + off) + lunarDay - 1;
    }

    /** Days in a solar month. */
    static int monthLength(int month, int year) {
        return jd(1, month == 12 ? 1 : month + 1, month == 12 ? year + 1 : year) - jd(1, month, year);
    }

    static String yearName(int lunarYear) {
        return CAN[(lunarYear + 6) % 10] + " " + CHI[(lunarYear + 8) % 12];
    }

    static String dayName(int jd) {
        return CAN[(jd + 9) % 10] + " " + CHI[(jd + 1) % 12];
    }

    static String monthName(int lunarMonth, int lunarYear) {
        return CAN[(lunarYear * 12 + lunarMonth + 3) % 10] + " " + CHI[(lunarMonth + 1) % 12];
    }

    /** The solar term that begins on day jd, or null when the day stays in the previous one. */
    static String termStarting(int jd) {
        int today = (int) Math.floor(sunLongitude(jd + 1) / 15), before = (int) Math.floor(sunLongitude(jd) / 15);
        return today != before ? TERMS[today % 24] : null;
    }

    /** "Mùng 1", "Rằm" or the plain day number, as people say it. */
    static String spokenDay(int day) {
        if (day == 15) return "Rằm";
        return day <= 10 ? "Mùng " + day : String.valueOf(day);
    }

    private static final String[] MONTH_NAMES = {"", "Giêng", "Hai", "Ba", "Tư", "Năm", "Sáu", "Bảy", "Tám", "Chín",
            "Mười", "Mười một", "Chạp"};

    /** The lunar month's name in words: Giêng, Hai … Mười một, Chạp. */
    static String monthFullName(int month) {
        return MONTH_NAMES[month];
    }

    /** Giêng and Chạp by name, the other lunar months by number. */
    static String monthWord(int month) {
        return month == 1 ? "Giêng" : month == 12 ? "Chạp" : String.valueOf(month);
    }
}
