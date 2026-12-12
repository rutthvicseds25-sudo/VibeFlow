package com.vibeflow.ui;

import javax.swing.JPanel;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;

/**
 * Minimal, anti-aliased Java2D chart preview illustrating a Vibe-Flow energy progression curve.
 * Displays sample preview data in Stage 1 before live setlist data is connected in Stage 3+.
 */
public class FlowPreviewChart extends JPanel {

    private static final int[] SAMPLE_ENERGY = {35, 52, 68, 84, 72, 58};
    private static final String[] SAMPLE_LABELS = {"Intro", "Warm", "Build", "Peak", "Drift", "Outro"};

    public FlowPreviewChart() {
        setOpaque(false);
        setPreferredSize(new Dimension(420, 190));
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();
        try {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

            int padLeft = 36;
            int padRight = 22;
            int padTop = 18;
            int padBottom = 32;

            int chartW = getWidth() - padLeft - padRight;
            int chartH = getHeight() - padTop - padBottom;
            if (chartW <= 40 || chartH <= 40) {
                return;
            }

            // Subtle horizontal guide lines
            g2.setStroke(new BasicStroke(1f));
            g2.setFont(VibeTheme.FONT_CAPTION);
            int[] gridValues = {25, 50, 75, 100};
            for (int val : gridValues) {
                int y = padTop + chartH - (int) ((val / 100.0) * chartH);
                g2.setColor(VibeTheme.BORDER_SUBTLE);
                g2.drawLine(padLeft, y, padLeft + chartW, y);

                g2.setColor(VibeTheme.TEXT_MUTED);
                String label = String.valueOf(val);
                FontMetrics fm = g2.getFontMetrics();
                g2.drawString(label, padLeft - fm.stringWidth(label) - 8, y + 4);
            }

            int count = SAMPLE_ENERGY.length;
            double[] xPoints = new double[count];
            double[] yPoints = new double[count];

            for (int i = 0; i < count; i++) {
                xPoints[i] = padLeft + (chartW * i) / (double) (count - 1);
                yPoints[i] = padTop + chartH - (SAMPLE_ENERGY[i] / 100.0) * chartH;
            }

            // Smooth curve path
            Path2D.Double curve = new Path2D.Double();
            Path2D.Double area = new Path2D.Double();
            curve.moveTo(xPoints[0], yPoints[0]);
            area.moveTo(xPoints[0], padTop + chartH);
            area.lineTo(xPoints[0], yPoints[0]);

            for (int i = 0; i < count - 1; i++) {
                double midX = (xPoints[i] + xPoints[i + 1]) / 2.0;
                curve.curveTo(midX, yPoints[i], midX, yPoints[i + 1], xPoints[i + 1], yPoints[i + 1]);
                area.curveTo(midX, yPoints[i], midX, yPoints[i + 1], xPoints[i + 1], yPoints[i + 1]);
            }
            area.lineTo(xPoints[count - 1], padTop + chartH);
            area.closePath();

            // Soft lavender gradient under curve
            g2.setPaint(new GradientPaint(
                    0, padTop, new Color(0x88, 0x76, 0xB3, 45),
                    0, padTop + chartH, new Color(0x88, 0x76, 0xB3, 4)
            ));
            g2.fill(area);

            // Curve stroke
            g2.setColor(VibeTheme.ACCENT_LAVENDER);
            g2.setStroke(new BasicStroke(2.4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.draw(curve);

            // Nodes and x-axis labels
            FontMetrics fm = g2.getFontMetrics();
            for (int i = 0; i < count; i++) {
                double x = xPoints[i];
                double y = yPoints[i];

                g2.setColor(VibeTheme.BG_CARD);
                g2.fill(new Ellipse2D.Double(x - 5, y - 5, 10, 10));

                Color nodeColor = (i == 3) ? VibeTheme.ACCENT_PINK : VibeTheme.ACCENT_SAGE;
                g2.setColor(nodeColor);
                g2.setStroke(new BasicStroke(2f));
                g2.draw(new Ellipse2D.Double(x - 5, y - 5, 10, 10));

                g2.setColor(VibeTheme.TEXT_SECONDARY);
                String xLabel = SAMPLE_LABELS[i];
                g2.drawString(xLabel, (int) (x - fm.stringWidth(xLabel) / 2.0), padTop + chartH + 20);
            }
        } finally {
            g2.dispose();
        }
    }
}
