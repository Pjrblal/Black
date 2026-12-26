package c.puzzle;
import java.util.*;

/** Puzzle representations of the current minute. */
public class Puzzle {
    public final String hour, minute, power, tail;
    public final int kind; // 0 plain, 1 addition, 2 subtraction, 3 multiplication, 4 power
    Puzzle(int kind, String h, String m, String p, String t) {
        this.kind = kind; hour = h; minute = m; power = p; tail = t;
    }
    static String two(int n) { return (n < 10 ? "0" : "") + n; }
    static String hour(int h24, boolean is24) {
        return two(is24 ? h24 : (h24 % 12 == 0 ? 12 : h24 % 12));
    }
    public static Puzzle make(int h, int m, boolean is24, int lastKind, Random r) {
        return make(h, m, is24, lastKind, r, -1);
    }

    /** Builds a representation; desiredKind keeps the same math style while the time advances. */
    public static Puzzle make(int h, int m, boolean is24, int lastKind, Random r, int desiredKind) {
        String hh = hour(h, is24);
        List<Puzzle> all = new ArrayList<>();
        all.add(new Puzzle(0, hh, two(m), "", ""));
        // Addition: (minute - k) + k
        int[] steps = {1, 2, 3, 5, 10, 15, 20, 30};
        for (int k : steps) {
            if (m - k >= 0) all.add(new Puzzle(1, hh, String.valueOf(m - k), "", "+" + k));
        }
        if (m == 0) all.add(new Puzzle(1, hh, "0", "", "+0"));
        // Subtraction: (minute + k) - k
        for (int k : steps) {
            if (m + k <= 59) all.add(new Puzzle(2, hh, String.valueOf(m + k), "", "\u2212" + k));
        }
        if (m == 59) all.add(new Puzzle(2, hh, "59", "", "\u22120"));
        // Multiplication: use a non-trivial factor pair when available; otherwise use 1 x minute.
        int a = 1, b = m;
        for (int f = 2; f <= Math.sqrt(Math.max(1, m)); f++) {
            if (m > 1 && m % f == 0) { a = f; b = m / f; break; }
        }
        all.add(new Puzzle(3, hh, (m == 0 ? "0\u00d71" : a + "\u00d7" + b), "", ""));
        // Power representation for every minute: base^exponent, plus remainder when needed.
        int base = 2, exponent = 1, best = 1;
        for (int candidateBase = 2; candidateBase <= 7; candidateBase++) {
            int value = candidateBase;
            int exp = 1;
            while (value <= Math.max(1, m)) {
                if (value <= m && value > best) {
                    best = value; base = candidateBase; exponent = exp;
                }
                if (value > 59 / candidateBase) break;
                value *= candidateBase;
                exp++;
            }
        }
        if (m <= 1) {
            all.add(new Puzzle(4, hh, String.valueOf(m), "", ""));
        } else {
            String remainder = m - best == 0 ? "" : "+" + (m - best);
            all.add(new Puzzle(4, hh, String.valueOf(base), String.valueOf(exponent), remainder));
        }
        // Keep the selected family between minute ticks, or avoid repeating it on a cycle.
        if (desiredKind >= 0) {
            all.removeIf(p -> p.kind != desiredKind);
        } else if (all.size() > 1) {
            all.removeIf(p -> p.kind == lastKind);
        }
        return all.get(r.nextInt(all.size()));
    }
}