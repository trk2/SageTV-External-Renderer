package externalrenderer;

import java.awt.EventQueue;

/**
 * madVR creates its window on SageTV's AWT event thread, and that thread never processes
 * Windows messages on its own. Without a pump, madVR's window stops responding and
 * SageTV's UI can lock up. This asks the event thread to dispatch pending messages every
 * few milliseconds.
 */
final class Pump {
  private static final long INTERVAL_MS = 10;
  private static boolean started;
  private static volatile boolean failed;

  private Pump() {}

  static synchronized void start() {
    if (started) return;
    started = true;
    if (!Settings.messagePump()) {
      Log.info("message pump disabled (externalrenderer/message_pump=false)");
      return;
    }
    Win32.available(); // fail here, once, if JNA is missing
    final Runnable job = new Runnable() {
      @Override
      public void run() {
        if (failed) return;
        try {
          Win32.pumpMessages();
        } catch (Throwable t) {
          failed = true; // report once and stop pumping
          Log.error("message pump", t);
        }
      }
    };
    Thread timer = new Thread("external-renderer-message-pump") {
      @Override
      public void run() {
        while (!failed) {
          try {
            Thread.sleep(INTERVAL_MS);
          } catch (InterruptedException e) {
            return;
          }
          EventQueue.invokeLater(job);
        }
      }
    };
    timer.setDaemon(true);
    timer.start();
  }
}
