package externalrenderer;

/**
 * SageTV reads videoframe/video_render_filter each time it builds a playback graph. The
 * madVR player needs the "Default" behavior (SageTV chooses no renderer) while its graph is
 * built, but every other file type should keep using the configured renderer (EVR, VMR9 or
 * Overlay). So the setting is switched to Default only while the graph is built, then put back.
 */
final class RendererSwitch {
  private static final String KEY = "videoframe/video_render_filter";
  private static final String DEFAULT = "Default";

  private RendererSwitch() {}

  /** Switch to Default and return the previous value, to pass to {@link #restore}. */
  static String toDefault() {
    String previous = sage.Sage.get(KEY, null);
    if (!DEFAULT.equals(previous)) sage.Sage.put(KEY, DEFAULT);
    return previous;
  }

  static void restore(String previous) {
    if (previous != null && !DEFAULT.equals(previous)) sage.Sage.put(KEY, previous);
  }
}
