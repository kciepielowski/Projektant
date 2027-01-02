package projektant.listeners;

import java.awt.Dimension;
import java.awt.event.KeyEvent;
import java.awt.event.KeyListener;

import projektant.Globals;
import projektant.PMainWindow;
import projektant.component.helpers.ComponentsInterface;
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
			Globals.deleteSelectedComponents();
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
			if (hasOnlyModifiers(e, KeyEvent.CTRL_DOWN_MASK)) {
				UndoService.execute(() -> {
					for (ComponentsInterface l : Globals.selectionList) {
						l.setY(l.getY() - Globals.getResizeMoveStepPx());
					}
					PMainWindow.scrollPanel.repaint();
				});
			} else if (hasOnlyModifiers(e, KeyEvent.SHIFT_DOWN_MASK)) {
				UndoService.execute(() -> {
					for (ComponentsInterface l : Globals.selectionList) {
						l.setHeight(Math.max(1, l.getHeight() - Globals.getResizeMoveStepPx()));
					}
					PMainWindow.scrollPanel.repaint();
				});
			}
			break;
		case KeyEvent.VK_DOWN:
			if (hasOnlyModifiers(e, KeyEvent.CTRL_DOWN_MASK)) {
				UndoService.execute(() -> {
					for (ComponentsInterface l : Globals.selectionList) {
						l.setY(l.getY() + Globals.getResizeMoveStepPx());
					}
					PMainWindow.scrollPanel.repaint();
				});
			} else if (hasOnlyModifiers(e, KeyEvent.SHIFT_DOWN_MASK)) {
				UndoService.execute(() -> {
					for (ComponentsInterface l : Globals.selectionList) {
						l.setHeight(l.getHeight() + Globals.getResizeMoveStepPx());
					}
					PMainWindow.scrollPanel.repaint();
				});
			}
			break;
		case KeyEvent.VK_LEFT:
			if (hasOnlyModifiers(e, KeyEvent.CTRL_DOWN_MASK)) {
				UndoService.execute(() -> {
					for (ComponentsInterface l : Globals.selectionList) {
						l.setX(l.getX() - Globals.getResizeMoveStepPx());
					}
					PMainWindow.scrollPanel.repaint();
				});
			} else if (hasOnlyModifiers(e, KeyEvent.SHIFT_DOWN_MASK)) {
				UndoService.execute(() -> {
					for (ComponentsInterface l : Globals.selectionList) {
						l.setWidth(Math.max(1, l.getWidth() - Globals.getResizeMoveStepPx()));
					}
					PMainWindow.scrollPanel.repaint();
				});
			}
			break;
		case KeyEvent.VK_RIGHT:
			if (hasOnlyModifiers(e, KeyEvent.CTRL_DOWN_MASK)) {
				UndoService.execute(() -> {
					for (ComponentsInterface l : Globals.selectionList) {
						l.setX(l.getX() + Globals.getResizeMoveStepPx());
					}
					PMainWindow.scrollPanel.repaint();
				});
			} else if (hasOnlyModifiers(e, KeyEvent.SHIFT_DOWN_MASK)) {
				UndoService.execute(() -> {
					for (ComponentsInterface l : Globals.selectionList) {
						l.setWidth(l.getWidth() + Globals.getResizeMoveStepPx());
					}
					PMainWindow.scrollPanel.repaint();
				});
			}
			break;
		default:
			break;
		}
	}
	private static boolean hasOnlyModifiers(KeyEvent e, int modifiers) {
		int relevant = KeyEvent.CTRL_DOWN_MASK | KeyEvent.SHIFT_DOWN_MASK
				| KeyEvent.ALT_DOWN_MASK | KeyEvent.META_DOWN_MASK;
		return (e.getModifiersEx() & relevant) == modifiers;
	}
	@Override
	public void keyTyped(KeyEvent e) {}
}