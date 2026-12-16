package com.vibeflow.ui;

import com.vibeflow.database.DatabaseException;
import com.vibeflow.engine.SetlistOptimizer;
import com.vibeflow.model.OptimizationResult;
import com.vibeflow.model.Setlist;
import com.vibeflow.model.Song;
import com.vibeflow.service.SetlistService;
import com.vibeflow.service.SongService;
import com.vibeflow.service.TransitionAnalyzer;
import com.vibeflow.util.TimeFormatUtil;
import com.vibeflow.util.ValidationException;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.DefaultComboBoxModel;
import javax.swing.DefaultListCellRenderer;
import javax.swing.DefaultListModel;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.table.AbstractTableModel;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.util.ArrayList;
import java.util.List;

/**
 * My Setlists screen supporting creating named setlists, setting target durations,
 * adding/removing tracks from the Song Library, manual reordering, and runtime tracking.
 */
public class SetlistPanel extends JPanel {

    private final SetlistService setlistService;
    private final SongService songService;
    private final SetlistOptimizer setlistOptimizer = new SetlistOptimizer(new TransitionAnalyzer());
    private final Runnable onDataChanged;

    // Left panel controls
    private final JTextField setlistNameField = UiComponents.createTextField(16);
    private final JTextField targetMinutesField = UiComponents.createTextField(6);
    private final JLabel createFeedbackLabel = new JLabel(" ");

    private final DefaultListModel<Setlist> setlistListModel = new DefaultListModel<>();
    private final JList<Setlist> setlistJList = new JList<>(setlistListModel);

    // Right panel controls
    private final JLabel activeSetlistTitle = new JLabel("No Setlist Selected");
    private final JTextField editTargetField = UiComponents.createTextField(5);
    private final StyledButton updateTargetBtn = new StyledButton("Update Target", StyledButton.Variant.SECONDARY);

    private final JLabel trackCountStat = new JLabel("0");
    private final JLabel totalDurationStat = new JLabel("0:00");
    private final JLabel timeBalanceStat = new JLabel("—");

    private final JComboBox<Song> librarySongCombo = new JComboBox<>();
    private final StyledButton addTrackBtn = new StyledButton("Add Track", StyledButton.Variant.PRIMARY);
    private final JLabel trackFeedbackLabel = new JLabel(" ");

    private final TrackTableModel trackTableModel = new TrackTableModel();
    private final JTable trackTable = new JTable(trackTableModel);

    private final StyledButton moveUpBtn = new StyledButton("Move Up", StyledButton.Variant.SECONDARY);
    private final StyledButton moveDownBtn = new StyledButton("Move Down", StyledButton.Variant.SECONDARY);
    private final StyledButton removeTrackBtn = new StyledButton("Remove Track", StyledButton.Variant.SECONDARY);

    private Integer selectedSetlistId = null;

    public SetlistPanel(SetlistService setlistService, SongService songService, Runnable onDataChanged) {
        this.setlistService = setlistService;
        this.songService = songService;
        this.onDataChanged = onDataChanged;

        setLayout(new BorderLayout(0, 20));
        setBackground(VibeTheme.BG_CANVAS);
        setBorder(BorderFactory.createEmptyBorder(28, 32, 28, 32));

        buildHeader();
        buildBody();
        refreshAll();
    }

    private void buildHeader() {
        JPanel headerRow = new JPanel(new BorderLayout());
        headerRow.setOpaque(false);

        JPanel titleGroup = new JPanel();
        titleGroup.setLayout(new BoxLayout(titleGroup, BoxLayout.Y_AXIS));
        titleGroup.setOpaque(false);

        JLabel title = new JLabel("My Setlists");
        title.setFont(VibeTheme.FONT_PAGE_TITLE);
        title.setForeground(VibeTheme.TEXT_PRIMARY);

        JLabel subtitle = new JLabel("Create named setlists, arrange tracks manually, and track stage time limits.");
        subtitle.setFont(VibeTheme.FONT_BODY);
        subtitle.setForeground(VibeTheme.TEXT_SECONDARY);

        titleGroup.add(title);
        titleGroup.add(Box.createVerticalStrut(4));
        titleGroup.add(subtitle);

        JPanel badgePanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 4));
        badgePanel.setOpaque(false);
        badgePanel.add(UiComponents.createPillBadge(
                "SQLite · Persistent",
                VibeTheme.ACCENT_SAGE_SOFT,
                VibeTheme.ACCENT_SAGE
        ));

        headerRow.add(titleGroup, BorderLayout.WEST);
        headerRow.add(badgePanel, BorderLayout.EAST);
        add(headerRow, BorderLayout.NORTH);
    }

    private void buildBody() {
        JPanel body = new JPanel(new BorderLayout(20, 0));
        body.setOpaque(false);

        body.add(createLeftColumn(), BorderLayout.WEST);
        body.add(createRightColumn(), BorderLayout.CENTER);

        add(body, BorderLayout.CENTER);
    }

    private JPanel createLeftColumn() {
        JPanel leftCol = new JPanel(new BorderLayout(0, 16));
        leftCol.setOpaque(false);
        leftCol.setPreferredSize(new Dimension(315, 0));

        // Create Setlist Card
        RoundedPanel createCard = new RoundedPanel(new BorderLayout(0, 10));
        createCard.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));

        JLabel createHeading = new JLabel("New Setlist");
        createHeading.setFont(VibeTheme.FONT_SECTION_TITLE);
        createHeading.setForeground(VibeTheme.TEXT_PRIMARY);
        createCard.add(createHeading, BorderLayout.NORTH);

        JPanel formStack = new JPanel();
        formStack.setLayout(new BoxLayout(formStack, BoxLayout.Y_AXIS));
        formStack.setOpaque(false);

        JLabel nameLabel = UiComponents.createFieldLabel("Setlist Name *");
        nameLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        setlistNameField.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel durLabel = UiComponents.createFieldLabel("Target Duration (minutes) *");
        durLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        targetMinutesField.setText("45");
        targetMinutesField.setAlignmentX(Component.LEFT_ALIGNMENT);

        createFeedbackLabel.setFont(VibeTheme.FONT_CAPTION);
        createFeedbackLabel.setForeground(VibeTheme.TEXT_MUTED);
        createFeedbackLabel.setAlignmentX(Component.LEFT_ALIGNMENT);

        StyledButton createBtn = new StyledButton("Create Setlist", StyledButton.Variant.PRIMARY);
        createBtn.setAlignmentX(Component.LEFT_ALIGNMENT);
        createBtn.addActionListener(e -> handleCreateSetlist());

        formStack.add(nameLabel);
        formStack.add(Box.createVerticalStrut(4));
        formStack.add(setlistNameField);
        formStack.add(Box.createVerticalStrut(10));
        formStack.add(durLabel);
        formStack.add(Box.createVerticalStrut(4));
        formStack.add(targetMinutesField);
        formStack.add(Box.createVerticalStrut(10));
        formStack.add(createFeedbackLabel);
        formStack.add(Box.createVerticalStrut(8));
        formStack.add(createBtn);

        createCard.add(formStack, BorderLayout.CENTER);
        leftCol.add(createCard, BorderLayout.NORTH);

        // Saved Setlists Card
        RoundedPanel listCard = new RoundedPanel(new BorderLayout(0, 12));
        listCard.setBorder(BorderFactory.createEmptyBorder(20, 20, 18, 20));

        JLabel listHeading = new JLabel("Saved Setlists");
        listHeading.setFont(VibeTheme.FONT_SECTION_TITLE);
        listHeading.setForeground(VibeTheme.TEXT_PRIMARY);
        listCard.add(listHeading, BorderLayout.NORTH);

        setlistJList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        setlistJList.setBackground(VibeTheme.BG_CARD);
        setlistJList.setCellRenderer(new SetlistCellRenderer());
        setlistJList.addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                Setlist chosen = setlistJList.getSelectedValue();
                selectedSetlistId = (chosen == null) ? null : chosen.getId();
                refreshActiveSetlistDetails();
            }
        });

        JScrollPane listScroll = new JScrollPane(setlistJList);
        listScroll.setBorder(BorderFactory.createLineBorder(VibeTheme.BORDER_SUBTLE, 1));
        listScroll.getViewport().setBackground(VibeTheme.BG_CARD);
        listCard.add(listScroll, BorderLayout.CENTER);

        JPanel listFooter = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        listFooter.setOpaque(false);
        StyledButton editSetlistBtn = new StyledButton("Edit Selected", StyledButton.Variant.SECONDARY);
        editSetlistBtn.addActionListener(e -> handleEditSetlist());
        StyledButton deleteSetlistBtn = new StyledButton("Delete Selected", StyledButton.Variant.SECONDARY);
        deleteSetlistBtn.setForeground(VibeTheme.ACCENT_PINK);
        deleteSetlistBtn.addActionListener(e -> handleDeleteSetlist());
        listFooter.add(editSetlistBtn);
        listFooter.add(Box.createHorizontalStrut(8));
        listFooter.add(deleteSetlistBtn);
        listCard.add(listFooter, BorderLayout.SOUTH);

        leftCol.add(listCard, BorderLayout.CENTER);
        return leftCol;
    }

    private JPanel createRightColumn() {
        JPanel rightCol = new JPanel(new BorderLayout(0, 16));
        rightCol.setOpaque(false);

        // Top Summary & Add Track Card
        RoundedPanel summaryCard = new RoundedPanel(new BorderLayout(0, 14));
        summaryCard.setBorder(BorderFactory.createEmptyBorder(20, 22, 18, 22));

        JPanel topRow = new JPanel(new BorderLayout(12, 0));
        topRow.setOpaque(false);

        activeSetlistTitle.setFont(VibeTheme.FONT_SECTION_TITLE);
        activeSetlistTitle.setForeground(VibeTheme.TEXT_PRIMARY);

        JPanel targetEditor = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        targetEditor.setOpaque(false);
        targetEditor.add(UiComponents.createFieldLabel("Target (min):"));
        targetEditor.add(editTargetField);
        updateTargetBtn.addActionListener(e -> handleUpdateTarget());
        targetEditor.add(updateTargetBtn);

        topRow.add(activeSetlistTitle, BorderLayout.WEST);
        topRow.add(targetEditor, BorderLayout.EAST);
        summaryCard.add(topRow, BorderLayout.NORTH);

        // Metric strip
        JPanel metricsStrip = new JPanel(new GridLayout(1, 3, 12, 0));
        metricsStrip.setOpaque(false);
        metricsStrip.add(createMetricBox("Tracks", trackCountStat));
        metricsStrip.add(createMetricBox("Total Duration", totalDurationStat));
        metricsStrip.add(createMetricBox("Stage Time Status", timeBalanceStat));
        summaryCard.add(metricsStrip, BorderLayout.CENTER);

        // Add song picker row
        JPanel addRow = new JPanel(new BorderLayout(0, 6));
        addRow.setOpaque(false);

        JPanel pickerControls = new JPanel(new BorderLayout(10, 0));
        pickerControls.setOpaque(false);
        UiComponents.styleComboBox(librarySongCombo);
        addTrackBtn.addActionListener(e -> handleAddTrack());

        pickerControls.add(UiComponents.createFieldLabel("Add Song from Library:"), BorderLayout.WEST);
        pickerControls.add(librarySongCombo, BorderLayout.CENTER);
        pickerControls.add(addTrackBtn, BorderLayout.EAST);

        trackFeedbackLabel.setFont(VibeTheme.FONT_CAPTION);
        trackFeedbackLabel.setForeground(VibeTheme.TEXT_MUTED);

        addRow.add(pickerControls, BorderLayout.NORTH);
        addRow.add(trackFeedbackLabel, BorderLayout.SOUTH);
        summaryCard.add(addRow, BorderLayout.SOUTH);

        rightCol.add(summaryCard, BorderLayout.NORTH);

        // Bottom Tracklist Table Card
        RoundedPanel tableCard = new RoundedPanel(new BorderLayout(0, 12));
        tableCard.setBorder(BorderFactory.createEmptyBorder(20, 22, 18, 22));

        JLabel tableHeading = new JLabel("Track Order");
        tableHeading.setFont(VibeTheme.FONT_SECTION_TITLE);
        tableHeading.setForeground(VibeTheme.TEXT_PRIMARY);
        tableCard.add(tableHeading, BorderLayout.NORTH);

        UiComponents.styleTable(trackTable);
        configureTrackTableColumns();
        tableCard.add(UiComponents.wrapTable(trackTable), BorderLayout.CENTER);

        JPanel controlsBar = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        controlsBar.setOpaque(false);
        StyledButton optimizeBtn = new StyledButton("Auto-Optimize", StyledButton.Variant.PRIMARY);
        optimizeBtn.addActionListener(e -> handleOptimize());
        moveUpBtn.addActionListener(e -> handleMoveTrack(true));
        moveDownBtn.addActionListener(e -> handleMoveTrack(false));
        removeTrackBtn.setForeground(VibeTheme.ACCENT_PINK);
        removeTrackBtn.addActionListener(e -> handleRemoveTrack());

        controlsBar.add(optimizeBtn);
        controlsBar.add(moveUpBtn);
        controlsBar.add(moveDownBtn);
        controlsBar.add(removeTrackBtn);
        tableCard.add(controlsBar, BorderLayout.SOUTH);

        rightCol.add(tableCard, BorderLayout.CENTER);
        return rightCol;
    }

    private JPanel createMetricBox(String labelText, JLabel valueLabel) {
        RoundedPanel box = new RoundedPanel(12, VibeTheme.BG_SUBTLE, VibeTheme.BORDER_SUBTLE, false);
        box.setLayout(new BoxLayout(box, BoxLayout.Y_AXIS));
        box.setBorder(BorderFactory.createEmptyBorder(10, 14, 10, 14));

        JLabel title = new JLabel(labelText);
        title.setFont(VibeTheme.FONT_CAPTION);
        title.setForeground(VibeTheme.TEXT_SECONDARY);

        valueLabel.setFont(VibeTheme.FONT_SECTION_TITLE);
        valueLabel.setForeground(VibeTheme.TEXT_PRIMARY);

        box.add(title);
        box.add(Box.createVerticalStrut(4));
        box.add(valueLabel);
        return box;
    }

    private void configureTrackTableColumns() {
        int[] widths = {42, 180, 130, 65, 90, 72, 74};
        for (int i = 0; i < widths.length && i < trackTable.getColumnModel().getColumnCount(); i++) {
            trackTable.getColumnModel().getColumn(i).setPreferredWidth(widths[i]);
        }
    }

    private void handleCreateSetlist() {
        try {
            Setlist created = setlistService.createSetlist(
                    setlistNameField.getText(),
                    targetMinutesField.getText()
            );
            setlistNameField.setText("");
            selectedSetlistId = created.getId();
            showCreateFeedback("Created \"" + created.getName() + "\".", false);
            refreshAll();
            notifyDataChanged();
        } catch (ValidationException | DatabaseException ex) {
            showCreateFeedback(ex.getMessage(), true);
        }
    }

    private void handleDeleteSetlist() {
        Setlist current = setlistJList.getSelectedValue();
        if (current == null) {
            showCreateFeedback("Select a setlist to delete.", true);
            return;
        }
        try {
            setlistService.deleteSetlist(current.getId());
            selectedSetlistId = null;
            showCreateFeedback("Deleted \"" + current.getName() + "\".", false);
            refreshAll();
            notifyDataChanged();
        } catch (DatabaseException ex) {
            showCreateFeedback("Could not delete setlist: " + ex.getMessage(), true);
        }
    }

    private void handleEditSetlist() {
        Setlist selected = setlistJList.getSelectedValue();
        if (selected == null) {
            showCreateFeedback("Select a setlist to edit.", true);
            return;
        }

        JTextField nameField = UiComponents.createTextField(18);
        nameField.setText(selected.getName());
        JTextField targetField = UiComponents.createTextField(8);
        targetField.setText(String.valueOf(selected.getTargetDurationMinutes()));
        JPanel form = new JPanel(new GridLayout(0, 1, 0, 6));
        form.add(new JLabel("Setlist name"));
        form.add(nameField);
        form.add(new JLabel("Target duration (minutes)"));
        form.add(targetField);
        int choice = JOptionPane.showConfirmDialog(
                this, form, "Edit Setlist", JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE
        );
        if (choice != JOptionPane.OK_OPTION) {
            return;
        }

        try {
            Setlist updated = setlistService.updateSetlist(selected.getId(), nameField.getText(), targetField.getText());
            selectedSetlistId = updated.getId();
            refreshAll();
            notifyDataChanged();
            showCreateFeedback("Updated \"" + updated.getName() + "\".", false);
        } catch (ValidationException | DatabaseException ex) {
            showCreateFeedback("Could not update setlist: " + ex.getMessage(), true);
        }
    }

    private void handleOptimize() {
        if (selectedSetlistId == null) {
            showTrackFeedback("Create or select a setlist first.", true);
            return;
        }
        Setlist setlist = setlistService.findSetlistById(selectedSetlistId);
        OptimizationResult result = setlistOptimizer.optimize(setlist);
        if (result.getOriginalOrder().size() < 2) {
            showTrackFeedback(result.getSummaryMessage(), true);
            return;
        }

        String comparison = "Original flow: "
                + result.getOriginalAnalysis().getOverallSmoothnessScore() + "/100\n"
                + "Optimized flow: "
                + result.getOptimizedAnalysis().getOverallSmoothnessScore() + "/100\n\n"
                + "ORIGINAL ORDER\n" + formatTrackOrder(result.getOriginalOrder())
                + "\nOPTIMIZED ORDER\n" + formatTrackOrder(result.getOptimizedOrder())
                + "\n" + result.getSummaryMessage();
        JTextArea comparisonArea = new JTextArea(comparison, 18, 54);
        comparisonArea.setEditable(false);
        comparisonArea.setLineWrap(true);
        comparisonArea.setWrapStyleWord(true);
        comparisonArea.setBackground(VibeTheme.BG_CARD);
        comparisonArea.setForeground(VibeTheme.TEXT_PRIMARY);
        comparisonArea.setFont(VibeTheme.FONT_BODY);
        int choice = JOptionPane.showOptionDialog(
                this,
                new JScrollPane(comparisonArea),
                "Auto-Optimize · " + setlist.getName(),
                JOptionPane.DEFAULT_OPTION,
                JOptionPane.PLAIN_MESSAGE,
                null,
                new String[]{"Accept Optimized Order", "Keep Current Order"},
                "Accept Optimized Order"
        );
        if (choice != 0) {
            showTrackFeedback("Kept the current song order.", false);
            return;
        }

        try {
            setlistService.applyTrackOrder(setlist.getId(), result.getOptimizedOrder());
            refreshSetlistListOnly();
            refreshActiveSetlistDetails();
            notifyDataChanged();
            showTrackFeedback("Optimized order saved to the database.", false);
        } catch (ValidationException | DatabaseException ex) {
            showTrackFeedback("Could not save optimized order: " + ex.getMessage(), true);
        }
    }

    private static String formatTrackOrder(List<Song> tracks) {
        StringBuilder order = new StringBuilder();
        for (int i = 0; i < tracks.size(); i++) {
            order.append(i + 1).append(". ").append(tracks.get(i).getTitle()).append('\n');
        }
        return order.toString();
    }

    private void handleUpdateTarget() {
        if (selectedSetlistId == null) {
            showTrackFeedback("Create or select a setlist first.", true);
            return;
        }
        try {
            Setlist updated = setlistService.updateTargetDuration(selectedSetlistId, editTargetField.getText());
            refreshSetlistListOnly();
            refreshActiveSetlistDetails();
            notifyDataChanged();
            showTrackFeedback("Updated target duration to " + updated.getTargetDurationMinutes() + " min.", false);
        } catch (ValidationException | DatabaseException ex) {
            showTrackFeedback(ex.getMessage(), true);
        }
    }

    private void handleAddTrack() {
        if (selectedSetlistId == null) {
            showTrackFeedback("Create or select a setlist first.", true);
            return;
        }
        Song selectedSong = (Song) librarySongCombo.getSelectedItem();
        if (selectedSong == null) {
            showTrackFeedback("No songs available in Song Library yet.", true);
            return;
        }
        try {
            setlistService.addSongToSetlist(selectedSetlistId, selectedSong.getId());
            refreshSetlistListOnly();
            refreshActiveSetlistDetails();
            notifyDataChanged();
            showTrackFeedback("Added \"" + selectedSong.getTitle() + "\" to setlist.", false);
        } catch (ValidationException | DatabaseException ex) {
            showTrackFeedback(ex.getMessage(), true);
        }
    }

    private void handleRemoveTrack() {
        if (selectedSetlistId == null) {
            return;
        }
        int row = trackTable.getSelectedRow();
        if (row < 0) {
            showTrackFeedback("Select a track in the table to remove.", true);
            return;
        }
        try {
            setlistService.removeTrackAt(selectedSetlistId, row);
            refreshSetlistListOnly();
            refreshActiveSetlistDetails();
            notifyDataChanged();
            showTrackFeedback("Removed selected track.", false);
        } catch (ValidationException | DatabaseException ex) {
            showTrackFeedback(ex.getMessage(), true);
        }
    }

    private void handleMoveTrack(boolean moveUp) {
        if (selectedSetlistId == null) {
            return;
        }
        int row = trackTable.getSelectedRow();
        if (row < 0) {
            showTrackFeedback("Select a track to reorder.", true);
            return;
        }
        try {
            if (moveUp) {
                setlistService.moveTrackUp(selectedSetlistId, row);
                refreshSetlistListOnly();
                refreshActiveSetlistDetails();
                trackTable.setRowSelectionInterval(row - 1, row - 1);
            } else {
                setlistService.moveTrackDown(selectedSetlistId, row);
                refreshSetlistListOnly();
                refreshActiveSetlistDetails();
                trackTable.setRowSelectionInterval(row + 1, row + 1);
            }
            notifyDataChanged();
            showTrackFeedback("Updated track order.", false);
        } catch (ValidationException | DatabaseException ex) {
            showTrackFeedback(ex.getMessage(), true);
        }
    }

    public void refreshAll() {
        refreshSongPicker();
        refreshSetlistListOnly();
        refreshActiveSetlistDetails();
    }

    private void refreshSongPicker() {
        List<Song> songs = songService.getAllSongs();
        DefaultComboBoxModel<Song> model = new DefaultComboBoxModel<>();
        for (Song song : songs) {
            model.addElement(song);
        }
        librarySongCombo.setModel(model);
        boolean hasSongs = !songs.isEmpty();
        librarySongCombo.setEnabled(hasSongs);
        addTrackBtn.setEnabled(hasSongs && selectedSetlistId != null);
    }

    private void refreshSetlistListOnly() {
        Integer desiredSetlistId = selectedSetlistId;
        List<Setlist> all = setlistService.getAllSetlists();
        setlistListModel.clear();
        int matchIndex = -1;
        for (int i = 0; i < all.size(); i++) {
            Setlist sl = all.get(i);
            setlistListModel.addElement(sl);
            if (desiredSetlistId != null && sl.getId() == desiredSetlistId) {
                matchIndex = i;
            }
        }
        if (matchIndex >= 0) {
            setlistJList.setSelectedIndex(matchIndex);
        } else if (!all.isEmpty()) {
            setlistJList.setSelectedIndex(0);
            selectedSetlistId = all.get(0).getId();
        } else {
            selectedSetlistId = null;
        }
    }

    private void refreshActiveSetlistDetails() {
        Setlist active = (selectedSetlistId == null) ? null : setlistService.findSetlistById(selectedSetlistId);
        boolean hasActive = active != null;

        editTargetField.setEnabled(hasActive);
        updateTargetBtn.setEnabled(hasActive);
        addTrackBtn.setEnabled(hasActive && librarySongCombo.getItemCount() > 0);
        moveUpBtn.setEnabled(hasActive);
        moveDownBtn.setEnabled(hasActive);
        removeTrackBtn.setEnabled(hasActive);

        if (!hasActive) {
            activeSetlistTitle.setText("No Setlist Selected");
            editTargetField.setText("");
            trackCountStat.setText("0");
            totalDurationStat.setText("0:00");
            timeBalanceStat.setText("Create a setlist");
            timeBalanceStat.setForeground(VibeTheme.TEXT_MUTED);
            trackTableModel.setTracks(List.of());
            return;
        }

        activeSetlistTitle.setText(active.getName());
        editTargetField.setText(String.valueOf(active.getTargetDurationMinutes()));
        trackCountStat.setText(String.valueOf(active.getTrackCount()));
        totalDurationStat.setText(active.getFormattedTotalDuration() + " / " + active.getFormattedTargetDuration());

        String balanceText = TimeFormatUtil.formatRemainingOrOverrun(
                active.getTargetDurationSeconds(),
                active.getTotalDurationSeconds()
        );
        timeBalanceStat.setText(balanceText);
        timeBalanceStat.setForeground(active.isOverrun() ? VibeTheme.ACCENT_PINK : VibeTheme.ACCENT_SAGE);

        trackTableModel.setTracks(active.getTracks());
    }

    private void showCreateFeedback(String message, boolean isError) {
        createFeedbackLabel.setText(message);
        createFeedbackLabel.setForeground(isError ? VibeTheme.ACCENT_PINK : VibeTheme.ACCENT_SAGE);
    }

    private void showTrackFeedback(String message, boolean isError) {
        trackFeedbackLabel.setText(message);
        trackFeedbackLabel.setForeground(isError ? VibeTheme.ACCENT_PINK : VibeTheme.ACCENT_SAGE);
    }

    private void notifyDataChanged() {
        if (onDataChanged != null) {
            onDataChanged.run();
        }
    }

    private static class SetlistCellRenderer extends DefaultListCellRenderer {
        @Override
        public Component getListCellRendererComponent(
                JList<?> list, Object value, int index, boolean isSelected, boolean cellHasFocus) {
            JLabel label = (JLabel) super.getListCellRendererComponent(list, value, index, isSelected, false);
            label.setFont(VibeTheme.FONT_BODY);
            label.setBorder(BorderFactory.createEmptyBorder(8, 12, 8, 12));
            if (value instanceof Setlist setlist) {
                label.setText(setlist.getName() + "  ·  " + setlist.getTrackCount()
                        + " tracks (" + setlist.getFormattedTotalDuration() + ")");
            }
            if (isSelected) {
                label.setBackground(VibeTheme.ACCENT_LAVENDER_SOFT);
                label.setForeground(VibeTheme.TEXT_PRIMARY);
            } else {
                label.setBackground(VibeTheme.BG_CARD);
                label.setForeground(VibeTheme.TEXT_PRIMARY);
            }
            return label;
        }
    }

    private static class TrackTableModel extends AbstractTableModel {

        private static final String[] COLUMNS = {
                "#", "Title", "Artist", "BPM", "Key", "Energy", "Duration"
        };

        private final List<Song> tracks = new ArrayList<>();

        void setTracks(List<Song> tracks) {
            this.tracks.clear();
            if (tracks != null) {
                this.tracks.addAll(tracks);
            }
            fireTableDataChanged();
        }

        @Override
        public int getRowCount() {
            return tracks.size();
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
            Song song = tracks.get(rowIndex);
            return switch (columnIndex) {
                case 0 -> rowIndex + 1;
                case 1 -> song.getTitle();
                case 2 -> song.getArtist();
                case 3 -> song.getFormattedBpm();
                case 4 -> song.getMusicalKey() == null ? "Unknown" : song.getMusicalKey().getDisplayName();
                case 5 -> song.getEnergyLevel() + " / 10";
                case 6 -> song.getFormattedDuration();
                default -> "";
            };
        }
    }
}
