package projektant.services;

import java.awt.Component;
import java.io.StringReader;
import java.io.StringWriter;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Deque;
import java.util.List;

import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.transform.Transformer;
import javax.xml.transform.TransformerFactory;
import javax.xml.transform.dom.DOMSource;
import javax.xml.transform.stream.StreamResult;

import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;
import org.xml.sax.InputSource;

import projektant.Band;
import projektant.Globals;
import projektant.PMainWindow;
import projektant.PropertiesPanel;
import projektant.component.helpers.ComponentsInterface;
import projektant.component.helpers.ZIndexComparator;
import projektant.enums.Directions;

/**
 * Snapshot-based undo/redo history for components, bands and page settings.
 * Changes are recorded only by UI actions (via {@link #execute(Runnable)} or
 * gestures), so preview code execution and document loading never pollute the
 * history.
 */
public class UndoService {
	private static final int MAX_HISTORY = 20;
	private static final Deque<Snapshot> undoStack = new ArrayDeque<Snapshot>();
	private static final Deque<Snapshot> redoStack = new ArrayDeque<Snapshot>();
	private static boolean restoring;
	private static int actionDepth;
	private static boolean gestureActive;
	private static Snapshot gestureBefore;

	private static class Snapshot {
		final String xml;
		final int[] selectionIndices;
		final int activeComponentIndex;
		final int activeBandIndex;

		Snapshot(String xml, int[] selectionIndices, int activeComponentIndex, int activeBandIndex) {
			this.xml = xml;
			this.selectionIndices = selectionIndices;
			this.activeComponentIndex = activeComponentIndex;
			this.activeBandIndex = activeBandIndex;
		}

		boolean sameDocument(Snapshot other) {
			return other != null && xml.equals(other.xml);
		}
	}

	public static boolean canUndo() {
		return !undoStack.isEmpty();
	}

	public static boolean canRedo() {
		return !redoStack.isEmpty();
	}

	/** Runs a UI action and records the document state before it if the action changed anything. */
	public static void execute(Runnable action) {
		if (action == null) {
			return;
		}
		if (restoring || actionDepth > 0 || gestureActive) {
			action.run();
			return;
		}
		Snapshot before = capture();
		actionDepth++;
		try {
			action.run();
		} finally {
			actionDepth--;
		}
		commit(before);
	}

	/** Starts a mouse gesture (move/resize); committed once by {@link #endGesture()}. */
	public static void beginGesture() {
		if (restoring || actionDepth > 0 || gestureActive) {
			return;
		}
		gestureBefore = capture();
		gestureActive = true;
	}

	public static void endGesture() {
		if (!gestureActive) {
			return;
		}
		gestureActive = false;
		Snapshot before = gestureBefore;
		gestureBefore = null;
		commit(before);
	}

	public static void undo() {
		if (restoring || undoStack.isEmpty()) {
			return;
		}
		PropertiesPanel.commitPendingEdit();
		if (undoStack.isEmpty()) {
			return;
		}
		Snapshot current = capture();
		Snapshot target = undoStack.pop();
		if (current != null) {
			redoStack.push(current);
			while (redoStack.size() > MAX_HISTORY) {
				redoStack.removeLast();
			}
		}
		restore(target);
		PMainWindow.updateUndoRedoMenu();
	}

	public static void redo() {
		if (restoring || redoStack.isEmpty()) {
			return;
		}
		PropertiesPanel.commitPendingEdit();
		if (redoStack.isEmpty()) {
			return;
		}
		Snapshot current = capture();
		Snapshot target = redoStack.pop();
		if (current != null) {
			undoStack.push(current);
			while (undoStack.size() > MAX_HISTORY) {
				undoStack.removeLast();
			}
		}
		restore(target);
		PMainWindow.updateUndoRedoMenu();
	}

	/** Clears history, e.g. when a new report is opened. */
	public static void reset() {
		undoStack.clear();
		redoStack.clear();
		gestureActive = false;
		gestureBefore = null;
		PMainWindow.updateUndoRedoMenu();
	}

	private static void commit(Snapshot before) {
		if (before == null || restoring) {
			return;
		}
		Snapshot after = capture();
		if (after == null || before.sameDocument(after)) {
			return;
		}
		undoStack.push(before);
		while (undoStack.size() > MAX_HISTORY) {
			undoStack.removeLast();
		}
		redoStack.clear();
		PMainWindow.updateUndoRedoMenu();
	}

	private static Snapshot capture() {
		try {
			Document doc = DocumentBuilderFactory.newInstance().newDocumentBuilder().newDocument();
			Element root = doc.createElement("REPORT");
			Globals.setReportPageAttributes(root);
			doc.appendChild(root);
			for (Band b : Globals.bandList) {
				Element bandElement = b.getAsXMLElement(doc);
				if (bandElement != null) {
					root.appendChild(bandElement);
				}
			}
			for (ComponentsInterface c : Globals.componentList) {
				Element componentElement = c.getAsXMLElement(doc);
				if (componentElement == null) {
					continue;
				}
				componentElement.setAttribute("ZOrder",
						Integer.toString(Globals.content.getComponentZOrder((Component) c)));
				Band band = c.getBand();
				componentElement.setAttribute("BandIndex",
						Integer.toString(band == null ? -1 : Globals.bandList.indexOf(band)));
				componentElement.setAttribute("BandName", band == null || band.getName() == null ? "" : band.getName());
				root.appendChild(componentElement);
			}
			Transformer transformer = TransformerFactory.newInstance().newTransformer();
			StringWriter writer = new StringWriter();
			transformer.transform(new DOMSource(doc), new StreamResult(writer));

			int[] selection = new int[Globals.selectionList.size()];
			for (int i = 0; i < selection.length; i++) {
				selection[i] = Globals.componentList.indexOf(Globals.selectionList.get(i));
			}
			int activeComponentIndex = Globals.activeComponent == null ? -1
					: Globals.componentList.indexOf(Globals.activeComponent);
			int activeBandIndex = Globals.activeBand == null ? -1 : Globals.bandList.indexOf(Globals.activeBand);
			return new Snapshot(writer.toString(), selection, activeComponentIndex, activeBandIndex);
		} catch (Exception e) {
			e.printStackTrace();
			return null;
		}
	}

	private static void clearDocument() {
		Globals.activeComponent = null;
		Globals.activeBand = null;
		Globals.bandPointer = null;
		Globals.headerBand = null;
		Globals.footerBand = null;
		Globals.pageHeaderBand = null;
		Globals.pageFooterBand = null;
		Globals.selectionList.clear();
		List<Component> children = new ArrayList<Component>(Arrays.asList(Globals.content.getComponents()));
		for (Component component : children) {
			if (component instanceof ComponentsInterface) {
				Globals.content.remove(component);
				((ComponentsInterface) component).disposeComponent();
			} else if (component instanceof Band) {
				Band band = (Band) component;
				band.setFatherBand(null);
				band.setChildBand(null);
				Globals.content.remove(component);
				band.disposeComponent();
			}
		}
		Globals.componentList.clear();
		Globals.bandList.clear();
	}

	@SuppressWarnings("unchecked")
	private static void restore(Snapshot snapshot) {
		if (snapshot == null) {
			return;
		}
		restoring = true;
		try {
			PropertiesPanel.commitPendingEdit();
			clearDocument();
			Document doc = DocumentBuilderFactory.newInstance().newDocumentBuilder()
					.parse(new InputSource(new StringReader(snapshot.xml)));
			Globals.parseDocToBands(doc);
			Globals.parseDocToComponents(doc, true, false);

			NodeList componentNodes = doc.getElementsByTagName("COMPONENT");
			int count = Math.min(componentNodes.getLength(), Globals.componentList.size());
			for (int i = 0; i < count; i++) {
				Node node = componentNodes.item(i);
				Node nameNode = node.getAttributes().getNamedItem("Name");
				if (nameNode != null) {
					Globals.componentList.get(i).setName(nameNode.getNodeValue());
				}
			}
			for (Band band : Globals.bandList) {
				band.componentsList.clear();
			}
			for (int i = 0; i < count; i++) {
				Node node = componentNodes.item(i);
				ComponentsInterface component = Globals.componentList.get(i);
				Band targetBand = resolveBand(node);
				component.setBand(targetBand);
				if (targetBand != null) {
					targetBand.add(component);
				}
			}
			for (Band band : Globals.bandList) {
				band.componentsList.sort(new ZIndexComparator());
			}
			Globals.setPages(true);

			Globals.selectionList.clear();
			Globals.activeComponent = null;
			for (int index : snapshot.selectionIndices) {
				if (index >= 0 && index < Globals.componentList.size()) {
					ComponentsInterface component = Globals.componentList.get(index);
					if (!Globals.selectionList.contains(component)) {
						Globals.selectionList.add(component);
						component.setBorder(Globals.borderSelected);
					}
				}
			}
			if (snapshot.activeComponentIndex >= 0 && snapshot.activeComponentIndex < Globals.componentList.size()) {
				Globals.activeComponent = Globals.componentList.get(snapshot.activeComponentIndex);
				Globals.activeComponent.setBorder(Globals.borderSelected);
			}
			if (snapshot.activeBandIndex >= 0 && snapshot.activeBandIndex < Globals.bandList.size()) {
				Globals.activeBand = Globals.bandList.get(snapshot.activeBandIndex);
			}
			Globals.lastBorderSet = Directions.NONE;
			Globals.content.repaint();
			PropertiesPanel.setPropertiesPanel();
		} catch (Exception e) {
			e.printStackTrace();
		} finally {
			restoring = false;
		}
	}

	private static Band resolveBand(Node componentNode) {
		String bandName = null;
		int bandIndex = -1;
		Node nameNode = componentNode.getAttributes().getNamedItem("BandName");
		if (nameNode != null) {
			bandName = nameNode.getNodeValue();
		}
		Node indexNode = componentNode.getAttributes().getNamedItem("BandIndex");
		if (indexNode != null) {
			try {
				bandIndex = Integer.parseInt(indexNode.getNodeValue());
			} catch (NumberFormatException e) {
				bandIndex = -1;
			}
		}
		if (bandName != null && !bandName.isEmpty()) {
			for (Band band : Globals.bandList) {
				if (bandName.equals(band.getName())) {
					return band;
				}
			}
		}
		if (bandIndex >= 0 && bandIndex < Globals.bandList.size()) {
			Band candidate = Globals.bandList.get(bandIndex);
			if (bandName == null || bandName.isEmpty() || bandName.equals(candidate.getName())) {
				return candidate;
			}
		}
		return null;
	}
}
