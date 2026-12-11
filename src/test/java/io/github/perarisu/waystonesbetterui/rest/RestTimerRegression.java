package io.github.perarisu.waystonesbetterui.rest;

public final class RestTimerRegression {
    public static void main(String[] args) {
        RestTimer timer = new RestTimer();
        expect(!timer.recoveringFromHit(0, 100), "fresh player can rest");
        for (int tick = 0; tick <= 80; tick++) {
            expect(timer.ready(tick, 40) == (tick == 40 || tick == 80), "pulse at tick " + tick);
            expect(!timer.ready(tick, 40), "overlapping stones cannot give a second pulse");
        }
        timer.interrupt();
        expect(!timer.ready(300, 40) && !timer.ready(339, 40), "time away is discarded");
        expect(timer.ready(340, 40), "full interval after returning");
        timer.hurt(370);
        expect(timer.recoveringFromHit(469, 100), "cooldown lasts 100 ticks");
        timer.hurt(469);
        expect(timer.recoveringFromHit(568, 100) && !timer.recoveringFromHit(569, 100), "new damage resets cooldown");
        expect(!timer.ready(569, 40) && !timer.ready(608, 40) && timer.ready(609, 40), "recovery follows cooldown plus one interval");
        timer.hurt(610);
        expect(!timer.recoveringFromHit(610, 0), "zero damage delay");
        expect(!timer.ready(610, 1) && timer.ready(611, 1), "minimum interval");
        System.out.println("RestTimerRegression passed");
    }

    private static void expect(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
