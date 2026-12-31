package c.puzzle;
import java.util.*;

/** Puzzle representations of the current minute. */
public class Puzzle {
    public final String hour, minute, power, tail;
    public final int kind; // 0 plain, 1 addition, 2 subtraction, 3 multiplication, 4 powers, 5 division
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

    /** Builds a mathematically equivalent display for the current minute. */
    public static Puzzle make(int h, int m, boolean is24, int lastKind, Random r, int desiredKind) {
        String hh = hour(h, is24);
        List<Puzzle> all = new ArrayList<>();
        all.add(new Puzzle(0, hh, two(m), "", ""));

        // Addition: the large minute number may exceed 59, but tail subtracts the offset.
        int[] offsets = {1, 2, 3, 5, 10, 15, 20, 30, 60, 65, 70, 75, 80};
        for (int k : offsets) {
            if (m + k <= 120) all.add(new Puzzle(1, hh, String.valueOf(m + k), "", "\u2212" + k));
        }
        // Also allow a small visible number with a positive offset when it remains non-negative.
        for (int k : new int[]{1,2,3,5,10,15,20,30}) {
            if (m >= k) all.add(new Puzzle(1, hh, String.valueOf(m - k), "", "+" + k));
        }

        // Subtraction style: show a larger number and subtract down to the real minute.
        for (int k : new int[]{1,2,3,5,10,15,20,30,60}) {
            if (m + k <= 120) all.add(new Puzzle(2, hh, String.valueOf(m + k), "", "\u2212" + k));
        }

        // Explicitly include the requested oversized clock numbers whenever they can
        // be reduced to the real minute with a simple subtraction.
        for (int target : new int[]{70, 75, 90}) {
            if (target > m) {
                all.add(new Puzzle(2, hh, String.valueOf(target), "", "\\u2212" + (target - m)));
            }
        }

        // Multiplication form (kept as a visible factor pair).
        int a = 1, b = m;
        for (int f = 2; f <= Math.sqrt(Math.max(1, m)); f++) {
            if (m > 1 && m % f == 0) { a = f; b = m / f; break; }
        }
        all.add(new Puzzle(3, hh, (m == 0 ? "0\u00d71" : a + "\u00d7" + b), "", ""));

        // Power form: base^exponent + remainder = actual minute.
        int base = 2, exponent = 1, best = 1;
        for (int candidateBase = 2; candidateBase <= 7; candidateBase++) {
            int value = candidateBase, exp = 1;
            while (value <= Math.max(1, m)) {
                if (value <= m && value > best) { best = value; base = candidateBase; exponent = exp; }
                if (value > 59 / candidateBase) break;
                value *= candidateBase; exp++;
            }
        }
        if (m <= 1) all.add(new Puzzle(4, hh, String.valueOf(m), "", ""));
        else all.add(new Puzzle(4, hh, String.valueOf(base), String.valueOf(exponent),
                m - best == 0 ? "" : "+" + (m - best)));

        // Simple division: numerator ÷ divisor equals the current minute.
        int[] divisors = {2, 3, 4, 5, 6, 7, 8, 9, 10};
        for (int d : divisors) {
            if (m > 0 && m * d <= 120) {
                all.add(new Puzzle(5, hh, String.valueOf(m * d), "", "\u00f7" + d));
            }
        }
        if (m == 0) all.add(new Puzzle(5, hh, "0", "", "\u00f71"));

        if (desiredKind >= 0) {
            all.removeIf(p -> p.kind != desiredKind);
        } else if (all.size() > 1) {
            all.removeIf(p -> p.kind == lastKind);
        }
        return all.get(r.nextInt(all.size()));
    }
}