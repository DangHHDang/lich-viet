package com.encorelich;

import android.content.Context;
import android.os.Environment;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.Writer;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.TimeZone;

/**
 * iCalendar (.ics) files: the way old events come in, since the BB10 calendar cannot be read (export one from
 * Google Calendar on a computer and copy it to the phone), and a way to take Lịch Việt's events out.
 */
final class Ics {
    /** Where people put files on the phone; the same roots Encore Music looks in, plus their Download folders. */
    private static final String[] ROOTS = {"/accounts/1000/shared", "/mnt/sdcard/external_sd", "/sdcard/external_sd",
            "/storage/sdcard1", "/accounts/1000/removable/sdcard"};
    private static final String[] SUBDIRS = {"", "Download", "download", "Downloads", "documents", "Documents",
            "misc", "print"};

    private Ics() { }

    /** Says whether a file (by its name in lower case) is wanted. */
    interface Wanted {
        boolean name(String lowerCase);
    }

    /** .ics files in the usual folders, newest first. */
    static List<File> find() {
        return find(name -> name.endsWith(".ics"));
    }

    /** Files in the usual folders whose name is wanted, newest first. */
    static List<File> find(Wanted wanted) {
        LinkedHashSet<String> roots = new LinkedHashSet<>();
        roots.add(Environment.getExternalStorageDirectory().getPath());
        Collections.addAll(roots, ROOTS);
        List<File> out = new ArrayList<>();
        LinkedHashSet<String> seen = new LinkedHashSet<>();
        for (String r : roots) {
            for (String sub : SUBDIRS) {
                File dir = sub.isEmpty() ? new File(r) : new File(r, sub);
                File[] files = dir.listFiles();
                if (files == null) continue;
                for (File f : files) {
                    String key = f.getName() + "|" + f.length() + "|" + f.lastModified();
                    if (f.isFile() && wanted.name(f.getName().toLowerCase(Locale.ROOT)) && seen.add(key)) out.add(f);
                }
            }
        }
        // Not Long.compare: it is API 19, and BB10 runs API 18.
        Collections.sort(out, (a, b) -> a.lastModified() < b.lastModified() ? 1 : a.lastModified() > b.lastModified() ? -1 : 0);
        return out;
    }

    /** Adds the file's events, skipping ones already imported (same UID). Returns {added, skipped}. */
    static int[] importFile(Context c, File file) throws IOException {
        List<String> lines = unfold(file);
        int added = 0, skipped = 0;
        Event e = null;
        boolean inAlarm = false;
        for (String line : lines) {
            if (line.equals("BEGIN:VEVENT")) {
                e = new Event();
                e.remind = -1;
                continue;
            }
            if (e == null) continue;
            if (line.equals("BEGIN:VALARM")) inAlarm = true;
            else if (line.equals("END:VALARM")) inAlarm = false;
            else if (line.equals("END:VEVENT")) {
                if (e.y > 0 && !Store.hasUid(c, e.uid)) {
                    if (e.title.isEmpty()) e.title = "Sự kiện";
                    Store.put(c, e);
                    added++;
                } else {
                    skipped++;
                }
                e = null;
            } else {
                int colon = line.indexOf(':');
                if (colon < 0) continue;
                String head = line.substring(0, colon), value = line.substring(colon + 1);
                String name = head.contains(";") ? head.substring(0, head.indexOf(';')) : head;
                if (inAlarm) {
                    if (name.equals("TRIGGER")) e.remind = triggerMinutes(value);
                    continue;
                }
                switch (name) {
                    case "UID": e.uid = value; break;
                    case "SUMMARY": e.title = unescape(value); break;
                    case "DESCRIPTION": e.note = unescape(value); break;
                    case "DTSTART": start(e, head, value); break;
                    case "RRULE": e.repeat = repeat(value); break;
                    default: break;
                }
            }
        }
        Reminders.schedule(c);
        return new int[] {added, skipped};
    }

    private static List<String> unfold(File file) throws IOException {
        List<String> out = new ArrayList<>();
        BufferedReader r = new BufferedReader(new InputStreamReader(new FileInputStream(file), "UTF-8"));
        try {
            String line;
            while ((line = r.readLine()) != null) {
                if ((line.startsWith(" ") || line.startsWith("\t")) && !out.isEmpty()) {
                    out.set(out.size() - 1, out.get(out.size() - 1) + line.substring(1));
                } else {
                    out.add(line.trim());
                }
            }
        } finally {
            r.close();
        }
        return out;
    }

    /** DTSTART as a date (all day) or a time: UTC with Z, otherwise the phone's local time. */
    private static void start(Event e, String head, String v) {
        try {
            int y = Integer.parseInt(v.substring(0, 4)), m = Integer.parseInt(v.substring(4, 6)),
                    d = Integer.parseInt(v.substring(6, 8));
            if (head.contains("VALUE=DATE") || v.length() == 8) {
                e.allDay = true;
            } else {
                int h = Integer.parseInt(v.substring(9, 11)), min = Integer.parseInt(v.substring(11, 13));
                Calendar cal = Calendar.getInstance(v.endsWith("Z") ? TimeZone.getTimeZone("UTC") : TimeZone.getDefault());
                cal.clear();
                cal.set(y, m - 1, d, h, min, 0);
                Calendar local = Calendar.getInstance();
                local.setTimeInMillis(cal.getTimeInMillis());
                y = local.get(Calendar.YEAR);
                m = local.get(Calendar.MONTH) + 1;
                d = local.get(Calendar.DAY_OF_MONTH);
                e.allDay = false;
                e.minute = local.get(Calendar.HOUR_OF_DAY) * 60 + local.get(Calendar.MINUTE);
            }
            e.y = y;
            e.m = m;
            e.d = d;
        } catch (RuntimeException ignored) {
            // an odd date: the event is skipped (y stays 0)
        }
    }

    /** Only the plain FREQ is kept; finer rules (every other week, the 2nd Tuesday) become the plain repeat. */
    private static int repeat(String rule) {
        for (String part : rule.split(";")) {
            if (!part.startsWith("FREQ=")) continue;
            switch (part.substring(5)) {
                case "DAILY": return Event.DAILY;
                case "WEEKLY": return Event.WEEKLY;
                case "MONTHLY": return Event.MONTHLY;
                case "YEARLY": return Event.YEARLY;
                default: return Event.NONE;
            }
        }
        return Event.NONE;
    }

    /** "-PT15M" → 15, "-P1D" → 1440, rounded to the reminder choices the app offers. */
    private static int triggerMinutes(String v) {
        int minutes = 0;
        java.util.regex.Matcher m = java.util.regex.Pattern.compile("(\\d+)([WDHM])").matcher(v);
        while (m.find()) {
            int n = Integer.parseInt(m.group(1));
            switch (m.group(2)) {
                case "W": minutes += n * 7 * 1440; break;
                case "D": minutes += n * 1440; break;
                case "H": minutes += n * 60; break;
                default: minutes += n; break;
            }
        }
        int best = 0;
        for (int r : Event.REMINDS) if (r >= 0 && Math.abs(r - minutes) < Math.abs(best - minutes)) best = r;
        return best;
    }

    private static String unescape(String s) {
        return s.replace("\\n", "\n").replace("\\N", "\n").replace("\\,", ",").replace("\\;", ";").replace("\\\\", "\\");
    }

    private static String escape(String s) {
        return s.replace("\\", "\\\\").replace(";", "\\;").replace(",", "\\,").replace("\n", "\\n");
    }

    /**
     * Writes every event to LichViet.ics in the phone's Download folder. Lunar repeats have no iCalendar form, so
     * those become one event per occurrence for the next ten years. Returns the file.
     */
    static File export(Context c) throws IOException {
        File dir = new File(Environment.getExternalStorageDirectory(), "Download");
        if (!dir.isDirectory() && !dir.mkdirs()) dir = Environment.getExternalStorageDirectory();
        File out = new File(dir, "LichViet.ics");
        Writer w = new OutputStreamWriter(new FileOutputStream(out), "UTF-8");
        try {
            w.write("BEGIN:VCALENDAR\r\nVERSION:2.0\r\nPRODID:-//Lich Viet//BlackBerry 10//VI\r\n");
            int today = Reminders.todayJd();
            for (Event e : Store.all(c)) {
                if (e.lunar && e.repeat != Event.NONE) {
                    int n = 0;
                    for (int jd = today; jd < today + 3653 && n < 200; jd++) {
                        if (!Days.occurs(e, jd)) continue;
                        write(w, e, jd, "encorelich-" + e.id + "-" + jd, Event.NONE);
                        n++;
                    }
                } else {
                    write(w, e, e.startJd(), "encorelich-" + e.id, e.repeat);
                }
            }
            w.write("END:VCALENDAR\r\n");
        } finally {
            w.close();
        }
        return out;
    }

    private static void write(Writer w, Event e, int jd, String uid, int repeat) throws IOException {
        int[] s = Lunar.date(jd);
        String date = String.format(Locale.US, "%04d%02d%02d", s[2], s[1], s[0]);
        w.write("BEGIN:VEVENT\r\nUID:" + uid + "\r\nSUMMARY:" + escape(e.title) + "\r\n");
        if (!e.note.isEmpty()) w.write("DESCRIPTION:" + escape(e.note) + "\r\n");
        if (e.allDay) {
            w.write("DTSTART;VALUE=DATE:" + date + "\r\n");
        } else {
            w.write(String.format(Locale.US, "DTSTART:%sT%02d%02d00\r\n", date, e.minute / 60, e.minute % 60));
        }
        String[] freq = {null, "DAILY", "WEEKLY", "MONTHLY", "YEARLY"};
        if (repeat != Event.NONE) w.write("RRULE:FREQ=" + freq[repeat] + "\r\n");
        if (e.remind >= 0) {
            w.write("BEGIN:VALARM\r\nACTION:DISPLAY\r\nDESCRIPTION:" + escape(e.title) + "\r\nTRIGGER:-PT" + e.remind
                    + "M\r\nEND:VALARM\r\n");
        }
        w.write("END:VEVENT\r\n");
    }
}
