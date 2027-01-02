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
import java.util.HashMap;
import java.util.Map;

import javax.swing.JMenu;
import javax.swing.JMenuItem;
import javax.swing.JPopupMenu;
import javax.swing.JScrollBar;

import projektant.Band;
import projektant.Globals;
import projektant.PMainWindow;
import projektant.PropertiesPanel;
import projektant.component.helpers.ComponentsInterface;
import projektant.enums.Directions;
import projektant.enums.MouseMode;
import projektant.services.AlignmentService;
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
	private static int pressX, pressY;
	/** Component bounds ({x, y, width, height}) captured at the start of a move/resize drag; the delta is applied absolutely. */
	private final Map<ComponentsInterface, int[]> dragOrigins = new HashMap<ComponentsInterface, int[]>();
	private boolean dragOriginsCaptured = false;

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
					if (Globals.activeBand != null) {
						Globals.activeBand.setCursor(Cursor.getDefaultCursor());
					}
					Globals.page.setCursor(Cursor.getPredefinedCursor(Cursor.N_RESIZE_CURSOR));
					b.setCursor(Cursor.getPredefinedCursor(Cursor.N_RESIZE_CURSOR));
					Globals.activeBand = b;
					resizeBand = true;
				}
			} else {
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

	/** Captures the current bounds of all selected components as the origin of an absolute move/resize drag. */
	private void captureDragOrigins() {
		dragOrigins.clear();
		for (ComponentsInterface c : Globals.selectionList) {
			dragOrigins.put(c, new int[] { c.getX(), c.getY(), c.getWidth(), c.getHeight() });
		}
		dragOriginsCaptured = true;
	}

	@SuppressWarnings({ "unlikely-arg-type", "unused" })
	private void displayPopupMenu(int x, int y) {
		JPopupMenu popMenu = new JPopupMenu();
		Point pasteLocation = new Point((int) (x / Globals.zoomLevel), (int) (y / Globals.zoomLevel));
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
				Globals.pasteSelection(pasteLocation);
			});
			if (Globals.activeComponent.gotText()) {
				popMenu.add(Globals.trans.getString("TEXT_EDITOR")).addActionListener(e -> {
					new TextEditorWindow(EditorWindowType.COMPONENT_TEXT);
				});
			}
			JMenu alignMenu = new JMenu(Globals.trans.getString("ALIGN_COMPONENTS"));
			AlignmentService.AlignMode[] alignModes = AlignmentService.AlignMode.values();
			for (int i = 0; i < alignModes.length; i++) {
				if (i == 3) {
					alignMenu.addSeparator();
				}
				AlignmentService.AlignMode mode = alignModes[i];
				JMenuItem alignItem = new JMenuItem(Globals.trans.getString(mode.getLabelKey()));
				alignItem.setAccelerator(mode.getAccelerator());
				alignItem.addActionListener(e -> AlignmentService.runAlign(mode));
				alignMenu.add(alignItem);
			}
			alignMenu.addSeparator();
			for (AlignmentService.DistributeMode mode : AlignmentService.DistributeMode.values()) {
				JMenuItem distributeItem = new JMenuItem(Globals.trans.getString(mode.getLabelKey()));
				distributeItem.addActionListener(e -> AlignmentService.runDistribute(mode));
				alignMenu.add(distributeItem);
			}
			popMenu.add(alignMenu);
		} else {
			popMenu.add(Globals.trans.getString("TOGGLE_FULLSCREEN")).addActionListener(e -> {
				Globals.mainWindow.toggleFullscreen();
			});
			popMenu.add(Globals.trans.getString("ZOOM_IN")).addActionListener(e -> {
				Globals.zoomLevel += 0.15;
				int w = (int) (Globals.page.getWidth() * Globals.zoomLevel);
				int h = (int) (Globals.page.getHeight() * Globals.zoomLevel);
				Globals.content.setSize(w, h);
				Globals.content.setPreferredSize(Globals.content.getSize());
			});
			popMenu.add(Globals.trans.getString("ZOOM_OUT")).addActionListener(e -> {
				Globals.zoomLevel -= 0.15;
				if (Globals.zoomLevel <= 0.30)
					Globals.zoomLevel = 0.30;
				int w = (int) (Globals.page.getWidth() * Globals.zoomLevel);
				int h = (int) (Globals.page.getHeight() * Globals.zoomLevel);
				Globals.content.setSize(w, h);
				Globals.content.setPreferredSize(Globals.content.getSize());
			});
			popMenu.add(Globals.trans.getString("PASTE")).addActionListener(e -> {
				Globals.pasteSelection(pasteLocation);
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
						for (int i = bindex; i < Globals.bandList.size(); i++) {
							Band band = Globals.bandList.get(i);
							int by = band.getY();
							band.setY(by - bheight);
							for (ComponentsInterface l : band.componentsList) {
								l.setY(l.getY() - bheight);
							}
							for (ComponentsInterface l : Globals.componentList) {
								if (l.getBand() == null) {
									l.setY(l.getY() - bheight);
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
				} else if (Globals.activeBand != null) {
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
			if (mouseMode == MouseMode.MOVE) {
				int curX = (int) (e.getX() / Globals.zoomLevel);
				int curY = (int) (e.getY() / Globals.zoomLevel);
				if (!dragOriginsCaptured) {
					captureDragOrigins();
				}
				int dx = curX - pressX;
				int dy = curY - pressY;
				AlignmentService.SnapResult snap = null;
				if (Globals.snapEnabled && !e.isAltDown() && !dragOrigins.isEmpty()) {
					int minX = Integer.MAX_VALUE, minY = Integer.MAX_VALUE;
					int maxX = Integer.MIN_VALUE, maxY = Integer.MIN_VALUE;
					for (ComponentsInterface c : Globals.selectionList) {
						int[] origin = dragOrigins.get(c);
						if (origin == null) {
							continue;
						}
						minX = Math.min(minX, origin[0]);
						minY = Math.min(minY, origin[1]);
						maxX = Math.max(maxX, origin[0] + origin[2]);
						maxY = Math.max(maxY, origin[1] + origin[3]);
					}
					snap = AlignmentService.computeSnap(minX, minY, maxX - minX, maxY - minY, dx, dy,
							Globals.selectionList);
					dx += snap.dx;
					dy += snap.dy;
				}
				for (ComponentsInterface c : Globals.selectionList) {
					int[] origin = dragOrigins.get(c);
					if (origin != null) {
						c.setLocation(origin[0] + dx, origin[1] + dy);
					}
				}
				if (Globals.content != null) {
					Globals.content.setSnapGuides(snap == null ? null : snap.guideXs,
							snap == null ? null : snap.guideYs);
					Globals.content.setSnapMeasurements(snap == null ? null : snap.measurements);
				}
			} else if (mouseMode == MouseMode.RESIZE) {
				int curX = (int) (e.getX() / Globals.zoomLevel);
				int curY = (int) (e.getY() / Globals.zoomLevel);
				if (!dragOriginsCaptured) {
					captureDragOrigins();
				}
				int dx = curX - pressX;
				int dy = curY - pressY;
				ComponentsInterface ref = dragOrigins.containsKey(Globals.activeComponent)
						? Globals.activeComponent
						: (Globals.selectionList.isEmpty() ? null : Globals.selectionList.get(0));
				int[] refOrigin = ref == null ? null : dragOrigins.get(ref);
				AlignmentService.SnapResult snap = null;
				if (refOrigin != null) {
					int candW = Math.max(1, refOrigin[2] + dx);
					int candH = Math.max(1, refOrigin[3] + dy);
					dx = candW - refOrigin[2];
					dy = candH - refOrigin[3];
					if (Globals.snapEnabled && !e.isAltDown()) {
						snap = AlignmentService.computeResizeSnap(refOrigin[0], refOrigin[1], candW, candH,
								Globals.selectionList);
						dx += snap.dx;
						dy += snap.dy;
					}
					for (ComponentsInterface c : Globals.selectionList) {
						int[] origin = dragOrigins.get(c);
						if (origin != null) {
							c.setSize(Math.max(1, origin[2] + dx), Math.max(1, origin[3] + dy));
						}
					}
				}
				if (Globals.content != null) {
					Globals.content.setSnapGuides(snap == null ? null : snap.guideXs,
							snap == null ? null : snap.guideYs);
					Globals.content.setSnapMeasurements(snap == null ? null : snap.measurements);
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
			updateSelectionRectangle();
			Globals.activeComponent = null;
			Globals.lastBorderSet = Directions.NONE;
			selectComponentsInRectangle(selectionRectangle, e.isControlDown());
			Globals.content.repaint();
		}
	}

	public boolean mouseIn(Band c, int X, int Y) {
		if (c.contains(X, Y))
			return true;
		return false;
	}

	public boolean mouseIn(Band c, Point p) {
		return mouseIn(c, (int) (p.x / Globals.zoomLevel), (int) (p.y / Globals.zoomLevel));
	}

	public boolean mouseIn(ComponentsInterface c, int X, int Y) {
		if (c.contains(X, Y))
			return true;
		return false;
	}

	public boolean mouseIn(ComponentsInterface c, Point p) {
		return mouseIn(c, (int) (p.x / Globals.zoomLevel), (int) (p.y / Globals.zoomLevel));
	}

	/** Returns the topmost (lowest Swing z-order) component at the point, or null. */
	private ComponentsInterface getTopmostComponentAt(Point p) {
		ComponentsInterface best = null;
		int bestZ = Integer.MAX_VALUE;
		for (ComponentsInterface c : Globals.componentList) {
			if (!mouseIn(c, p)) {
				continue;
			}
			int z = Globals.content.getComponentZOrder((Component) c);
			if (best == null || z < bestZ) {
				best = c;
				bestZ = z;
			}
		}
		return best;
	}

	/** Updates the marquee rectangle so it works in any drag direction. */
	private void updateSelectionRectangle() {
		int x = Math.min(pX, sX);
		int y = Math.min(pY, sY);
		int w = Math.abs(pX - sX);
		int h = Math.abs(pY - sY);
		selectionRectangle.setRect(x, y, w, h);
		Globals.setSelectionRectangle(selectionRectangle);
	}

	/** Selects components whose bounds intersect the marquee rectangle (respecting z-order / occlusion). */
	private void selectComponentsInRectangle(Rectangle2D rect, boolean additive) {
		if (!additive) {
			for (ComponentsInterface c : Globals.selectionList) {
				c.setBorder(Globals.borderDefault);
			}
			Globals.selectionList.clear();
		}
		for (ComponentsInterface c : Globals.componentList) {
			if (!rect.intersects(c.getX(), c.getY(), c.getWidth(), c.getHeight())) {
				continue;
			}
			if (isComponentOccluded(c, rect)) {
				continue;
			}
			if (!Globals.selectionList.contains(c)) {
				Globals.selectionList.add(c);
				c.setBorder(Globals.borderSelected);
			}
		}
		for (ComponentsInterface c : Globals.selectionList) {
			c.setBorder(Globals.borderSelected);
		}
	}

	/**
	 * Returns true when the component's intersection with the marquee is fully covered by components
	 * that are above it (lower Swing z-order).
	 */
	private boolean isComponentOccluded(ComponentsInterface c, Rectangle2D rect) {
		Rectangle2D comp = new Rectangle2D.Double(c.getX(), c.getY(), c.getWidth(), c.getHeight());
		Rectangle2D visible = rect.createIntersection(comp);
		if (visible.isEmpty()) {
			return true;
		}
		int z = Globals.content.getComponentZOrder((Component) c);
		for (ComponentsInterface other : Globals.componentList) {
			if (other == c) {
				continue;
			}
			int oz = Globals.content.getComponentZOrder((Component) other);
			if (oz >= z) {
				continue; // not above
			}
			Rectangle2D otherRect = new Rectangle2D.Double(other.getX(), other.getY(), other.getWidth(), other.getHeight());
			Rectangle2D cover = visible.createIntersection(otherRect);
			if (cover.isEmpty()) {
				continue;
			}
			if (cover.getX() <= visible.getX() && cover.getY() <= visible.getY()
					&& cover.getX() + cover.getWidth() >= visible.getX() + visible.getWidth()
					&& cover.getY() + cover.getHeight() >= visible.getY() + visible.getHeight()) {
				return true;
			}
		}
		return false;
	}

	@Override
	public void mousePressed(MouseEvent e) {
		Globals.activeComponent = null;
		Globals.activeBand = null;
		super.mousePressed(e);
		Point p = e.getPoint();
		boolean ctrl = e.isControlDown();
		pX = (int) (e.getX() / Globals.zoomLevel);
		pY = (int) (e.getY() / Globals.zoomLevel);
		pressX = pX;
		pressY = pY;
		dragOrigins.clear();
		dragOriginsCaptured = false;
		if (Globals.content != null) {
			Globals.content.setSnapGuides(null, null);
		}

		// If pressing inside an already-selected component, keep selection for move/resize (unless ctrl-toggle).
		ComponentsInterface hitSelected = null;
		for (ComponentsInterface c : Globals.selectionList) {
			if (mouseIn(c, p)) {
				hitSelected = c;
				break;
			}
		}
		if (hitSelected != null) {
			if (ctrl) {
				// toggle off this component
				Globals.selectionList.remove(hitSelected);
				hitSelected.setBorder(Globals.borderDefault);
				Globals.activeComponent = Globals.selectionList.isEmpty() ? null
						: Globals.selectionList.get(Globals.selectionList.size() - 1);
				Globals.content.repaint();
				return;
			}
			Globals.activeComponent = hitSelected;
			return;
		}

		ComponentsInterface top = getTopmostComponentAt(p);
		if (top != null) {
			if (ctrl) {
				// toggle selection (add), without clearing existing selection
				if (Globals.selectionList.contains(top)) {
					Globals.selectionList.remove(top);
					top.setBorder(Globals.borderDefault);
					Globals.activeComponent = Globals.selectionList.isEmpty() ? null
							: Globals.selectionList.get(Globals.selectionList.size() - 1);
				} else {
					Globals.selectionList.add(top);
					top.setBorder(Globals.borderSelected);
					Globals.activeComponent = top;
				}
				Globals.content.repaint();
				return;
			} else {
				Globals.selectComponent(top);
				return;
			}
		}

		// No component hit: start marquee (or band resize/select)
		sX = pX;
		sY = pY;
		selectionRectangle = new Rectangle2D.Double(sX, sY, 0, 0);
		if (!ctrl) {
			for (ComponentsInterface c : Globals.selectionList) {
				c.setBorder(Globals.borderDefault);
			}
			Globals.selectionList.clear();
		}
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
				selectionRectangle = new Rectangle2D.Double(0, 0, 0, 0);
				Globals.setSelectionRectangle(null);
				switch (mouseMode) {
				case COMPONENT:
					int x1 = Math.min(sX, (int) (e.getX() / Globals.zoomLevel));
					int y1 = Math.min(sY, (int) (e.getY() / Globals.zoomLevel));
					int x2 = Math.max(sX, (int) (e.getX() / Globals.zoomLevel));
					int y2 = Math.max(sY, (int) (e.getY() / Globals.zoomLevel));
					if (x2 > x1 && y2 > y1) {
						PMainWindow.addComponent(0, x1, y1, x2 - x1, y2 - y1, selectedComponentMode);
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
			dragOrigins.clear();
			dragOriginsCaptured = false;
			if (Globals.content != null) {
				Globals.content.setSnapGuides(null, null);
			}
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
