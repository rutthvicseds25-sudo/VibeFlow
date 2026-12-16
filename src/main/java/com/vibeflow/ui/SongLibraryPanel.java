package com.vibeflow.ui;

import com.vibeflow.database.DatabaseException;
import com.vibeflow.enums.MusicalKey;
import com.vibeflow.enums.SongSortOption;
import com.vibeflow.model.Song;
import com.vibeflow.service.SongService;
import com.vibeflow.util.ValidationException;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.AbstractTableModel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.util.ArrayList;
import java.util.List;

/**
 * Song Library screen supporting adding, editing, deleting, searching, and sorting tracks.
 */
public class SongLibraryPanel extends JPanel {

    private final SongService songService;
    private final Runnable onDataChanged;

    private final SongTableModel tableModel = new SongTableModel();
    private final JTable songTable = new JTable(tableModel);

    // Form fields
    private final JLabel formHeadingLabel = new JLabel("Add New Song");
    private final JTextField titleField = UiComponents.createTextField(18);
    private final JTextField artistField = UiComponents.createTextField(18);
    private final JTextField bpmField = UiComponents.createTextField(8);
    private final JComboBox<MusicalKey> keyComboBox = new JComboBox<>(MusicalKey.values());
    private final JTextField energyField = UiComponents.createTextField(8);
    private final JTextField minutesField = UiComponents.createTextField(4);
    private final JTextField secondsField = UiComponents.createTextField(4);
    private final JTextField genreField = UiComponents.createTextField(18);

    private final JLabel feedbackLabel = new JLabel(" ");
    private final StyledButton submitButton = new StyledButton("Add Song", StyledButton.Variant.PRIMARY);
    private final StyledButton clearButton = new StyledButton("Clear", StyledButton.Variant.SECONDARY);

    // Search & sort controls
    private final JTextField searchField = UiComponents.createTextField(18);
    private final JComboBox<SongSortOption> sortComboBox = new JComboBox<>(SongSortOption.values());
    private final JLabel countLabel = new JLabel("0 songs in library");

    private Integer editingSongId = null;

    public SongLibraryPanel(SongService songService, Runnable onDataChanged) {
        this.songService = songService;
        this.onDataChanged = onDataChanged;

        setLayout(new BorderLayout(0, 20));
        setBackground(VibeTheme.BG_CANVAS);
        setBorder(BorderFactory.createEmptyBorder(28, 32, 28, 32));

        buildHeader();
        buildBody();
        refreshTable();
    }

    private void buildHeader() {
        JPanel headerRow = new JPanel(new BorderLayout());
        headerRow.setOpaque(false);

        JPanel titleGroup = new JPanel();
        titleGroup.setLayout(new BoxLayout(titleGroup, BoxLayout.Y_AXIS));
        titleGroup.setOpaque(false);

        JLabel title = new JLabel("Song Library");
        title.setFont(VibeTheme.FONT_PAGE_TITLE);
        title.setForeground(VibeTheme.TEXT_PRIMARY);

        JLabel subtitle = new JLabel("Manage tracks with BPM, musical key, energy level (1–10), and duration.");
        subtitle.setFont(VibeTheme.FONT_BODY);
        subtitle.setForeground(VibeTheme.TEXT_SECONDARY);

        titleGroup.add(title);
        titleGroup.add(Box.createVerticalStrut(4));
        titleGroup.add(subtitle);

        JPanel rightGroup = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 4));
        rightGroup.setOpaque(false);

        JLabel tempBadge = UiComponents.createPillBadge(
                "SQLite · Persistent",
                VibeTheme.ACCENT_SAGE_SOFT,
                VibeTheme.ACCENT_SAGE
        );

        StyledButton sampleBtn = new StyledButton("Load Sample Songs", StyledButton.Variant.SECONDARY);
        sampleBtn.addActionListener(e -> handleLoadSampleSongs());

        rightGroup.add(tempBadge);
        rightGroup.add(sampleBtn);

        headerRow.add(titleGroup, BorderLayout.WEST);
        headerRow.add(rightGroup, BorderLayout.EAST);
        add(headerRow, BorderLayout.NORTH);
    }

    private void buildBody() {
        JPanel body = new JPanel(new BorderLayout(20, 0));
        body.setOpaque(false);

        body.add(createFormCard(), BorderLayout.WEST);
        body.add(createTableCard(), BorderLayout.CENTER);

        add(body, BorderLayout.CENTER);
    }

    private RoundedPanel createFormCard() {
        RoundedPanel formCard = new RoundedPanel(new BorderLayout(0, 14));
        formCard.setPreferredSize(new Dimension(340, 0));
        formCard.setBorder(BorderFactory.createEmptyBorder(22, 22, 22, 22));

        formHeadingLabel.setFont(VibeTheme.FONT_SECTION_TITLE);
        formHeadingLabel.setForeground(VibeTheme.TEXT_PRIMARY);
        formCard.add(formHeadingLabel, BorderLayout.NORTH);

        JPanel fieldsPanel = new JPanel(new GridBagLayout());
        fieldsPanel.setOpaque(false);
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.weightx = 1.0;
        gbc.gridx = 0;

        UiComponents.styleComboBox(keyComboBox);

        int row = 0;
        row = addFieldRow(fieldsPanel, gbc, row, "Song Title *", titleField);
        row = addFieldRow(fieldsPanel, gbc, row, "Artist *", artistField);

        // BPM and Energy side by side
        gbc.gridy = row++;
        gbc.insets = new Insets(8, 0, 4, 0);
        JPanel splitLabels = new JPanel(new java.awt.GridLayout(1, 2, 10, 0));
        splitLabels.setOpaque(false);
        splitLabels.add(UiComponents.createFieldLabel("BPM *"));
        splitLabels.add(UiComponents.createFieldLabel("Energy (1–10) *"));
        fieldsPanel.add(splitLabels, gbc);

        gbc.gridy = row++;
        gbc.insets = new Insets(0, 0, 4, 0);
        JPanel splitInputs = new JPanel(new java.awt.GridLayout(1, 2, 10, 0));
        splitInputs.setOpaque(false);
        bpmField.setToolTipText("Positive tempo, e.g. 120");
        energyField.setToolTipText("Whole number from 1 to 10");
        splitInputs.add(bpmField);
        splitInputs.add(energyField);
        fieldsPanel.add(splitInputs, gbc);

        row = addFieldRow(fieldsPanel, gbc, row, "Musical Key *", keyComboBox);

        // Duration Min : Sec
        gbc.gridy = row++;
        gbc.insets = new Insets(8, 0, 4, 0);
        fieldsPanel.add(UiComponents.createFieldLabel("Duration (Min : Sec) *"), gbc);

        gbc.gridy = row++;
        gbc.insets = new Insets(0, 0, 4, 0);
        JPanel durationPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        durationPanel.setOpaque(false);
        minutesField.setPreferredSize(new Dimension(74, 34));
        secondsField.setPreferredSize(new Dimension(74, 34));
        minutesField.setToolTipText("Minutes (>= 0)");
        secondsField.setToolTipText("Seconds (0–59)");
        JLabel colonLabel = new JLabel(":");
        colonLabel.setFont(VibeTheme.FONT_BODY_MEDIUM);
        colonLabel.setForeground(VibeTheme.TEXT_SECONDARY);
        JLabel hintLabel = new JLabel("mm : ss");
        hintLabel.setFont(VibeTheme.FONT_CAPTION);
        hintLabel.setForeground(VibeTheme.TEXT_MUTED);
        durationPanel.add(minutesField);
        durationPanel.add(colonLabel);
        durationPanel.add(secondsField);
        durationPanel.add(Box.createHorizontalStrut(4));
        durationPanel.add(hintLabel);
        fieldsPanel.add(durationPanel, gbc);

        row = addFieldRow(fieldsPanel, gbc, row, "Genre (Optional)", genreField);

        // Spacer to push form controls cleanly toward top
        gbc.gridy = row;
        gbc.weighty = 1.0;
        gbc.fill = GridBagConstraints.BOTH;
        fieldsPanel.add(Box.createVerticalGlue(), gbc);

        formCard.add(fieldsPanel, BorderLayout.CENTER);

        // Bottom feedback + buttons
        JPanel footer = new JPanel();
        footer.setLayout(new BoxLayout(footer, BoxLayout.Y_AXIS));
        footer.setOpaque(false);

        feedbackLabel.setFont(VibeTheme.FONT_CAPTION);
        feedbackLabel.setForeground(VibeTheme.TEXT_MUTED);
        feedbackLabel.setBorder(BorderFactory.createEmptyBorder(0, 0, 10, 0));

        JPanel buttonRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        buttonRow.setOpaque(false);
        submitButton.addActionListener(e -> handleSubmit());
        clearButton.addActionListener(e -> resetForm(true));

        buttonRow.add(submitButton);
        buttonRow.add(clearButton);

        footer.add(feedbackLabel);
        footer.add(buttonRow);
        formCard.add(footer, BorderLayout.SOUTH);

        return formCard;
    }

    private int addFieldRow(
            JPanel panel,
            GridBagConstraints gbc,
            int row,
            String labelText,
            java.awt.Component input) {
        gbc.gridy = row++;
        gbc.weighty = 0;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.insets = new Insets(8, 0, 4, 0);
        panel.add(UiComponents.createFieldLabel(labelText), gbc);

        gbc.gridy = row++;
        gbc.insets = new Insets(0, 0, 4, 0);
        panel.add(input, gbc);
        return row;
    }

    private RoundedPanel createTableCard() {
        RoundedPanel tableCard = new RoundedPanel(new BorderLayout(0, 14));
        tableCard.setBorder(BorderFactory.createEmptyBorder(22, 22, 20, 22));

        // Toolbar: Search + Sort
        JPanel toolbar = new JPanel(new BorderLayout(12, 0));
        toolbar.setOpaque(false);

        JPanel searchGroup = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        searchGroup.setOpaque(false);
        searchField.setToolTipText("Search by song title or artist");
        searchField.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                refreshTable();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                refreshTable();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                refreshTable();
            }
        });

        StyledButton clearSearchBtn = new StyledButton("Clear", StyledButton.Variant.SECONDARY);
        clearSearchBtn.addActionListener(e -> searchField.setText(""));

        searchGroup.add(UiComponents.createFieldLabel("Search:"));
        searchGroup.add(searchField);
        searchGroup.add(clearSearchBtn);

        JPanel sortGroup = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        sortGroup.setOpaque(false);
        UiComponents.styleComboBox(sortComboBox);
        sortComboBox.addActionListener(e -> refreshTable());
        sortGroup.add(UiComponents.createFieldLabel("Sort:"));
        sortGroup.add(sortComboBox);

        toolbar.add(searchGroup, BorderLayout.WEST);
        toolbar.add(sortGroup, BorderLayout.EAST);
        tableCard.add(toolbar, BorderLayout.NORTH);

        // Song Table
        UiComponents.styleTable(songTable);
        configureColumnWidths();
        tableCard.add(UiComponents.wrapTable(songTable), BorderLayout.CENTER);

        // Footer: count + edit/delete actions
        JPanel bottomBar = new JPanel(new BorderLayout());
        bottomBar.setOpaque(false);

        countLabel.setFont(VibeTheme.FONT_CAPTION);
        countLabel.setForeground(VibeTheme.TEXT_SECONDARY);

        JPanel actionGroup = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        actionGroup.setOpaque(false);

        StyledButton editBtn = new StyledButton("Edit Selected", StyledButton.Variant.SECONDARY);
        editBtn.addActionListener(e -> handleLoadSelectedForEdit());

        StyledButton deleteBtn = new StyledButton("Delete Selected", StyledButton.Variant.SECONDARY);
        deleteBtn.setForeground(VibeTheme.ACCENT_PINK);
        deleteBtn.addActionListener(e -> handleDeleteSelected());

        actionGroup.add(editBtn);
        actionGroup.add(deleteBtn);

        bottomBar.add(countLabel, BorderLayout.WEST);
        bottomBar.add(actionGroup, BorderLayout.EAST);
        tableCard.add(bottomBar, BorderLayout.SOUTH);

        return tableCard;
    }

    private void configureColumnWidths() {
        int[] widths = {44, 175, 135, 65, 92, 74, 74, 105};
        for (int i = 0; i < widths.length && i < songTable.getColumnModel().getColumnCount(); i++) {
            songTable.getColumnModel().getColumn(i).setPreferredWidth(widths[i]);
        }
    }

    private void handleSubmit() {
        try {
            if (editingSongId == null) {
                Song created = songService.addSong(
                        titleField.getText(),
                        artistField.getText(),
                        bpmField.getText(),
                        (MusicalKey) keyComboBox.getSelectedItem(),
                        energyField.getText(),
                        minutesField.getText(),
                        secondsField.getText(),
                        genreField.getText()
                );
                resetForm(false);
                showFeedback("Added \"" + created.getTitle() + "\" (ID #" + created.getId() + ").", false);
            } else {
                Song updated = songService.updateSong(
                        editingSongId,
                        titleField.getText(),
                        artistField.getText(),
                        bpmField.getText(),
                        (MusicalKey) keyComboBox.getSelectedItem(),
                        energyField.getText(),
                        minutesField.getText(),
                        secondsField.getText(),
                        genreField.getText()
                );
                resetForm(false);
                showFeedback("Updated \"" + updated.getTitle() + "\".", false);
            }
            refreshTable();
            notifyDataChanged();
        } catch (ValidationException | DatabaseException ex) {
            showFeedback(ex.getMessage(), true);
        }
    }

    private void handleLoadSelectedForEdit() {
        int row = songTable.getSelectedRow();
        if (row < 0) {
            showFeedback("Select a song in the table to edit.", true);
            return;
        }
        Song song = tableModel.getSongAt(row);
        editingSongId = song.getId();
        formHeadingLabel.setText("Edit Song #" + song.getId());
        submitButton.setText("Save Changes");
        clearButton.setText("Cancel Edit");

        titleField.setText(song.getTitle());
        artistField.setText(song.getArtist());
        bpmField.setText(song.getFormattedBpm());
        keyComboBox.setSelectedItem(song.getMusicalKey());
        energyField.setText(String.valueOf(song.getEnergyLevel()));
        minutesField.setText(String.valueOf(song.getMinutesPart()));
        secondsField.setText(String.valueOf(song.getSecondsPart()));
        genreField.setText(song.getGenre());

        showFeedback("Editing \"" + song.getTitle() + "\".", false);
    }

    private void handleDeleteSelected() {
        int row = songTable.getSelectedRow();
        if (row < 0) {
            showFeedback("Select a song in the table to delete.", true);
            return;
        }
        Song song = tableModel.getSongAt(row);
        try {
            boolean deleted = songService.deleteSong(song.getId());
            if (deleted) {
                if (editingSongId != null && editingSongId == song.getId()) {
                    resetForm(false);
                }
                refreshTable();
                notifyDataChanged();
                showFeedback("Deleted \"" + song.getTitle() + "\" from the library.", false);
            }
        } catch (DatabaseException ex) {
            showFeedback("Could not delete song: " + ex.getMessage(), true);
        }
    }

    private void handleLoadSampleSongs() {
        int added;
        try {
            added = songService.loadSampleCatalogIfEmpty();
        } catch (DatabaseException ex) {
            showFeedback("Could not load sample songs: " + ex.getMessage(), true);
            return;
        }
        if (added == 0) {
            showFeedback("Sample songs only load when the library is empty.", true);
            return;
        }
        refreshTable();
        notifyDataChanged();
        showFeedback("Loaded " + added + " sample tracks for demonstration.", false);
    }

    private void resetForm(boolean clearFeedback) {
        editingSongId = null;
        formHeadingLabel.setText("Add New Song");
        submitButton.setText("Add Song");
        clearButton.setText("Clear");

        titleField.setText("");
        artistField.setText("");
        bpmField.setText("");
        keyComboBox.setSelectedIndex(0);
        energyField.setText("");
        minutesField.setText("");
        secondsField.setText("");
        genreField.setText("");

        if (clearFeedback) {
            feedbackLabel.setText(" ");
            feedbackLabel.setForeground(VibeTheme.TEXT_MUTED);
        }
    }

    private void showFeedback(String message, boolean isError) {
        feedbackLabel.setText(message);
        feedbackLabel.setForeground(isError ? VibeTheme.ACCENT_PINK : VibeTheme.ACCENT_SAGE);
    }

    public void refreshTable() {
        String query = searchField.getText();
        SongSortOption sortOption = (SongSortOption) sortComboBox.getSelectedItem();
        List<Song> filtered = songService.searchAndSort(query, sortOption);
        tableModel.setSongs(filtered);

        int total = songService.getSongCount();
        if (query != null && !query.isBlank()) {
            countLabel.setText("Showing " + filtered.size() + " of " + total + " songs");
        } else {
            countLabel.setText(total + (total == 1 ? " song in library" : " songs in library"));
        }
    }

    private void notifyDataChanged() {
        if (onDataChanged != null) {
            onDataChanged.run();
        }
    }

    private static class SongTableModel extends AbstractTableModel {

        private static final String[] COLUMNS = {
                "ID", "Title", "Artist", "BPM", "Key", "Energy", "Duration", "Genre"
        };

        private final List<Song> songs = new ArrayList<>();

        void setSongs(List<Song> songs) {
            this.songs.clear();
            if (songs != null) {
                this.songs.addAll(songs);
            }
            fireTableDataChanged();
        }

        Song getSongAt(int row) {
            return songs.get(row);
        }

        @Override
        public int getRowCount() {
            return songs.size();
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
            Song song = songs.get(rowIndex);
            return switch (columnIndex) {
                case 0 -> song.getId();
                case 1 -> song.getTitle();
                case 2 -> song.getArtist();
                case 3 -> song.getFormattedBpm();
                case 4 -> song.getMusicalKey() == null ? "Unknown" : song.getMusicalKey().getDisplayName();
                case 5 -> song.getEnergyLevel() + " / 10";
                case 6 -> song.getFormattedDuration();
                case 7 -> song.getGenre().isEmpty() ? "—" : song.getGenre();
                default -> "";
            };
        }
    }
}
