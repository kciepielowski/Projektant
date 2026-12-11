package projektant;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.geom.Rectangle2D;

import javax.swing.JLayeredPane;

public class ExtPanel extends JLayeredPane {
	private static final long serialVersionUID = 1L;
	public Rectangle2D selectionRectangle;
	public boolean isZoomed = false;
	public boolean isPreviewZoom = false;
	public boolean isBackground = true;
	public boolean drawGrid = false;
	public boolean isPage = false;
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
	/**
	 * Set pointer to selection rectangle
	 * @param Rectangle2D r pointer to rectangle
	 */
	public void setSelectionRectangle(Rectangle2D r) {
		selectionRectangle = r;
		getParent().repaint(500);
	}
}