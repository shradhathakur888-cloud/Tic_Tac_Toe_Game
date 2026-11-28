package crosswire;

import javax.swing.*;
import java.awt.*;

/** Panel with a rounded, filled background and an optional highlighted border. */
class RoundPanel extends JPanel {
    private final Color fill;
    private final int arc;
    private Color border;

    RoundPanel(Color fill, int arc) {
        this.fill = fill;
        this.arc = arc;
        setOpaque(false);
    }

    void setBorderColor(Color c) { this.border = c; repaint(); }

    @Override protected void paintComponent(Graphics g0) {
        Graphics2D g = (Graphics2D) g0.create();
        Theme.aa(g);
        g.setColor(fill);
        g.fillRoundRect(0, 0, getWidth(), getHeight(), arc, arc);
        if (border != null) {
            g.setColor(border);
            g.setStroke(new BasicStroke(2f));
            g.drawRoundRect(1, 1, getWidth() - 3, getHeight() - 3, arc, arc);
        }
        g.dispose();
        super.paintComponent(g0);
    }
}
