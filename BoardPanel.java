package crosswire;

import javax.swing.*;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.*;

/** Draws the grid, animated X/O marks, hover preview and the winning line. */
final class BoardPanel extends JPanel {
    private static final double MARK_MS = 240, WIN_MS = 380;

    private final GameSession gs;
    private final long[] placedAt = new long[9];
    private long winStart = 0;
    private int hover = -1;
    private final Timer anim;

    BoardPanel(GameSession gs) {
        this.gs = gs;
        setOpaque(false);
        setPreferredSize(new Dimension(380, 380));
        anim = new Timer(16, e -> {
            repaint();
            if (!animating()) ((Timer) e.getSource()).stop();
        });
        MouseAdapter ma = new MouseAdapter() {
            @Override public void mouseMoved(MouseEvent e) { setHover(cellAt(e.getPoint())); }
            @Override public void mouseExited(MouseEvent e) { setHover(-1); }
            @Override public void mouseClicked(MouseEvent e) {
                int c = cellAt(e.getPoint());
                if (c >= 0) gs.playLocal(c);
            }
        };
        addMouseListener(ma);
        addMouseMotionListener(ma);
    }

    /** Called whenever the session changes. */
    void sync() {
        long now = System.currentTimeMillis();
        for (int i = 0; i < 9; i++) {
            boolean filled = gs.board.get(i) != Board.EMPTY;
            if (filled && placedAt[i] == 0) placedAt[i] = now;
            if (!filled) placedAt[i] = 0;
        }
        if (gs.winLine != null) { if (winStart == 0) winStart = now; } else winStart = 0;
        updateCursor();
        anim.start();
        repaint();
    }

    private boolean animating() {
        long now = System.currentTimeMillis();
        for (long t : placedAt) if (t != 0 && now - t < MARK_MS) return true;
        return winStart != 0 && now - winStart < WIN_MS + 50;
    }

    private void setHover(int c) {
        if (c != hover) { hover = c; updateCursor(); repaint(); }
    }

    private boolean playable(int c) {
        return c >= 0 && gs.myTurn() && !gs.pending && gs.board.isFree(c);
    }

    private void updateCursor() {
        setCursor(Cursor.getPredefinedCursor(playable(hover) ? Cursor.HAND_CURSOR : Cursor.DEFAULT_CURSOR));
    }

    // ---- geometry --------------------------------------------------------------------------

    private double side() { return Math.min(getWidth(), getHeight()) - 24; }
    private double ox() { return (getWidth() - side()) / 2; }
    private double oy() { return (getHeight() - side()) / 2; }

    private int cellAt(Point p) {
        double s = side(), cell = s / 3;
        double x = p.x - ox(), y = p.y - oy();
        if (x < 0 || y < 0 || x >= s || y >= s) return -1;
        return (int) (y / cell) * 3 + (int) (x / cell);
    }

    private Point2D center(int i) {
        double cell = side() / 3;
        return new Point2D.Double(ox() + (i % 3 + 0.5) * cell, oy() + (i / 3 + 0.5) * cell);
    }

    // ---- painting --------------------------------------------------------------------------

    @Override protected void paintComponent(Graphics g0) {
        Graphics2D g = (Graphics2D) g0.create();
        Theme.aa(g);
        double s = side(), cell = s / 3, ox = ox(), oy = oy();

        g.setColor(Theme.PANEL);
        g.fill(new RoundRectangle2D.Double(ox - 10, oy - 10, s + 20, s + 20, 28, 28));

        // grid
        g.setStroke(new BasicStroke(5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.setColor(Theme.GRID);
        for (int k = 1; k <= 2; k++) {
            g.draw(new Line2D.Double(ox + k * cell, oy + 14, ox + k * cell, oy + s - 14));
            g.draw(new Line2D.Double(ox + 14, oy + k * cell, ox + s - 14, oy + k * cell));
        }

        long now = System.currentTimeMillis();
        boolean over = gs.winLine != null;

        // hover preview
        if (playable(hover)) {
            Point2D c = center(hover);
            g.setColor(new Color(Theme.mark(gs.me).getRed(), Theme.mark(gs.me).getGreen(), Theme.mark(gs.me).getBlue(), 45));
            g.fill(new RoundRectangle2D.Double(c.getX() - cell / 2 + 8, c.getY() - cell / 2 + 8, cell - 16, cell - 16, 18, 18));
            drawMark(g, gs.me, c, cell, 1.0, 90);
        }

        for (int i = 0; i < 9; i++) {
            char m = gs.board.get(i);
            if (m == Board.EMPTY) continue;
            double p = Math.min(1.0, (now - placedAt[i]) / MARK_MS);
            p = 1 - Math.pow(1 - p, 3);   // ease-out
            boolean inWin = over && (i == gs.winLine[0] || i == gs.winLine[1] || i == gs.winLine[2]);
            drawMark(g, m, center(i), cell, p, over && !inWin ? 90 : 255);
        }

        if (over && winStart != 0) {
            double p = Math.min(1.0, (now - winStart) / WIN_MS);
            Point2D a = center(gs.winLine[0]), b = center(gs.winLine[2]);
            double dx = b.getX() - a.getX(), dy = b.getY() - a.getY(), len = Math.hypot(dx, dy);
            double ex = dx / len * cell * 0.38, ey = dy / len * cell * 0.38;
            g.setStroke(new BasicStroke(9f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.setColor(new Color(255, 200, 87, 70));
            g.draw(new Line2D.Double(a.getX() - ex, a.getY() - ey,
                    a.getX() - ex + (dx + 2 * ex) * p, a.getY() - ey + (dy + 2 * ey) * p));
            g.setStroke(new BasicStroke(4.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.setColor(Theme.ACCENT);
            g.draw(new Line2D.Double(a.getX() - ex, a.getY() - ey,
                    a.getX() - ex + (dx + 2 * ex) * p, a.getY() - ey + (dy + 2 * ey) * p));
        }
        g.dispose();
    }

    private static void drawMark(Graphics2D g, char m, Point2D c, double cell, double p, int alpha) {
        Color col = Theme.mark(m);
        g.setColor(new Color(col.getRed(), col.getGreen(), col.getBlue(), alpha));
        g.setStroke(new BasicStroke((float) (cell * 0.11), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        double r = cell * 0.26;
        if (m == 'X') {
            double p1 = Math.min(1, p * 2), p2 = Math.max(0, p * 2 - 1);
            g.draw(new Line2D.Double(c.getX() - r, c.getY() - r, c.getX() - r + 2 * r * p1, c.getY() - r + 2 * r * p1));
            if (p2 > 0)
                g.draw(new Line2D.Double(c.getX() + r, c.getY() - r, c.getX() + r - 2 * r * p2, c.getY() - r + 2 * r * p2));
        } else {
            g.draw(new Arc2D.Double(c.getX() - r, c.getY() - r, 2 * r, 2 * r, 90, -360 * p, Arc2D.OPEN));
        }
    }
}
