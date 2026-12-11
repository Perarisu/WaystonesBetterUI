/* Waystone browser adapted with permission from Duelcraft 3.1.0 by hanzo. See THIRD_PARTY.md. */
package io.github.perarisu.waystonesbetterui.client;

public final class WaystoneEntryGesture<T> {
   public static final long HOLD_MILLIS = 450L;
   private static final double SLOP_SQUARED = 36.0;
   private T id;
   private long started;
   private double startX;
   private double startY;
   private double x;
   private double y;
   private boolean dragging;
   private boolean cancelled;

   public void begin(T id, double x, double y, long now) {
      this.id = id;
      this.startX = this.x = x;
      this.startY = this.y = y;
      this.started = now;
      this.dragging = this.cancelled = false;
   }

   public void update(double x, double y, long now) {
      if (this.id != null) {
         if (!this.cancelled && now - this.started >= 450L) {
            this.dragging = true;
         }

         this.x = x;
         this.y = y;
         if (!this.dragging && (x - this.startX) * (x - this.startX) + (y - this.startY) * (y - this.startY) > 36.0) {
            this.cancelled = true;
         }
      }
   }

   public WaystoneEntryGesture.Release release(boolean inside, long now) {
      this.update(this.x, this.y, now);
      WaystoneEntryGesture.Release result = this.id != null && !this.cancelled && inside
         ? (this.dragging ? WaystoneEntryGesture.Release.DROP : WaystoneEntryGesture.Release.CLICK)
         : WaystoneEntryGesture.Release.NONE;
      this.clear();
      return result;
   }

   public void clear() {
      this.id = null;
      this.dragging = this.cancelled = false;
   }

   public T id() {
      return this.id;
   }

   public boolean active() {
      return this.id != null;
   }

   public boolean dragging() {
      return this.dragging;
   }

   public double x() {
      return this.x;
   }

   public double y() {
      return this.y;
   }

   public float progress(long now) {
      return this.id != null && !this.cancelled ? Math.min(1.0F, (float)Math.max(0L, now - this.started) / 450.0F) : 0.0F;
   }

   public static enum Release {
      NONE,
      CLICK,
      DROP;
   }
}
