package crosswire;

import java.awt.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;

/**
 * The CrossWire logo, drawn entirely with Java2D (no image files needed).
 * An X and an O sit on opposite corners of the grid, joined by a glowing wire:
 * two players, two machines, one connection.
 */
final class Logo {
    private Logo() {}

    static void paint(Graphics2D g0, int size) {
        Graphics2D g = (Graphics2D) g0.create();
        Theme.aa(g);
        double u = size / 256.0;
        g.scale(u, u);

        // rounded tile with a diagonal gradient
        g.setPaint(new GradientPaint(0, 0, new Color(0x1B2B4A), 256, 256, new Color(0x0A5A63)));
        g.fill(new RoundRectangle2D.Double(8, 8, 240, 240, 58, 58));
        g.setStroke(new BasicStroke(3f));
        g.setColor(new Color(255, 255, 255, 45));
        g.draw(new RoundRectangle2D.Double(10, 10, 236, 236, 54, 54));

        // tic-tac-toe grid
        g.setStroke(new BasicStroke(7f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.setColor(new Color(0xB5C7E6));
        g.draw(new Line2D.Double(90, 48, 90, 208));
        g.draw(new Line2D.Double(166, 48, 166, 208));
        g.draw(new Line2D.Double(48, 90, 208, 90));
        g.draw(new Line2D.Double(48, 166, 208, 166));

        // the "wire" linking X to O through the centre node
        g.setStroke(new BasicStroke(5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND,
                10f, new float[]{1f, 11f}, 0f));
        g.setColor(Theme.ACCENT);
        g.draw(new Line2D.Double(88, 88, 168, 168));

        // glowing centre node
        for (int i = 4; i >= 1; i--) {
            g.setColor(new Color(255, 200, 87, 28 * (5 - i)));
            double r = 10 + i * 5;
            g.fill(new Ellipse2D.Double(128 - r, 128 - r, 2 * r, 2 * r));
        }
        g.setColor(Theme.ACCENT);
        g.fill(new Ellipse2D.Double(116, 116, 24, 24));
        g.setColor(new Color(0x0C1424));
        g.fill(new Ellipse2D.Double(124, 124, 8, 8));

        // X (top-left)
        g.setStroke(new BasicStroke(12f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.setPaint(new GradientPaint(48, 48, new Color(0xFF9F6B), 88, 88, Theme.X_COL));
        g.draw(new Line2D.Double(57, 57, 81, 81));
        g.draw(new Line2D.Double(81, 57, 57, 81));

        // O (bottom-right)
        g.setStroke(new BasicStroke(11f));
        g.setPaint(new GradientPaint(170, 170, new Color(0x7DF0EA), 210, 210, Theme.O_COL));
        g.draw(new Ellipse2D.Double(174, 174, 26, 26));

        g.dispose();
    }

    static BufferedImage image(int size) {
        BufferedImage img = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        paint(g, size);
        g.dispose();
        return img;
    }

    static List<Image> icons() {
        List<Image> list = new ArrayList<>();
        for (int s : new int[]{16, 32, 48, 64, 128, 256}) list.add(image(s));
        return list;
    }
}
