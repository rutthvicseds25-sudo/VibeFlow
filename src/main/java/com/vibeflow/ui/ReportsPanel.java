package com.vibeflow.ui;

import com.vibeflow.enums.TransitionLabel;
import com.vibeflow.model.Setlist;
import com.vibeflow.model.SetlistAnalysis;
import com.vibeflow.service.ReportService;
import com.vibeflow.service.SetlistService;
import com.vibeflow.service.TransitionAnalyzer;
import com.vibeflow.util.TimeFormatUtil;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.DefaultComboBoxModel;
import javax.swing.JComboBox;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.filechooser.FileNameExtensionFilter;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.io.File;
import java.io.IOException;
import java.nio.file.Path;
import java.util.List;

/**
 * Reports screen displaying formatted setlist diagnostics, rough transition warnings,
 * runtime summaries, and plain-text (.txt) file export via JFileChooser.
 */
public class ReportsPanel extends JPanel {

    private final SetlistService setlistService;
    private final TransitionAnalyzer transitionAnalyzer;
    private final ReportService reportService;

    private final JComboBox<Setlist> setlistComboBox = new JComboBox<>();
    private final StyledButton refreshBtn = new StyledButton("Refresh Report", StyledButton.Variant.SECONDARY);
    private final StyledButton exportBtn = new StyledButton("Export Report (.txt)", StyledButton.Variant.PRIMARY);
    private final JLabel feedbackLabel = new JLabel(" ");

    private final JLabel runtimeStat = new JLabel("0:00 / 0:00");
    private final JLabel smoothnessStat = new JLabel("—");
    private final JLabel warningsStat = new JLabel("0 warnings");

    private final JTextArea reportPreviewArea = new JTextArea();

    public ReportsPanel(
            SetlistService setlistService,
            TransitionAnalyzer transitionAnalyzer,
            ReportService reportService) {
        this.setlistService = setlistService;
        this.transitionAnalyzer = transitionAnalyzer;
        this.reportService = reportService;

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

        JLabel title = new JLabel("Reports");
        title.setFont(VibeTheme.FONT_PAGE_TITLE);
        title.setForeground(VibeTheme.TEXT_PRIMARY);

        JLabel subtitle = new JLabel(
                "Review complete setlist order, transition scores, runtime checks, and export readable .txt reports."
        );
        subtitle.setFont(VibeTheme.FONT_BODY);
        subtitle.setForeground(VibeTheme.TEXT_SECONDARY);

        titleGroup.add(title);
        titleGroup.add(Box.createVerticalStrut(4));
        titleGroup.add(subtitle);

        JPanel badgePanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 4));
        badgePanel.setOpaque(false);
        badgePanel.add(PlaceholderPanel.createPillBadge(
                "Plain-Text Export · .txt",
                VibeTheme.ACCENT_LAVENDER_SOFT,
                VibeTheme.ACCENT_LAVENDER
        ));

        headerRow.add(titleGroup, BorderLayout.WEST);
        headerRow.add(badgePanel, BorderLayout.EAST);
        add(headerRow, BorderLayout.NORTH);
    }

    private void buildBody() {
        JPanel body = new JPanel(new BorderLayout(0, 16));
        body.setOpaque(false);

        body.add(createControlsCard(), BorderLayout.NORTH);
        body.add(createPreviewCard(), BorderLayout.CENTER);

        add(body, BorderLayout.CENTER);
    }

    private RoundedPanel createControlsCard() {
        RoundedPanel card = new RoundedPanel(new BorderLayout(0, 12));
        card.setBorder(BorderFactory.createEmptyBorder(20, 22, 18, 22));

        // Selector + Action Buttons
        JPanel topBar = new JPanel(new BorderLayout(12, 0));
        topBar.setOpaque(false);

        UiComponents.styleComboBox(setlistComboBox);
        setlistComboBox.addActionListener(e -> updateReportPreview());

        JPanel buttonGroup = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        buttonGroup.setOpaque(false);
        refreshBtn.addActionListener(e -> {
            updateReportPreview();
            showFeedback("Report preview refreshed.", false);
        });
        exportBtn.addActionListener(e -> handleExportReport());
        buttonGroup.add(refreshBtn);
        buttonGroup.add(exportBtn);

        topBar.add(UiComponents.createFieldLabel("Select Setlist:"), BorderLayout.WEST);
        topBar.add(setlistComboBox, BorderLayout.CENTER);
        topBar.add(buttonGroup, BorderLayout.EAST);
        card.add(topBar, BorderLayout.NORTH);

        // Quick metric strip
        JPanel metricsRow = new JPanel(new GridLayout(1, 3, 12, 0));
        metricsRow.setOpaque(false);
        metricsRow.add(createMetricTile("Runtime / Target", runtimeStat));
        metricsRow.add(createMetricTile("Overall Smoothness", smoothnessStat));
        metricsRow.add(createMetricTile("Flow & Time Warnings", warningsStat));
        card.add(metricsRow, BorderLayout.CENTER);

        feedbackLabel.setFont(VibeTheme.FONT_CAPTION);
        feedbackLabel.setForeground(VibeTheme.TEXT_MUTED);
        card.add(feedbackLabel, BorderLayout.SOUTH);

        return card;
    }

    private RoundedPanel createPreviewCard() {
        RoundedPanel previewCard = new RoundedPanel(new BorderLayout(0, 10));
        previewCard.setBorder(BorderFactory.createEmptyBorder(18, 22, 18, 22));

        JLabel previewHeading = new JLabel("Report Preview");
        previewHeading.setFont(VibeTheme.FONT_SECTION_TITLE);
        previewHeading.setForeground(VibeTheme.TEXT_PRIMARY);
        previewCard.add(previewHeading, BorderLayout.NORTH);

        reportPreviewArea.setEditable(false);
        reportPreviewArea.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 13));
        reportPreviewArea.setBackground(VibeTheme.BG_CARD);
        reportPreviewArea.setForeground(VibeTheme.TEXT_PRIMARY);
        reportPreviewArea.setBorder(BorderFactory.createEmptyBorder(14, 16, 14, 16));
        reportPreviewArea.setLineWrap(false);

        JScrollPane scrollPane = new JScrollPane(reportPreviewArea);
        scrollPane.setBorder(BorderFactory.createLineBorder(VibeTheme.BORDER_SUBTLE, 1));
        scrollPane.getViewport().setBackground(VibeTheme.BG_CARD);
        previewCard.add(scrollPane, BorderLayout.CENTER);

        return previewCard;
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
        refreshBtn.setEnabled(hasSetlists);
        exportBtn.setEnabled(hasSetlists);

        if (hasSetlists) {
            setlistComboBox.setSelectedIndex(indexToSelect);
        }
        updateReportPreview();
    }

    private void updateReportPreview() {
        Setlist selected = (Setlist) setlistComboBox.getSelectedItem();
        if (selected == null) {
            runtimeStat.setText("0:00 / 0:00");
            runtimeStat.setForeground(VibeTheme.TEXT_MUTED);
            smoothnessStat.setText("—");
            smoothnessStat.setForeground(VibeTheme.TEXT_MUTED);
            warningsStat.setText("No setlist");
            warningsStat.setForeground(VibeTheme.TEXT_MUTED);
            reportPreviewArea.setText(reportService.generateReport(null));
            reportPreviewArea.setCaretPosition(0);
            return;
        }

        String timeBalance = TimeFormatUtil.formatRemainingOrOverrun(
                selected.getTargetDurationSeconds(),
                selected.getTotalDurationSeconds()
        );
        runtimeStat.setText(selected.getFormattedTotalDuration() + " (" + timeBalance + ")");
        runtimeStat.setForeground(selected.isOverrun() ? VibeTheme.ACCENT_PINK : VibeTheme.ACCENT_SAGE);

        SetlistAnalysis analysis = transitionAnalyzer.analyzeSetlist(selected);
        if (analysis.getOverallSmoothnessScore() != null) {
            TransitionLabel label = analysis.getOverallLabel();
            smoothnessStat.setText(analysis.getOverallSmoothnessScore() + " / 100 (" + label.getDisplayName() + ")");
            smoothnessStat.setForeground(switch (label) {
                case SMOOTH -> VibeTheme.ACCENT_SAGE;
                case MODERATE -> VibeTheme.ACCENT_LAVENDER_HOVER;
                case ROUGH_JUMP -> VibeTheme.ACCENT_PINK;
            });
        } else {
            smoothnessStat.setText("N/A (< 2 tracks)");
            smoothnessStat.setForeground(VibeTheme.TEXT_MUTED);
        }

        int warningCount = analysis.getRoughJumpCount() + (selected.isOverrun() ? 1 : 0);
        if (warningCount == 0) {
            warningsStat.setText("0 warnings");
            warningsStat.setForeground(VibeTheme.ACCENT_SAGE);
        } else {
            warningsStat.setText(warningCount + (warningCount == 1 ? " warning" : " warnings"));
            warningsStat.setForeground(VibeTheme.ACCENT_PINK);
        }

        reportPreviewArea.setText(reportService.generateReport(selected));
        reportPreviewArea.setCaretPosition(0);
    }

    private void handleExportReport() {
        Setlist selected = (Setlist) setlistComboBox.getSelectedItem();
        if (selected == null) {
            showFeedback("Select a setlist before exporting a report.", true);
            return;
        }

        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Export VibeFlow Report (.txt)");
        chooser.setFileFilter(new FileNameExtensionFilter("Plain Text Files (*.txt)", "txt"));
        chooser.setSelectedFile(new File(reportService.suggestDefaultFileName(selected)));

        int choice = chooser.showSaveDialog(this);
        if (choice != JFileChooser.APPROVE_OPTION) {
            showFeedback("Export cancelled.", false);
            return;
        }

        File chosenFile = chooser.getSelectedFile();
        String fileName = chosenFile.getName();
        if (!fileName.toLowerCase().endsWith(".txt")) {
            chosenFile = new File(chosenFile.getParentFile(), fileName + ".txt");
        }

        try {
            Path targetPath = chosenFile.toPath();
            reportService.exportReportToFile(selected, targetPath);
            showFeedback("Report exported successfully to: " + targetPath.toAbsolutePath(), false);
        } catch (IOException ex) {
            showFeedback("Failed to export report: " + ex.getMessage(), true);
        }
    }

    private void showFeedback(String message, boolean isError) {
        feedbackLabel.setText(message);
        feedbackLabel.setForeground(isError ? VibeTheme.ACCENT_PINK : VibeTheme.ACCENT_SAGE);
    }
}
