package externalrenderer;

/** Minimal logging. Output goes to stdout, which SageTV captures in its debug log. */
final class Log {
  private Log() {}

  static void info(String msg) {
    System.out.println("[external-renderer] " + msg);
  }

  static void error(String msg, Throwable t) {
    System.out.println("[external-renderer] ERROR " + msg + ": " + t);
  }
}
