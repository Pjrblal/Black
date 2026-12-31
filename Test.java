import c.puzzle.Puzzle;
import java.util.Random;

/** Exhaustive checks for the displayed clock arithmetic. */
public class Test {
    private static int evaluate(Puzzle p) {
        int shown;
        switch (p.kind) {
            case 0:
                return Integer.parseInt(p.minute);
            case 1:
            case 2:
                int amount = Integer.parseInt(p.tail.substring(1));
                return p.tail.startsWith("+")
                        ? Integer.parseInt(p.minute) + amount
                        : Integer.parseInt(p.minute) - amount;
            case 3:
                String[] factors = p.minute.split("×");
                return Integer.parseInt(factors[0]) * Integer.parseInt(factors[1]);
            case 4:
                shown = p.power.isEmpty() ? Integer.parseInt(p.minute)
                        : (int) Math.pow(Integer.parseInt(p.minute), Integer.parseInt(p.power));
                if (!p.tail.isEmpty()) shown += Integer.parseInt(p.tail.substring(1));
                return shown;
            case 5:
                return Integer.parseInt(p.minute) / Integer.parseInt(p.tail.substring(1));
            default:
                throw new AssertionError("Unknown kind " + p.kind);
        }
    }

    public static void main(String[] args) {
        Random r = new Random(1);
        int n = 0;
        for (boolean is24 : new boolean[]{true, false}) {
            for (int t = 0; t < 1440; t++) {
                int h = t / 60, m = t % 60;
                int last = -1;
                for (int i = 0; i < 100; i++, n++) {
                    Puzzle p = Puzzle.make(h, m, is24, last, r);
                    int value = evaluate(p);
                    int expected = m;
                    if (value != expected)
                        throw new AssertionError("Wrong arithmetic at " + h + ":" + m +
                                " kind=" + p.kind + " expression=" + p.minute + p.power + p.tail +
                                " value=" + value);
                    if (Integer.parseInt(p.hour) != (is24 ? h : (h % 12 == 0 ? 12 : h % 12)))
                        throw new AssertionError("Wrong hour formatting");
                    if (p.kind == last)
                        throw new AssertionError("Puzzle kind repeated unexpectedly");
                    last = p.kind;
                }
            }
        }
        // Verify that a fixed style can update its displayed expression as the minute changes.
        for (int kind = 0; kind <= 5; kind++) {
            for (int m = 0; m < 60; m++) {
                Puzzle p = Puzzle.make(10, m, false, kind, r, kind);
                if (p.kind != kind || evaluate(p) != m)
                    throw new AssertionError("Fixed-style minute update failed: kind=" + kind + ", minute=" + m);
            }
        }
        System.out.println("PASS " + n + " random representations plus fixed-style minute updates");
    }
}