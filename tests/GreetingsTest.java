package com.encorelich;

import java.util.ArrayList;
import java.util.List;

/** Every holiday the app knows has its own greeting; the lunar 1st and 15th get theirs; other days a daily line. */
public final class GreetingsTest {
    public static void main(String[] args) {
        int bad = 0;
        Lunar.Date plain = Lunar.fromJd(Lunar.jd(10, 12, 2026));
        List<String> none = new ArrayList<>();
        String daily = Greetings.forDay(Lunar.jd(10, 12, 2026), none, plain);
        List<String> names = new ArrayList<>();
        for (Days.Holiday h : Days.HOLIDAYS) names.add(h.name);
        names.add("Giao thừa");
        for (String name : names) {
            List<String> one = new ArrayList<>();
            one.add(name);
            String g = Greetings.forDay(Lunar.jd(10, 12, 2026), one, plain);
            if (g.equals(daily)) {
                System.out.println("SAI: không có lời chúc cho " + name);
                bad++;
            }
        }
        int firstJd = Lunar.toJd(1, 11, 2026, false), fullJd = Lunar.toJd(15, 11, 2026, false);
        String first = Greetings.forDay(firstJd, none, Lunar.fromJd(firstJd));
        String full = Greetings.forDay(fullJd, none, Lunar.fromJd(fullJd));
        if (!first.contains("tháng") && !first.contains("Mùng")) { System.out.println("SAI mùng 1: " + first); bad++; }
        if (!full.toLowerCase().contains("rằm")) { System.out.println("SAI rằm: " + full); bad++; }
        System.out.println(bad == 0 ? "ok: " + names.size() + " ngày lễ đều có lời chúc" : bad + " lỗi");
        if (bad > 0) System.exit(1);
    }
}
