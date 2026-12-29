package externalrenderer;

import com.sun.jna.Native;
import com.sun.jna.Pointer;
import com.sun.jna.Structure;
import com.sun.jna.WString;
import com.sun.jna.win32.StdCallLibrary;
import java.util.Arrays;
import java.util.List;

/** The few Win32 calls the plugin needs, bound with JNA (64-bit Windows). */
final class Win32 {
  private Win32() {}

  public static class MSG extends Structure {
    public Pointer hwnd;
    public int message;
    public Pointer wParam;
    public Pointer lParam;
    public int time;
    public int ptX;
    public int ptY;

    @Override
    protected List<String> getFieldOrder() {
      return Arrays.asList("hwnd", "message", "wParam", "lParam", "time", "ptX", "ptY");
    }
  }

  public static class POINT extends Structure {
    public int x;
    public int y;

    @Override
    protected List<String> getFieldOrder() {
      return Arrays.asList("x", "y");
    }

    public static class ByValue extends POINT implements Structure.ByValue {}
  }

  public interface EnumProc extends StdCallLibrary.StdCallCallback {
    boolean callback(Pointer hwnd, Pointer lParam);
  }

  public interface User32 extends StdCallLibrary {
    Pointer FindWindowW(WString className, WString title);
    boolean EnumChildWindows(Pointer parent, EnumProc proc, Pointer lParam);
    int GetClassNameW(Pointer hwnd, char[] buf, int max);
    Pointer GetParent(Pointer hwnd);
    Pointer WindowFromPoint(POINT.ByValue point);
    boolean GetCursorPos(POINT p);
    boolean ScreenToClient(Pointer hwnd, POINT p);
    boolean PeekMessageW(MSG msg, Pointer hwnd, int min, int max, int remove);
    boolean TranslateMessage(MSG msg);
    Pointer DispatchMessageW(MSG msg);
  }

  private static final User32 USER32 = Native.load("user32", User32.class);
  private static final int PM_REMOVE = 1;

  /** Forces the class (and so JNA and user32) to load; throws if JNA is unavailable. */
  static boolean available() {
    return USER32 != null;
  }

  // Written and read only inside synchronized methods.
  private static Pointer found;
  private static String wantedClass;
  private static final EnumProc FIND_WINDOW = new EnumProc() {
    @Override
    public boolean callback(Pointer hwnd, Pointer lParam) {
      if (wantedClass.equals(className(hwnd))) {
        found = hwnd;
        return false; // stop enumerating
      }
      return true;
    }
  };

  private static String className(Pointer hwnd) {
    if (hwnd == null) return null;
    char[] buf = new char[128];
    int n = USER32.GetClassNameW(hwnd, buf, buf.length);
    return n > 0 ? new String(buf, 0, n) : null;
  }

  /** Where the pointer is, relative to the window that hosts the renderer's window. */
  static final class CursorInfo {
    /** True if x and y are valid (the renderer's window was found). */
    boolean ok;
    int x;
    int y;
    /** Class names of the window under the pointer and of its parent, for diagnosis. */
    String underPointer;
    String underPointerParent;
  }

  /**
   * Finds the renderer's embedded window and returns the pointer position in its parent's
   * client area. {@code windowClass} is the renderer's window class, or "auto" to use whichever
   * non-AWT window is under the pointer.
   */
  static synchronized CursorInfo cursor(String windowClass) {
    POINT p = new POINT();
    if (!USER32.GetCursorPos(p)) return null;
    CursorInfo info = new CursorInfo();

    POINT.ByValue at = new POINT.ByValue();
    at.x = p.x;
    at.y = p.y;
    Pointer under = USER32.WindowFromPoint(at);
    info.underPointer = className(under);
    if (under != null) info.underPointerParent = className(USER32.GetParent(under));

    Pointer renderer;
    if ("auto".equalsIgnoreCase(windowClass)) {
      // AWT's own windows (the frame, the video canvas) are not the renderer.
      renderer = (info.underPointer == null || info.underPointer.startsWith("SunAwt")) ? null : under;
    } else {
      Pointer frame = USER32.FindWindowW(new WString("SunAwtFrame"), null);
      if (frame == null) return info;
      found = null;
      wantedClass = windowClass;
      USER32.EnumChildWindows(frame, FIND_WINDOW, null);
      renderer = found;
    }
    if (renderer == null) return info;
    Pointer parent = USER32.GetParent(renderer);
    if (parent == null) return info;
    if (!USER32.ScreenToClient(parent, p)) return info;
    info.ok = true;
    info.x = p.x;
    info.y = p.y;
    return info;
  }

  /** Dispatch the Windows messages waiting for the calling thread. Returns how many. */
  static int pumpMessages() {
    MSG msg = new MSG();
    int n = 0;
    while (n < 100 && USER32.PeekMessageW(msg, null, 0, 0, PM_REMOVE)) {
      USER32.TranslateMessage(msg);
      USER32.DispatchMessageW(msg);
      n++;
    }
    return n;
  }
}
