package externalrenderer;

import java.awt.Rectangle;

/**
 * SageTV's generic DirectShow player (used for video files that are not MPEG-2 streams, such as
 * AVI) with an external video renderer such as madVR or FrankyRenderer.
 *
 * Enable it per file type in the SageTV client properties file, for example:
 * <pre>media_player_plugin_class/avi=externalrenderer.ExternalRendererMediaPlayer</pre>
 */
public class ExternalRendererMediaPlayer extends sage.DShowMediaPlayer {
  static {
    try {
      Pump.start();
      MouseFix.install();
    } catch (Throwable t) {
      Log.error("JNA is missing or failed to load; the renderer may freeze SageTV's UI", t);
    }
  }

  private final ResizeGate resizeGate = new ResizeGate();

  @Override
  protected void setFilters() throws sage.PlaybackException {
    // Build the graph with the renderer setting at Default, so SageTV leaves the choice of
    // renderer open, then restore whatever the user configured for other file types.
    String previousRenderer = RendererSwitch.toDefault();
    try {
      super.setFilters();
    } finally {
      RendererSwitch.restore(previousRenderer);
    }
    resizeGate.reset();
    if (Settings.addFilter()) {
      String filter = Settings.filterName();
      Log.info("adding video renderer filter: " + filter);
      try {
        setVideoRendererFilter0(pHandle, filter, null);
      } catch (sage.PlaybackException e) {
        Log.error("could not add video renderer filter '" + filter + "'", e);
        throw e;
      }
    }
    // With the Default renderer SageTV assumes the video needs no sizing and never resizes
    // its window. An external renderer's window does need it.
    nullVideoDim = false;
  }

  @Override
  public void setVideoRectangles(final Rectangle src, final Rectangle dest, final boolean hideCursor) {
    resizeGate.submit(src + " " + dest + " " + hideCursor, new Runnable() {
      @Override
      public void run() {
        if (pHandle != 0) ExternalRendererMediaPlayer.super.setVideoRectangles(src, dest, hideCursor);
      }
    });
  }
}
