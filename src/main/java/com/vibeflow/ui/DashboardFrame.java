package com.vibeflow.ui;

import com.vibeflow.model.Setlist;
import com.vibeflow.model.SetlistAnalysis;
import com.vibeflow.repository.InMemorySetlistRepository;
import com.vibeflow.repository.InMemorySongRepository;
import com.vibeflow.repository.SetlistRepository;
import com.vibeflow.repository.SongRepository;
import com.vibeflow.service.ReportService;
import com.vibeflow.service.SetlistService;
import com.vibeflow.service.SongService;
import com.vibeflow.service.TransitionAnalyzer;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.SwingConstants;
import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.RoundRectangle2D;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Main application window for VibeFlow featuring minimal sidebar navigation,
 * a warm ivory dashboard with statistics and quick actions, and placeholder views
 * for upcoming modules.
 */
public class DashboardFrame extends JFrame {

    public static final String VIEW_DASHBOARD = "DASHBOARD";
    public static final String VIEW_SONG_LIBRARY = "SONG_LIBRARY";
    public static final String VIEW_MY_SETLISTS = "MY_SETLISTS";
    public static final String VIEW_FLOW_ANALYZER = "FLOW_ANALYZER";
    public static final String VIEW_REPORTS = "REPORTS";

    private final CardLayout cardLayout = new CardLayout();
    private final JPanel contentContainer = new JPanel(cardLayout);
    private final Map<String, NavButton> navButtons = new LinkedHashMap<>();
    private String activeView = VIEW_DASHBOARD;

    // Repositories & services (temporary in-memory storage until SQLite integration)
    private final SongRepository songRepository = new InMemorySongRepository();
    private final SetlistRepository setlistRepository = new InMemorySetlistRepository();
    private final SongService songService = new SongService(songRepository, setlistRepository);
    private final SetlistService setlistService = new SetlistService(setlistRepository, songRepository);
    private final TransitionAnalyzer transitionAnalyzer = new TransitionAnalyzer();
    private final ReportService reportService = new ReportService(transitionAnalyzer);

    private SongLibraryPanel songLibraryPanel;
    private SetlistPanel setlistPanel;
    private FlowAnalyzerPanel flowAnalyzerPanel;
    private ReportsPanel reportsPanel;
    private JLabel catalogSongsValueLabel;
    private JLabel savedSetlistsValueLabel;
    private JLabel avgSmoothnessValueLabel;
    private JLabel flowTransitionsValueLabel;

    public DashboardFrame() {
        super("VibeFlow — Music Setlist & Vibe-Flow Transition Builder");
        initializeFrame();
        buildLayout();
        refreshDashboardStats();
        navigateTo(VIEW_DASHBOARD);
    }

    private void initializeFrame() {
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(1060, 700));
        setSize(new Dimension(1220, 780));
        setLocationRelativeTo(null);
        getContentPane().setBackground(VibeTheme.BG_CANVAS);
        setLayout(new BorderLayout());
    }

    private void buildLayout() {
        add(createSidebar(), BorderLayout.WEST);

        songLibraryPanel = new SongLibraryPanel(songService, this::onWorkspaceDataChanged);
        setlistPanel = new SetlistPanel(setlistService, songService, this::onWorkspaceDataChanged);
        flowAnalyzerPanel = new FlowAnalyzerPanel(setlistService, transitionAnalyzer);
        reportsPanel = new ReportsPanel(setlistService, transitionAnalyzer, reportService);

        contentContainer.setBackground(VibeTheme.BG_CANVAS);
        contentContainer.add(createDashboardView(), VIEW_DASHBOARD);
        contentContainer.add(songLibraryPanel, VIEW_SONG_LIBRARY);
        contentContainer.add(setlistPanel, VIEW_MY_SETLISTS);
        contentContainer.add(flowAnalyzerPanel, VIEW_FLOW_ANALYZER);
        contentContainer.add(reportsPanel, VIEW_REPORTS);

        add(contentContainer, BorderLayout.CENTER);
    }

    private JPanel createSidebar() {
        JPanel sidebar = new JPanel(new BorderLayout());
        sidebar.setPreferredSize(new Dimension(245, 0));
        sidebar.setBackground(VibeTheme.BG_SIDEBAR);
        sidebar.setBorder(BorderFactory.createMatteBorder(0, 0, 0, 1, VibeTheme.BORDER_SUBTLE));

        // Top brand area + nav items
        JPanel topSection = new JPanel();
        topSection.setLayout(new BoxLayout(topSection, BoxLayout.Y_AXIS));
        topSection.setOpaque(false);
        topSection.setBorder(BorderFactory.createEmptyBorder(26, 18, 18, 18));

        topSection.add(createBrandHeader());
        topSection.add(Box.createVerticalStrut(28));

        JLabel navLabel = new JLabel("WORKSPACE");
        navLabel.setFont(VibeTheme.FONT_BADGE);
        navLabel.setForeground(VibeTheme.TEXT_MUTED);
        navLabel.setBorder(BorderFactory.createEmptyBorder(0, 12, 8, 0));
        navLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        topSection.add(navLabel);

        addNavItem(topSection, VIEW_DASHBOARD, "Dashboard");
        addNavItem(topSection, VIEW_SONG_LIBRARY, "Song Library");
        addNavItem(topSection, VIEW_MY_SETLISTS, "My Setlists");
        addNavItem(topSection, VIEW_FLOW_ANALYZER, "Flow Analyzer");
        addNavItem(topSection, VIEW_REPORTS, "Reports");

        sidebar.add(topSection, BorderLayout.NORTH);

        // Bottom subtle stage badge card
        JPanel bottomSection = new JPanel(new BorderLayout());
        bottomSection.setOpaque(false);
        bottomSection.setBorder(BorderFactory.createEmptyBorder(16, 18, 22, 18));

        RoundedPanel stageCard = new RoundedPanel(12, VibeTheme.BG_CARD, VibeTheme.BORDER_SUBTLE, false);
        stageCard.setLayout(new BoxLayout(stageCard, BoxLayout.Y_AXIS));
        stageCard.setBorder(BorderFactory.createEmptyBorder(12, 14, 12, 14));

        JLabel stageTitle = new JLabel("Stage 3 · Flow & Reports");
        stageTitle.setFont(VibeTheme.FONT_BODY_MEDIUM);
        stageTitle.setForeground(VibeTheme.TEXT_PRIMARY);

        JLabel stageDesc = new JLabel("In-Memory · Java 17 · Swing");
        stageDesc.setFont(VibeTheme.FONT_CAPTION);
        stageDesc.setForeground(VibeTheme.TEXT_SECONDARY);

        stageCard.add(stageTitle);
        stageCard.add(Box.createVerticalStrut(3));
        stageCard.add(stageDesc);

        bottomSection.add(stageCard, BorderLayout.CENTER);
        sidebar.add(bottomSection, BorderLayout.SOUTH);

        return sidebar;
    }

    private JPanel createBrandHeader() {
        JPanel brandPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 0));
        brandPanel.setOpaque(false);
        brandPanel.setAlignmentX(Component.LEFT_ALIGNMENT);
        brandPanel.setMaximumSize(new Dimension(Integer.MAX_VALUE, 54));

        // Minimal custom waveform emblem
        JPanel iconPanel = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2 = (Graphics2D) g.create();
                try {
                    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    g2.setColor(VibeTheme.ACCENT_LAVENDER);
                    g2.fill(new RoundRectangle2D.Float(0, 0, getWidth(), getHeight(), 12, 12));

                    g2.setColor(Color.WHITE);
                    g2.setStroke(new BasicStroke(2.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                    int[] heights = {10, 18, 24, 14, 20};
                    int startX = 9;
                    int midY = getHeight() / 2;
                    for (int i = 0; i < heights.length; i++) {
                        int x = startX + i * 5;
                        int half = heights[i] / 2;
                        g2.drawLine(x, midY - half, x, midY + half);
                    }
                } finally {
                    g2.dispose();
                }
            }
        };
        iconPanel.setOpaque(false);
        iconPanel.setPreferredSize(new Dimension(38, 38));

        JPanel textPanel = new JPanel();
        textPanel.setLayout(new BoxLayout(textPanel, BoxLayout.Y_AXIS));
        textPanel.setOpaque(false);

        JLabel title = new JLabel("VibeFlow");
        title.setFont(VibeTheme.FONT_BRAND);
        title.setForeground(VibeTheme.TEXT_PRIMARY);

        JLabel subtitle = new JLabel("Setlist & Flow Builder");
        subtitle.setFont(VibeTheme.FONT_CAPTION);
        subtitle.setForeground(VibeTheme.TEXT_SECONDARY);

        textPanel.add(title);
        textPanel.add(subtitle);

        brandPanel.add(iconPanel);
        brandPanel.add(textPanel);
        return brandPanel;
    }

    private void addNavItem(JPanel container, String viewKey, String label) {
        NavButton button = new NavButton(label);
        button.addActionListener(e -> navigateTo(viewKey));
        navButtons.put(viewKey, button);
        container.add(button);
        container.add(Box.createVerticalStrut(4));
    }

    private void navigateTo(String viewKey) {
        this.activeView = viewKey;
        if (VIEW_DASHBOARD.equals(viewKey)) {
            refreshDashboardStats();
        } else if (VIEW_SONG_LIBRARY.equals(viewKey) && songLibraryPanel != null) {
            songLibraryPanel.refreshTable();
        } else if (VIEW_MY_SETLISTS.equals(viewKey) && setlistPanel != null) {
            setlistPanel.refreshAll();
        } else if (VIEW_FLOW_ANALYZER.equals(viewKey) && flowAnalyzerPanel != null) {
            flowAnalyzerPanel.refreshSetlists();
        } else if (VIEW_REPORTS.equals(viewKey) && reportsPanel != null) {
            reportsPanel.refreshSetlists();
        }
        cardLayout.show(contentContainer, viewKey);
        for (Map.Entry<String, NavButton> entry : navButtons.entrySet()) {
            entry.getValue().setActive(entry.getKey().equals(activeView));
        }
    }

    private void onWorkspaceDataChanged() {
        refreshDashboardStats();
        if (setlistPanel != null && !VIEW_MY_SETLISTS.equals(activeView)) {
            setlistPanel.refreshAll();
        }
        if (songLibraryPanel != null && !VIEW_SONG_LIBRARY.equals(activeView)) {
            songLibraryPanel.refreshTable();
        }
        if (flowAnalyzerPanel != null && !VIEW_FLOW_ANALYZER.equals(activeView)) {
            flowAnalyzerPanel.refreshSetlists();
        }
        if (reportsPanel != null && !VIEW_REPORTS.equals(activeView)) {
            reportsPanel.refreshSetlists();
        }
    }

    private void refreshDashboardStats() {
        if (catalogSongsValueLabel != null) {
            catalogSongsValueLabel.setText(String.valueOf(songService.getSongCount()));
        }
        if (savedSetlistsValueLabel != null) {
            savedSetlistsValueLabel.setText(String.valueOf(setlistService.getSetlistCount()));
        }
        int totalTransitions = 0;
        int scoreSum = 0;
        int analyzedSetlists = 0;
        for (Setlist setlist : setlistService.getAllSetlists()) {
            SetlistAnalysis analysis = transitionAnalyzer.analyzeSetlist(setlist);
            totalTransitions += analysis.getTransitions().size();
            if (analysis.getOverallSmoothnessScore() != null) {
                scoreSum += analysis.getOverallSmoothnessScore();
                analyzedSetlists++;
            }
        }
        if (avgSmoothnessValueLabel != null) {
            avgSmoothnessValueLabel.setText(
                    analyzedSetlists == 0 ? "—" : String.valueOf(Math.round(scoreSum / (double) analyzedSetlists))
            );
        }
        if (flowTransitionsValueLabel != null) {
            flowTransitionsValueLabel.setText(String.valueOf(totalTransitions));
        }
    }

    private JComponentScrollWrapper createDashboardView() {
        JPanel page = new JPanel();
        page.setLayout(new BoxLayout(page, BoxLayout.Y_AXIS));
        page.setBackground(VibeTheme.BG_CANVAS);
        page.setBorder(BorderFactory.createEmptyBorder(28, 32, 28, 32));

        // 1. Page Header
        JPanel headerRow = new JPanel(new BorderLayout());
        headerRow.setOpaque(false);
        headerRow.setAlignmentX(Component.LEFT_ALIGNMENT);
        headerRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, 68));

        JPanel titleGroup = new JPanel();
        titleGroup.setLayout(new BoxLayout(titleGroup, BoxLayout.Y_AXIS));
        titleGroup.setOpaque(false);

        JLabel pageTitle = new JLabel("Dashboard");
        pageTitle.setFont(VibeTheme.FONT_PAGE_TITLE);
        pageTitle.setForeground(VibeTheme.TEXT_PRIMARY);

        JLabel pageSubtitle = new JLabel("Overview of your music catalog, setlist flow, and upcoming modules.");
        pageSubtitle.setFont(VibeTheme.FONT_BODY);
        pageSubtitle.setForeground(VibeTheme.TEXT_SECONDARY);

        titleGroup.add(pageTitle);
        titleGroup.add(Box.createVerticalStrut(5));
        titleGroup.add(pageSubtitle);

        JPanel badgeHolder = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 6));
        badgeHolder.setOpaque(false);
        badgeHolder.add(PlaceholderPanel.createPillBadge(
                "Stage 3 · Flow & Reports",
                VibeTheme.ACCENT_SAGE_SOFT,
                VibeTheme.ACCENT_SAGE
        ));

        headerRow.add(titleGroup, BorderLayout.WEST);
        headerRow.add(badgeHolder, BorderLayout.EAST);

        page.add(headerRow);
        page.add(Box.createVerticalStrut(22));

        // 2. Statistics Row
        JPanel statsRow = new JPanel(new GridLayout(1, 4, 16, 0));
        statsRow.setOpaque(false);
        statsRow.setAlignmentX(Component.LEFT_ALIGNMENT);
        statsRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, 134));

        RoundedPanel songsStatCard = createStatCard(
                "Catalog Songs", "0", "Active in Song Library",
                VibeTheme.ACCENT_LAVENDER, VibeTheme.ACCENT_LAVENDER_SOFT
        );
        catalogSongsValueLabel = findStatValueLabel(songsStatCard);
        statsRow.add(songsStatCard);

        RoundedPanel setlistsStatCard = createStatCard(
                "Saved Setlists", "0", "Active in My Setlists",
                VibeTheme.ACCENT_PINK, VibeTheme.ACCENT_PINK_SOFT
        );
        savedSetlistsValueLabel = findStatValueLabel(setlistsStatCard);
        statsRow.add(setlistsStatCard);

        RoundedPanel smoothnessStatCard = createStatCard(
                "Avg. Smoothness", "—", "Target 80+ (Smooth)",
                VibeTheme.ACCENT_SAGE, VibeTheme.ACCENT_SAGE_SOFT
        );
        avgSmoothnessValueLabel = findStatValueLabel(smoothnessStatCard);
        statsRow.add(smoothnessStatCard);

        RoundedPanel transitionsStatCard = createStatCard(
                "Flow Transitions", "0", "Across saved setlists",
                VibeTheme.ACCENT_LAVENDER, VibeTheme.ACCENT_LAVENDER_SOFT
        );
        flowTransitionsValueLabel = findStatValueLabel(transitionsStatCard);
        statsRow.add(transitionsStatCard);

        page.add(statsRow);
        page.add(Box.createVerticalStrut(20));

        // 3. Quick Actions Card
        RoundedPanel quickActionsCard = new RoundedPanel(new BorderLayout(0, 14));
        quickActionsCard.setBorder(BorderFactory.createEmptyBorder(20, 24, 22, 24));
        quickActionsCard.setAlignmentX(Component.LEFT_ALIGNMENT);
        quickActionsCard.setMaximumSize(new Dimension(Integer.MAX_VALUE, 136));

        JPanel qaHeader = new JPanel(new BorderLayout());
        qaHeader.setOpaque(false);
        JLabel qaTitle = new JLabel("Quick Actions");
        qaTitle.setFont(VibeTheme.FONT_SECTION_TITLE);
        qaTitle.setForeground(VibeTheme.TEXT_PRIMARY);

        JLabel qaHint = new JLabel("Jump directly to any workspace section");
        qaHint.setFont(VibeTheme.FONT_CAPTION);
        qaHint.setForeground(VibeTheme.TEXT_MUTED);

        qaHeader.add(qaTitle, BorderLayout.WEST);
        qaHeader.add(qaHint, BorderLayout.EAST);

        JPanel buttonBar = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 0));
        buttonBar.setOpaque(false);

        StyledButton addSongBtn = new StyledButton("Open Song Library", StyledButton.Variant.PRIMARY);
        addSongBtn.addActionListener(e -> navigateTo(VIEW_SONG_LIBRARY));

        StyledButton createSetlistBtn = new StyledButton("Manage Setlists", StyledButton.Variant.SECONDARY);
        createSetlistBtn.addActionListener(e -> navigateTo(VIEW_MY_SETLISTS));

        StyledButton analyzeFlowBtn = new StyledButton("Analyze Vibe Flow", StyledButton.Variant.SECONDARY);
        analyzeFlowBtn.addActionListener(e -> navigateTo(VIEW_FLOW_ANALYZER));

        StyledButton viewReportsBtn = new StyledButton("Open Reports", StyledButton.Variant.SECONDARY);
        viewReportsBtn.addActionListener(e -> navigateTo(VIEW_REPORTS));

        buttonBar.add(addSongBtn);
        buttonBar.add(createSetlistBtn);
        buttonBar.add(analyzeFlowBtn);
        buttonBar.add(viewReportsBtn);

        quickActionsCard.add(qaHeader, BorderLayout.NORTH);
        quickActionsCard.add(buttonBar, BorderLayout.CENTER);

        page.add(quickActionsCard);
        page.add(Box.createVerticalStrut(20));

        // 4. Lower Split Row (Flow Curve Preview + Stage Roadmap)
        JPanel lowerRow = new JPanel(new GridLayout(1, 2, 18, 0));
        lowerRow.setOpaque(false);
        lowerRow.setAlignmentX(Component.LEFT_ALIGNMENT);
        lowerRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, 290));

        // Left: Vibe-Flow Curve Preview
        RoundedPanel chartCard = new RoundedPanel(new BorderLayout(0, 10));
        chartCard.setBorder(BorderFactory.createEmptyBorder(20, 24, 18, 24));

        JPanel chartHeader = new JPanel(new BorderLayout());
        chartHeader.setOpaque(false);
        JLabel chartTitle = new JLabel("Vibe-Flow Energy Curve");
        chartTitle.setFont(VibeTheme.FONT_SECTION_TITLE);
        chartTitle.setForeground(VibeTheme.TEXT_PRIMARY);

        JLabel chartSubtitle = new JLabel("Sample profile · Live setlist data connects in Stage 3");
        chartSubtitle.setFont(VibeTheme.FONT_CAPTION);
        chartSubtitle.setForeground(VibeTheme.TEXT_MUTED);

        JPanel chartTextGroup = new JPanel();
        chartTextGroup.setLayout(new BoxLayout(chartTextGroup, BoxLayout.Y_AXIS));
        chartTextGroup.setOpaque(false);
        chartTextGroup.add(chartTitle);
        chartTextGroup.add(Box.createVerticalStrut(3));
        chartTextGroup.add(chartSubtitle);

        chartHeader.add(chartTextGroup, BorderLayout.WEST);
        chartHeader.add(
                PlaceholderPanel.createPillBadge("Preview", VibeTheme.ACCENT_LAVENDER_SOFT, VibeTheme.ACCENT_LAVENDER),
                BorderLayout.EAST
        );

        chartCard.add(chartHeader, BorderLayout.NORTH);
        chartCard.add(new FlowPreviewChart(), BorderLayout.CENTER);

        // Right: Staged Build Progress
        RoundedPanel roadmapCard = new RoundedPanel(new BorderLayout(0, 12));
        roadmapCard.setBorder(BorderFactory.createEmptyBorder(20, 24, 18, 24));

        JLabel roadmapTitle = new JLabel("Build Stages & Architecture");
        roadmapTitle.setFont(VibeTheme.FONT_SECTION_TITLE);
        roadmapTitle.setForeground(VibeTheme.TEXT_PRIMARY);
        roadmapCard.add(roadmapTitle, BorderLayout.NORTH);

        JPanel stagesList = new JPanel();
        stagesList.setLayout(new BoxLayout(stagesList, BoxLayout.Y_AXIS));
        stagesList.setOpaque(false);

        stagesList.add(createStageRow("Stage 1", "Maven initialization & Swing dashboard", "Done", true));
        stagesList.add(createStageRow("Stage 2", "Song catalog & setlist management", "Done", true));
        stagesList.add(createStageRow("Stage 3", "BPM, key & energy transition scoring & reports", "Active", true));
        stagesList.add(createStageRow("Stage 4", "Greedy nearest-neighbour setlist optimizer", "Planned", false));
        stagesList.add(createStageRow("Stage 5", "SQLite & JDBC persistence layer", "Planned", false));
        stagesList.add(createStageRow("Stage 6", "Complete GUI integration & polish", "Planned", false));
        stagesList.add(createStageRow("Stage 7", "JUnit 5 testing & final polishing", "Planned", false));

        roadmapCard.add(stagesList, BorderLayout.CENTER);

        lowerRow.add(chartCard);
        lowerRow.add(roadmapCard);

        page.add(lowerRow);
        page.add(Box.createVerticalGlue());

        return new JComponentScrollWrapper(page);
    }

    private RoundedPanel createStatCard(
            String label,
            String value,
            String footNote,
            Color accentFg,
            Color accentBg) {
        RoundedPanel card = new RoundedPanel(new BorderLayout(0, 8));
        card.setBorder(BorderFactory.createEmptyBorder(18, 20, 18, 20));

        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);

        JLabel titleLabel = new JLabel(label);
        titleLabel.setFont(VibeTheme.FONT_BODY_MEDIUM);
        titleLabel.setForeground(VibeTheme.TEXT_SECONDARY);

        JPanel dot = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2 = (Graphics2D) g.create();
                try {
                    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    g2.setColor(accentBg);
                    g2.fillOval(0, 0, 18, 18);
                    g2.setColor(accentFg);
                    g2.fillOval(5, 5, 8, 8);
                } finally {
                    g2.dispose();
                }
            }
        };
        dot.setOpaque(false);
        dot.setPreferredSize(new Dimension(18, 18));

        top.add(titleLabel, BorderLayout.WEST);
        top.add(dot, BorderLayout.EAST);

        JLabel valueLabel = new JLabel(value);
        valueLabel.setName("statValue");
        valueLabel.setFont(VibeTheme.FONT_STAT_VALUE);
        valueLabel.setForeground(VibeTheme.TEXT_PRIMARY);

        JLabel noteLabel = new JLabel(footNote);
        noteLabel.setFont(VibeTheme.FONT_CAPTION);
        noteLabel.setForeground(VibeTheme.TEXT_MUTED);

        card.add(top, BorderLayout.NORTH);
        card.add(valueLabel, BorderLayout.CENTER);
        card.add(noteLabel, BorderLayout.SOUTH);

        return card;
    }

    private JLabel findStatValueLabel(RoundedPanel statCard) {
        for (Component comp : statCard.getComponents()) {
            if (comp instanceof JLabel label && "statValue".equals(label.getName())) {
                return label;
            }
        }
        return null;
    }

    private JPanel createStageRow(String stage, String description, String statusText, boolean highlighted) {
        JPanel row = new JPanel(new BorderLayout(10, 0));
        row.setOpaque(false);
        row.setBorder(BorderFactory.createEmptyBorder(4, 0, 4, 0));

        JLabel stageLabel = new JLabel(stage);
        stageLabel.setFont(VibeTheme.FONT_BODY_MEDIUM);
        stageLabel.setForeground(highlighted ? VibeTheme.ACCENT_SAGE : VibeTheme.TEXT_SECONDARY);
        stageLabel.setPreferredSize(new Dimension(62, 20));

        JLabel descLabel = new JLabel(description);
        descLabel.setFont(VibeTheme.FONT_CAPTION);
        descLabel.setForeground(highlighted ? VibeTheme.TEXT_PRIMARY : VibeTheme.TEXT_SECONDARY);

        JLabel statusLabel = new JLabel(statusText);
        statusLabel.setFont(VibeTheme.FONT_BADGE);
        statusLabel.setForeground(highlighted ? VibeTheme.ACCENT_SAGE : VibeTheme.TEXT_MUTED);

        row.add(stageLabel, BorderLayout.WEST);
        row.add(descLabel, BorderLayout.CENTER);
        row.add(statusLabel, BorderLayout.EAST);
        return row;
    }

    /**
     * Sidebar navigation button with calm hover and active pill indicator.
     */
    private static class NavButton extends JButton {

        private boolean active = false;
        private boolean hovered = false;

        NavButton(String text) {
            super(text);
            setFont(VibeTheme.FONT_NAV);
            setHorizontalAlignment(SwingConstants.LEFT);
            setFocusPainted(false);
            setBorderPainted(false);
            setContentAreaFilled(false);
            setOpaque(false);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setBorder(BorderFactory.createEmptyBorder(11, 16, 11, 16));
            setAlignmentX(Component.LEFT_ALIGNMENT);
            setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));

            addMouseListener(new MouseAdapter() {
                @Override
                public void mouseEntered(MouseEvent e) {
                    hovered = true;
                    repaint();
                }

                @Override
                public void mouseExited(MouseEvent e) {
                    hovered = false;
                    repaint();
                }
            });
        }

        void setActive(boolean active) {
            this.active = active;
            setFont(active ? VibeTheme.FONT_NAV_ACTIVE : VibeTheme.FONT_NAV);
            setForeground(active ? VibeTheme.ACCENT_LAVENDER_HOVER : VibeTheme.TEXT_SECONDARY);
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            try {
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

                if (active) {
                    g2.setColor(VibeTheme.ACCENT_LAVENDER_SOFT);
                    g2.fill(new RoundRectangle2D.Float(0, 0, getWidth(), getHeight(), 10, 10));

                    g2.setColor(VibeTheme.ACCENT_LAVENDER);
                    g2.fill(new RoundRectangle2D.Float(0, 8, 3.5f, getHeight() - 16, 4, 4));
                } else if (hovered) {
                    g2.setColor(new Color(0xEA, 0xE5, 0xDA));
                    g2.fill(new RoundRectangle2D.Float(0, 0, getWidth(), getHeight(), 10, 10));
                }
            } finally {
                g2.dispose();
            }
            super.paintComponent(g);
        }
    }

    /**
     * Borderless scroll pane wrapper so the dashboard remains comfortable on smaller viewports.
     */
    private static class JComponentScrollWrapper extends JScrollPane {
        JComponentScrollWrapper(JPanel view) {
            super(view);
            setBorder(BorderFactory.createEmptyBorder());
            getViewport().setBackground(VibeTheme.BG_CANVAS);
            getVerticalScrollBar().setUnitIncrement(16);
            setHorizontalScrollBarPolicy(HORIZONTAL_SCROLLBAR_NEVER);
        }
    }
}
