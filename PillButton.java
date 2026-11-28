package crosswire;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;

/** Flat rounded button used across the app (filled or outlined "ghost" style). */
final class PillButton extends JButton {
    private final Color base;
    private final boolean ghost;
    private boolean hover;

    PillButton(String text, Color base, boolean ghost) {
        super(text);
        this.base = base;
        this.ghost = ghost;
        setContentAreaFilled(false);
        setFocusPainted(false);
        setBorderPainted(false);
        setOpaque(false);
        setFont(Theme.font(Font.BOLD, 14));
        setForeground(ghost ? base : Theme.BG);
        setBorder(new EmptyBorder(10, 22, 10, 22));
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        addMouseListener(new MouseAdapter() {
            @Override public void mouseEntered(MouseEvent e) { hover = true; repaint(); }
            @Override public void mouseExited(MouseEvent e) { hover = false; repaint(); }
        });
    }

    @Override protected void paintComponent(Graphics g0) {
        Graphics2D g = (Graphics2D) g0.create();
        Theme.aa(g);
        int w = getWidth(), h = getHeight();
        boolean on = isEnabled();
        if (ghost) {
            g.setColor(on ? (hover ? new Color(base.getRed(), base.getGreen(), base.getBlue(), 40) : new Color(0, 0, 0, 0))
                          : new Color(0, 0, 0, 0));
            g.fillRoundRect(0, 0, w - 1, h - 1, h, h);
            g.setColor(on ? base : Theme.GRID);
            g.setStroke(new BasicStroke(1.8f));
            g.drawRoundRect(1, 1, w - 3, h - 3, h, h);
        } else {
            g.setColor(on ? (hover ? base.brighter() : base) : Theme.GRID);
            g.fillRoundRect(0, 0, w, h, h, h);
        }
        g.dispose();
        setForeground(ghost ? (on ? base : Theme.GRID) : (on ? Theme.BG : Theme.MUTED));
        super.paintComponent(g0);
    }
}
