package com.encorelich;

import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Reads a line typed on the Q20 keyboard into an event: "Giỗ ông 12/3 âm", "Họp 9h thứ 3", "Rằm hằng tháng",
 * "Sinh nhật mẹ 20/10", "Khám răng mai 14h30". Dates, times and repeat words are taken out; the rest is the title.
 * Word boundaries are spelled out with spaces, since Vietnamese letters are not word characters to every regex.
 */
final class QuickAdd {
    static final class Result {
        final Event event;
        final String summary;

        Result(Event event, String summary) {
            this.event = event;
            this.summary = summary;
        }
    }

    private static final int FLAGS = Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE;
    private static final String END = "(?=[\\s,.;!?]|$)";
    private static final String START = "(?:^|(?<=[\\s,.;]))";
    static final String[] WEEKDAYS = {"Thứ Hai", "Thứ Ba", "Thứ Tư", "Thứ Năm", "Thứ Sáu", "Thứ Bảy", "Chủ Nhật"};

    private static final Pattern REPEAT = Pattern.compile(START + "(?:hằng|hàng|mỗi)\\s+(ngày|tuần|tháng|năm)" + END, FLAGS);
    private static final Pattern LUNAR_DATE = Pattern.compile(START + "(?:ngày\\s+)?(\\d{1,2})\\s*/\\s*(\\d{1,2})"
            + "(?:\\s*/\\s*(\\d{4}))?\\s*(?:âm lịch|âm|al)" + END, FLAGS);
    private static final Pattern MUNG = Pattern.compile(START + "(?:mùng|mồng)\\s+(\\d{1,2})"
            + "(?:\\s+tháng\\s+(\\d{1,2}|giêng|chạp))?" + END, FLAGS);
    private static final Pattern RAM = Pattern.compile(START + "rằm(?:\\s+tháng\\s+(\\d{1,2}|giêng|chạp))?" + END, FLAGS);
    private static final Pattern SOLAR_DATE = Pattern.compile(START + "(?:ngày\\s+)?(\\d{1,2})\\s*/\\s*(\\d{1,2})"
            + "(?:\\s*/\\s*(\\d{4}))?" + END, FLAGS);
    private static final Pattern RELATIVE = Pattern.compile(START + "(hôm nay|ngày mai|mai|ngày kia|ngày mốt|mốt)" + END, FLAGS);
    private static final Pattern WEEKDAY = Pattern.compile(START + "(?:thứ\\s+(2|3|4|5|6|7|hai|ba|tư|năm|sáu|bảy)|chủ nhật|cn)"
            + END, FLAGS);
    private static final Pattern TIME = Pattern.compile(START + "(\\d{1,2})\\s*(?:h|giờ|g|:)\\s*(\\d{1,2})?\\s*(?:p|phút)?"
            + "(?:\\s+(sáng|trưa|chiều|tối|đêm))?" + END, FLAGS);
    private static final Pattern YEARLY_WORDS = Pattern.compile("giỗ|sinh nhật|kỷ niệm|kỉ niệm", FLAGS);

    private QuickAdd() { }

    /** Null when the line is empty. A line with no date falls on today. */
    static Result parse(String text, int today) {
        return parse(text, today, today);
    }

    /** As above, but a line with no date falls on defaultDay, the day the calendar is showing. */
    static Result parse(String text, int today, int defaultDay) {
        String rest = " " + text.trim() + " ";
        if (rest.trim().isEmpty()) return null;
        Event e = new Event();
        e.allDay = true;
        int repeat = -1;
        Integer jd = null;
        boolean lunarDate = false;
        int ld = 0, lm = 0, ly = 0;

        Matcher m = REPEAT.matcher(rest);
        if (m.find()) {
            String unit = m.group(1).toLowerCase(new Locale("vi"));
            repeat = unit.equals("ngày") ? Event.DAILY : unit.equals("tuần") ? Event.WEEKLY
                    : unit.equals("tháng") ? Event.MONTHLY : Event.YEARLY;
            rest = cut(rest, m);
        }

        Lunar.Date now = Days.lunar(today);
        if ((m = LUNAR_DATE.matcher(rest)).find()) {
            lunarDate = true;
            ld = Integer.parseInt(m.group(1));
            lm = Integer.parseInt(m.group(2));
            ly = m.group(3) != null ? Integer.parseInt(m.group(3)) : 0;
            rest = cut(rest, m);
        } else if ((m = MUNG.matcher(rest)).find()) {
            lunarDate = true;
            ld = Integer.parseInt(m.group(1));
            lm = m.group(2) != null ? monthOf(m.group(2)) : 0;
            rest = cut(rest, m);
        } else if ((m = RAM.matcher(rest)).find()) {
            lunarDate = true;
            ld = 15;
            lm = m.group(1) != null ? monthOf(m.group(1)) : 0;
            rest = cut(rest, m);
        } else if ((m = SOLAR_DATE.matcher(rest)).find()) {
            int d = Integer.parseInt(m.group(1)), mo = Integer.parseInt(m.group(2));
            int[] s = Lunar.date(today);
            int y = m.group(3) != null ? Integer.parseInt(m.group(3)) : s[2];
            if (validSolar(d, mo, y)) {
                jd = Lunar.jd(d, mo, y);
                if (m.group(3) == null && jd < today && validSolar(d, mo, y + 1)) jd = Lunar.jd(d, mo, y + 1);
                rest = cut(rest, m);
            }
        } else if ((m = RELATIVE.matcher(rest)).find()) {
            String w = m.group(1).toLowerCase(new Locale("vi"));
            jd = today + (w.equals("hôm nay") ? 0 : w.contains("mai") ? 1 : 2);
            rest = cut(rest, m);
        } else if ((m = WEEKDAY.matcher(rest)).find()) {
            int want = weekdayOf(m.group(1));
            int delta = (want - Days.weekday(today) + 7) % 7;
            jd = today + delta;
            rest = cut(rest, m);
        }

        if ((m = TIME.matcher(rest)).find()) {
            int h = Integer.parseInt(m.group(1)), min = m.group(2) != null ? Integer.parseInt(m.group(2)) : 0;
            String part = m.group(3) == null ? "" : m.group(3).toLowerCase(new Locale("vi"));
            if ((part.equals("chiều") || part.equals("tối") || part.equals("đêm")) && h < 12) h += 12;
            if (part.equals("trưa") && h < 6) h += 12;
            if (h < 24 && min < 60) {
                e.allDay = false;
                e.minute = h * 60 + min;
                rest = cut(rest, m);
            }
        }

        String title = rest.replaceAll("\\s+", " ").replaceAll("^[\\s,.;:-]+|[\\s,.;:-]+$", "");
        if (title.isEmpty()) title = lunarDate ? (ld == 15 ? "Rằm" : "Mùng " + ld) : "Sự kiện";
        e.title = Character.toUpperCase(title.charAt(0)) + title.substring(1);
        boolean yearlyWord = YEARLY_WORDS.matcher(e.title).find();

        if (lunarDate) {
            if (lm == 0) lm = now.month;
            if (ld < 1 || ld > 30 || lm < 1 || lm > 12) return null;
            e.lunar = true;
            e.d = ld;
            e.m = lm;
            if (repeat < 0) repeat = monthlyByDefault(text) ? Event.MONTHLY : Event.YEARLY;
            e.y = ly > 0 ? ly : now.year;
            if (ly == 0 && e.startJd() < today && repeat == Event.NONE) e.y = now.year + 1;
        } else {
            int day = jd != null ? jd : defaultDay;
            int[] s = Lunar.date(day);
            e.d = s[0];
            e.m = s[1];
            e.y = s[2];
            if (repeat < 0) repeat = yearlyWord ? Event.YEARLY : Event.NONE;
        }
        e.repeat = repeat;
        e.remind = !e.allDay ? 15 : e.title.toLowerCase(new Locale("vi")).contains("giỗ") ? 1440 : 0;
        return new Result(e, summary(e, today));
    }

    /** "Mùng 1" or "Rằm" with no month means every month. */
    private static boolean monthlyByDefault(String text) {
        String t = text.toLowerCase(new Locale("vi"));
        return (t.contains("mùng") || t.contains("mồng") || t.contains("rằm")) && !t.contains("tháng");
    }

    private static String cut(String s, Matcher m) {
        return s.substring(0, m.start()) + " " + s.substring(m.end());
    }

    private static int monthOf(String s) {
        String t = s.toLowerCase(new Locale("vi"));
        if (t.equals("giêng")) return 1;
        if (t.equals("chạp")) return 12;
        return Integer.parseInt(t);
    }

    /** Monday 0 … Sunday 6. */
    private static int weekdayOf(String g) {
        if (g == null) return 6;
        switch (g.toLowerCase(new Locale("vi"))) {
            case "2": case "hai": return 0;
            case "3": case "ba": return 1;
            case "4": case "tư": return 2;
            case "5": case "năm": return 3;
            case "6": case "sáu": return 4;
            default: return 5;
        }
    }

    private static boolean validSolar(int d, int m, int y) {
        if (m < 1 || m > 12 || d < 1) return false;
        int[] back = Lunar.date(Lunar.jd(d, m, y));
        return back[0] == d && back[1] == m;
    }

    /** "«Họp» · Thứ Ba 15/12/2026 · 09:00 · nhắc trước 15 phút", or for a repeat "«Giỗ ông» · 12/3 âm lịch · hằng năm · lần tới …". */
    static String summary(Event e, int today) {
        StringBuilder s = new StringBuilder("«").append(e.title).append("» · ");
        int next = nextOccurrence(e, today);
        if (e.repeat == Event.NONE) {
            s.append(dayLabel(e.startJd()));
            if (!e.allDay) s.append(" · ").append(e.time());
        } else {
            s.append(e.describe());
            if (next >= 0) s.append(" · lần tới ").append(dayLabel(next));
        }
        String r = remindText(e);
        if (r != null) s.append(" · ").append(r);
        return s.toString();
    }

    /** How the reminder reads; all-day events are reminded at 8:00. Null when there is none. */
    static String remindText(Event e) {
        if (e.remind < 0) return null;
        if (e.allDay) return e.remind >= 1440 ? "nhắc 8:00 hôm trước" : "nhắc 8:00 sáng";
        for (int i = 0; i < Event.REMINDS.length; i++) {
            if (Event.REMINDS[i] == e.remind) return "nhắc " + Event.REMIND_NAMES[i].toLowerCase(new Locale("vi"));
        }
        return null;
    }

    static int nextOccurrence(Event e, int from) {
        for (int jd = from; jd < from + 800; jd++) if (Days.occurs(e, jd)) return jd;
        return -1;
    }

    static String dayLabel(int jd) {
        int[] s = Lunar.date(jd);
        return WEEKDAYS[Days.weekday(jd)] + " " + s[0] + "/" + s[1] + "/" + s[2];
    }
}
