package com.encorelich;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Environment;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStreamWriter;
import java.io.Writer;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * A copy of the events and settings in the Download folder, written after every change, so they survive an
 * uninstall or a new phone: install again, then Khôi phục in the settings. The dev app writes its own file, so it
 * never overwrites the users' app's copy. The first copy written after an install keeps an older one it finds
 * (from before the reinstall) as "-cu", in case events were added before restoring.
 */
final class Backup {
    private static final int FORMAT = 1;
    private static final String OWNED = "backup_owned", AT = "backup_at", COUNT = "backup_count";

    /** One backup file found on the phone. */
    static final class Found {
        final File file;
        final int events;
        final long saved;

        Found(File file, int events, long saved) {
            this.file = file;
            this.events = events;
            this.saved = saved;
        }
    }

    private Backup() { }

    private static String base(Context c) {
        return Ui.dev(c) ? "LichVietDev-saoluu" : "LichViet-saoluu";
    }

    static File folder() {
        File dir = new File(Environment.getExternalStorageDirectory(), "Download");
        return dir.isDirectory() || dir.mkdirs() ? dir : Environment.getExternalStorageDirectory();
    }

    /** "Download/LichViet-saoluu.json", for the settings' explanation. */
    static String place(Context c) {
        return "Download/" + base(c) + ".json";
    }

    /** When the last copy was written (0: never on this install), and how many events it holds. */
    static long lastAt(Context c) {
        return Store.prefs(c).getLong(AT, 0);
    }

    static int lastCount(Context c) {
        return Store.prefs(c).getInt(COUNT, 0);
    }

    private static boolean pending;

    /**
     * Writes a copy in the background shortly after a change of the events. Changes that come together (an .ics
     * import adds many) make one copy, written after the last of them.
     */
    static void soon(Context c) {
        synchronized (Backup.class) {
            if (pending) return;
            pending = true;
        }
        final Context app = c.getApplicationContext();
        new Thread(() -> {
            try {
                Thread.sleep(1500);
            } catch (InterruptedException ignored) {
                // write now
            }
            synchronized (Backup.class) {
                pending = false;
            }
            try {
                write(app);
            } catch (IOException | JSONException ignored) {
                // no storage now (the phone may be connected as USB storage): the next change tries again
            }
        }, "backup").start();
    }

    /** Writes the copy now and returns the file. */
    static synchronized File write(Context c) throws IOException, JSONException {
        File dir = folder();
        File out = new File(dir, base(c) + ".json");
        SharedPreferences p = Store.prefs(c);
        if (!p.getBoolean(OWNED, false) && out.isFile()) {
            // A copy this install did not write: keep it, it may hold events not restored yet.
            File kept = new File(dir, base(c) + "-cu.json");
            if (!kept.exists() || kept.delete()) out.renameTo(kept);
        }
        List<Event> events = Store.all(c);
        JSONArray list = new JSONArray();
        for (Event e : events) list.put(e.json());
        JSONObject settings = new JSONObject()
                .put(Store.K_HOLIDAYS, Store.holidays(c)).put(Store.K_MONDAY, Store.mondayFirst(c))
                .put(Store.K_BRIEF, Store.brief(c)).put(Store.K_LIGHT, Store.light(c))
                .put(Store.K_ACCENT, Store.accent(c)).put(Store.K_DAY_VIEW, Store.dayView(c));
        long now = System.currentTimeMillis();
        JSONObject root = new JSONObject().put("app", c.getString(R.string.app_name)).put("format", FORMAT)
                .put("saved", now).put("events", list).put("settings", settings);
        // Written aside and then moved over the old copy, so a copy is never left half written.
        File tmp = new File(dir, base(c) + ".tmp");
        Writer w = new OutputStreamWriter(new FileOutputStream(tmp), "UTF-8");
        try {
            w.write(root.toString(1));
        } finally {
            w.close();
        }
        if (out.exists() && !out.delete()) throw new IOException("không ghi đè được " + out.getName());
        if (!tmp.renameTo(out)) throw new IOException("không đổi tên được " + tmp.getName());
        p.edit().putBoolean(OWNED, true).putLong(AT, now).putInt(COUNT, events.size()).apply();
        return out;
    }

    /** Backup files of either app found in the usual folders, newest first; unreadable ones left out. */
    static List<Found> find() {
        List<Found> out = new ArrayList<>();
        for (File f : Ics.find(name -> name.startsWith("lichviet") && name.contains("saoluu") && name.endsWith(".json"))) {
            try {
                JSONObject root = read(f);
                out.add(new Found(f, root.getJSONArray("events").length(), root.optLong("saved", f.lastModified())));
            } catch (IOException | JSONException ignored) {
                // not a backup of this app
            }
        }
        return out;
    }

    /** Replaces every event (and the settings) with the copy's. Returns the number of events restored. */
    static int restore(Context c, File f) throws IOException, JSONException {
        JSONObject root = read(f);
        JSONArray list = root.getJSONArray("events");
        List<Event> events = new ArrayList<>();
        for (int i = 0; i < list.length(); i++) events.add(Event.from(list.getJSONObject(i)));
        JSONObject s = root.optJSONObject("settings");
        if (s != null) {
            SharedPreferences.Editor e = Store.prefs(c).edit();
            for (String key : new String[] {Store.K_HOLIDAYS, Store.K_MONDAY, Store.K_BRIEF, Store.K_LIGHT,
                    Store.K_DAY_VIEW}) {
                if (s.has(key)) e.putBoolean(key, s.getBoolean(key));
            }
            if (s.has(Store.K_ACCENT)) e.putInt(Store.K_ACCENT, s.getInt(Store.K_ACCENT));
            e.apply();
        }
        Store.replaceAll(c, events);
        Reminders.schedule(c);
        return events.size();
    }

    private static JSONObject read(File f) throws IOException, JSONException {
        InputStream in = new FileInputStream(f);
        try {
            byte[] data = new byte[(int) Math.min(f.length(), 8 * 1024 * 1024)];
            int n = 0;
            while (n < data.length) {
                int r = in.read(data, n, data.length - n);
                if (r < 0) break;
                n += r;
            }
            return new JSONObject(new String(data, 0, n, "UTF-8"));
        } finally {
            in.close();
        }
    }

    /** "12/12/2026 23:40" */
    static String when(long millis) {
        java.util.Calendar cal = java.util.Calendar.getInstance();
        cal.setTimeInMillis(millis);
        return String.format(Locale.US, "%d/%d/%d %02d:%02d", cal.get(java.util.Calendar.DAY_OF_MONTH),
                cal.get(java.util.Calendar.MONTH) + 1, cal.get(java.util.Calendar.YEAR),
                cal.get(java.util.Calendar.HOUR_OF_DAY), cal.get(java.util.Calendar.MINUTE));
    }
}
