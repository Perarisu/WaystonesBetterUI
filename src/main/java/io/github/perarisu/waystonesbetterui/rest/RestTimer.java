package io.github.perarisu.waystonesbetterui.rest;

/** Tracks continuous rest in server ticks without banking time spent away or in combat. */
final class RestTimer {
    private long lastDamage = -1;
    private long intervalStart = -1;

    void hurt(long now) {
        lastDamage = now;
        interrupt();
    }

    void interrupt() {
        intervalStart = -1;
    }

    boolean recoveringFromHit(long now, int damageDelay) {
        return lastDamage >= 0 && now - lastDamage < damageDelay;
    }

    boolean ready(long now, int interval) {
        if (intervalStart < 0 || now < intervalStart) {
            intervalStart = now;
        }
        if (now - intervalStart < interval) {
            return false;
        }
        intervalStart = now;
        return true;
    }
}
