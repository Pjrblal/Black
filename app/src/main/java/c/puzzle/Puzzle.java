package c.puzzle;
import java.util.*;

/** One way of writing a time: hour : minute^power tail */
public class Puzzle {
    public final String hour, minute, power, tail;
    public final int kind; // 0 plain, 1 add, 2 subtract, 3 borrowed hour, 4 power
    Puzzle(int kind, String h, String m, String p, String t) {
        this.kind = kind; hour = h; minute = m; power = p; tail = t;
    }
    static String two(int n) { return (n < 10 ? "0" : "") + n; }
    static String hour(int h24, boolean is24) {
        return two(is24 ? h24 : (h24 % 12 == 0 ? 12 : h24 % 12));
    }
    public static Puzzle make(int h, int m, boolean is24, int lastKind, Random r) {
        String hh = hour(h, is24);
        List<Puzzle> all = new ArrayList<>();
        all.add(new Puzzle(0, hh, two(m), "", ""));
        int[] steps = {5, 10, 15, 20, 30};
        List<Puzzle> add = new ArrayList<>(), sub = new ArrayList<>();
        for (int k : steps) {
            if (m - k >= 0) add.add(new Puzzle(1, hh, two(m - k), "", "+" + k));
            if (m + k <= 95) sub.add(new Puzzle(2, hh, two(m + k), "", "\u2212" + k));
        }
        if (!add.isEmpty()) all.add(add.get(r.nextInt(add.size())));
        if (!sub.isEmpty()) all.add(sub.get(r.nextInt(sub.size())));
        if (m + 60 <= 95) all.add(new Puzzle(3, hour((h + 23) % 24, is24), two(m + 60), "", ""));
        for (int b = 2; b <= 7; b++)
            for (int e = 2, v = b * b; v <= 59; e++, v *= b)
                if (v == m) all.add(new Puzzle(4, hh, "" + b, "" + e, ""));
        if (all.size() > 1) all.removeIf(p -> p.kind == lastKind);
        return all.get(r.nextInt(all.size()));
    }
}