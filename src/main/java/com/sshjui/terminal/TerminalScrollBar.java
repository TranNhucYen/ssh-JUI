package com.sshjui.terminal;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.function.BooleanSupplier;
import javax.swing.BoundedRangeModel;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JScrollBar;
import javax.swing.SwingUtilities;
import javax.swing.event.ChangeListener;
import javax.swing.plaf.basic.BasicScrollBarUI;

final class TerminalScrollBar extends JScrollBar {
  private static final int NARROW_WIDTH = 8;
  private static final int HOVER_WIDTH = 16;
  private final BooleanSupplier lightTheme;
  private final ChangeListener modelListener = event -> updateOverflow();
  private boolean overflowing;
  private boolean hovered;

  TerminalScrollBar(BooleanSupplier lightTheme) {
    super(VERTICAL);
    this.lightTheme = lightTheme;
    setOpaque(true);
    ScrollBarUI scrollBarUI = new ScrollBarUI();
    setUI(scrollBarUI);
    setBackground(trackColor());

    MouseAdapter hoverListener = new MouseAdapter() {
      @Override
      public void mouseEntered(MouseEvent event) {
        setHovered(true);
      }

      @Override
      public void mouseExited(MouseEvent event) {
        // Moving between the track and an arrow is still a hover over the scrollbar.
        Point point = SwingUtilities.convertPoint(event.getComponent(), event.getPoint(), TerminalScrollBar.this);
        if (!contains(point)) {
          setHovered(false);
        }
      }
    };
    addMouseListener(hoverListener);
    scrollBarUI.upButton.addMouseListener(hoverListener);
    scrollBarUI.downButton.addMouseListener(hoverListener);

    // JediTerm replaces the initial Swing model with the terminal's scrollback model.
    getModel().addChangeListener(modelListener);
    addPropertyChangeListener("model", event -> {
      ((BoundedRangeModel) event.getOldValue()).removeChangeListener(modelListener);
      ((BoundedRangeModel) event.getNewValue()).addChangeListener(modelListener);
      updateOverflow();
    });
    updateOverflow();
  }

  @Override
  public Dimension getPreferredSize() {
    // JediTerm's layout reserves this width, so zero removes the gutter until scrollback exists.
    return new Dimension(overflowing ? (hovered ? HOVER_WIDTH : NARROW_WIDTH) : 0, 48);
  }

  void refreshTheme() {
    setBackground(trackColor());
    repaint();
  }

  private void updateOverflow() {
    // Model updates can originate from terminal output outside the Swing event thread.
    if (!SwingUtilities.isEventDispatchThread()) {
      SwingUtilities.invokeLater(this::updateOverflow);
      return;
    }
    boolean hasHistory = getMaximum() - getMinimum() > getVisibleAmount();
    if (overflowing != hasHistory) {
      overflowing = hasHistory;
      revalidate();
      repaint();
    }
  }

  private void setHovered(boolean value) {
    if (hovered != value) {
      hovered = value;
      revalidate();
      repaint();
    }
  }

  private Color trackColor() {
    return lightTheme.getAsBoolean() ? new Color(240, 243, 248) : new Color(29, 32, 39);
  }

  private Color thumbColor() {
    if (lightTheme.getAsBoolean()) {
      return hovered ? new Color(110, 130, 149) : new Color(170, 182, 197);
    }
    return hovered ? new Color(126, 138, 153) : new Color(75, 83, 96);
  }

  private final class ScrollBarUI extends BasicScrollBarUI {
    private ArrowButton upButton;
    private ArrowButton downButton;

    @Override
    protected JButton createDecreaseButton(int orientation) {
      upButton = new ArrowButton(true);
      return upButton;
    }

    @Override
    protected JButton createIncreaseButton(int orientation) {
      downButton = new ArrowButton(false);
      return downButton;
    }

    @Override
    protected void paintTrack(Graphics graphics, JComponent component, Rectangle bounds) {
      graphics.setColor(trackColor());
      graphics.fillRect(bounds.x, bounds.y, bounds.width, bounds.height);
    }

    @Override
    protected void paintThumb(Graphics graphics, JComponent component, Rectangle bounds) {
      if (!overflowing || bounds.isEmpty()) {
        return;
      }
      Graphics2D painter = (Graphics2D) graphics.create();
      painter.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
      painter.setColor(thumbColor());
      painter.fillRoundRect(bounds.x + 2, bounds.y + 2, Math.max(1, bounds.width - 4),
          Math.max(1, bounds.height - 4), 6, 6);
      painter.dispose();
    }
  }

  private final class ArrowButton extends JButton {
    private final boolean up;

    ArrowButton(boolean up) {
      this.up = up;
      setOpaque(false);
      setBorderPainted(false);
      setFocusPainted(false);
    }

    @Override
    public Dimension getPreferredSize() {
      return hovered ? new Dimension(HOVER_WIDTH, 14) : new Dimension(0, 0);
    }

    @Override
    protected void paintComponent(Graphics graphics) {
      if (!hovered) {
        return;
      }
      Graphics2D painter = (Graphics2D) graphics.create();
      painter.setColor(trackColor());
      painter.fillRect(0, 0, getWidth(), getHeight());
      painter.setColor(thumbColor());
      int x = getWidth() / 2;
      int y = getHeight() / 2;
      int[] xs = {x - 3, x, x + 3};
      int[] ys = up ? new int[] {y + 2, y - 1, y + 2} : new int[] {y - 2, y + 1, y - 2};
      painter.drawPolyline(xs, ys, 3);
      painter.dispose();
    }
  }
}
