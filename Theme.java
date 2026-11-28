package crosswire;

import java.awt.*;

/** Central colour palette and rendering helpers so the whole app looks consistent. */
final class Theme {
    static final Color BG      = new Color(0x0C1424);
    static final Color PANEL   = new Color(0x15233B);
    static final Color PANEL2  = new Color(0x1D2F4E);
    static final Color GRID    = new Color(0x34496E);
    static final Color X_COL   = new Color(0xFF7A59);
    static final Color O_COL   = new Color(0x3DD6D0);
    static final Color ACCENT  = new Color(0xFFC857);
    static final Color TEXT    = new Color(0xE9EFFA);
    static final Color MUTED   = new Color(0x8DA2C6);
    static final Color DANGER  = new Color(0xFF6B6B);

    private Theme() {}

    static Font font(int style, int size) {
        return new Font("Segoe UI", style, size);
    }

    static void aa(Graphics2D g) {
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
    }

    static Color mark(char m) {
        return m == 'X' ? X_COL : O_COL;
    }
}
