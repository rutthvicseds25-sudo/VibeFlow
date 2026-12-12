package com.vibeflow.ui;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.RoundRectangle2D;

/**
 * Clean, rounded Swing button matching VibeFlow's muted lavender and warm ivory palette.
 */
public class StyledButton extends JButton {

    public enum Variant {
        PRIMARY,
        SECONDARY
    }

    private final Variant variant;
    private boolean hovered = false;

    public StyledButton(String text, Variant variant) {
        super(text);
        this.variant = variant;

        setFont(VibeTheme.FONT_BODY_MEDIUM);
        setFocusPainted(false);
        setBorderPainted(false);
        setContentAreaFilled(false);
        setOpaque(false);
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        setBorder(BorderFactory.createEmptyBorder(10, 18, 10, 18));

        if (variant == Variant.PRIMARY) {
            setForeground(Color.WHITE);
        } else {
            setForeground(VibeTheme.TEXT_PRIMARY);
        }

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

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        try {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            int width = getWidth() - 1;
            int height = getHeight() - 1;

            Color bg;
            Color border = null;
            if (variant == Variant.PRIMARY) {
                if (getModel().isPressed() || hovered) {
                    bg = VibeTheme.ACCENT_LAVENDER_HOVER;
                } else {
                    bg = VibeTheme.ACCENT_LAVENDER;
                }
            } else {
                bg = hovered ? VibeTheme.BG_SUBTLE : VibeTheme.BG_CARD;
                border = hovered ? VibeTheme.ACCENT_LAVENDER : VibeTheme.BORDER_STRONG;
            }

            g2.setColor(bg);
            g2.fill(new RoundRectangle2D.Float(0, 0, width, height, VibeTheme.BUTTON_RADIUS, VibeTheme.BUTTON_RADIUS));

            if (border != null) {
                g2.setColor(border);
                g2.draw(new RoundRectangle2D.Float(0, 0, width, height, VibeTheme.BUTTON_RADIUS, VibeTheme.BUTTON_RADIUS));
            }
        } finally {
            g2.dispose();
        }
        super.paintComponent(g);
    }
}
