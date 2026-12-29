package externalrenderer;

/**
 * Plugin switches, read from SageTV's properties file. All default to on; set one to
 * false only to troubleshoot.
 */
final class Settings {
  private Settings() {}

  /** Add the renderer to the playback graph explicitly instead of relying on its DirectShow merit. */
  static boolean addFilter() { return sage.Sage.getBoolean("externalrenderer/add_filter", true); }

  /**
   * Friendly name (as registered in DirectShow's filter list) or CLSID in braces of the video
   * renderer to use. Defaults to madVR.
   */
  static String filterName() {
    String n = sage.Sage.get("externalrenderer/filter_name", "madVR");
    return (n == null || n.trim().isEmpty()) ? "madVR" : n.trim();
  }

  /**
   * Window class of the renderer's embedded window, used by the mouse fix. The default, "auto",
   * finds the window from the one under the pointer; set a class name only if that fails.
   */
  static String windowClass() {
    String c = sage.Sage.get("externalrenderer/window_class", "auto");
    return (c == null || c.trim().isEmpty()) ? "auto" : c.trim();
  }

  /** Pump Windows messages on SageTV's UI thread so the renderer's window keeps responding. */
  static boolean messagePump() { return sage.Sage.getBoolean("externalrenderer/message_pump", true); }

  /** Correct the coordinates of mouse presses forwarded by madVR (and possibly other renderers). */
  static boolean mouseFix() { return sage.Sage.getBoolean("externalrenderer/mouse_fix", true); }
}
