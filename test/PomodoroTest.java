import com.flipfocus.Pomodoro;

public class PomodoroTest {
    static void check(boolean ok, String what) { if (!ok) throw new AssertionError(what); }

    public static void main(String[] args) {
        Pomodoro p = new Pomodoro();
        p.start(0);
        check(p.remaining(60_000) == 24 * 60_000, "countdown");
        p.pause(60_000);
        check(p.remaining(999_999) == 24 * 60_000, "pause holds");
        p.start(100_000);
        check(!p.completeIfDue(p.endAt - 1, 10), "not early");
        check(p.completeIfDue(p.endAt, 10), "due");
        check(!p.completeIfDue(p.endAt, 10), "only once");
        check(p.phase == Pomodoro.SHORT && p.today == 1 && p.streak == 1, "first focus");
        p.skip();
        for (int i = 0; i < 3; i++) {
            p.start(0);
            p.completeIfDue(p.endAt, 11);
            if (i < 2) p.skip();
        }
        check(p.phase == Pomodoro.LONG && p.streak == 2 && p.today == 3, "long break after four");
        p.skip();
        check(p.phase == Pomodoro.FOCUS && p.round == 0, "new set");
        p.skip();
        check(p.round == 0 && p.today == 3, "skip not counted");
        check(p.streakOn(12) == 2 && p.streakOn(13) == 0 && p.todayOn(12) == 0, "expiry");
        System.out.println("All timer tests passed");
    }
}
