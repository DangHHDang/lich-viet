package com.encorelich;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONException;

import java.util.ArrayList;
import java.util.List;

/** The user's events and settings, kept in preferences: an app on BB10 cannot use the phone's own calendar. */
final class Store {
    private static final String PREFS = "store", EVENTS = "events", NEXT_ID = "next_id";
    static final String K_HOLIDAYS = "holidays", K_MONDAY = "week_monday", K_BRIEF = "morning_brief";
    static final String K_LIGHT = "look_light", K_ACCENT = "look_accent", K_DAY_VIEW = "view_day";
    private static List<Event> cache;

    private Store() { }

    static SharedPreferences prefs(Context c) {
        return c.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    static boolean holidays(Context c) {
        return prefs(c).getBoolean(K_HOLIDAYS, true);
    }

    /** The note about today in the Hub each morning; on unless turned off. */
    static boolean brief(Context c) {
        return prefs(c).getBoolean(K_BRIEF, true);
    }

    /** Light look instead of the dark one. */
    static boolean light(Context c) {
        return prefs(c).getBoolean(K_LIGHT, false);
    }

    /** Index into Ui.ACCENTS. */
    static int accent(Context c) {
        return prefs(c).getInt(K_ACCENT, 0);
    }

    /** The calendar opens on the day page (true) or the month grid. */
    static boolean dayView(Context c) {
        return prefs(c).getBoolean(K_DAY_VIEW, true);
    }

    static void setDayView(Context c, boolean day) {
        prefs(c).edit().putBoolean(K_DAY_VIEW, day).apply();
    }

    static boolean mondayFirst(Context c) {
        return prefs(c).getBoolean(K_MONDAY, true);
    }

    static synchronized List<Event> all(Context c) {
        if (cache == null) {
            cache = new ArrayList<>();
            try {
                JSONArray a = new JSONArray(prefs(c).getString(EVENTS, "[]"));
                for (int i = 0; i < a.length(); i++) cache.add(Event.from(a.getJSONObject(i)));
            } catch (JSONException ignored) {
                // a damaged list starts empty rather than crash the app
            }
        }
        return new ArrayList<>(cache);
    }

    static Event get(Context c, long id) {
        for (Event e : all(c)) if (e.id == id) return e.copy();
        return null;
    }

    /** Adds the event (giving it an id) or replaces the one with the same id. */
    static synchronized void put(Context c, Event e) {
        all(c);
        if (e.id == 0) {
            long next = prefs(c).getLong(NEXT_ID, 1);
            e.id = next;
            prefs(c).edit().putLong(NEXT_ID, next + 1).apply();
        }
        boolean found = false;
        for (int i = 0; i < cache.size(); i++) {
            if (cache.get(i).id == e.id) {
                cache.set(i, e.copy());
                found = true;
            }
        }
        if (!found) cache.add(e.copy());
        save(c);
    }

    static synchronized void remove(Context c, long id) {
        all(c);
        for (int i = cache.size() - 1; i >= 0; i--) if (cache.get(i).id == id) cache.remove(i);
        save(c);
    }

    /** Every event replaced by these (restoring a backup); new ids continue after the highest. */
    static synchronized void replaceAll(Context c, List<Event> events) {
        cache = new ArrayList<>();
        long max = 0;
        for (Event e : events) {
            cache.add(e.copy());
            max = Math.max(max, e.id);
        }
        prefs(c).edit().putLong(NEXT_ID, Math.max(prefs(c).getLong(NEXT_ID, 1), max + 1)).apply();
        save(c);
    }

    static boolean hasUid(Context c, String uid) {
        if (uid == null || uid.isEmpty()) return false;
        for (Event e : all(c)) if (uid.equals(e.uid)) return true;
        return false;
    }

    private static void save(Context c) {
        JSONArray a = new JSONArray();
        try {
            for (Event e : cache) a.put(e.json());
        } catch (JSONException ignored) {
            return;
        }
        prefs(c).edit().putString(EVENTS, a.toString()).commit();
        // Every change is copied to the Download folder, so the events survive an uninstall or a new phone.
        Backup.soon(c);
    }
}
