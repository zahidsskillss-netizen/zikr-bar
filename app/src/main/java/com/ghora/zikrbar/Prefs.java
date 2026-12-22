package com.ghora.zikrbar;

import android.content.Context;
import android.content.SharedPreferences;

import java.util.ArrayList;
import java.util.List;

/** Stores the dhikr list, status bar settings and floating tasbih settings. */
public final class Prefs {

    static final String DEFAULT_LIST =
            "اللَّهُمَّ صَلِّ وَسَلِّمْ وَبَارِكْ عَلَى نَبِيِّنَا مُحَمَّد\n"
            + "فَاذْكُرُونِي أَذْكُرْكُمْ\n"
            + "سُبْحَانَ اللَّهِ\n"
            + "الْحَمْدُ لِلَّهِ\n"
            + "لَا إِلَهَ إِلَّا اللَّهُ\n"
            + "اللَّهُ أَكْبَرُ\n"
            + "سُبْحَانَ اللَّهِ وَبِحَمْدِهِ، سُبْحَانَ اللَّهِ الْعَظِيمِ\n"
            + "لَا حَوْلَ وَلَا قُوَّةَ إِلَّا بِاللَّهِ\n"
            + "أَسْتَغْفِرُ اللَّهَ وَأَتُوبُ إِلَيْهِ\n"
            + "لَا إِلَهَ إِلَّا اللَّهُ وَحْدَهُ لَا شَرِيكَ لَهُ، لَهُ الْمُلْكُ وَلَهُ الْحَمْدُ وَهُوَ عَلَى كُلِّ شَيْءٍ قَدِيرٌ\n"
            + "لَا إِلَهَ إِلَّا أَنْتَ سُبْحَانَكَ إِنِّي كُنْتُ مِنَ الظَّالِمِينَ\n"
            + "حَسْبِيَ اللَّهُ لَا إِلَهَ إِلَّا هُوَ عَلَيْهِ تَوَكَّلْتُ وَهُوَ رَبُّ الْعَرْشِ الْعَظِيمِ\n"
            + "رَضِيتُ بِاللَّهِ رَبًّا، وَبِالْإِسْلَامِ دِينًا، وَبِمُحَمَّدٍ ﷺ نَبِيًّا\n"
            + "سُبْحَانَ اللَّهِ وَالْحَمْدُ لِلَّهِ وَلَا إِلَهَ إِلَّا اللَّهُ وَاللَّهُ أَكْبَرُ\n"
            + "رَبَّنَا آتِنَا فِي الدُّنْيَا حَسَنَةً وَفِي الْآخِرَةِ حَسَنَةً وَقِنَا عَذَابَ النَّارِ"
            + "\n" + String.join("\n", new String[] {
                "اللَّهُمَّ أَنْتَ السَّلَامُ، وَمِنْكَ السَّلَامُ، تَبَارَكْتَ يَا ذَا الْجَلَالِ وَالْإِكْرَامِ",
                "اللَّهُمَّ أَعِنِّي عَلَى ذِكْرِكَ وَشُكْرِكَ وَحُسْنِ عِبَادَتِكَ",
                "سُبْحَانَ الْمَلِكِ الْقُدُّوسِ",
                "رَبِّ الْمَلَائِكَةِ وَالرُّوحِ",
                "اللَّهُمَّ إِنِّي أَسْأَلُكَ عِلْمًا نَافِعًا، وَرِزْقًا طَيِّبًا، وَعَمَلًا مُتَقَبَّلًا",
                "اللَّهُمَّ إِنِّي أَعُوذُ بِكَ مِنَ الْجُبْنِ، وَأَعُوذُ بِكَ مِنَ الْبُخْلِ، وَأَعُوذُ بِكَ مِنْ فِتْنَةِ الدُّنْيَا وَعَذَابِ الْقَبْرِ",
                "لَا إِلَهَ إِلَّا اللَّهُ وَحْدَهُ لَا شَرِيكَ لَهُ، لَهُ الْمُلْكُ وَلَهُ الْحَمْدُ، يُحْيِي وَيُمِيتُ، وَهُوَ عَلَى كُلِّ شَيْءٍ قَدِيرٌ",
                "سُبْحَانَ اللَّهِ وَبِحَمْدِهِ عَدَدَ خَلْقِهِ، وَرِضَا نَفْسِهِ، وَزِنَةَ عَرْشِهِ، وَمِدَادَ كَلِمَاتِهِ"
            });

    /** Short adhkar added later (from the post-prayer book); existing users get them once, at the end of their list. */
    static final String[] LIST_V2 = {
            "اللَّهُمَّ أَنْتَ السَّلَامُ، وَمِنْكَ السَّلَامُ، تَبَارَكْتَ يَا ذَا الْجَلَالِ وَالْإِكْرَامِ",
            "اللَّهُمَّ أَعِنِّي عَلَى ذِكْرِكَ وَشُكْرِكَ وَحُسْنِ عِبَادَتِكَ",
            "سُبْحَانَ الْمَلِكِ الْقُدُّوسِ",
            "رَبِّ الْمَلَائِكَةِ وَالرُّوحِ",
            "اللَّهُمَّ إِنِّي أَسْأَلُكَ عِلْمًا نَافِعًا، وَرِزْقًا طَيِّبًا، وَعَمَلًا مُتَقَبَّلًا",
            "اللَّهُمَّ إِنِّي أَعُوذُ بِكَ مِنَ الْجُبْنِ، وَأَعُوذُ بِكَ مِنَ الْبُخْلِ، وَأَعُوذُ بِكَ مِنْ فِتْنَةِ الدُّنْيَا وَعَذَابِ الْقَبْرِ",
            "لَا إِلَهَ إِلَّا اللَّهُ وَحْدَهُ لَا شَرِيكَ لَهُ، لَهُ الْمُلْكُ وَلَهُ الْحَمْدُ، يُحْيِي وَيُمِيتُ، وَهُوَ عَلَى كُلِّ شَيْءٍ قَدِيرٌ",
            "سُبْحَانَ اللَّهِ وَبِحَمْدِهِ عَدَدَ خَلْقِهِ، وَرِضَا نَفْسِهِ، وَزِنَةَ عَرْشِهِ، وَمِدَادَ كَلِمَاتِهِ"
    };

    static final int[] INTERVALS = {1, 5, 15, 30, 60};
    static final int[] TARGETS = {33, 99, 100, 1000, 0};

    private Prefs() {}

    static SharedPreferences sp(Context c) {
        return c.getSharedPreferences("zikr", Context.MODE_PRIVATE);
    }

    // ---- dhikr list ----
    static String rawList(Context c) {
        SharedPreferences p = sp(c);
        String raw = p.getString("list", null);
        if (raw == null) return DEFAULT_LIST;
        if (p.getInt("listVer", 1) < 2) {
            // one time: add the new short adhkar to the user's own list (those not there yet)
            StringBuilder b = new StringBuilder(raw);
            for (String x : LIST_V2) if (!raw.contains(x)) b.append('\n').append(x);
            raw = b.toString();
            p.edit().putString("list", raw).putInt("listVer", 2).apply();
        }
        return raw;
    }

    static void saveList(Context c, String raw) {
        keepOldCount(c);
        sp(c).edit().putString("list", raw).putInt("listVer", 2).putInt("index", 0).putInt("tIndex", 0).apply();
    }

    /** Saves the rows from the list editor (order kept; the current positions stay where they are). */
    static void setList(Context c, List<String> rows) {
        keepOldCount(c);
        StringBuilder b = new StringBuilder();
        for (String r : rows) {
            String t = r.replace('\n', ' ').trim();
            if (t.isEmpty()) continue;
            if (b.length() > 0) b.append('\n');
            b.append(t);
        }
        sp(c).edit().putString("list", b.toString()).putInt("listVer", 2).apply();
    }

    static List<String> list(Context c) {
        List<String> out = new ArrayList<>();
        for (String line : rawList(c).split("\n")) {
            String t = line.trim();
            if (!t.isEmpty()) out.add(t);
        }
        if (out.isEmpty()) out.add("سُبْحَانَ اللَّهِ");
        return out;
    }

    // ---- status bar dhikr ----
    static String current(Context c) {
        List<String> l = list(c);
        return l.get(Math.floorMod(sp(c).getInt("index", 0), l.size()));
    }

    static void next(Context c) {
        int size = list(c).size();
        sp(c).edit().putInt("index", (sp(c).getInt("index", 0) + 1) % size).apply();
    }

    static int intervalMinutes(Context c) {
        return sp(c).getInt("interval", 5);
    }

    static void setIntervalMinutes(Context c, int m) {
        sp(c).edit().putInt("interval", m).apply();
    }

    static long intervalMs(Context c) {
        return intervalMinutes(c) * 60_000L;
    }

    static boolean running(Context c) {
        return sp(c).getBoolean("running", false);
    }

    static void setRunning(Context c, boolean r) {
        sp(c).edit().putBoolean("running", r).apply();
        PopupAlarm.schedule(c);
    }

    /** Remembers when something last happened (shown on the "keep it working" page). */
    /** Keeps the last few events (time + text) for the diagnostics page. */
    static synchronized void log(Context c, String msg) {
        try {
            String t = new java.text.SimpleDateFormat("HH:mm:ss", java.util.Locale.US).format(new java.util.Date());
            String old = sp(c).getString("dgLog", "");
            String[] ls = old.isEmpty() ? new String[0] : old.split("\n");
            StringBuilder b = new StringBuilder();
            int from = Math.max(0, ls.length - 17);
            for (int i = from; i < ls.length; i++) b.append(ls[i]).append('\n');
            b.append(t).append(' ').append(msg);
            sp(c).edit().putString("dgLog", b.toString()).apply();
        } catch (RuntimeException ignored) {
        }
    }

    /**
     * The alarm beats every minute while the bar is on. If the last beat is much older, the phone stopped the app
     * in between (memory cleaner, Phone Master, swiping from recents): remember when, for the "keep it working" page.
     */
    static void noteGap(Context c) {
        if (!running(c)) return;
        long last = sp(c).getLong("dgAlarm", 0);
        long now = System.currentTimeMillis();
        long limit = (popupOn(c) ? 4 : 12) * 60_000L;
        if (last > 0 && now - last > limit && now - last < 3 * 86_400_000L) {
            sp(c).edit().putLong("dgKillAt", last).putLong("dgKillBack", now).apply();
            log(c, "STOPPED by phone for " + ((now - last) / 60_000L) + " min");
        }
    }

    static void stamp(Context c, String key) {
        sp(c).edit().putLong(key, System.currentTimeMillis()).apply();
    }

    // ---- floating tasbih ----
    static boolean overlay(Context c) {
        return sp(c).getBoolean("overlay", false);
    }

    static void setOverlay(Context c, boolean on) {
        sp(c).edit().putBoolean("overlay", on).apply();
    }

    static int tasbihStyle(Context c) {
        return TasbihView.valid(sp(c).getInt("tStyle", 6));
    }

    static void setTasbihStyle(Context c, int s) {
        sp(c).edit().putInt("tStyle", s).apply();
    }

    static int tasbihIndex(Context c) {
        return Math.floorMod(sp(c).getInt("tIndex", 2), list(c).size());
    }

    static void setTasbihIndex(Context c, int i) {
        keepOldCount(c);
        sp(c).edit().putInt("tIndex", i).apply();
    }

    static String tasbihText(Context c) {
        return list(c).get(tasbihIndex(c));
    }

    static int target(Context c) {
        return sp(c).getInt("tTarget", 33);
    }

    static void setTarget(Context c, int t) {
        sp(c).edit().putInt("tTarget", t).apply();
    }

    /** The count of the chosen dhikr. Every dhikr keeps its own count until it is reset by a long press. */
    static int count(Context c) {
        keepOldCount(c);
        return sp(c).getInt(countKey(c), 0);
    }

    static void setCount(Context c, int n) {
        keepOldCount(c);
        sp(c).edit().putInt(countKey(c), n).apply();
    }

    private static String countKey(Context c) {
        return "n_" + Integer.toHexString(tasbihText(c).hashCode());
    }

    /** Older versions had one count for all adhkar: it goes to the dhikr that is chosen now. */
    private static void keepOldCount(Context c) {
        SharedPreferences p = sp(c);
        if (!p.contains("tCount")) return;
        p.edit().putInt(countKey(c), p.getInt("tCount", 0)).remove("tCount").apply();
    }

    static int posX(Context c) {
        return sp(c).getInt("ox", 40);
    }

    static int posY(Context c) {
        return sp(c).getInt("oy", 400);
    }

    static void setPos(Context c, int x, int y) {
        sp(c).edit().putInt("ox", x).putInt("oy", y).apply();
    }

    /** Size of the floating tasbih, 0.5 – 2.0. */
    static final float DEFAULT_SCALE = 0.5f, MIN_SCALE = 0.3f, MAX_SCALE = 2f;

    static float scale(Context c) {
        return sp(c).getFloat("tScale", DEFAULT_SCALE);
    }

    static void setScale(Context c, float s) {
        sp(c).edit().putFloat("tScale", s).apply();
    }

    /** 0 = shown, 1 = hidden on the left edge, 2 = hidden on the right edge. */
    static int mini(Context c) {
        return sp(c).getInt("mini", 0);
    }

    static int miniY(Context c) {
        return sp(c).getInt("miniY", 500);
    }

    static void setMini(Context c, int side, int y) {
        sp(c).edit().putInt("mini", side).putInt("miniY", y).apply();
    }

    // ---- reminder ----
    static final int[] REMINDER_HOURS = {0, 1, 2, 3};
    static final int[] REMINDER_MINUTES = {0, 15, 30, 45, 60, 120, 180};

    static int reminderMinutes(Context c) {
        int m = sp(c).getInt("remM", -1);
        return m >= 0 ? m : reminderHours(c) * 60;
    }

    static void setReminderMinutes(Context c, int m) {
        sp(c).edit().putInt("remM", m).apply();
    }

    static int reminderHours(Context c) {
        return sp(c).getInt("remH", 2);
    }

    static void setReminderHours(Context c, int h) {
        sp(c).edit().putInt("remH", h).apply();
    }

    static long lastZikr(Context c) {
        return sp(c).getLong("lastZikr", 0);
    }

    static void setLastZikr(Context c, long t) {
        sp(c).edit().putLong("lastZikr", t).apply();
    }

    static long lastReminder(Context c) {
        return sp(c).getLong("lastRem", 0);
    }

    static void setLastReminder(Context c, long t) {
        sp(c).edit().putLong("lastRem", t).apply();
    }

    static boolean popupOwn(Context c) { return sp(c).getBoolean("pOwn", true); }
    static void setPopupOwn(Context c, boolean on) { sp(c).edit().putBoolean("pOwn", on).apply(); }
    static boolean popupAdhkar(Context c) { return sp(c).getBoolean("pAdhkar", true); }
    static void setPopupAdhkar(Context c, boolean on) { sp(c).edit().putBoolean("pAdhkar", on).apply(); }

    /** A dhikr for the periodic popup: the person's own list and/or the morning (6-15) or evening (15-21) adhkar. */
    static String periodicText(Context c) {
        java.util.ArrayList<String> all = new java.util.ArrayList<>();
        if (popupOwn(c)) all.addAll(list(c));
        if (popupAdhkar(c)) {
            int h = java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY);
            for (AdhkarData.Item it : AdhkarData.allItems(c, h < 15 ? AdhkarData.MORNING : AdhkarData.EVENING)) {
                if (it.text != null && it.text.length() > 0 && it.text.length() <= 90) all.add(it.text);
            }
        }
        if (all.isEmpty()) all.addAll(list(c));
        return all.get(new java.util.Random().nextInt(all.size()));
    }

    // ---- periodic animated popup (every few minutes, over any app) ----
    /** Also show each popup as a small heads-up notification (phones such as Infinix/Tecno often hide overlays from other apps). */
    static boolean headsUp(Context c) {
        String m = (android.os.Build.MANUFACTURER + " " + android.os.Build.BRAND).toLowerCase(java.util.Locale.ROOT);
        boolean oem = m.contains("infinix") || m.contains("tecno") || m.contains("itel") || m.contains("transsion");
        return sp(c).getBoolean("headsUp", oem);
    }
    static void setHeadsUp(Context c, boolean on) { sp(c).edit().putBoolean("headsUp", on).apply(); }
    static boolean popupOn(Context c) { return sp(c).getBoolean("pOn", false); }
    static void setPopupOn(Context c, boolean on) { sp(c).edit().putBoolean("pOn", on).apply(); PopupAlarm.schedule(c); }
    static int popupStyle(Context c) { return Math.max(0, Math.min(PeriodicStyles.COUNT - 1, sp(c).getInt("pStyle", PeriodicStyles.COUNT - 1))); }
    static void setPopupStyle(Context c, int s) { sp(c).edit().putInt("pStyle", s).apply(); }
    static float popupScale(Context c) { return Math.max(0.5f, Math.min(1.8f, sp(c).getFloat("pScale", 0.75f))); }
    static void setPopupScale(Context c, float v) { sp(c).edit().putFloat("pScale", v).apply(); }
    /** seconds between the periodic popups (older versions stored minutes in "pEvery") */
    static int popupEvery(Context c) {
        if (sp(c).contains("pEverySec")) return sp(c).getInt("pEverySec", 300);
        return sp(c).contains("pEvery") ? sp(c).getInt("pEvery", 5) * 60 : 300;
    }
    static void setPopupEvery(Context c, int sec) { sp(c).edit().putInt("pEverySec", sec).putLong("pLast", 0).apply(); PopupAlarm.schedule(c); }

    // ---- dhikr popup when the phone is unlocked ----
    static boolean unlockPopup(Context c) {
        return sp(c).getBoolean("unlock", true);
    }

    static void setUnlockPopup(Context c, boolean on) {
        sp(c).edit().putBoolean("unlock", on).apply();
    }

    static int unlockStyle(Context c) {
        android.content.SharedPreferences p = sp(c);
        int s;
        if (p.contains("uStyle2")) {
            s = p.getInt("uStyle2", UnlockStyles.ORB0);
        } else if (p.contains("uStyle")) {
            int o = p.getInt("uStyle", UnlockStyles.LAYERS); // older numbering: 7 meant "change each time"
            s = o == 7 ? UnlockStyles.ROTATE : o;
        } else {
            s = UnlockStyles.ORB0; // new installs: the dua-in-a-circle design
        }
        return s < 0 || s > UnlockStyles.ROTATE ? UnlockStyles.ORB0 : s;
    }

    static void setUnlockStyle(Context c, int s) {
        sp(c).edit().putInt("uStyle2", s).apply();
    }

    /** Size of the unlock popup: 0 small, 1 normal, 2 large. */
    static int unlockSize(Context c) {
        return Math.max(0, Math.min(2, sp(c).getInt("uSize", 1)));
    }

    static void setUnlockSize(Context c, int v) {
        sp(c).edit().putInt("uSize", v).apply();
    }

    static float unlockSizeMul(Context c) {
        int v = unlockSize(c);
        return v == 0 ? 0.55f : v == 2 ? 1f : 0.78f;
    }

    /** The design to use now; "change every time" goes through all designs in turn. */
    static int unlockStyleNow(Context c) {
        int s = unlockStyle(c);
        if (s != UnlockStyles.ROTATE) return s;
        int n = sp(c).getInt("uRot", 0);
        sp(c).edit().putInt("uRot", n + 1).apply();
        return Math.floorMod(n, UnlockStyles.REAL);
    }

    /** Next dhikr for the unlock popup (rotates through the list). */
    static String nextUnlockText(Context c) {
        List<String> l = list(c);
        int i = Math.floorMod(sp(c).getInt("uIndex", 0), l.size());
        sp(c).edit().putInt("uIndex", (i + 1) % l.size()).apply();
        return l.get(i);
    }

    // ---- language: 0 ps, 1 fa, 2 en, 3 ur, 4 ar ----
    static int lang(Context c) {
        return sp(c).getInt("lang", 0);
    }

    static void setLang(Context c, int l) {
        sp(c).edit().putInt("lang", l).apply();
    }

    // ---- edge button: a long bar on the screen edge, tap = one dhikr
    static boolean edgeBar(Context c) {
        return false; // the edge button was removed
    }

    static void setEdgeBar(Context c, boolean on) {
        sp(c).edit().putBoolean("edgeBar", on).apply();
    }

    static boolean edgeRight(Context c) {
        return sp(c).getBoolean("edgeRight", false);
    }

    static void setEdgeRight(Context c, boolean on) {
        sp(c).edit().putBoolean("edgeRight", on).apply();
    }

    /** Vertical position in pixels; -1 = not chosen yet. */
    static int edgeY(Context c) {
        return sp(c).getInt("edgeY", -1);
    }

    static void setEdgeY(Context c, int y) {
        sp(c).edit().putInt("edgeY", y).apply();
    }

    // ---- side-view roller tasbih: "krrr" sound and vibration while rolling
    static boolean rollSound(Context c) {
        return sp(c).getBoolean("rollSnd", true);
    }

    static void setRollSound(Context c, boolean on) {
        sp(c).edit().putBoolean("rollSnd", on).apply();
    }

    static boolean rollVib(Context c) {
        return sp(c).getBoolean("rollVib", true);
    }

    static void setRollVib(Context c, boolean on) {
        sp(c).edit().putBoolean("rollVib", on).apply();
    }

    // ---- counting dhikr with the eyes (0 = blink) or the mouth (1 = lips moving)
    static int faceMode(Context c) {
        return sp(c).getInt("faceMode", 0);
    }

    static void setFaceMode(Context c, int m) {
        sp(c).edit().putInt("faceMode", m).apply();
    }

    static boolean faceSound(Context c) {
        return sp(c).getBoolean("faceSnd", true);
    }

    static void setFaceSound(Context c, boolean on) {
        sp(c).edit().putBoolean("faceSnd", on).apply();
    }

    /** Remembers that the eyes/lips counter is running (the service sets and clears it). */
    static boolean faceOn(Context c) {
        return sp(c).getBoolean("faceOn", false);
    }

    static void setFaceOn(Context c, boolean on) {
        sp(c).edit().putBoolean("faceOn", on).apply();
    }
}
