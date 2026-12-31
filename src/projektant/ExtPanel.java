package projektant;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.List;

import javax.swing.JLayeredPane;

import projektant.component.helpers.ComponentsInterface;
import projektant.types.SnapMeasurement;

public class ExtPanel extends JLayeredPane {
	private static final long serialVersionUID = 1L;
	public Rectangle2D selectionRectangle;
	/** X coordinates of vertical snap guide lines shown while dragging components. */
	public final List<Integer> snapGuideXs = new ArrayList<Integer>();
	/** Y coordinates of horizontal snap guide lines shown while dragging components. */
	public final List<Integer> snapGuideYs = new ArrayList<Integer>();
	/** Distance dimension lines shown while dragging/resizing components. */
	public final List<SnapMeasurement> snapMeasurements = new ArrayList<SnapMeasurement>();
	public boolean isZoomed = false;
	public boolean isPreviewZoom = false;
	public boolean isBackground = true;
	public boolean drawGrid = false;
	public boolean isPage = false;
	public boolean drawPageGuides = false;
	public boolean drawMarginWarnings = false;
	public int pageCount = 1;
	public void drawDashedLine(Graphics g, int x1, int y1, int x2, int y2){
		  Graphics2D g2d = (Graphics2D) g.create();
		  BasicStroke dashed = new BasicStroke(1, BasicStroke.CAP_BUTT, BasicStroke.JOIN_BEVEL,
		                                  0, new float[]{4}, 0);
		  g2d.setStroke(dashed);
		  g2d.drawLine(x1, y1, x2, y2);
		  g2d.dispose();
		}
	@Override
	protected void paintComponent(Graphics g) {
		if (isZoomed || isPreviewZoom) {
			double zoomLevel = Globals.zoomLevel;
			if (isPreviewZoom) {
				zoomLevel = Globals.previewZoomLevel;
			}
			((Graphics2D) g).scale(zoomLevel, zoomLevel);
			if(isPreviewZoom) {
				g.setColor(Color.GRAY);
				g.fillRect(0, 0, getWidth(), getHeight());
			}
		}else if(isBackground){
			g.setColor(Color.WHITE);
			g.fillRect(0, 0, getWidth(), getHeight());
		}
		if (drawGrid) {
			int h = this.getHeight();
			int w = this.getWidth();
			g.setColor(new Color(240,240,240));
			int poz = 25; // 5mm
			while(poz < w) {
				drawDashedLine(g, poz, 0, poz, h);
			    poz += 25;
			}
			poz = 25; // 5mm
			while(poz < h) {
				drawDashedLine(g, 0, poz, w, poz);
			    poz += 25;
			}
		}
		if(isPage) {
			int h = this.getHeight();
			int w = this.getWidth();
			int pageBreak = h/pageCount;
			g.setColor(new Color(240,140,140));
			int poz = pageBreak;
			while(poz < h) {
				drawDashedLine(g, 0, poz, w, poz);
			    poz += pageBreak;
			}
		}
		super.paintComponent(g);
		if (selectionRectangle != null) {
			((Graphics2D) g).setColor(new Color(100, 100, 200, 100));
			((Graphics2D) g).fill(selectionRectangle);
		}
	}
	@Override
	protected void paintChildren(Graphics g) {
		super.paintChildren(g);
		if (drawPageGuides || drawMarginWarnings) {
			paintPageGuidesAndWarnings(g);
		}
		if (!snapGuideXs.isEmpty() || !snapGuideYs.isEmpty() || !snapMeasurements.isEmpty()) {
			paintSnapGuides(g);
		}
	}
	/** Draws the snap guide lines over all children while a component is being dragged. */
	private void paintSnapGuides(Graphics g) {
		Graphics2D g2 = (Graphics2D) g.create();
		try {
			g2.setColor(new Color(255, 0, 255, 210));
			int w = getWidth();
			int h = getHeight();
			for (Integer x : snapGuideXs) {
				g2.drawLine(x, 0, x, h);
			}
			for (Integer y : snapGuideYs) {
				g2.drawLine(0, y, w, y);
			}
			if (!snapMeasurements.isEmpty()) {
				g2.setColor(new Color(200, 0, 200, 230));
				int fontSize = Math.max(9, Math.min(24, (int) Math.round(11.0 / Math.max(0.1, Globals.zoomLevel))));
				g2.setFont(new Font("SansSerif", Font.PLAIN, fontSize));
				FontMetrics fm = g2.getFontMetrics();
				for (SnapMeasurement m : snapMeasurements) {
					boolean horizontalLine = m.y1 == m.y2;
					g2.drawLine(m.x1, m.y1, m.x2, m.y2);
					if (horizontalLine) {
						g2.drawLine(m.x1, m.y1 - 4, m.x1, m.y1 + 4);
						g2.drawLine(m.x2, m.y2 - 4, m.x2, m.y2 + 4);
					} else {
						g2.drawLine(m.x1 - 4, m.y1, m.x1 + 4, m.y1);
						g2.drawLine(m.x2 - 4, m.y2, m.x2 + 4, m.y2);
					}
					int tw = fm.stringWidth(m.label);
					int lx = (m.x1 + m.x2) / 2 - tw / 2;
					int baseline = horizontalLine ? m.y1 - 4 : (m.y1 + m.y2) / 2 + fm.getAscent() / 2;
					g2.setColor(new Color(255, 255, 255, 195));
					g2.fillRect(lx - 2, baseline - fm.getAscent() - 1, tw + 4, fm.getHeight() + 2);
					g2.setColor(new Color(160, 0, 160));
					g2.drawString(m.label, lx, baseline);
					g2.setColor(new Color(200, 0, 200, 230));
				}
			}
		} finally {
			g2.dispose();
		}
	}
	/** Replaces the snap guide lines (null clears them, including distance measurements). */
	public void setSnapGuides(List<Integer> xs, List<Integer> ys) {
		snapGuideXs.clear();
		if (xs != null) {
			snapGuideXs.addAll(xs);
		}
		snapGuideYs.clear();
		if (ys != null) {
			snapGuideYs.addAll(ys);
		}
		snapMeasurements.clear();
	}
	/** Replaces the distance dimension lines (null clears them). */
	public void setSnapMeasurements(List<SnapMeasurement> measurements) {
		snapMeasurements.clear();
		if (measurements != null) {
			snapMeasurements.addAll(measurements);
		}
	}
	/** Draws the page margin guides and warnings for components outside the usable page area. */
	private void paintPageGuidesAndWarnings(Graphics g) {
		if (Globals.page == null || Globals.page.pageCount <= 0) {
			return;
		}
		Graphics2D g2 = (Graphics2D) g.create();
		try {
			int pageWidth = Globals.getPageWidthPx();
			int pageHeight = Globals.getOnePageHeightPx();
			int left = Globals.getContentLeftPx();
			int right = pageWidth - Globals.marginRight;
			int topMargin = Globals.marginTop;
			int bottomMargin = Globals.marginBottom;
			int pages = Math.max(1, Globals.page.pageCount);
			boolean hasMargins = Globals.marginLeft > 0 || Globals.marginRight > 0
					|| Globals.marginTop > 0 || Globals.marginBottom > 0;
			for (int i = 0; i < pages; i++) {
				int pageTop = i * pageHeight;
				int contentTop = pageTop + topMargin;
				int contentBottom = pageTop + pageHeight - bottomMargin;
				if (drawPageGuides && hasMargins) {
					g2.setColor(new Color(255, 170, 60, 28));
					if (Globals.marginLeft > 0) {
						g2.fillRect(0, pageTop, Globals.marginLeft, pageHeight);
					}
					if (Globals.marginRight > 0) {
						g2.fillRect(right, pageTop, pageWidth - right, pageHeight);
					}
					if (topMargin > 0) {
						g2.fillRect(left, pageTop, Math.max(0, right - left), topMargin);
					}
					if (bottomMargin > 0) {
						g2.fillRect(left, contentBottom, Math.max(0, right - left), pageTop + pageHeight - contentBottom);
					}
					g2.setColor(new Color(215, 130, 20, 190));
					g2.setStroke(new BasicStroke(1f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_BEVEL, 0f,
							new float[]{5f, 3f}, 0f));
					int boxWidth = Math.max(1, right - left - 1);
					int boxHeight = Math.max(1, contentBottom - contentTop - 1);
					g2.drawRect(left, contentTop, boxWidth, boxHeight);
				}
			}
			if (drawMarginWarnings) {
				g2.setColor(new Color(220, 40, 40, 220));
				g2.setStroke(new BasicStroke(1.5f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_BEVEL, 0f,
						new float[]{4f, 3f}, 0f));
				for (ComponentsInterface c : Globals.componentList) {
					if (!isInsideAnyPageContent(c.getX(), c.getY(), c.getWidth(), c.getHeight(),
							pageWidth, pageHeight, left, right, topMargin, bottomMargin, pages)) {
						g2.drawRect(c.getX() - 1, c.getY() - 1, c.getWidth() + 2, c.getHeight() + 2);
					}
				}
			}
		} finally {
			g2.dispose();
		}
	}
	private static boolean isInsideAnyPageContent(int x, int y, int width, int height,
			int pageWidth, int pageHeight, int left, int right, int topMargin, int bottomMargin, int pages) {
		for (int i = 0; i < pages; i++) {
			int pageTop = i * pageHeight;
			int contentTop = pageTop + topMargin;
			int contentBottom = pageTop + pageHeight - bottomMargin;
			if (x >= left && y >= contentTop && x + width <= right && y + height <= contentBottom) {
				return true;
			}
		}
		return false;
	}
	/**
	 * Set pointer to selection rectangle
	 * @param Rectangle2D r pointer to rectangle
	 */
	public void setSelectionRectangle(Rectangle2D r) {
		selectionRectangle = r;
		getParent().repaint(500);
	}
}