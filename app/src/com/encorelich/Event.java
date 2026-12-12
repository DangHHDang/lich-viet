package com.encorelich;

import org.json.JSONException;
import org.json.JSONObject;

import java.util.Locale;

/**
 * One event the user keeps. Its date is solar or lunar; a lunar event repeats by the lunar calendar (a death
 * anniversary every year on the same lunar day, offerings on the 1st and 15th of each lunar month).
 */
final class Event {
    static final int NONE = 0, DAILY = 1, WEEKLY = 2, MONTHLY = 3, YEARLY = 4;
    static final String[] REPEAT_NAMES = {"Không lặp", "Hằng ngày", "Hằng tuần", "Hằng tháng", "Hằng năm"};
    /** Minutes before the event; -1 means no reminder. */
    static final int[] REMINDS = {-1, 0, 15, 60, 1440};
    static final String[] REMIND_NAMES = {"Không nhắc", "Đúng giờ", "Trước 15 phút", "Trước 1 giờ", "Trước 1 ngày"};

    long id;
    String title = "", note = "", uid = "";
    boolean lunar, leap;
    /** The first occurrence: a solar date, or a lunar date when lunar is set. */
    int y, m, d;
    boolean allDay = true;
    /** Minutes after midnight, when not all day. */
    int minute = 9 * 60;
    int repeat = NONE;
    int remind = -1;

    /** Julian day of the first occurrence. A lunar leap date that does not exist falls back to the plain month. */
    int startJd() {
        if (!lunar) return Lunar.jd(d, m, y);
        int jd = Lunar.toJd(d, m, y, leap);
        return jd >= 0 ? jd : Lunar.toJd(d, m, y, false);
    }

    String time() {
        return allDay ? "Cả ngày" : String.format(Locale.US, "%02d:%02d", minute / 60, minute % 60);
    }

    /** "12/3 âm lịch · hằng năm" and the like. */
    String describe() {
        StringBuilder s = new StringBuilder();
        if (lunar) s.append(d).append('/').append(m).append(leap ? " nhuận" : "").append(" âm lịch");
        else s.append(d).append('/').append(m).append('/').append(y);
        if (repeat != NONE) s.append(" · ").append(REPEAT_NAMES[repeat].toLowerCase(new Locale("vi")));
        if (!allDay) s.append(" · ").append(time());
        return s.toString();
    }

    JSONObject json() throws JSONException {
        return new JSONObject().put("id", id).put("title", title).put("note", note).put("uid", uid)
                .put("lunar", lunar).put("leap", leap).put("y", y).put("m", m).put("d", d).put("allDay", allDay)
                .put("minute", minute).put("repeat", repeat).put("remind", remind);
    }

    static Event from(JSONObject o) {
        Event e = new Event();
        e.id = o.optLong("id");
        e.title = o.optString("title", "");
        e.note = o.optString("note", "");
        e.uid = o.optString("uid", "");
        e.lunar = o.optBoolean("lunar");
        e.leap = o.optBoolean("leap");
        e.y = o.optInt("y");
        e.m = o.optInt("m");
        e.d = o.optInt("d");
        e.allDay = o.optBoolean("allDay", true);
        e.minute = o.optInt("minute", 9 * 60);
        e.repeat = o.optInt("repeat", NONE);
        e.remind = o.optInt("remind", -1);
        return e;
    }

    Event copy() {
        try {
            return from(json());
        } catch (JSONException e) {
            return this;
        }
    }
}
