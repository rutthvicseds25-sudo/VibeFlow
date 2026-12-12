package com.vibeflow.ui;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.RoundRectangle2D;
import java.util.List;

/**
 * Clean placeholder panel for modules scheduled in later development stages.
 */
public class PlaceholderPanel extends JPanel {

    public PlaceholderPanel(
            String stageBadge,
            Color badgeBg,
            Color badgeFg,
            String title,
            String subtitle,
            List<String> plannedFeatures,
            Runnable onBackToDashboard) {
        setLayout(new BorderLayout(0, 22));
        setBackground(VibeTheme.BG_CANVAS);
        setBorder(BorderFactory.createEmptyBorder(28, 32, 28, 32));

        // Header
        JPanel headerPanel = new JPanel();
        headerPanel.setLayout(new BoxLayout(headerPanel, BoxLayout.Y_AXIS));
        headerPanel.setOpaque(false);

        JLabel badgeLabel = createPillBadge(stageBadge, badgeBg, badgeFg);
        badgeLabel.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel titleLabel = new JLabel(title);
        titleLabel.setFont(VibeTheme.FONT_PAGE_TITLE);
        titleLabel.setForeground(VibeTheme.TEXT_PRIMARY);
        titleLabel.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel subtitleLabel = new JLabel(subtitle);
        subtitleLabel.setFont(VibeTheme.FONT_BODY);
        subtitleLabel.setForeground(VibeTheme.TEXT_SECONDARY);
        subtitleLabel.setAlignmentX(Component.LEFT_ALIGNMENT);

        headerPanel.add(badgeLabel);
        headerPanel.add(Box.createVerticalStrut(10));
        headerPanel.add(titleLabel);
        headerPanel.add(Box.createVerticalStrut(6));
        headerPanel.add(subtitleLabel);

        add(headerPanel, BorderLayout.NORTH);

        // Center card detailing upcoming functionality
        RoundedPanel contentCard = new RoundedPanel(new BorderLayout(0, 18));
        contentCard.setBorder(BorderFactory.createEmptyBorder(26, 28, 26, 28));

        JPanel cardHeader = new JPanel();
        cardHeader.setLayout(new BoxLayout(cardHeader, BoxLayout.Y_AXIS));
        cardHeader.setOpaque(false);

        JLabel sectionHeading = new JLabel("Planned Module Capabilities");
        sectionHeading.setFont(VibeTheme.FONT_SECTION_TITLE);
        sectionHeading.setForeground(VibeTheme.TEXT_PRIMARY);

        JLabel helperText = new JLabel(
                "This workspace section is prepared in Stage 1 and will be implemented in an upcoming stage."
        );
        helperText.setFont(VibeTheme.FONT_BODY);
        helperText.setForeground(VibeTheme.TEXT_SECONDARY);

        cardHeader.add(sectionHeading);
        cardHeader.add(Box.createVerticalStrut(6));
        cardHeader.add(helperText);

        contentCard.add(cardHeader, BorderLayout.NORTH);

        JPanel checklistPanel = new JPanel();
        checklistPanel.setLayout(new BoxLayout(checklistPanel, BoxLayout.Y_AXIS));
        checklistPanel.setOpaque(false);

        for (String feature : plannedFeatures) {
            JPanel itemRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 6));
            itemRow.setOpaque(false);
            itemRow.setAlignmentX(Component.LEFT_ALIGNMENT);
            itemRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, 36));

            JPanel dot = createAccentDot(badgeFg);
            JLabel itemLabel = new JLabel(feature);
            itemLabel.setFont(VibeTheme.FONT_BODY);
            itemLabel.setForeground(VibeTheme.TEXT_PRIMARY);

            itemRow.add(dot);
            itemRow.add(itemLabel);
            checklistPanel.add(itemRow);
        }

        contentCard.add(checklistPanel, BorderLayout.CENTER);

        JPanel footerPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        footerPanel.setOpaque(false);
        StyledButton backButton = new StyledButton("Back to Dashboard", StyledButton.Variant.SECONDARY);
        backButton.addActionListener(e -> {
            if (onBackToDashboard != null) {
                onBackToDashboard.run();
            }
        });
        footerPanel.add(backButton);
        contentCard.add(footerPanel, BorderLayout.SOUTH);

        JPanel wrapper = new JPanel(new BorderLayout());
        wrapper.setOpaque(false);
        wrapper.add(contentCard, BorderLayout.NORTH);
        add(wrapper, BorderLayout.CENTER);
    }

    public static JLabel createPillBadge(String text, Color bg, Color fg) {
        JLabel label = new JLabel(text) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                try {
                    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    g2.setColor(bg);
                    g2.fill(new RoundRectangle2D.Float(0, 0, getWidth(), getHeight(), 14, 14));
                } finally {
                    g2.dispose();
                }
                super.paintComponent(g);
            }
        };
        label.setFont(VibeTheme.FONT_BADGE);
        label.setForeground(fg);
        label.setOpaque(false);
        label.setBorder(BorderFactory.createEmptyBorder(4, 10, 4, 10));
        return label;
    }

    private static JPanel createAccentDot(Color color) {
        JPanel dot = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2 = (Graphics2D) g.create();
                try {
                    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    g2.setColor(color);
                    g2.fillOval(0, 2, 8, 8);
                } finally {
                    g2.dispose();
                }
            }
        };
        dot.setOpaque(false);
        dot.setPreferredSize(new Dimension(10, 12));
        return dot;
    }
}
