package com.ghora.zikrbar;

import java.util.ArrayList;
import java.util.List;

/**
 * Fits the dhikr above the floating button: never wider than the button, on two or three lines when it is long,
 * and in smaller letters only when three lines are not enough. (No Android classes here, so it can be tested anywhere.)
 */
final class LabelFit {

    /** Line height and the room above and below the lines, as parts of the text size. */
    static final float PITCH = 1.55f, PAD_V = 0.5f;

    interface Measure {
        /** Width of the text at this size. */
        float width(String s, float size);
    }

    final List<String> lines;
    final float size, width;

    private LabelFit(List<String> lines, float size, float width) {
        this.lines = lines;
        this.size = size;
        this.width = width;
    }

    static float height(int lines, float size) {
        return size * (lines * PITCH + PAD_V);
    }

    static LabelFit fit(String text, float maxW, float maxH, float big, Measure m) {
        String[] words = text.trim().split("\\s+");
        float small = big * 0.4f, step = big / 30f;
        for (float s = big; s >= small; s -= step) {
            List<String> l = wrap(words, s, maxW, m);
            if (l == null || height(l.size(), s) > maxH) continue;
            if (l.size() > 3 && s > big * 0.74f) continue; // rather a little smaller than a fourth line
            return new LabelFit(balance(words, l, s, maxW, m), s, 0).measured(m);
        }
        // far too long even for the smallest letters: show the beginning
        int n = Math.max(1, (int) ((maxH / small - PAD_V) / PITCH));
        List<String> l = new ArrayList<>();
        StringBuilder b = new StringBuilder();
        for (String w : words) {
            String next = b.length() == 0 ? w : b + " " + w;
            boolean last = l.size() == n - 1;
            if (b.length() > 0 && m.width(last ? next + " …" : next, small) > maxW) {
                if (last) {
                    l.add(b + " …");
                    b.setLength(0);
                    break;
                }
                l.add(b.toString());
                b.setLength(0);
                b.append(w);
            } else {
                b.setLength(0);
                b.append(next);
            }
        }
        if (b.length() > 0) l.add(b.toString());
        return new LabelFit(l, small, 0).measured(m);
    }

    private LabelFit measured(Measure m) {
        float w = 0;
        for (String s : lines) w = Math.max(w, m.width(s, size));
        return new LabelFit(lines, size, w);
    }

    /** Fills line after line; null when one word alone is wider than the button. */
    private static List<String> wrap(String[] words, float s, float maxW, Measure m) {
        List<String> out = new ArrayList<>();
        String line = "";
        for (String w : words) {
            if (m.width(w, s) > maxW) return null;
            String next = line.isEmpty() ? w : line + " " + w;
            if (m.width(next, s) <= maxW) {
                line = next;
            } else {
                out.add(line);
                line = w;
            }
        }
        out.add(line);
        return out;
    }

    /** The same number of lines, but about equally long. */
    private static List<String> balance(String[] words, List<String> first, float s, float maxW, Measure m) {
        List<String> best = first;
        float lo = 0, hi = maxW;
        for (int i = 0; i < 9 && first.size() > 1; i++) {
            float mid = (lo + hi) / 2;
            List<String> l = wrap(words, s, mid, m);
            if (l != null && l.size() <= first.size()) {
                best = l;
                hi = mid;
            } else {
                lo = mid;
            }
        }
        return best;
    }
}
