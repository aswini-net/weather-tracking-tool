package ui;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.RoundRectangle2D;
import javax.swing.JPanel;

public class WeatherIconPanel extends JPanel {
    private int weatherCode = 0;
    private boolean darkMode = false;

    public WeatherIconPanel() {
        setOpaque(false);
        setPreferredSize(new Dimension(74, 74));
        setMinimumSize(new Dimension(74, 74));
    }

    public void setWeatherCode(int weatherCode) {
        this.weatherCode = weatherCode;
        repaint();
    }

    public void setDarkMode(boolean darkMode) {
        this.darkMode = darkMode;
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        int w = getWidth();
        int h = getHeight();
        int size = Math.min(w, h) - 6;
        int x0 = (w - size) / 2;
        int y0 = (h - size) / 2;

        Color bg;
        if (darkMode) {
            bg = switch (weatherCode) {
                case 0, 1 -> new Color(69, 53, 24);
                case 2, 3, 45, 48 -> new Color(41, 52, 71);
                case 95, 96, 99 -> new Color(56, 40, 86);
                default -> new Color(29, 54, 89);
            };
        } else {
            bg = switch (weatherCode) {
                case 0, 1 -> new Color(254, 243, 199);
                case 2, 3, 45, 48 -> new Color(226, 232, 240);
                case 95, 96, 99 -> new Color(237, 233, 254);
                default -> new Color(219, 234, 254);
            };
        }

        g2.setColor(bg);
        g2.fill(new Ellipse2D.Double(x0, y0, size, size));

        int cx = w / 2;
        int cy = h / 2;

        Color cloudFill = darkMode ? new Color(203, 213, 225) : new Color(241, 245, 249);
        Color cloudStroke = darkMode ? new Color(100, 116, 139) : new Color(100, 116, 139);

        if (weatherCode == 0 || weatherCode == 1) {
            drawSun(g2, cx, cy, 13);
        } else if (weatherCode == 2) {
            drawSun(g2, cx - 8, cy - 8, 9);
            drawCloud(g2, cx + 3, cy + 4, Color.WHITE, cloudStroke);
        } else if (weatherCode == 3 || weatherCode == 45 || weatherCode == 48) {
            drawCloud(g2, cx, cy + 2, cloudFill, cloudStroke);
        } else if (weatherCode >= 95) {
            drawCloud(g2, cx, cy - 3, new Color(148, 163, 184), new Color(71, 85, 105));
            drawBolt(g2, cx, cy + 6);
        } else {
            drawCloud(g2, cx, cy - 4, cloudFill, cloudStroke);
            drawRain(g2, cx, cy + 10);
        }

        g2.dispose();
    }

    private void drawSun(Graphics2D g2, int cx, int cy, int r) {
        g2.setColor(new Color(245, 158, 11));
        g2.fill(new Ellipse2D.Double(cx - r, cy - r, r * 2, r * 2));
        g2.setStroke(new BasicStroke(2.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        for (int i = 0; i < 8; i++) {
            double ang = Math.toRadians(i * 45);
            double x1 = cx + Math.cos(ang) * (r + 4);
            double y1 = cy + Math.sin(ang) * (r + 4);
            double x2 = cx + Math.cos(ang) * (r + 8);
            double y2 = cy + Math.sin(ang) * (r + 8);
            g2.draw(new Line2D.Double(x1, y1, x2, y2));
        }
    }

    private void drawCloud(Graphics2D g2, int cx, int cy, Color fill, Color stroke) {
        g2.setColor(fill);
        g2.fill(new Ellipse2D.Double(cx - 18, cy - 6, 18, 18));
        g2.fill(new Ellipse2D.Double(cx - 8, cy - 13, 20, 20));
        g2.fill(new Ellipse2D.Double(cx + 4, cy - 4, 16, 16));
        g2.fill(new RoundRectangle2D.Double(cx - 16, cy + 2, 34, 10, 8, 8));

        g2.setColor(stroke);
        g2.setStroke(new BasicStroke(1.3f));
        g2.draw(new RoundRectangle2D.Double(cx - 17, cy + 1, 36, 11, 10, 10));
    }

    private void drawRain(Graphics2D g2, int cx, int cy) {
        g2.setColor(darkMode ? new Color(96, 165, 250) : new Color(37, 99, 235));
        g2.setStroke(new BasicStroke(2.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.draw(new Line2D.Double(cx - 10, cy, cx - 13, cy + 7));
        g2.draw(new Line2D.Double(cx, cy + 1, cx - 3, cy + 8));
        g2.draw(new Line2D.Double(cx + 10, cy, cx + 7, cy + 7));
    }

    private void drawBolt(Graphics2D g2, int cx, int cy) {
        g2.setColor(new Color(245, 158, 11));
        int[] xs = {cx + 2, cx - 5, cx, cx - 4, cx + 6, cx + 1};
        int[] ys = {cy, cy + 8, cy + 8, cy + 16, cy + 6, cy + 6};
        g2.fillPolygon(xs, ys, xs.length);
    }
}
