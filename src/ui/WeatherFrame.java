package ui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javax.swing.BorderFactory;
import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import model.DailyForecast;
import model.WeatherReport;
import service.WeatherService;

public class WeatherFrame extends JFrame {
    private record ThemePalette(
            Color navBg,
            Color canvasBg,
            Color cardBg,
            Color tileBg,
            Color border,
            Color ink,
            Color sub,
            Color accentBlue,
            Color accentTeal,
            Color chipIdle,
            Color tableHeader,
            Color rowAlt,
            Color rainHighlight,
            boolean dark
    ) {
        static ThemePalette createLight() {
            return new ThemePalette(
                    new Color(24, 44, 73),
                    new Color(242, 244, 248),
                    Color.WHITE,
                    new Color(246, 248, 252),
                    new Color(213, 219, 229),
                    new Color(28, 36, 48),
                    new Color(98, 108, 124),
                    new Color(30, 94, 214),
                    new Color(15, 138, 126),
                    new Color(39, 65, 102),
                    new Color(245, 247, 251),
                    new Color(248, 250, 252),
                    new Color(29, 78, 216),
                    false
            );
        }

        static ThemePalette createDark() {
            return new ThemePalette(
                    new Color(13, 21, 34),
                    new Color(16, 24, 38),
                    new Color(24, 34, 49),
                    new Color(32, 45, 64),
                    new Color(51, 65, 85),
                    new Color(226, 232, 240),
                    new Color(148, 163, 184),
                    new Color(96, 165, 250),
                    new Color(20, 184, 166),
                    new Color(30, 41, 59),
                    new Color(30, 41, 59),
                    new Color(28, 39, 56),
                    new Color(147, 197, 253),
                    true
            );
        }
    }

    private static final String[] PRESET_CITIES = {
            "Chennai", "Bengaluru", "Mumbai", "Delhi", "Hyderabad", "London"
    };

    private final WeatherService service = new WeatherService();

    private final JTextField searchField = new JTextField("Chennai", 17);
    private final JButton searchBtn = new JButton("Search");
    private final JButton unitToggleBtn = new JButton("°C / °F");
    private final JButton themeToggleBtn = new JButton("Dark Mode");
    private final JButton clearHistoryBtn = new JButton("Clear");
    private final Map<String, JButton> cityChips = new HashMap<>();

    private final List<JPanel> cards = new ArrayList<>();
    private final List<JPanel> kpiTiles = new ArrayList<>();
    private final List<JScrollPane> scrolls = new ArrayList<>();
    private final List<JLabel> sectionLabels = new ArrayList<>();

    private JPanel rootPanel;
    private JPanel headerPanel;
    private JPanel presetsPanel;
    private JPanel bodyPanel;
    private JPanel rightColPanel;
    private JPanel lowerSplitPanel;

    private final WeatherIconPanel iconPanel = new WeatherIconPanel();
    private final JLabel titleLabel = new JLabel("WEATHERTRACKER");
    private final JLabel cityTitleLabel = new JLabel("Search a city to view weather");
    private final JLabel metaLabel = new JLabel("Open-Meteo live forecast");
    private final JLabel tempHeroLabel = new JLabel("--");
    private final JLabel conditionLabel = new JLabel("Ready");
    private final JLabel sourceBadge = new JLabel("LIVE");

    private final JLabel feelsVal = new JLabel("--");
    private final JLabel humidityVal = new JLabel("--");
    private final JLabel windVal = new JLabel("--");
    private final JLabel rainVal = new JLabel("--");

    private final TemperatureStripPanel stripPanel = new TemperatureStripPanel();
    private final DefaultTableModel forecastModel = new DefaultTableModel(
            new Object[]{"Date", "Condition", "Low", "High", "Rain %"}, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final JTable forecastTable = new JTable(forecastModel);

    private final DefaultListModel<String> historyModel = new DefaultListModel<>();
    private final JList<String> historyList = new JList<>(historyModel);

    private ThemePalette palette = ThemePalette.createLight();
    private boolean fahrenheit = false;
    private boolean darkMode = false;
    private WeatherReport currentReport;

    public WeatherFrame() {
        setTitle("WeatherTracker — Live Forecast & History");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1040, 690);
        setMinimumSize(new Dimension(880, 590));
        setLocationRelativeTo(null);

        rootPanel = new JPanel(new BorderLayout(0, 12));
        rootPanel.add(buildHeader(), BorderLayout.NORTH);
        rootPanel.add(buildBody(), BorderLayout.CENTER);
        setContentPane(rootPanel);

        configureTable();
        attachListeners();
        applyTheme();
        refreshHistoryList();
        fetchCity("Chennai");
    }

    private JPanel buildHeader() {
        headerPanel = new JPanel(new BorderLayout(0, 8));
        headerPanel.setBorder(new EmptyBorder(12, 18, 12, 18));

        JPanel row = new JPanel(new BorderLayout(10, 0));
        row.setOpaque(false);

        titleLabel.setFont(new Font("SansSerif", Font.BOLD, 17));
        titleLabel.setForeground(Color.WHITE);

        JPanel searchBar = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        searchBar.setOpaque(false);
        searchField.setFont(new Font("SansSerif", Font.PLAIN, 13));
        searchBar.add(searchField);
        searchBar.add(searchBtn);
        searchBar.add(unitToggleBtn);
        searchBar.add(themeToggleBtn);

        row.add(titleLabel, BorderLayout.WEST);
        row.add(searchBar, BorderLayout.EAST);

        presetsPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        presetsPanel.setOpaque(false);
        for (String city : PRESET_CITIES) {
            JButton chip = new JButton(city);
            chip.setFont(new Font("SansSerif", Font.BOLD, 11));
            chip.setOpaque(true);
            chip.setBorderPainted(false);
            chip.setFocusPainted(false);
            chip.setBorder(new EmptyBorder(5, 11, 5, 11));
            chip.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            chip.addActionListener(e -> {
                searchField.setText(city);
                fetchCity(city);
            });
            cityChips.put(city.toLowerCase(), chip);
            presetsPanel.add(chip);
        }

        headerPanel.add(row, BorderLayout.NORTH);
        headerPanel.add(presetsPanel, BorderLayout.SOUTH);
        return headerPanel;
    }

    private JPanel buildBody() {
        bodyPanel = new JPanel(new BorderLayout(12, 0));
        bodyPanel.setBorder(new EmptyBorder(0, 16, 16, 16));

        // Left: Recent & Cached Cities
        JPanel historyCard = createCard(new BorderLayout(0, 8), 12);
        historyCard.setPreferredSize(new Dimension(220, 0));

        JPanel historyHead = new JPanel(new BorderLayout());
        historyHead.setOpaque(false);
        JLabel hTitle = createSectionLabel("RECENT & CACHED");
        clearHistoryBtn.setFont(new Font("SansSerif", Font.BOLD, 10));
        clearHistoryBtn.setFocusPainted(false);
        clearHistoryBtn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        clearHistoryBtn.setBorder(new EmptyBorder(3, 8, 3, 8));
        historyHead.add(hTitle, BorderLayout.WEST);
        historyHead.add(clearHistoryBtn, BorderLayout.EAST);

        JScrollPane hScroll = createScroll(historyList);
        historyCard.add(historyHead, BorderLayout.NORTH);
        historyCard.add(hScroll, BorderLayout.CENTER);

        // Right Column
        rightColPanel = new JPanel(new BorderLayout(0, 12));
        rightColPanel.setOpaque(false);

        JPanel heroCard = createCard(new BorderLayout(0, 12), 14);
        JPanel heroTop = new JPanel(new BorderLayout());
        heroTop.setOpaque(false);

        JPanel cityBlock = new JPanel(new GridLayout(2, 1, 0, 2));
        cityBlock.setOpaque(false);
        cityTitleLabel.setFont(new Font("SansSerif", Font.BOLD, 19));
        metaLabel.setFont(new Font("SansSerif", Font.PLAIN, 12));
        cityBlock.add(cityTitleLabel);
        cityBlock.add(metaLabel);

        sourceBadge.setFont(new Font("SansSerif", Font.BOLD, 11));
        sourceBadge.setOpaque(true);
        sourceBadge.setBorder(new EmptyBorder(5, 12, 5, 12));

        heroTop.add(cityBlock, BorderLayout.WEST);
        heroTop.add(sourceBadge, BorderLayout.EAST);

        JPanel heroCenter = new JPanel(new BorderLayout(16, 0));
        heroCenter.setOpaque(false);

        JPanel mainTempGroup = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 0));
        mainTempGroup.setOpaque(false);
        tempHeroLabel.setFont(new Font("SansSerif", Font.BOLD, 42));
        conditionLabel.setFont(new Font("SansSerif", Font.BOLD, 15));
        mainTempGroup.add(iconPanel);
        mainTempGroup.add(tempHeroLabel);
        mainTempGroup.add(conditionLabel);

        JPanel kpiGrid = new JPanel(new GridLayout(1, 4, 8, 0));
        kpiGrid.setOpaque(false);
        kpiGrid.add(buildKpiTile("FEELS LIKE", feelsVal));
        kpiGrid.add(buildKpiTile("HUMIDITY", humidityVal));
        kpiGrid.add(buildKpiTile("WIND", windVal));
        kpiGrid.add(buildKpiTile("RAIN TODAY", rainVal));

        heroCenter.add(mainTempGroup, BorderLayout.WEST);
        heroCenter.add(kpiGrid, BorderLayout.EAST);

        heroCard.add(heroTop, BorderLayout.NORTH);
        heroCard.add(heroCenter, BorderLayout.CENTER);

        JPanel stripCard = createCard(new BorderLayout(0, 6), 10);
        stripCard.add(createSectionLabel("7-DAY TEMPERATURE RANGE"), BorderLayout.NORTH);
        stripCard.add(stripPanel, BorderLayout.CENTER);

        JPanel tableCard = createCard(new BorderLayout(0, 6), 10);
        tableCard.add(createSectionLabel("FORECAST BREAKDOWN"), BorderLayout.NORTH);
        tableCard.add(createScroll(forecastTable), BorderLayout.CENTER);

        lowerSplitPanel = new JPanel(new BorderLayout(0, 12));
        lowerSplitPanel.setOpaque(false);
        lowerSplitPanel.add(stripCard, BorderLayout.NORTH);
        lowerSplitPanel.add(tableCard, BorderLayout.CENTER);

        rightColPanel.add(heroCard, BorderLayout.NORTH);
        rightColPanel.add(lowerSplitPanel, BorderLayout.CENTER);

        bodyPanel.add(historyCard, BorderLayout.WEST);
        bodyPanel.add(rightColPanel, BorderLayout.CENTER);
        return bodyPanel;
    }

    private JPanel createCard(BorderLayout layout, int pad) {
        JPanel card = new JPanel(layout);
        card.setBorder(new EmptyBorder(pad, pad + 2, pad, pad + 2));
        cards.add(card);
        return card;
    }

    private JScrollPane createScroll(Component view) {
        JScrollPane sp = new JScrollPane(view);
        scrolls.add(sp);
        return sp;
    }

    private JLabel createSectionLabel(String text) {
        JLabel lbl = new JLabel(text);
        lbl.setFont(new Font("SansSerif", Font.BOLD, 11));
        sectionLabels.add(lbl);
        return lbl;
    }

    private JPanel buildKpiTile(String label, JLabel valueLabel) {
        JPanel tile = new JPanel(new GridLayout(2, 1, 0, 2));
        tile.setPreferredSize(new Dimension(96, 52));
        tile.setBorder(new EmptyBorder(6, 10, 6, 10));

        JLabel title = new JLabel(label);
        title.setFont(new Font("SansSerif", Font.BOLD, 10));
        sectionLabels.add(title);

        valueLabel.setFont(new Font("SansSerif", Font.BOLD, 13));

        tile.add(title);
        tile.add(valueLabel);
        kpiTiles.add(tile);
        return tile;
    }

    private void configureTable() {
        forecastTable.setRowHeight(28);
        forecastTable.setShowHorizontalLines(true);
        forecastTable.setShowVerticalLines(false);
        forecastTable.setFont(new Font("SansSerif", Font.PLAIN, 12));
        forecastTable.getTableHeader().setFont(new Font("SansSerif", Font.BOLD, 12));
        forecastTable.setDefaultRenderer(Object.class, new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable table, Object value,
                                                           boolean isSelected, boolean hasFocus,
                                                           int row, int column) {
                Component c = super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
                setHorizontalAlignment(column >= 2 ? SwingConstants.CENTER : SwingConstants.LEFT);
                setBorder(new EmptyBorder(0, 8, 0, 8));
                if (!isSelected) {
                    c.setBackground(row % 2 == 0 ? palette.cardBg() : palette.rowAlt());
                    c.setForeground(palette.ink());
                    if (column == 4 && value != null) {
                        try {
                            int rain = Integer.parseInt(value.toString().replace("%", ""));
                            if (rain >= 50) {
                                c.setForeground(palette.rainHighlight());
                                setFont(getFont().deriveFont(Font.BOLD));
                            }
                        } catch (NumberFormatException ignored) {
                        }
                    }
                }
                return c;
            }
        });

        historyList.setFont(new Font("SansSerif", Font.PLAIN, 12));
        historyList.setFixedCellHeight(28);
    }

    private void styleSolidButton(JButton btn, Color bg) {
        btn.setFont(new Font("SansSerif", Font.BOLD, 12));
        btn.setForeground(Color.WHITE);
        btn.setBackground(bg);
        btn.setOpaque(true);
        btn.setContentAreaFilled(true);
        btn.setBorderPainted(false);
        btn.setFocusPainted(false);
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btn.setBorder(new EmptyBorder(7, 13, 7, 13));
    }

    private void applyTheme() {
        palette = darkMode ? ThemePalette.createDark() : ThemePalette.createLight();

        rootPanel.setBackground(palette.canvasBg());
        headerPanel.setBackground(palette.navBg());
        bodyPanel.setBackground(palette.canvasBg());

        searchField.setBackground(palette.cardBg());
        searchField.setForeground(palette.ink());
        searchField.setCaretColor(palette.ink());
        searchField.setBorder(BorderFactory.createCompoundBorder(
                new LineBorder(palette.border(), 1, true),
                new EmptyBorder(6, 10, 6, 10)));

        styleSolidButton(searchBtn, palette.accentTeal());
        styleSolidButton(unitToggleBtn, palette.accentBlue());

        themeToggleBtn.setText(darkMode ? "Light Mode" : "Dark Mode");
        themeToggleBtn.setFont(new Font("SansSerif", Font.BOLD, 12));
        themeToggleBtn.setForeground(palette.ink());
        themeToggleBtn.setBackground(palette.tileBg());
        themeToggleBtn.setOpaque(true);
        themeToggleBtn.setBorderPainted(false);
        themeToggleBtn.setFocusPainted(false);
        themeToggleBtn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        themeToggleBtn.setBorder(new EmptyBorder(7, 12, 7, 12));

        clearHistoryBtn.setForeground(palette.ink());
        clearHistoryBtn.setBackground(palette.tileBg());
        clearHistoryBtn.setOpaque(true);
        clearHistoryBtn.setBorder(BorderFactory.createCompoundBorder(
                new LineBorder(palette.border(), 1, true),
                new EmptyBorder(3, 8, 3, 8)));

        for (JPanel card : cards) {
            card.setBackground(palette.cardBg());
            card.setBorder(BorderFactory.createCompoundBorder(
                    new LineBorder(palette.border(), 1, true),
                    card.getBorder() instanceof EmptyBorder ? card.getBorder() : new EmptyBorder(12, 14, 12, 14)));
        }

        for (JPanel tile : kpiTiles) {
            tile.setBackground(palette.tileBg());
            tile.setBorder(BorderFactory.createCompoundBorder(
                    new LineBorder(palette.border(), 1, true),
                    new EmptyBorder(6, 10, 6, 10)));
        }

        for (JScrollPane sp : scrolls) {
            sp.getViewport().setBackground(palette.cardBg());
            sp.setBorder(new LineBorder(palette.border(), 1, true));
        }

        for (JLabel lbl : sectionLabels) {
            lbl.setForeground(palette.sub());
        }

        cityTitleLabel.setForeground(palette.ink());
        metaLabel.setForeground(palette.sub());
        tempHeroLabel.setForeground(palette.accentBlue());
        conditionLabel.setForeground(palette.ink());

        for (JLabel val : new JLabel[]{feelsVal, humidityVal, windVal, rainVal}) {
            val.setForeground(palette.ink());
        }

        historyList.setBackground(palette.cardBg());
        historyList.setForeground(palette.ink());
        historyList.setSelectionBackground(palette.accentBlue());
        historyList.setSelectionForeground(Color.WHITE);

        forecastTable.setBackground(palette.cardBg());
        forecastTable.setForeground(palette.ink());
        forecastTable.setGridColor(palette.border());
        forecastTable.getTableHeader().setBackground(palette.tableHeader());
        forecastTable.getTableHeader().setForeground(palette.ink());

        iconPanel.setDarkMode(darkMode);
        stripPanel.setDarkMode(darkMode);

        if (currentReport != null) {
            updateActiveChip(currentReport.getLocation().getName());
            updateSourceBadge(currentReport.isFromCache());
        } else {
            updateActiveChip("");
            updateSourceBadge(false);
        }
        forecastTable.repaint();
    }

    private void attachListeners() {
        searchBtn.addActionListener(e -> fetchCity(searchField.getText()));
        searchField.addActionListener(e -> fetchCity(searchField.getText()));

        unitToggleBtn.addActionListener(e -> {
            fahrenheit = !fahrenheit;
            unitToggleBtn.setText(fahrenheit ? "°F -> °C" : "°C / °F");
            if (currentReport != null) {
                renderReport(currentReport);
            }
            refreshHistoryList();
        });

        themeToggleBtn.addActionListener(e -> {
            darkMode = !darkMode;
            applyTheme();
        });

        clearHistoryBtn.addActionListener(e -> {
            int confirm = JOptionPane.showConfirmDialog(
                    this,
                    "Clear recent cities and cached weather history?",
                    "Clear History",
                    JOptionPane.YES_NO_OPTION);
            if (confirm == JOptionPane.YES_OPTION) {
                service.clearCache();
                refreshHistoryList();
            }
        });

        historyList.addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                String selected = historyList.getSelectedValue();
                if (selected != null) {
                    String city = selected.split(" — ")[0].trim();
                    searchField.setText(city);
                    fetchCity(city);
                }
            }
        });
    }

    private void updateActiveChip(String cityName) {
        String target = cityName == null ? "" : cityName.toLowerCase();
        for (Map.Entry<String, JButton> entry : cityChips.entrySet()) {
            boolean active = entry.getKey().equals(target);
            entry.getValue().setBackground(active ? palette.accentTeal() : palette.chipIdle());
            entry.getValue().setForeground(active ? Color.WHITE : new Color(226, 236, 249));
        }
    }

    private void updateSourceBadge(boolean cached) {
        if (cached) {
            sourceBadge.setText("CACHED");
            sourceBadge.setBackground(darkMode ? new Color(120, 53, 15) : new Color(254, 243, 199));
            sourceBadge.setForeground(darkMode ? new Color(253, 230, 138) : new Color(146, 64, 14));
        } else {
            sourceBadge.setText("LIVE");
            sourceBadge.setBackground(darkMode ? new Color(6, 78, 59) : new Color(220, 252, 231));
            sourceBadge.setForeground(darkMode ? new Color(167, 243, 208) : new Color(22, 101, 52));
        }
    }

    private void fetchCity(String query) {
        String clean = query == null ? "" : query.trim();
        if (clean.isEmpty()) {
            return;
        }
        searchBtn.setEnabled(false);
        searchBtn.setText("Loading...");

        new Thread(() -> {
            try {
                WeatherReport report = service.fetchWeather(clean);
                SwingUtilities.invokeLater(() -> {
                    currentReport = report;
                    renderReport(report);
                    refreshHistoryList();
                });
            } catch (IOException | InterruptedException ex) {
                SwingUtilities.invokeLater(() -> JOptionPane.showMessageDialog(
                        this,
                        ex.getMessage(),
                        "Weather Lookup",
                        JOptionPane.WARNING_MESSAGE));
            } finally {
                SwingUtilities.invokeLater(() -> {
                    searchBtn.setEnabled(true);
                    searchBtn.setText("Search");
                });
            }
        }, "Weather-Fetch").start();
    }

    private void renderReport(WeatherReport report) {
        cityTitleLabel.setText(report.getLocation().getDisplayName());
        metaLabel.setText(String.format("Observed: %s  |  Coords: %.2f, %.2f",
                report.getObservedAt(),
                report.getLocation().getLatitude(),
                report.getLocation().getLongitude()));

        iconPanel.setWeatherCode(report.getWeatherCode());
        tempHeroLabel.setText(WeatherService.formatTemp(report.getTemperatureC(), fahrenheit));
        conditionLabel.setText(report.getCondition());

        feelsVal.setText(WeatherService.formatTemp(report.getApparentTempC(), fahrenheit));
        humidityVal.setText(report.getHumidityPercent() + "%");
        windVal.setText(String.format("%.1f km/h", report.getWindSpeedKmh()));
        int rainToday = report.getDailyForecasts().isEmpty()
                ? 0
                : report.getDailyForecasts().get(0).getPrecipitationProbability();
        rainVal.setText(rainToday + "%");

        updateActiveChip(report.getLocation().getName());
        updateSourceBadge(report.isFromCache());

        forecastModel.setRowCount(0);
        for (DailyForecast d : report.getDailyForecasts()) {
            forecastModel.addRow(new Object[]{
                    d.getDate(),
                    d.getCondition(),
                    WeatherService.formatTemp(d.getMinTempC(), fahrenheit),
                    WeatherService.formatTemp(d.getMaxTempC(), fahrenheit),
                    d.getPrecipitationProbability() + "%"
            });
        }
        stripPanel.setForecasts(report.getDailyForecasts(), fahrenheit);
    }

    private void refreshHistoryList() {
        historyModel.clear();
        for (WeatherReport r : service.getRecentReports()) {
            historyModel.addElement(r.getLocation().getName() + " — "
                    + WeatherService.formatTemp(r.getTemperatureC(), fahrenheit));
        }
    }
}