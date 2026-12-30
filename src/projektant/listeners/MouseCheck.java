package projektant.listeners;

import java.awt.Component;
import java.awt.Cursor;
import java.awt.Point;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.MouseWheelEvent;
import java.awt.event.MouseWheelListener;
import java.awt.geom.Rectangle2D;
import java.lang.reflect.InvocationTargetException;

import javax.swing.JPopupMenu;
import javax.swing.JScrollBar;

import projektant.Band;
import projektant.Globals;
import projektant.PMainWindow;
import projektant.PropertiesPanel;
import projektant.component.helpers.ComponentsInterface;
import projektant.enums.Directions;
import projektant.enums.MouseMode;
import projektant.services.UndoService;
import projektant.windows.TextEditorWindow;
import projektant.windows.TextEditorWindow.EditorWindowType;

public class MouseCheck extends MouseAdapter implements MouseWheelListener {
	public static MouseMode mouseMode;
	public static Class<?> selectedComponentMode;
	protected static Rectangle2D selectionRectangle;
	protected static ComponentsInterface lastDoubleClicked;
	protected static int lastRotation;
	private static boolean mDrag = false;
	private static boolean resizeBand = false;
	private static int sX, sY, pX, pY;
	public MouseCheck() {
		sX = 0;
		sY = 0;
		pX = 0;
		pY = 0;
	}
	private void bandResize(Band band, int h) {
		int bY = band.getY();
		if (h < (bY + band.getMinSize()))
			return;
		band.setHeight(h - bY);
		Globals.setPages(true);
	}
	private void checkNearBandEnd(int X, int Y) {
		Globals.activeBand = null;
		Globals.nextBand = null;
		for (Band b : Globals.bandList) {
			if (X >= b.getX() && X <= b.getX() + b.getWidth()) { // in band width
				int bandEnd = b.getY() + b.getHeight();
				if (Y < bandEnd + 5 && Y > bandEnd - 5) {
					if(Globals.activeBand != null) {
						Globals.activeBand.setCursor(Cursor.getDefaultCursor());
					}
					Globals.page.setCursor(Cursor.getPredefinedCursor(Cursor.N_RESIZE_CURSOR));
					b.setCursor(Cursor.getPredefinedCursor(Cursor.N_RESIZE_CURSOR));
					Globals.activeBand = b;
					resizeBand = true;
				}
			}else {
				Globals.nextBand = b;
				b.setCursor(Cursor.getPredefinedCursor(Cursor.N_RESIZE_CURSOR));
				break;
			}
		}
	}
	public void checkNearBandEnd(Point p) {
		checkNearBandEnd((int) (p.x / Globals.zoomLevel), (int) (p.y / Globals.zoomLevel));
	}
	public void componentMove(ComponentsInterface c, int X, int Y) {
		c.setLocation(c.getX() + X, c.getY() + Y);
	}
	public void componentResize(ComponentsInterface c, int X, int Y) {
		c.setSize(c.getWidth() + X, c.getHeight() + Y);
	}
	@SuppressWarnings({ "unlikely-arg-type", "unused" })
	private void displayPopupMenu(int x, int y) {
		JPopupMenu popMenu = new JPopupMenu();
		if (Globals.activeComponent != null) {
			popMenu.add(Globals.trans.getString("DELETE")).addActionListener(e -> {
				UndoService.execute(() -> {
					Globals.activeComponent = null;
					Globals.lastBorderSet = Directions.NONE;
					for (ComponentsInterface l : Globals.selectionList) {
						Globals.content.remove((Component) l);
						Globals.componentList.remove((Component) l);
						l.getBand().componentsList.remove((ComponentsInterface) l);
						l.disposeComponent();
					}
					Globals.selectionList.clear();
					try {
						PropertiesPanel.setPropertiesPanel();
					} catch (IllegalAccessException | IllegalArgumentException | InvocationTargetException e1) {
						e1.printStackTrace();
					}
					Globals.mainWindow.repaint(200);
				});
			});
			popMenu.add(Globals.trans.getString("COPY")).addActionListener(e -> {
				Globals.copySelection();
			});
			popMenu.add(Globals.trans.getString("PASTE")).addActionListener(e -> {
				Globals.pasteSelection();
			});
			if (Globals.activeComponent.gotText()) {
				popMenu.add(Globals.trans.getString("TEXT_EDITOR")).addActionListener(e -> {
					new TextEditorWindow(EditorWindowType.COMPONENT_TEXT);
				});
			}
		} else {
			popMenu.add(Globals.trans.getString("TOGGLE_FULLSCREEN")).addActionListener(e -> {
				Globals.mainWindow.toggleFullscreen();
			});
			popMenu.add(Globals.trans.getString("ZOOM_IN")).addActionListener(e -> {
				Globals.zoomLevel += 0.15;
				int w = (int)(Globals.page.getWidth()*Globals.zoomLevel);
				int h = (int)(Globals.page.getHeight()*Globals.zoomLevel);
				Globals.content.setSize(w, h);
				Globals.content.setPreferredSize(Globals.content.getSize());
			});
			popMenu.add(Globals.trans.getString("ZOOM_OUT")).addActionListener(e -> {
				Globals.zoomLevel -= 0.15;
				if (Globals.zoomLevel <= 0.30)
					Globals.zoomLevel = 0.30;
				int w = (int)(Globals.page.getWidth()*Globals.zoomLevel);
				int h = (int)(Globals.page.getHeight()*Globals.zoomLevel);
				Globals.content.setSize(w, h);
				Globals.content.setPreferredSize(Globals.content.getSize());
			});
			popMenu.add(Globals.trans.getString("PASTE")).addActionListener(e -> {
				Globals.pasteSelection();
			});
			popMenu.add(Globals.trans.getString("ADD_BAND")).addActionListener(e -> {
				UndoService.execute(() -> PMainWindow.addBand(100));
			});
			if (Globals.activeBand != null) {
				popMenu.add(Globals.trans.getString("SQL_EDITOR")).addActionListener(e -> {
					new TextEditorWindow(EditorWindowType.BAND_SQL);
				});
				popMenu.add(Globals.trans.getString("CODE_EDITOR")).addActionListener(e -> {
					new TextEditorWindow(EditorWindowType.BAND_CODE);
				});
				popMenu.add(Globals.trans.getString("DELETE_BAND")).addActionListener(e -> {
					UndoService.execute(() -> {
						Globals.activeComponent = null;
						Globals.lastBorderSet = Directions.NONE;
						for (ComponentsInterface l : Globals.activeBand.componentsList) {
							Globals.content.remove((Component) l);
							Globals.componentList.remove((Component) l);
							l.disposeComponent();
						}
						Globals.selectionList.clear();
						Band removedBand = Globals.activeBand;
						int bindex = Globals.bandList.indexOf(removedBand);
						int bheight = removedBand.getHeight();
						removedBand.setFatherBand(null);
						removedBand.setChildBand(null);
						if (Globals.headerBand == removedBand) Globals.headerBand = null;
						if (Globals.footerBand == removedBand) Globals.footerBand = null;
						if (Globals.pageHeaderBand == removedBand) Globals.pageHeaderBand = null;
						if (Globals.pageFooterBand == removedBand) Globals.pageFooterBand = null;
						Globals.bandList.remove(removedBand);
						Globals.content.remove(removedBand);
						removedBand.disposeComponent();
						Globals.activeBand = null;
						for (int i = bindex; i<Globals.bandList.size(); i++ ) {
							Band band = Globals.bandList.get(i);
							int by = band.getY();
							band.setY(by-bheight);
							for (ComponentsInterface l : band.componentsList) {
								l.setY(l.getY()-bheight);
							}
							for (ComponentsInterface l : Globals.componentList) {
								if (l.getBand() == null) {
									l.setY(l.getY()-bheight);
								}
							}
						}
						try {
							PropertiesPanel.setPropertiesPanel();
						} catch (IllegalAccessException | IllegalArgumentException | InvocationTargetException e1) {
							e1.printStackTrace();
						}
						Globals.orderBands();
						Globals.content.repaint(200);
						Globals.setPages(false);
					});
				});
				popMenu.add(Globals.trans.getString("ADD_BAND_BEFORE")).addActionListener(e -> {
					UndoService.execute(() -> PMainWindow.addBandBefore(100, Globals.activeBand));
				});
				popMenu.add(Globals.trans.getString("ADD_BAND_AFTER")).addActionListener(e -> {
					UndoService.execute(() -> PMainWindow.addBandAfter(100, Globals.activeBand));
				});
			}
			popMenu.add(Globals.trans.getString("EXIT")).addActionListener(e -> {
				System.exit(0);
			});
		}
		popMenu.show(Globals.mainWindow, x + 25, y + 25);
	}
	@Override
	public void mouseClicked(MouseEvent e) {
		super.mouseClicked(e);
		switch (e.getButton()) {
		case MouseEvent.BUTTON1:
			if (e.getClickCount() > 1) {
				if (Globals.activeComponent != null) {
					if (Globals.activeComponent.gotText()) {
						new TextEditorWindow(EditorWindowType.COMPONENT_TEXT);
					}
				}else if(Globals.activeBand != null) {
					new TextEditorWindow(EditorWindowType.BAND_SQL);
				}
			}
			break;
		case MouseEvent.BUTTON3:
			displayPopupMenu(e.getX(), e.getY());
			break;
		default:
			break;
		}
	}
	@Override
	public void mouseDragged(MouseEvent e) {
		mDrag = true;
		UndoService.beginGesture();
		super.mouseDragged(e);
		if (Globals.activeComponent != null) {
			for (ComponentsInterface c : Globals.selectionList) {
				switch (mouseMode) {
				case MOVE:
					componentMove(c, (int) (e.getX() / Globals.zoomLevel) - pX,
							(int) (e.getY() / Globals.zoomLevel) - pY);
					break;
				case RESIZE:
					componentResize(c, (int) (e.getX() / Globals.zoomLevel) - pX,
							(int) (e.getY() / Globals.zoomLevel) - pY);
					break;
				default:
					break;
				}
			}
			if (Globals.selectionList.isEmpty() == false)
				Globals.content.repaint();
			pX = (int) (e.getX() / Globals.zoomLevel);
			pY = (int) (e.getY() / Globals.zoomLevel);
		} else if (Globals.activeBand != null && resizeBand) {
			bandResize(Globals.activeBand, (int) (e.getY() / Globals.zoomLevel));
		} else {
			pX = (int) (e.getX() / Globals.zoomLevel);
			pY = (int) (e.getY() / Globals.zoomLevel);
			selectionRectangle.setRect(pX > sX ? sX : pX, pY > sY ? sY : pY, pX > sX ? (pX - sX) : (sX - pX),
					pY > sY ? (pY - sY) : (sY - pY));
			Globals.setSelectionRectangle(selectionRectangle);
			Globals.selectionList.clear();
			Globals.activeComponent = null;
			Globals.lastBorderSet = Directions.NONE;
			for (ComponentsInterface c : Globals.componentList) {
				if (selectionRectangle.contains(c.getLocation())) {
					Globals.selectionList.add(c);
					c.setBorder(Globals.borderSelected);
				} else {
					c.setBorder(Globals.borderDefault);
				}
			}
			Globals.content.repaint();
		}
	}
	/**
	 * Check if in band
	 *
	 * @param c pointer to band
	 * @param X location X
	 * @param Y location Y
	 * @return returns true or false
	 */
	public boolean mouseIn(Band c, int X, int Y) {
		if (c.contains(X, Y))
			return true;
		return false;
	}
	/**
	 * Check if in band
	 *
	 * @param c pointer to band
	 * @param p point
	 * @return returns true or false
	 */
	public boolean mouseIn(Band c, Point p) {
		return mouseIn(c, (int) (p.x / Globals.zoomLevel), (int) (p.y / Globals.zoomLevel));
	}
	/**
	 * Check if in component
	 *
	 * @param c pointer to component
	 * @param X location X
	 * @param Y location Y
	 * @return returns true or false
	 */
	public boolean mouseIn(ComponentsInterface c, int X, int Y) {
		if (c.contains(X, Y))
			return true;
		return false;
	}
	/**
	 * Check if in component
	 *
	 * @param c pointer to component
	 * @param p point
	 * @return returns true or false
	 */
	public boolean mouseIn(ComponentsInterface c, Point p) {
		return mouseIn(c, (int) (p.x / Globals.zoomLevel), (int) (p.y / Globals.zoomLevel));
	}
	@Override
	public void mousePressed(MouseEvent e) {
		Globals.activeComponent = null;
		Globals.activeBand = null;
		boolean checkChange = true;
		super.mousePressed(e);
		Point p = e.getPoint();
		//System.out.println(p);
		for (ComponentsInterface c : Globals.selectionList) {
			if (mouseIn(c, p)) {
				checkChange = false;
				Globals.activeComponent = c;
				pX = (int) (e.getX() / Globals.zoomLevel);
				pY = (int) (e.getY() / Globals.zoomLevel);
				break;
			}
		}
		if (checkChange) {
			for (ComponentsInterface c : Globals.componentList) {
				if (mouseIn(c, p)) {
					pX = (int) (e.getX() / Globals.zoomLevel);
					pY = (int) (e.getY() / Globals.zoomLevel);
					Globals.selectComponent(c);
					break;
				}
			}
			if (Globals.activeComponent == null /*&& PMainWindow.activeBand == null*/) {
				sX = (int) (e.getX() / Globals.zoomLevel);
				sY = (int) (e.getY() / Globals.zoomLevel);
				pX = sX;
				pY = sY;
				selectionRectangle = new Rectangle2D.Double(sY, sX, 0, 0);
				for (ComponentsInterface c : Globals.selectionList) {
					c.setBorder(Globals.borderDefault);
				}
				Globals.selectionList.clear();
				Globals.content.repaint();
				checkNearBandEnd(p);
				if (Globals.activeBand == null) {
					for (Band b : Globals.bandList) {
						if (mouseIn(b, p)) {
							Globals.activeBand = b;
							break;
						}
					}
				}
			}
		}
	}
	@Override
	public void mouseReleased(MouseEvent e) {
		super.mouseReleased(e);
		resizeBand = false;
		try {
			if (Globals.activeBand != null) {
				Globals.page.setCursor(Cursor.getDefaultCursor());
				Globals.activeBand.setCursor(Cursor.getDefaultCursor());
				if (Globals.nextBand != null) {
					Globals.nextBand.setCursor(Cursor.getDefaultCursor());
				}
			}
			if (Globals.selectionList.size() > 0 && Globals.activeComponent == null)
				Globals.activeComponent = Globals.selectionList.get(Globals.selectionList.size() - 1);
			if (mDrag) {
				selectionRectangle = new Rectangle2D.Double(sY, sX, 0, 0);
				Globals.setSelectionRectangle(selectionRectangle);
				switch (mouseMode) {
				case COMPONENT:
					if ((int) (e.getX() / Globals.zoomLevel) > sX && (int) (e.getY() / Globals.zoomLevel) > sY) {
						PMainWindow.addComponent(0, sX, sY, (int) (e.getX() / Globals.zoomLevel) - sX,
								(int) (e.getY() / Globals.zoomLevel) - sY, selectedComponentMode);
					}
					break;
				default:
					break;
				}
			}
			try {
				PropertiesPanel.setPropertiesPanel();
			} catch (IllegalAccessException | IllegalArgumentException | InvocationTargetException e1) {
				e1.printStackTrace();
			}
		} finally {
			mDrag = false;
			UndoService.endGesture();
		}
	}
	@Override
	public void mouseWheelMoved(MouseWheelEvent e) {
		super.mouseWheelMoved(e);
		if (e.isControlDown()) {
			Globals.zoomLevel -= e.getWheelRotation() * 0.15;
			if (Globals.zoomLevel <= 0.30) {
				Globals.zoomLevel = 0.30;
			}
			int w = (int)(Globals.page.getWidth()*Globals.zoomLevel);
			int h = (int)(Globals.page.getHeight()*Globals.zoomLevel);
			Globals.content.setSize(w, h);
			Globals.content.setPreferredSize(Globals.content.getSize());
		} else {
			JScrollBar scBar;
			if (e.isShiftDown()) {
				scBar = PMainWindow.scrollPanel.getHorizontalScrollBar();
			} else {
				scBar = PMainWindow.scrollPanel.getVerticalScrollBar();
			}
			int moveToValue = scBar.getValue() + (e.getWheelRotation() * 5);
			int max = scBar.getMaximum();
			if (moveToValue <= 0) {
				scBar.setValue(0);
			} else {
				if (moveToValue >= max) {
					scBar.setValue(max);
				} else {
					scBar.setValue(moveToValue);
				}
			}
		}
	}
}