package ui;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.util.ArrayList;
import java.util.List;
import javax.swing.JPanel;
import model.DailyForecast;
import service.WeatherService;

public class TemperatureStripPanel extends JPanel {
    private static final Color BAR_START = new Color(56, 189, 248);
    private static final Color BAR_END = new Color(249, 115, 22);

    private List<DailyForecast> forecasts = new ArrayList<>();
    private boolean fahrenheit = false;
    private boolean darkMode = false;

    public TemperatureStripPanel() {
        setBackground(Color.WHITE);
        setPreferredSize(new Dimension(0, 178));
    }

    public void setForecasts(List<DailyForecast> forecasts, boolean fahrenheit) {
        this.forecasts = forecasts == null ? List.of() : forecasts;
        this.fahrenheit = fahrenheit;
        repaint();
    }

    public void setDarkMode(boolean darkMode) {
        this.darkMode = darkMode;
        setBackground(darkMode ? new Color(24, 34, 49) : Color.WHITE);
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        Color trackBg = darkMode ? new Color(45, 59, 82) : new Color(229, 234, 242);
        Color textInk = darkMode ? new Color(226, 232, 240) : new Color(28, 36, 48);
        Color textSub = darkMode ? new Color(148, 163, 184) : new Color(98, 108, 124);
        Color rainBg = darkMode ? new Color(30, 58, 95) : new Color(219, 234, 254);
        Color rainText = darkMode ? new Color(147, 197, 253) : new Color(29, 78, 216);

        if (forecasts.isEmpty()) {
            g2.setColor(textSub);
            g2.setFont(new Font("SansSerif", Font.ITALIC, 12));
            g2.drawString("Search a city to render the 7-day temperature range strip.", 16, getHeight() / 2);
            g2.dispose();
            return;
        }

        double globalMin = Double.POSITIVE_INFINITY;
        double globalMax = Double.NEGATIVE_INFINITY;
        for (DailyForecast d : forecasts) {
            globalMin = Math.min(globalMin, d.getMinTempC());
            globalMax = Math.max(globalMax, d.getMaxTempC());
        }
        if (Math.abs(globalMax - globalMin) < 0.5) {
            globalMax = globalMin + 1.0;
        }

        int count = forecasts.size();
        int padX = 14;
        int rowHeight = Math.max(20, (getHeight() - 16) / count);
        int labelWidth = 68;
        int tempWidth = 92;
        int rainWidth = 54;
        int barAreaWidth = Math.max(80, getWidth() - padX * 2 - labelWidth - tempWidth - rainWidth - 12);
        int barStartX = padX + labelWidth;

        for (int i = 0; i < count; i++) {
            DailyForecast d = forecasts.get(i);
            int y = 8 + i * rowHeight;
            int barH = 10;
            int barY = y + (rowHeight - barH) / 2;

            String dayLabel = d.getDate().length() >= 10 ? d.getDate().substring(5) : d.getDate();
            g2.setFont(new Font("SansSerif", Font.BOLD, 11));
            g2.setColor(textInk);
            g2.drawString(dayLabel, padX, barY + barH - 1);

            g2.setColor(trackBg);
            g2.fillRoundRect(barStartX, barY, barAreaWidth, barH, barH, barH);

            double minRatio = (d.getMinTempC() - globalMin) / (globalMax - globalMin);
            double maxRatio = (d.getMaxTempC() - globalMin) / (globalMax - globalMin);
            int x1 = barStartX + (int) Math.round(minRatio * barAreaWidth);
            int x2 = barStartX + (int) Math.round(maxRatio * barAreaWidth);
            int w = Math.max(12, x2 - x1);

            GradientPaint gp = new GradientPaint(x1, barY, BAR_START, x1 + w, barY, BAR_END);
            g2.setPaint(gp);
            g2.fillRoundRect(x1, barY, w, barH, barH, barH);

            String rangeText = String.format("%.0f° — %.0f°",
                    WeatherService.toDisplayTemp(d.getMinTempC(), fahrenheit),
                    WeatherService.toDisplayTemp(d.getMaxTempC(), fahrenheit));
            g2.setFont(new Font("SansSerif", Font.PLAIN, 11));
            g2.setColor(textSub);
            g2.drawString(rangeText, barStartX + barAreaWidth + 12, barY + barH - 1);

            int pillX = getWidth() - padX - rainWidth;
            int pillY = barY - 3;
            g2.setColor(rainBg);
            g2.fillRoundRect(pillX, pillY, rainWidth, 16, 10, 10);
            g2.setColor(rainText);
            g2.setFont(new Font("SansSerif", Font.BOLD, 10));
            g2.drawString(d.getPrecipitationProbability() + "% rain", pillX + 8, pillY + 11);
        }

        g2.dispose();
    }
}