package com.vibeflow.ui;

import javax.swing.JPanel;
import java.awt.Color;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.LayoutManager;
import java.awt.RenderingHints;
import java.awt.geom.RoundRectangle2D;

/**
 * A restrained rounded card panel with subtle border and soft shadow.
 */
public class RoundedPanel extends JPanel {

    private final int cornerRadius;
    private Color fillColor;
    private Color borderColor;
    private boolean drawShadow;

    public RoundedPanel() {
        this(VibeTheme.CARD_RADIUS, VibeTheme.BG_CARD, VibeTheme.BORDER_SUBTLE, true);
    }

    public RoundedPanel(LayoutManager layout) {
        this(VibeTheme.CARD_RADIUS, VibeTheme.BG_CARD, VibeTheme.BORDER_SUBTLE, true);
        setLayout(layout);
    }

    public RoundedPanel(int cornerRadius, Color fillColor, Color borderColor, boolean drawShadow) {
        this.cornerRadius = cornerRadius;
        this.fillColor = fillColor;
        this.borderColor = borderColor;
        this.drawShadow = drawShadow;
        setOpaque(false);
    }

    public void setFillColor(Color fillColor) {
        this.fillColor = fillColor;
        repaint();
    }

    public void setBorderColor(Color borderColor) {
        this.borderColor = borderColor;
        repaint();
    }

    public void setDrawShadow(boolean drawShadow) {
        this.drawShadow = drawShadow;
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        try {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            int shadowOffset = drawShadow ? 3 : 0;
            int width = getWidth() - 1;
            int height = getHeight() - 1 - shadowOffset;

            if (width <= 0 || height <= 0) {
                return;
            }

            if (drawShadow) {
                g2.setColor(VibeTheme.SHADOW_SOFT);
                g2.fill(new RoundRectangle2D.Float(1, 2, width - 1, height + 1, cornerRadius, cornerRadius));
            }

            g2.setColor(fillColor);
            g2.fill(new RoundRectangle2D.Float(0, 0, width, height, cornerRadius, cornerRadius));

            if (borderColor != null) {
                g2.setColor(borderColor);
                g2.draw(new RoundRectangle2D.Float(0, 0, width, height, cornerRadius, cornerRadius));
            }
        } finally {
            g2.dispose();
        }
        super.paintComponent(g);
    }
}
