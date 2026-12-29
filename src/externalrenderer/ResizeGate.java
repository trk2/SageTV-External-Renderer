package externalrenderer;

import java.awt.EventQueue;

/**
 * Runs video resizes on the AWT event thread.
 *
 * madVR's window belongs to the event thread, but SageTV also resizes the video from its
 * render thread, holding the player lock. A resize from the render thread waits for the
 * event thread while the event thread waits for the player lock: a deadlock. This hands each
 * resize to the event thread without blocking the caller, and drops requests that repeat or
 * have been superseded.
 */
final class ResizeGate {
  private Runnable pending;
  private boolean scheduled;
  private String last;

  private final Runnable runner = new Runnable() {
    @Override
    public void run() {
      Runnable job;
      synchronized (ResizeGate.this) {
        job = pending;
        pending = null;
        scheduled = false;
      }
      if (job != null) {
        try {
          job.run();
        } catch (Throwable t) {
          Log.error("video resize", t);
        }
      }
    }
  };

  /** Forget the last request, so the next one is always applied (new graph). */
  synchronized void reset() {
    last = null;
    pending = null;
  }

  /** Apply {@code job} on the event thread unless {@code key} matches the previous request. */
  void submit(String key, Runnable job) {
    boolean runNow = false;
    synchronized (this) {
      if (key.equals(last)) return;
      last = key;
      pending = job;
      if (EventQueue.isDispatchThread()) {
        runNow = true;
      } else if (!scheduled) {
        scheduled = true;
        EventQueue.invokeLater(runner);
      }
    }
    if (runNow) runner.run();
  }
}
