package com.vibeflow.ui;

import com.vibeflow.enums.TransitionLabel;
import com.vibeflow.model.Setlist;
import com.vibeflow.model.SetlistAnalysis;
import com.vibeflow.model.Song;
import com.vibeflow.model.TransitionResult;
import com.vibeflow.service.SetlistService;
import com.vibeflow.service.TransitionAnalyzer;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.DefaultComboBoxModel;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.table.AbstractTableModel;
import javax.swing.table.DefaultTableCellRenderer;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.util.ArrayList;
import java.util.List;

/**
 * Flow Analyzer screen evaluating consecutive track transitions in a selected setlist
 * based on BPM compatibility (40%), energy continuity (35%), and musical key compatibility (25%).
 */
public class FlowAnalyzerPanel extends JPanel {

    private final SetlistService setlistService;
    private final TransitionAnalyzer transitionAnalyzer;

    private final JComboBox<Setlist> setlistComboBox = new JComboBox<>();
    private final StyledButton analyzeButton = new StyledButton("Analyze Flow", StyledButton.Variant.PRIMARY);

    private final JLabel smoothnessStat = new JLabel("—");
    private final JLabel ratingStat = new JLabel("Needs 2+ Tracks");
    private final JLabel breakdownStat = new JLabel("0 pairs");
    private final JLabel tracksStat = new JLabel("0 songs");
    private final JLabel statusLabel = new JLabel("Select a setlist to inspect its track-to-track transitions.");

    private final TransitionTableModel tableModel = new TransitionTableModel();
    private final JTable transitionTable = new JTable(tableModel);

    private final JLabel detailHeaderLabel = new JLabel("Transition Details");
    private final JLabel subScoresLabel = new JLabel("Select a transition row above to inspect factor scores.");
    private final JTextArea explanationArea = new JTextArea(2, 40);

    public FlowAnalyzerPanel(SetlistService setlistService, TransitionAnalyzer transitionAnalyzer) {
        this.setlistService = setlistService;
        this.transitionAnalyzer = transitionAnalyzer;

        setLayout(new BorderLayout(0, 18));
        setBackground(VibeTheme.BG_CANVAS);
        setBorder(BorderFactory.createEmptyBorder(28, 32, 28, 32));

        buildHeader();
        buildBody();
        refreshSetlists();
    }

    private void buildHeader() {
        JPanel headerRow = new JPanel(new BorderLayout());
        headerRow.setOpaque(false);

        JPanel titleGroup = new JPanel();
        titleGroup.setLayout(new BoxLayout(titleGroup, BoxLayout.Y_AXIS));
        titleGroup.setOpaque(false);

        JLabel title = new JLabel("Flow Analyzer");
        title.setFont(VibeTheme.FONT_PAGE_TITLE);
        title.setForeground(VibeTheme.TEXT_PRIMARY);

        JLabel subtitle = new JLabel(
                "Scores consecutive transitions using BPM (40%), Energy Continuity (35%), and Key Compatibility (25%)."
        );
        subtitle.setFont(VibeTheme.FONT_BODY);
        subtitle.setForeground(VibeTheme.TEXT_SECONDARY);

        titleGroup.add(title);
        titleGroup.add(Box.createVerticalStrut(4));
        titleGroup.add(subtitle);

        JPanel badgePanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 4));
        badgePanel.setOpaque(false);
        badgePanel.add(PlaceholderPanel.createPillBadge(
                "Scoring Engine · Active",
                VibeTheme.ACCENT_SAGE_SOFT,
                VibeTheme.ACCENT_SAGE
        ));

        headerRow.add(titleGroup, BorderLayout.WEST);
        headerRow.add(badgePanel, BorderLayout.EAST);
        add(headerRow, BorderLayout.NORTH);
    }

    private void buildBody() {
        JPanel centerStack = new JPanel(new BorderLayout(0, 16));
        centerStack.setOpaque(false);

        centerStack.add(createTopSummaryCard(), BorderLayout.NORTH);
        centerStack.add(createTransitionsCard(), BorderLayout.CENTER);
        centerStack.add(createDetailCard(), BorderLayout.SOUTH);

        add(centerStack, BorderLayout.CENTER);
    }

    private RoundedPanel createTopSummaryCard() {
        RoundedPanel card = new RoundedPanel(new BorderLayout(0, 14));
        card.setBorder(BorderFactory.createEmptyBorder(20, 22, 18, 22));

        // Setlist selector bar
        JPanel selectorRow = new JPanel(new BorderLayout(12, 0));
        selectorRow.setOpaque(false);

        UiComponents.styleComboBox(setlistComboBox);
        setlistComboBox.addActionListener(e -> runAnalysis());
        analyzeButton.addActionListener(e -> runAnalysis());

        selectorRow.add(UiComponents.createFieldLabel("Select Setlist:"), BorderLayout.WEST);
        selectorRow.add(setlistComboBox, BorderLayout.CENTER);
        selectorRow.add(analyzeButton, BorderLayout.EAST);

        card.add(selectorRow, BorderLayout.NORTH);

        // Metrics row
        JPanel metricsRow = new JPanel(new GridLayout(1, 4, 12, 0));
        metricsRow.setOpaque(false);
        metricsRow.add(createMetricTile("Overall Smoothness", smoothnessStat));
        metricsRow.add(createMetricTile("Flow Rating", ratingStat));
        metricsRow.add(createMetricTile("Transition Breakdown", breakdownStat));
        metricsRow.add(createMetricTile("Setlist Size", tracksStat));
        card.add(metricsRow, BorderLayout.CENTER);

        statusLabel.setFont(VibeTheme.FONT_CAPTION);
        statusLabel.setForeground(VibeTheme.TEXT_SECONDARY);
        card.add(statusLabel, BorderLayout.SOUTH);

        return card;
    }

    private RoundedPanel createTransitionsCard() {
        RoundedPanel card = new RoundedPanel(new BorderLayout(0, 10));
        card.setBorder(BorderFactory.createEmptyBorder(18, 22, 18, 22));

        JPanel headingRow = new JPanel(new BorderLayout());
        headingRow.setOpaque(false);

        JLabel tableHeading = new JLabel("Consecutive Track Transitions");
        tableHeading.setFont(VibeTheme.FONT_SECTION_TITLE);
        tableHeading.setForeground(VibeTheme.TEXT_PRIMARY);

        JLabel legendLabel = new JLabel("SMOOTH: 80–100   ·   MODERATE: 50–79   ·   ROUGH JUMP: < 50");
        legendLabel.setFont(VibeTheme.FONT_CAPTION);
        legendLabel.setForeground(VibeTheme.TEXT_MUTED);

        headingRow.add(tableHeading, BorderLayout.WEST);
        headingRow.add(legendLabel, BorderLayout.EAST);
        card.add(headingRow, BorderLayout.NORTH);

        UiComponents.styleTable(transitionTable);
        configureTableColumns();
        transitionTable.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                updateSelectedTransitionDetail();
            }
        });

        card.add(UiComponents.wrapTable(transitionTable), BorderLayout.CENTER);
        return card;
    }

    private RoundedPanel createDetailCard() {
        RoundedPanel detailCard = new RoundedPanel(new BorderLayout(0, 6));
        detailCard.setBorder(BorderFactory.createEmptyBorder(16, 22, 16, 22));

        JPanel top = new JPanel(new BorderLayout(12, 0));
        top.setOpaque(false);

        detailHeaderLabel.setFont(VibeTheme.FONT_BODY_MEDIUM);
        detailHeaderLabel.setForeground(VibeTheme.TEXT_PRIMARY);

        subScoresLabel.setFont(VibeTheme.FONT_CAPTION);
        subScoresLabel.setForeground(VibeTheme.TEXT_SECONDARY);

        top.add(detailHeaderLabel, BorderLayout.WEST);
        top.add(subScoresLabel, BorderLayout.EAST);

        explanationArea.setEditable(false);
        explanationArea.setLineWrap(true);
        explanationArea.setWrapStyleWord(true);
        explanationArea.setOpaque(false);
        explanationArea.setFont(VibeTheme.FONT_BODY);
        explanationArea.setForeground(VibeTheme.TEXT_SECONDARY);
        explanationArea.setBorder(BorderFactory.createEmptyBorder(2, 0, 0, 0));
        explanationArea.setText("No transition selected.");

        detailCard.add(top, BorderLayout.NORTH);
        detailCard.add(explanationArea, BorderLayout.CENTER);
        return detailCard;
    }

    private JPanel createMetricTile(String labelText, JLabel valueLabel) {
        RoundedPanel tile = new RoundedPanel(12, VibeTheme.BG_SUBTLE, VibeTheme.BORDER_SUBTLE, false);
        tile.setLayout(new BoxLayout(tile, BoxLayout.Y_AXIS));
        tile.setBorder(BorderFactory.createEmptyBorder(10, 14, 10, 14));

        JLabel label = new JLabel(labelText);
        label.setFont(VibeTheme.FONT_CAPTION);
        label.setForeground(VibeTheme.TEXT_SECONDARY);

        valueLabel.setFont(VibeTheme.FONT_SECTION_TITLE);
        valueLabel.setForeground(VibeTheme.TEXT_PRIMARY);

        tile.add(label);
        tile.add(Box.createVerticalStrut(4));
        tile.add(valueLabel);
        return tile;
    }

    private void configureTableColumns() {
        int[] widths = {56, 175, 175, 82, 82, 130, 74, 105, 220};
        for (int i = 0; i < widths.length && i < transitionTable.getColumnModel().getColumnCount(); i++) {
            transitionTable.getColumnModel().getColumn(i).setPreferredWidth(widths[i]);
        }

        // Custom color highlight for the Label column (index 7)
        transitionTable.getColumnModel().getColumn(7).setCellRenderer(new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(
                    JTable tbl, Object value, boolean isSelected, boolean hasFocus, int row, int column) {
                JLabel label = (JLabel) super.getTableCellRendererComponent(
                        tbl, value, isSelected, false, row, column);
                label.setBorder(BorderFactory.createEmptyBorder(0, 10, 0, 10));
                label.setFont(VibeTheme.FONT_BADGE);

                if (!isSelected) {
                    label.setBackground(row % 2 == 0 ? VibeTheme.BG_CARD : new Color(0xFC, 0xFA, 0xF5));
                }

                TransitionResult result = tableModel.getResultAt(row);
                if (result != null) {
                    label.setForeground(colorForLabel(result.getLabel()));
                }
                return label;
            }
        });
    }

    public void refreshSetlists() {
        Setlist previous = (Setlist) setlistComboBox.getSelectedItem();
        Integer previousId = (previous == null) ? null : previous.getId();

        List<Setlist> setlists = setlistService.getAllSetlists();
        DefaultComboBoxModel<Setlist> model = new DefaultComboBoxModel<>();
        int indexToSelect = 0;
        for (int i = 0; i < setlists.size(); i++) {
            Setlist sl = setlists.get(i);
            model.addElement(sl);
            if (previousId != null && sl.getId() == previousId) {
                indexToSelect = i;
            }
        }

        setlistComboBox.setModel(model);
        boolean hasSetlists = !setlists.isEmpty();
        setlistComboBox.setEnabled(hasSetlists);
        analyzeButton.setEnabled(hasSetlists);

        if (hasSetlists) {
            setlistComboBox.setSelectedIndex(indexToSelect);
        }
        runAnalysis();
    }

    private void runAnalysis() {
        Setlist selected = (Setlist) setlistComboBox.getSelectedItem();
        if (selected == null) {
            smoothnessStat.setText("—");
            smoothnessStat.setForeground(VibeTheme.TEXT_PRIMARY);
            ratingStat.setText("No Setlist");
            ratingStat.setForeground(VibeTheme.TEXT_MUTED);
            breakdownStat.setText("0 pairs");
            tracksStat.setText("0 songs");
            statusLabel.setText("Create a setlist in My Setlists and add at least 2 songs to analyze flow.");
            tableModel.setResults(List.of());
            clearDetailCard("No transition available.");
            return;
        }

        SetlistAnalysis analysis = transitionAnalyzer.analyzeSetlist(selected);
        int trackCount = selected.getTrackCount();
        tracksStat.setText(trackCount + (trackCount == 1 ? " song" : " songs"));

        if (!analysis.hasTransitions()) {
            smoothnessStat.setText("—");
            smoothnessStat.setForeground(VibeTheme.TEXT_PRIMARY);
            ratingStat.setText("Needs 2+ Tracks");
            ratingStat.setForeground(VibeTheme.TEXT_MUTED);
            breakdownStat.setText("0 transitions");
            statusLabel.setText(analysis.getSummaryMessage());
            tableModel.setResults(List.of());
            clearDetailCard(analysis.getSummaryMessage());
            return;
        }

        int score = analysis.getOverallSmoothnessScore();
        TransitionLabel overallLabel = analysis.getOverallLabel();
        Color labelColor = colorForLabel(overallLabel);

        smoothnessStat.setText(score + " / 100");
        smoothnessStat.setForeground(labelColor);

        ratingStat.setText(overallLabel.getDisplayName());
        ratingStat.setForeground(labelColor);

        breakdownStat.setText(String.format(
                "%d Smooth · %d Mod · %d Rough",
                analysis.getSmoothCount(),
                analysis.getModerateCount(),
                analysis.getRoughJumpCount()
        ));
        statusLabel.setText(analysis.getSummaryMessage());

        tableModel.setResults(analysis.getTransitions());
        if (!analysis.getTransitions().isEmpty()) {
            transitionTable.setRowSelectionInterval(0, 0);
            updateSelectedTransitionDetail();
        }
    }

    private void updateSelectedTransitionDetail() {
        int row = transitionTable.getSelectedRow();
        if (row < 0) {
            clearDetailCard("Select a transition row above to read the detailed scoring explanation.");
            return;
        }
        TransitionResult tr = tableModel.getResultAt(row);
        if (tr == null) {
            return;
        }
        String fromName = formatSongShort(tr.getFromSong());
        String toName = formatSongShort(tr.getToSong());

        detailHeaderLabel.setText(String.format(
                "Transition #%d -> #%d: %s  →  %s  (%d/100 · %s)",
                tr.getPositionIndex(),
                tr.getPositionIndex() + 1,
                fromName,
                toName,
                tr.getFinalScore(),
                tr.getLabel().getDisplayName()
        ));
        subScoresLabel.setText(String.format(
                "Factor Scores — BPM (40%%): %.0f/100   ·   Energy (35%%): %.0f/100   ·   Key (25%%): %.0f/100",
                tr.getBpmScore(),
                tr.getEnergyScore(),
                tr.getKeyScore()
        ));
        explanationArea.setText(tr.getExplanation());
    }

    private void clearDetailCard(String message) {
        detailHeaderLabel.setText("Transition Details");
        subScoresLabel.setText(" ");
        explanationArea.setText(message);
    }

    private static Color colorForLabel(TransitionLabel label) {
        if (label == null) {
            return VibeTheme.TEXT_MUTED;
        }
        return switch (label) {
            case SMOOTH -> VibeTheme.ACCENT_SAGE;
            case MODERATE -> VibeTheme.ACCENT_LAVENDER_HOVER;
            case ROUGH_JUMP -> VibeTheme.ACCENT_PINK;
        };
    }

    private static String formatSongShort(Song song) {
        if (song == null || song.getTitle() == null || song.getTitle().isBlank()) {
            return "Missing Track";
        }
        return song.getTitle();
    }

    private static class TransitionTableModel extends AbstractTableModel {

        private static final String[] COLUMNS = {
                "#", "From", "To", "BPM Diff", "Energy Diff", "Key Compatibility", "Score", "Label", "Explanation"
        };

        private final List<TransitionResult> results = new ArrayList<>();

        void setResults(List<TransitionResult> results) {
            this.results.clear();
            if (results != null) {
                this.results.addAll(results);
            }
            fireTableDataChanged();
        }

        TransitionResult getResultAt(int row) {
            if (row < 0 || row >= results.size()) {
                return null;
            }
            return results.get(row);
        }

        @Override
        public int getRowCount() {
            return results.size();
        }

        @Override
        public int getColumnCount() {
            return COLUMNS.length;
        }

        @Override
        public String getColumnName(int column) {
            return COLUMNS[column];
        }

        @Override
        public Object getValueAt(int rowIndex, int columnIndex) {
            TransitionResult tr = results.get(rowIndex);
            return switch (columnIndex) {
                case 0 -> tr.getPositionIndex() + " → " + (tr.getPositionIndex() + 1);
                case 1 -> formatSongColumn(tr.getFromSong());
                case 2 -> formatSongColumn(tr.getToSong());
                case 3 -> tr.getFormattedBpmDifference();
                case 4 -> tr.getFormattedEnergyDifference();
                case 5 -> tr.getKeyCompatibility();
                case 6 -> tr.getFinalScore() + " / 100";
                case 7 -> tr.getLabel().getDisplayName();
                case 8 -> tr.getExplanation();
                default -> "";
            };
        }

        private static String formatSongColumn(Song song) {
            if (song == null) {
                return "Missing Track";
            }
            String title = (song.getTitle() == null || song.getTitle().isBlank()) ? "Untitled" : song.getTitle();
            String artist = (song.getArtist() == null || song.getArtist().isBlank()) ? "Unknown" : song.getArtist();
            return title + " (" + artist + ")";
        }
    }
}
