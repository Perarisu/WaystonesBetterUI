package io.github.perarisu.waystonesbetterui.client;

record OreScroll(int left, int top, int bottom, int total, int visible, int first) {
    static final int WIDTH = 6;

    int thumbHeight() {
        int height = Math.max(0, bottom - top);
        if (total <= visible) return height;
        return Math.min(height, Math.max(12, (int) ((long) height * visible / total)));
    }

    private int travel() {
        return bottom - top - thumbHeight();
    }

    boolean enabled() {
        return visible > 0 && total > visible && travel() > 0;
    }

    int thumbTop() {
        if (!enabled()) return top;
        return top + (int) Math.round((double) travel() * first / (total - visible));
    }

    boolean contains(double mouseX, double mouseY) {
        return enabled() && mouseX >= left && mouseX < left + WIDTH && mouseY >= top && mouseY < bottom;
    }

    Drag grab(double mouseY) {
        double relative = mouseY - thumbTop();
        double anchor = relative >= 0 && relative < thumbHeight()
                ? mouseY - (double) travel() * first / (total - visible)
                : top + thumbHeight() / 2.0;
        return new Drag(anchor, travel(), total - visible);
    }

    record Drag(double anchor, int travel, int maximum) {
        int offset(double mouseY) {
            double fraction = Math.min(1, Math.max(0, (mouseY - anchor) / travel));
            return (int) Math.round(fraction * maximum);
        }
    }
}
