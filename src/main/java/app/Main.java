package app;

import javax.swing.SwingUtilities;

/** Application entry point. */
public final class Main {
  private Main() {
  }

  /** Starts the Swing application. */
  public static void main(String[] args) {
    SwingUtilities.invokeLater(() -> new AppBuilder().build());
  }
}
