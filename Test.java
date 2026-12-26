import c.puzzle.Puzzle;
import java.util.Random;
public class Test {
    public static void main(String[] a) {
        Random r = new Random(1);
        int n = 0;
        for (boolean is24 : new boolean[]{true, false})
        for (int t = 0; t < 1440; t++)
        for (int i = 0, last = -1; i < 100; i++, n++) {
            Puzzle p = Puzzle.make(t / 60, t % 60, is24, last, r);
            last = p.kind;
            int shown = Integer.parseInt(p.minute);
            int min = p.power.isEmpty() ? shown : (int) Math.pow(shown, Integer.parseInt(p.power));
            if (!p.tail.isEmpty()) min += Integer.parseInt(p.tail.replace('\u2212', '-').replace("+", ""));
            int span = is24 ? 1440 : 720;
            int got = Math.floorMod(Integer.parseInt(p.hour) % (is24 ? 24 : 12) * 60 + min, span);
            if (got != t % span || shown > 95)
                throw new AssertionError(t + " " + p.hour + ":" + p.minute + p.power + p.tail);
        }
        System.out.println("PASS " + n + " displays");
    }
}