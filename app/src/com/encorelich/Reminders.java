package com.encorelich;

import android.app.AlarmManager;
import android.app.Notification;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

import java.util.Calendar;
import java.util.List;

/**
 * Event reminders. One alarm is booked at a time, for the earliest reminder still ahead; when it goes off, every
 * reminder due then is shown as an Android notification (on BB10 it lands in the Hub, with the sound and LED set
 * for the app in the phone's settings) and the next one is booked. Re-booked after a restart or a clock change,
 * and whenever events change.
 */
public final class Reminders extends BroadcastReceiver {
    private static final String ACTION = "com.encorelich.REMIND";
    /** How far ahead to look for the next reminder. */
    private static final int HORIZON_DAYS = 400;
    /** All-day events are reminded at this time. */
    static final int ALL_DAY_REMIND_MINUTE = 8 * 60;
    /**
     * The morning note comes at this time on days worth a note: a Vietnamese holiday, the lunar 1st or 15th, or one
     * of the user's events. If the phone was off then, it comes later that morning.
     */
    static final int BRIEF_MINUTE = 7 * 60;
    private static final int BRIEF_NOTE_ID = 7;
    /**
     * How far back a reminder may be shown late: a little for an alarm delivered late, longer after the phone was
     * off or its clock changed.
     */
    private static final long LATE_ALARM = 15 * 60_000L, LATE_BOOT = 2 * 3_600_000L;

    @Override
    public void onReceive(Context c, Intent intent) {
        fire(c, ACTION.equals(intent.getAction()) ? LATE_ALARM : LATE_BOOT);
        brief(c, false);
        schedule(c);
    }

    /** Local midnight starting Julian day jd, in milliseconds. */
    static long midnight(int jd) {
        int[] s = Lunar.date(jd);
        Calendar cal = Calendar.getInstance();
        cal.clear();
        cal.set(s[2], s[1] - 1, s[0], 0, 0, 0);
        return cal.getTimeInMillis();
    }

    static int todayJd() {
        Calendar cal = Calendar.getInstance();
        return Lunar.jd(cal.get(Calendar.DAY_OF_MONTH), cal.get(Calendar.MONTH) + 1, cal.get(Calendar.YEAR));
    }

    /** When the event that falls on jd should be reminded, or -1 for none. */
    static long trigger(Event e, int jd) {
        if (e.remind < 0) return -1;
        int minute = e.allDay ? ALL_DAY_REMIND_MINUTE : e.minute;
        int before = e.allDay ? (e.remind >= 1440 ? 1440 : 0) : e.remind;
        return midnight(jd) + (minute - before) * 60_000L;
    }

    /** Books the earliest reminder after now that has not been shown yet. */
    static void schedule(Context c) {
        long now = System.currentTimeMillis(), best = Long.MAX_VALUE;
        long after = Math.max(now, Store.prefs(c).getLong("last_fired", 0));
        List<Event> all = Store.all(c);
        int today = todayJd();
        for (int jd = today; jd < today + HORIZON_DAYS && best == Long.MAX_VALUE; jd++) {
            // A day-before reminder for tomorrow's event can be the earliest, so finish the day before stopping.
            for (int look = jd; look <= jd + 1; look++) {
                for (Event e : all) {
                    if (e.remind < 0 || !Days.occurs(e, look)) continue;
                    long t = trigger(e, look);
                    if (t > after && t < best) best = t;
                }
            }
        }
        if (Store.brief(c)) {
            long next = midnight(today) + BRIEF_MINUTE * 60_000L;
            if (next <= now || Store.prefs(c).getInt("brief_day", 0) == today) {
                next = midnight(today + 1) + BRIEF_MINUTE * 60_000L;
            }
            best = Math.min(best, next);
        }
        AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
        PendingIntent pi = PendingIntent.getBroadcast(c, 0, new Intent(c, Reminders.class).setAction(ACTION),
                PendingIntent.FLAG_UPDATE_CURRENT);
        am.cancel(pi);
        if (best == Long.MAX_VALUE) return;
        pi = PendingIntent.getBroadcast(c, 0, new Intent(c, Reminders.class).setAction(ACTION),
                PendingIntent.FLAG_UPDATE_CURRENT);
        am.set(AlarmManager.RTC_WAKEUP, best, pi);
    }

    /**
     * Shows every reminder that is due (up to a minute early) and not shown yet, going back at most lateness: the
     * alarm may come late, and reminders due while the phone was off come when it starts. Each is shown once.
     */
    private static void fire(Context c, long lateness) {
        long now = System.currentTimeMillis(), last = Store.prefs(c).getLong("last_fired", 0);
        long from = Math.max(last, now - lateness), until = now + 60_000;
        int today = todayJd();
        for (Event e : Store.all(c)) {
            for (int jd = today - 1; jd <= today + 1; jd++) {
                if (!Days.occurs(e, jd)) continue;
                long t = trigger(e, jd);
                if (t > from && t <= until) notify(c, e, jd);
            }
        }
        Store.prefs(c).edit().putLong("last_fired", Math.max(last, until)).apply();
    }

    /**
     * Posts the morning note once on a day worth it (holiday, lunar 1st or 15th, an event), between its time and
     * noon; now posts it at once whatever the day, for "Xem thử" in the settings.
     */
    static void brief(Context c, boolean now) {
        int today = todayJd();
        Lunar.Date l = Days.lunar(today);
        List<String> holidays = Store.holidays(c) ? Days.holidays(today) : new java.util.ArrayList<String>();
        List<Event> events = Days.events(Store.all(c), today);
        if (!now) {
            if (!Store.brief(c) || Store.prefs(c).getInt("brief_day", 0) == today) return;
            long t = System.currentTimeMillis(), start = midnight(today);
            if (t < start + BRIEF_MINUTE * 60_000L - 60_000L || t > start + 12 * 3_600_000L) return;
            Store.prefs(c).edit().putInt("brief_day", today).apply();
            boolean lunarDay = (!l.leap && l.day == 1) || l.day == 15;
            if (holidays.isEmpty() && events.isEmpty() && !lunarDay) return;
        }
        int[] s = Lunar.date(today);
        String title = QuickAdd.WEEKDAYS[Days.weekday(today)] + " " + s[0] + "/" + s[1] + " · " + Lunar.spokenDay(l.day)
                + " tháng " + Lunar.monthWord(l.month) + (l.leap ? " nhuận" : "");
        StringBuilder text = new StringBuilder();
        for (String h : holidays) text.append(h).append('\n');
        for (Event e : events) text.append("• ").append(e.allDay ? "" : e.time() + " ").append(e.title).append('\n');
        text.append(Greetings.forDay(today, holidays, l));
        String body = text.toString();
        Intent open = new Intent(c, MainActivity.class).putExtra(MainActivity.EXTRA_DAY, today)
                .setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        Notification n = new Notification.Builder(c)
                .setSmallIcon(R.drawable.ic_launcher)
                .setContentTitle(title)
                .setContentText(body.replace("\n", " · "))
                .setStyle(new Notification.BigTextStyle().bigText(body))
                .setContentIntent(PendingIntent.getActivity(c, -1, open, PendingIntent.FLAG_UPDATE_CURRENT))
                .setAutoCancel(true)
                .build();
        ((NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE)).notify(BRIEF_NOTE_ID, n);
    }

    static void cancelBrief(Context c) {
        ((NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE)).cancel(BRIEF_NOTE_ID);
    }

    @SuppressWarnings("deprecation")
    static void notify(Context c, Event e, int jd) {
        int today = todayJd();
        String when = jd == today ? "Hôm nay" : jd == today + 1 ? "Ngày mai" : QuickAdd.dayLabel(jd);
        if (!e.allDay) when += " " + e.time();
        Lunar.Date l = Days.lunar(jd);
        String text = when + " · " + l.day + "/" + l.month + " âm lịch" + (e.note.isEmpty() ? "" : " · " + e.note);
        Intent open = new Intent(c, MainActivity.class).putExtra(MainActivity.EXTRA_DAY, jd)
                .setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        Notification n = new Notification.Builder(c)
                .setSmallIcon(R.drawable.ic_launcher)
                .setContentTitle(e.title)
                .setContentText(text)
                .setContentIntent(PendingIntent.getActivity(c, (int) e.id, open, PendingIntent.FLAG_UPDATE_CURRENT))
                .setDefaults(Notification.DEFAULT_ALL)
                .setAutoCancel(true)
                .getNotification();
        ((NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE)).notify((int) (e.id * 1000 + jd % 1000), n);
    }
}
