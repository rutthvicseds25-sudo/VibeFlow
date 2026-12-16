package com.vibeflow.ui;

import com.vibeflow.model.Song;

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
import java.util.ArrayList;
import java.util.List;

/**
 * Clean, anti-aliased Java2D chart visualizing the real energy progression (1–10)
 * across tracks in a user's setlist. Displays an empty-state message when no tracks exist.
 */
public class FlowPreviewChart extends JPanel {

    private final List<Song> tracks = new ArrayList<>();

    public FlowPreviewChart() {
        setOpaque(false);
        setPreferredSize(new Dimension(420, 190));
    }

    public void setTracks(List<Song> tracks) {
        this.tracks.clear();
        if (tracks != null) {
            this.tracks.addAll(tracks);
        }
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();
        try {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

            if (tracks.isEmpty()) {
                drawEmptyState(g2);
                return;
            }

            int padLeft = 36;
            int padRight = 24;
            int padTop = 18;
            int padBottom = 32;

            int chartW = getWidth() - padLeft - padRight;
            int chartH = getHeight() - padTop - padBottom;
            if (chartW <= 40 || chartH <= 40) {
                return;
            }

            // Horizontal guide lines for 1–10 energy scale
            g2.setStroke(new BasicStroke(1f));
            g2.setFont(VibeTheme.FONT_CAPTION);
            int[] gridValues = {2, 4, 6, 8, 10};
            for (int val : gridValues) {
                int y = padTop + chartH - (int) ((val / 10.0) * chartH);
                g2.setColor(VibeTheme.BORDER_SUBTLE);
                g2.drawLine(padLeft, y, padLeft + chartW, y);

                g2.setColor(VibeTheme.TEXT_MUTED);
                String label = String.valueOf(val);
                FontMetrics fm = g2.getFontMetrics();
                g2.drawString(label, padLeft - fm.stringWidth(label) - 8, y + 4);
            }

            int count = tracks.size();
            double[] xPoints = new double[count];
            double[] yPoints = new double[count];

            for (int i = 0; i < count; i++) {
                int energy = Math.max(1, Math.min(10, tracks.get(i).getEnergyLevel()));
                xPoints[i] = count == 1
                        ? padLeft + chartW / 2.0
                        : padLeft + (chartW * i) / (double) (count - 1);
                yPoints[i] = padTop + chartH - (energy / 10.0) * chartH;
            }

            if (count > 1) {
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

                g2.setPaint(new GradientPaint(
                        0, padTop, new Color(0x88, 0x76, 0xB3, 45),
                        0, padTop + chartH, new Color(0x88, 0x76, 0xB3, 4)
                ));
                g2.fill(area);

                g2.setColor(VibeTheme.ACCENT_LAVENDER);
                g2.setStroke(new BasicStroke(2.4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g2.draw(curve);
            }

            FontMetrics fm = g2.getFontMetrics();
            for (int i = 0; i < count; i++) {
                double x = xPoints[i];
                double y = yPoints[i];
                int energy = tracks.get(i).getEnergyLevel();

                g2.setColor(VibeTheme.BG_CARD);
                g2.fill(new Ellipse2D.Double(x - 5, y - 5, 10, 10));

                Color nodeColor = (energy >= 8) ? VibeTheme.ACCENT_PINK : VibeTheme.ACCENT_SAGE;
                g2.setColor(nodeColor);
                g2.setStroke(new BasicStroke(2f));
                g2.draw(new Ellipse2D.Double(x - 5, y - 5, 10, 10));

                if (count <= 12 || i == 0 || i == count - 1 || i % 2 == 0) {
                    g2.setColor(VibeTheme.TEXT_SECONDARY);
                    String xLabel = "#" + (i + 1);
                    g2.drawString(xLabel, (int) (x - fm.stringWidth(xLabel) / 2.0), padTop + chartH + 20);
                }
            }
        } finally {
            g2.dispose();
        }
    }

    private void drawEmptyState(Graphics2D g2) {
        g2.setColor(VibeTheme.TEXT_MUTED);
        g2.setFont(VibeTheme.FONT_BODY);
        String msg = "Add songs to a setlist to visualize its live energy progression.";
        FontMetrics fm = g2.getFontMetrics();
        int x = Math.max(12, (getWidth() - fm.stringWidth(msg)) / 2);
        int y = Math.max(24, getHeight() / 2);
        g2.drawString(msg, x, y);
    }
}
