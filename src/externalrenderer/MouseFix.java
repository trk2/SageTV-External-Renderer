package externalrenderer;

import java.awt.AWTEvent;
import java.awt.Component;
import java.awt.EventQueue;
import java.awt.Toolkit;
import java.awt.event.MouseEvent;

/**
 * madVR forwards mouse presses to SageTV with shifted coordinates, so clicks on part of
 * the video are discarded as being outside it. This replaces the coordinates of each press
 * on the video canvas with the pointer's real position.
 */
final class MouseFix extends EventQueue {
  /** Allowed difference, in pixels, before a press is considered wrong. */
  private static final int TOLERANCE = 3;
  private static boolean installed;
  /** Number of presses still to be described in the log, to help identify a renderer's window. */
  private static int logBudget = 5;

  private MouseFix() {}

  static synchronized void install() {
    if (installed) return;
    installed = true;
    if (!Settings.mouseFix()) {
      Log.info("mouse fix disabled (externalrenderer/mouse_fix=false)");
      return;
    }
    try {
      Toolkit.getDefaultToolkit().getSystemEventQueue().push(new MouseFix());
    } catch (Throwable t) {
      Log.error("could not install mouse fix", t);
    }
  }

  @Override
  protected void dispatchEvent(AWTEvent event) {
    AWTEvent toDispatch = event;
    try {
      if (event.getID() == MouseEvent.MOUSE_PRESSED
          && event.getSource().getClass().getName().endsWith("VideoCanvas")) {
        toDispatch = corrected((MouseEvent) event);
      }
    } catch (Throwable t) {
      // Never let the fix get in the way of event delivery.
    }
    super.dispatchEvent(toDispatch);
  }

  @SuppressWarnings("deprecation") // MouseEvent has no non-deprecated constructor that takes screen coordinates
  private static MouseEvent corrected(MouseEvent m) {
    Win32.CursorInfo ci = Win32.cursor(Settings.windowClass());
    if (ci == null) return m;
    boolean differs = ci.ok
        && (Math.abs(ci.x - m.getX()) > TOLERANCE || Math.abs(ci.y - m.getY()) > TOLERANCE);
    if (logBudget > 0) {
      logBudget--;
      Log.info("mouse press at " + m.getX() + "," + m.getY()
          + (ci.ok ? " real " + ci.x + "," + ci.y : " (renderer window not found)")
          + (differs ? " -> corrected" : "")
          + "; window under pointer: " + ci.underPointer + " (parent " + ci.underPointerParent + ")");
    }
    if (!differs) return m;
    int dx = ci.x - m.getX();
    int dy = ci.y - m.getY();
    return new MouseEvent((Component) m.getSource(), m.getID(), m.getWhen(), m.getModifiers(),
        ci.x, ci.y, m.getXOnScreen() + dx, m.getYOnScreen() + dy,
        m.getClickCount(), m.isPopupTrigger(), m.getButton());
  }
}
