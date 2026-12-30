package projektant.listeners;

import java.awt.Component;
import java.awt.Dimension;
import java.awt.event.KeyEvent;
import java.awt.event.KeyListener;
import java.lang.reflect.InvocationTargetException;

import projektant.Globals;
import projektant.PMainWindow;
import projektant.PropertiesPanel;
import projektant.component.helpers.ComponentsInterface;
import projektant.enums.Directions;
import projektant.services.UndoService;

public class KeyCheck implements KeyListener {
	public KeyCheck() {}
	@Override
	public void keyPressed(KeyEvent e) {}
	@Override
	public void keyReleased(KeyEvent e) {
		switch (e.getKeyCode()) {
		case KeyEvent.VK_F12:
			Globals.mainWindow.toggleFullscreen();
			break;
		case KeyEvent.VK_DELETE:
			UndoService.execute(() -> {
				Globals.activeComponent = null;
				Globals.lastBorderSet = Directions.NONE;
				for (ComponentsInterface l : Globals.selectionList) {
					Globals.content.remove((Component) l);
					Globals.componentList.remove((ComponentsInterface) l);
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
			break;
		case KeyEvent.VK_PAGE_UP:
			if ((e.getModifiersEx() & KeyEvent.CTRL_DOWN_MASK) != 0) {
				Globals.zoomLevel += 0.25;
				Dimension size = Globals.page.getSize();
				size.height *= Globals.zoomLevel;
				size.width *= Globals.zoomLevel;
				Globals.content.setPreferredSize(new Dimension(size.width, size.height));
				PMainWindow.scrollPanel.revalidate();
				PMainWindow.scrollPanel.repaint();
			}
			break;
		case KeyEvent.VK_PAGE_DOWN:
			if ((e.getModifiersEx() & KeyEvent.CTRL_DOWN_MASK) != 0) {
				Globals.zoomLevel -= 0.25;
				if (Globals.zoomLevel <= 0)
					Globals.zoomLevel = 0.25;
				Dimension size = Globals.page.getSize();
				size.height *= Globals.zoomLevel;
				size.width *= Globals.zoomLevel;
				Globals.content.setPreferredSize(new Dimension(size.width, size.height));
				PMainWindow.scrollPanel.revalidate();
				PMainWindow.scrollPanel.repaint();
			}
			break;
		case KeyEvent.VK_UP:
			if ((e.getModifiersEx() & KeyEvent.CTRL_DOWN_MASK) != 0) {
				UndoService.execute(() -> {
					for (ComponentsInterface l : Globals.selectionList) {
						l.setY(l.getY() - Globals.resizeMoveStep);
					}
					PMainWindow.scrollPanel.repaint();
				});
			} else if ((e.getModifiersEx() & KeyEvent.SHIFT_DOWN_MASK) != 0) {
				UndoService.execute(() -> {
					for (ComponentsInterface l : Globals.selectionList) {
						l.setHeight(l.getHeight() - Globals.resizeMoveStep);
					}
					PMainWindow.scrollPanel.repaint();
				});
			}
			break;
		case KeyEvent.VK_DOWN:
			if ((e.getModifiersEx() & KeyEvent.CTRL_DOWN_MASK) != 0) {
				UndoService.execute(() -> {
					for (ComponentsInterface l : Globals.selectionList) {
						l.setY(l.getY() + Globals.resizeMoveStep);
					}
					PMainWindow.scrollPanel.repaint();
				});
			} else if ((e.getModifiersEx() & KeyEvent.SHIFT_DOWN_MASK) != 0) {
				UndoService.execute(() -> {
					for (ComponentsInterface l : Globals.selectionList) {
						l.setHeight(l.getHeight() + Globals.resizeMoveStep);
					}
					PMainWindow.scrollPanel.repaint();
				});
			}
			break;
		case KeyEvent.VK_LEFT:
			if ((e.getModifiersEx() & KeyEvent.CTRL_DOWN_MASK) != 0) {
				UndoService.execute(() -> {
					for (ComponentsInterface l : Globals.selectionList) {
						l.setX(l.getX() - Globals.resizeMoveStep);
					}
					PMainWindow.scrollPanel.repaint();
				});
			} else if ((e.getModifiersEx() & KeyEvent.SHIFT_DOWN_MASK) != 0) {
				UndoService.execute(() -> {
					for (ComponentsInterface l : Globals.selectionList) {
						l.setWidth(l.getWidth() - Globals.resizeMoveStep);
					}
					PMainWindow.scrollPanel.repaint();
				});
			}
			break;
		case KeyEvent.VK_RIGHT:
			if ((e.getModifiersEx() & KeyEvent.CTRL_DOWN_MASK) != 0) {
				UndoService.execute(() -> {
					for (ComponentsInterface l : Globals.selectionList) {
						l.setX(l.getX() + Globals.resizeMoveStep);
					}
					PMainWindow.scrollPanel.repaint();
				});
			} else if ((e.getModifiersEx() & KeyEvent.SHIFT_DOWN_MASK) != 0) {
				UndoService.execute(() -> {
					for (ComponentsInterface l : Globals.selectionList) {
						l.setWidth(l.getWidth() + Globals.resizeMoveStep);
					}
					PMainWindow.scrollPanel.repaint();
				});
			}
			break;
		case KeyEvent.VK_C:
			if ((e.getModifiersEx() & KeyEvent.CTRL_DOWN_MASK) != 0) {
				Globals.copySelection();
			}
			break;
		case KeyEvent.VK_V:
			if ((e.getModifiersEx() & KeyEvent.CTRL_DOWN_MASK) != 0) {
				Globals.pasteSelection();
			}
			break;
		default:
			break;
		}
	}
	@Override
	public void keyTyped(KeyEvent e) {}
}