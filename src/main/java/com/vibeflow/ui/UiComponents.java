package com.vibeflow.ui;

import javax.swing.BorderFactory;
import javax.swing.DefaultListCellRenderer;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.border.Border;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.JTableHeader;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.RoundRectangle2D;

/**
 * Shared Swing styling helpers to keep tables, inputs, and dropdowns visually consistent
 * with {@link VibeTheme}.
 */
public final class UiComponents {

    private UiComponents() {
        // Utility class
    }

    public static JTextField createTextField(int columns) {
        JTextField field = new JTextField(columns);
        styleTextField(field);
        return field;
    }

    public static void styleTextField(JTextField field) {
        field.setFont(VibeTheme.FONT_BODY);
        field.setForeground(VibeTheme.TEXT_PRIMARY);
        field.setBackground(VibeTheme.BG_CARD);
        field.setCaretColor(VibeTheme.ACCENT_LAVENDER_HOVER);
        Border line = BorderFactory.createLineBorder(VibeTheme.BORDER_STRONG, 1, true);
        Border padding = BorderFactory.createEmptyBorder(7, 10, 7, 10);
        field.setBorder(BorderFactory.createCompoundBorder(line, padding));
    }

    public static <T> void styleComboBox(JComboBox<T> comboBox) {
        comboBox.setFont(VibeTheme.FONT_BODY);
        comboBox.setForeground(VibeTheme.TEXT_PRIMARY);
        comboBox.setBackground(VibeTheme.BG_CARD);
        comboBox.setBorder(BorderFactory.createLineBorder(VibeTheme.BORDER_STRONG, 1, true));
        comboBox.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(
                    JList<?> list, Object value, int index, boolean isSelected, boolean cellHasFocus) {
                JLabel label = (JLabel) super.getListCellRendererComponent(
                        list, value, index, isSelected, cellHasFocus);
                label.setFont(VibeTheme.FONT_BODY);
                label.setBorder(BorderFactory.createEmptyBorder(5, 10, 5, 10));
                if (isSelected) {
                    label.setBackground(VibeTheme.ACCENT_LAVENDER_SOFT);
                    label.setForeground(VibeTheme.TEXT_PRIMARY);
                } else {
                    label.setBackground(VibeTheme.BG_CARD);
                    label.setForeground(VibeTheme.TEXT_PRIMARY);
                }
                return label;
            }
        });
    }

    public static void styleTable(JTable table) {
        table.setFont(VibeTheme.FONT_BODY);
        table.setForeground(VibeTheme.TEXT_PRIMARY);
        table.setBackground(VibeTheme.BG_CARD);
        table.setSelectionBackground(VibeTheme.ACCENT_LAVENDER_SOFT);
        table.setSelectionForeground(VibeTheme.TEXT_PRIMARY);
        table.setGridColor(VibeTheme.BORDER_SUBTLE);
        table.setRowHeight(34);
        table.setShowVerticalLines(false);
        table.setShowHorizontalLines(true);
        table.setIntercellSpacing(new Dimension(0, 1));
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setFillsViewportHeight(true);

        JTableHeader header = table.getTableHeader();
        header.setFont(VibeTheme.FONT_BODY_MEDIUM);
        header.setForeground(VibeTheme.TEXT_SECONDARY);
        header.setBackground(VibeTheme.BG_SUBTLE);
        header.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, VibeTheme.BORDER_SUBTLE));
        header.setPreferredSize(new Dimension(header.getPreferredSize().width, 36));
        header.setReorderingAllowed(false);

        DefaultTableCellRenderer cellRenderer = new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(
                    JTable tbl, Object value, boolean isSelected, boolean hasFocus, int row, int column) {
                JLabel label = (JLabel) super.getTableCellRendererComponent(
                        tbl, value, isSelected, false, row, column);
                label.setBorder(BorderFactory.createEmptyBorder(0, 10, 0, 10));
                if (!isSelected) {
                    label.setBackground(row % 2 == 0 ? VibeTheme.BG_CARD : new java.awt.Color(0xFC, 0xFA, 0xF5));
                }
                return label;
            }
        };
        table.setDefaultRenderer(Object.class, cellRenderer);
    }

    public static JScrollPane wrapTable(JTable table) {
        JScrollPane scrollPane = new JScrollPane(table);
        scrollPane.setBorder(BorderFactory.createLineBorder(VibeTheme.BORDER_SUBTLE, 1));
        scrollPane.getViewport().setBackground(VibeTheme.BG_CARD);
        return scrollPane;
    }

    public static JLabel createFieldLabel(String text) {
        JLabel label = new JLabel(text);
        label.setFont(VibeTheme.FONT_CAPTION);
        label.setForeground(VibeTheme.TEXT_SECONDARY);
        return label;
    }

    public static JLabel createPillBadge(String text, Color background, Color foreground) {
        JLabel label = new JLabel(text) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                try {
                    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    g2.setColor(background);
                    g2.fill(new RoundRectangle2D.Float(0, 0, getWidth(), getHeight(), 14, 14));
                } finally {
                    g2.dispose();
                }
                super.paintComponent(g);
            }
        };
        label.setFont(VibeTheme.FONT_BADGE);
        label.setForeground(foreground);
        label.setOpaque(false);
        label.setBorder(BorderFactory.createEmptyBorder(4, 10, 4, 10));
        return label;
    }
}
