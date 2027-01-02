package projektant.services;

import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import javax.swing.KeyStroke;

import projektant.Band;
import projektant.Globals;
import projektant.PMainWindow;
import projektant.component.helpers.ComponentsInterface;
import projektant.types.SnapMeasurement;

/**
 * Alignment of the current selection and snapping of dragged components.
 * Horizontal operations (X axis) treat the whole selection as one group; vertical operations
 * (Y axis) work per band (components are grouped by {@link ComponentsInterface#getBand()}),
 * using the bounding box of each group as the reference. Snapping adjusts a drag
 * delta so that an edge/center of the dragged selection's bounding box lands on an
 * edge/center of another component, a band/page-margin edge, or the drawing grid.
 * Coordinates are absolute pixels in {@code Globals.content} (unzoomed).
 */
public class AlignmentService {
	/** Grid step in px, matching the grid drawn by ExtPanel (5 mm). */
	private static final int GRID_STEP_PX = 5 * Globals.PX_PER_MM;
	/** Distance hints are shown for nearest neighbours at most this far away (px). */
	private static final int MAX_MEASURED_GAP_PX = 200;

	public enum AlignMode {
		LEFT("ALIGN_TO_LEFT", KeyStroke.getKeyStroke(KeyEvent.VK_LEFT,
				InputEvent.CTRL_DOWN_MASK | InputEvent.SHIFT_DOWN_MASK)),
		CENTER_H("ALIGN_CENTER_H", null),
		RIGHT("ALIGN_TO_RIGHT", KeyStroke.getKeyStroke(KeyEvent.VK_RIGHT,
				InputEvent.CTRL_DOWN_MASK | InputEvent.SHIFT_DOWN_MASK)),
		TOP("ALIGN_TO_TOP", KeyStroke.getKeyStroke(KeyEvent.VK_UP,
				InputEvent.CTRL_DOWN_MASK | InputEvent.SHIFT_DOWN_MASK)),
		CENTER_V("ALIGN_CENTER_V", null),
		BOTTOM("ALIGN_TO_BOTTOM", KeyStroke.getKeyStroke(KeyEvent.VK_DOWN,
				InputEvent.CTRL_DOWN_MASK | InputEvent.SHIFT_DOWN_MASK));

		private final String labelKey;
		private final KeyStroke accelerator;

		AlignMode(String labelKey, KeyStroke accelerator) {
			this.labelKey = labelKey;
			this.accelerator = accelerator;
		}

		public String getLabelKey() {
			return labelKey;
		}

		public KeyStroke getAccelerator() {
			return accelerator;
		}
	}

	/** Equal-gap distribution of the selection along one axis. */
	public enum DistributeMode {
		HORIZONTAL("DISTRIBUTE_HORIZONTAL"),
		VERTICAL("DISTRIBUTE_VERTICAL");

		private final String labelKey;

		DistributeMode(String labelKey) {
			this.labelKey = labelKey;
		}

		public String getLabelKey() {
			return labelKey;
		}
	}

	/** Result of a snap computation: correction to add to the drag delta and the guide lines to draw. */
	public static class SnapResult {
		public int dx;
		public int dy;
		public final List<Integer> guideXs = new ArrayList<Integer>();
		public final List<Integer> guideYs = new ArrayList<Integer>();
		public final List<SnapMeasurement> measurements = new ArrayList<SnapMeasurement>();
	}

	/** Runs an alignment as a single undoable action and refreshes the properties panel. */
	public static void runAlign(AlignMode mode) {
		runWithUndo(() -> alignSelection(mode));
	}

	/** Runs a distribution as a single undoable action and refreshes the properties panel. */
	public static void runDistribute(DistributeMode mode) {
		runWithUndo(() -> distributeSelection(mode));
	}

	private static void runWithUndo(Runnable action) {
		UndoService.execute(() -> {
			action.run();
			if (Globals.content != null) {
				Globals.content.repaint();
			}
		});
		PMainWindow.refreshPropertiesPanel();
	}

	/** Groups the selection by band (the null band forms its own group), preserving selection order. */
	private static Map<Band, List<ComponentsInterface>> groupSelectionByBand() {
		Map<Band, List<ComponentsInterface>> groups = new LinkedHashMap<Band, List<ComponentsInterface>>();
		for (ComponentsInterface c : Globals.selectionList) {
			List<ComponentsInterface> group = groups.get(c.getBand());
			if (group == null) {
				group = new ArrayList<ComponentsInterface>();
				groups.put(c.getBand(), group);
			}
			group.add(c);
		}
		return groups;
	}

	/**
	 * Returns the groups to operate on: for a horizontal (X-axis) operation the whole selection
	 * forms a single group regardless of band membership, for a vertical (Y-axis) operation the
	 * selection is grouped by band. Groups preserve selection order.
	 */
	private static List<List<ComponentsInterface>> groupsForOperation(boolean horizontal) {
		if (horizontal) {
			List<List<ComponentsInterface>> groups = new ArrayList<List<ComponentsInterface>>();
			if (!Globals.selectionList.isEmpty()) {
				groups.add(new ArrayList<ComponentsInterface>(Globals.selectionList));
			}
			return groups;
		}
		return new ArrayList<List<ComponentsInterface>>(groupSelectionByBand().values());
	}

	/**
	 * Aligns the selection to its bounding box. Horizontal modes (LEFT, CENTER_H, RIGHT) treat
	 * the whole selection as one group regardless of band; vertical modes (TOP, CENTER_V, BOTTOM)
	 * align per band, because Y coordinates are band-relative. Groups with fewer than two
	 * components are left unchanged.
	 * The caller is responsible for undo handling (see {@link #runAlign(AlignMode)}).
	 */
	public static void alignSelection(AlignMode mode) {
		boolean horizontal = mode == AlignMode.LEFT || mode == AlignMode.CENTER_H || mode == AlignMode.RIGHT;
		for (List<ComponentsInterface> group : groupsForOperation(horizontal)) {
			if (group.size() < 2) {
				continue;
			}
			int minX = Integer.MAX_VALUE, minY = Integer.MAX_VALUE;
			int maxX = Integer.MIN_VALUE, maxY = Integer.MIN_VALUE;
			for (ComponentsInterface c : group) {
				minX = Math.min(minX, c.getX());
				minY = Math.min(minY, c.getY());
				maxX = Math.max(maxX, c.getX() + c.getWidth());
				maxY = Math.max(maxY, c.getY() + c.getHeight());
			}
			for (ComponentsInterface c : group) {
				switch (mode) {
				case LEFT:
					c.setX(minX);
					break;
				case RIGHT:
					c.setX(maxX - c.getWidth());
					break;
				case CENTER_H:
					c.setX((minX + maxX) / 2 - c.getWidth() / 2);
					break;
				case TOP:
					c.setY(minY);
					break;
				case BOTTOM:
					c.setY(maxY - c.getHeight());
					break;
				case CENTER_V:
					c.setY((minY + maxY) / 2 - c.getHeight() / 2);
					break;
				default:
					break;
				}
			}
		}
	}

	/**
	 * Distributes the selection with equal gaps along one axis: the span from the first
	 * component's leading edge to the last component's trailing edge is kept, only the gaps
	 * become equal. A horizontal distribution treats the whole selection as one group
	 * regardless of band; a vertical distribution works per band, because Y coordinates are
	 * band-relative. Groups with fewer than three components are left unchanged.
	 * The caller is responsible for undo handling (see {@link #runDistribute(DistributeMode)}).
	 */
	public static void distributeSelection(DistributeMode mode) {
		boolean horizontal = mode == DistributeMode.HORIZONTAL;
		for (List<ComponentsInterface> group : groupsForOperation(horizontal)) {
			if (group.size() < 3) {
				continue;
			}
			List<ComponentsInterface> sorted = new ArrayList<ComponentsInterface>(group);
			sorted.sort(horizontal
					? Comparator.comparingInt(ComponentsInterface::getX).thenComparingInt(ComponentsInterface::getY)
					: Comparator.comparingInt(ComponentsInterface::getY).thenComparingInt(ComponentsInterface::getX));
			int spanMin = horizontal ? sorted.get(0).getX() : sorted.get(0).getY();
			int spanMax = Integer.MIN_VALUE;
			int sumSizes = 0;
			for (ComponentsInterface c : sorted) {
				int size = horizontal ? c.getWidth() : c.getHeight();
				sumSizes += size;
				spanMax = Math.max(spanMax, (horizontal ? c.getX() : c.getY()) + size);
			}
			double gap = (double) (spanMax - spanMin - sumSizes) / (sorted.size() - 1);
			double cursor = spanMin;
			for (ComponentsInterface c : sorted) {
				if (horizontal) {
					c.setX((int) Math.round(cursor));
					cursor += c.getWidth() + gap;
				} else {
					c.setY((int) Math.round(cursor));
					cursor += c.getHeight() + gap;
				}
			}
		}
	}

	/** Snap threshold in unzoomed px, roughly constant (6 px) on screen at any zoom level. */
	public static int snapThresholdPx() {
		double zoom = Globals.zoomLevel;
		if (zoom <= 0) {
			return 6;
		}
		return Math.max(2, Math.min(12, (int) Math.round(6.0 / zoom)));
	}

	/** Snap targets and band membership for one snap computation. */
	private static class SnapContext {
		final Set<ComponentsInterface> movingSet;
		final Set<Band> movingBands;
		final List<int[]> targetsX = new ArrayList<int[]>(); // {value, priority}
		final List<int[]> targetsY = new ArrayList<int[]>();

		SnapContext(List<ComponentsInterface> moving) {
			movingSet = new HashSet<ComponentsInterface>(moving);
			movingBands = new HashSet<Band>();
			for (ComponentsInterface c : moving) {
				movingBands.add(c.getBand());
			}
			// X axis: edges/centers of any other component, then content-box edges, then grid (in bestCorrection).
			for (ComponentsInterface c : Globals.componentList) {
				if (movingSet.contains(c)) {
					continue;
				}
				targetsX.add(new int[] { c.getX(), 0 });
				targetsX.add(new int[] { c.getX() + c.getWidth() / 2, 0 });
				targetsX.add(new int[] { c.getX() + c.getWidth(), 0 });
			}
			if (Globals.page != null) {
				int left = Globals.getContentLeftPx();
				int right = Globals.getPageWidthPx() - Globals.marginRight;
				targetsX.add(new int[] { left, 1 });
				targetsX.add(new int[] { (left + right) / 2, 1 });
				targetsX.add(new int[] { right, 1 });
			}
			// Y axis: edges/centers of components in the same bands, then those bands' edges, then grid.
			for (ComponentsInterface c : Globals.componentList) {
				if (movingSet.contains(c) || !movingBands.contains(c.getBand())) {
					continue;
				}
				targetsY.add(new int[] { c.getY(), 0 });
				targetsY.add(new int[] { c.getY() + c.getHeight() / 2, 0 });
				targetsY.add(new int[] { c.getY() + c.getHeight(), 0 });
			}
			for (Band band : movingBands) {
				if (band == null) {
					continue;
				}
				int top = band.getY();
				int bottom = top + band.getHeight();
				targetsY.add(new int[] { top, 1 });
				targetsY.add(new int[] { (top + bottom) / 2, 1 });
				targetsY.add(new int[] { bottom, 1 });
			}
		}
	}

	/**
	 * Computes the snap correction for a drag delta applied to a bounding box
	 * originally at ({@code bboxX}, {@code bboxY}) with size ({@code bboxW} x {@code bboxH}).
	 * X targets may come from any band, Y targets only from bands present in {@code moving}
	 * (including the null-band group), because Y coordinates are band-relative in meaning.
	 * The result also carries distance hints to the nearest neighbours of the moved box.
	 */
	public static SnapResult computeSnap(int bboxX, int bboxY, int bboxW, int bboxH, int deltaX, int deltaY,
			List<ComponentsInterface> moving) {
		SnapResult result = new SnapResult();
		if (moving == null || moving.isEmpty()) {
			return result;
		}
		int threshold = snapThresholdPx();
		SnapContext context = new SnapContext(moving);
		int[] anchorsX = { bboxX + deltaX, bboxX + deltaX + bboxW / 2, bboxX + deltaX + bboxW };
		int[] bestX = bestCorrection(anchorsX, context.targetsX, threshold);
		if (bestX != null) {
			result.dx = bestX[0];
			result.guideXs.add(bestX[1]);
		}
		int[] anchorsY = { bboxY + deltaY, bboxY + deltaY + bboxH / 2, bboxY + deltaY + bboxH };
		int[] bestY = bestCorrection(anchorsY, context.targetsY, threshold);
		if (bestY != null) {
			result.dy = bestY[0];
			result.guideYs.add(bestY[1]);
		}
		addDistanceMeasurements(result, bboxX + deltaX + result.dx, bboxY + deltaY + result.dy, bboxW, bboxH,
				context);
		return result;
	}

	/**
	 * Computes the snap correction for a resize drag: the candidate right/bottom edges of the
	 * reference component at ({@code refX}, {@code refY}) with candidate size
	 * ({@code candW} x {@code candH}) are snapped like in {@link #computeSnap}.
	 * The returned correction is added to the resize delta applied to all resized components.
	 * Distance hints are measured from the corrected reference rectangle.
	 */
	public static SnapResult computeResizeSnap(int refX, int refY, int candW, int candH,
			List<ComponentsInterface> moving) {
		SnapResult result = new SnapResult();
		if (moving == null || moving.isEmpty()) {
			return result;
		}
		int threshold = snapThresholdPx();
		SnapContext context = new SnapContext(moving);
		int[] bestX = bestCorrection(new int[] { refX + candW }, context.targetsX, threshold);
		if (bestX != null) {
			result.dx = bestX[0];
			result.guideXs.add(bestX[1]);
		}
		int[] bestY = bestCorrection(new int[] { refY + candH }, context.targetsY, threshold);
		if (bestY != null) {
			result.dy = bestY[0];
			result.guideYs.add(bestY[1]);
		}
		addDistanceMeasurements(result, refX, refY, candW + result.dx, candH + result.dy, context);
		return result;
	}

	/**
	 * Adds a dimension line for each side where a non-moving neighbour is within
	 * {@link #MAX_MEASURED_GAP_PX} of the box ({@code bx}, {@code by}, {@code bw}, {@code bh}):
	 * horizontally to the nearest component with overlapping Y range (any band), vertically
	 * only to components in the same bands with overlapping X range. Touching neighbours
	 * (gap 0) get no line; the snap guide already shows them.
	 */
	private static void addDistanceMeasurements(SnapResult result, int bx, int by, int bw, int bh,
			SnapContext context) {
		int right = bx + bw;
		int bottom = by + bh;
		int leftGap = Integer.MAX_VALUE, leftEdge = 0, leftY = 0;
		int rightGap = Integer.MAX_VALUE, rightEdge = 0, rightY = 0;
		int topGap = Integer.MAX_VALUE, topEdge = 0, topX = 0;
		int bottomGap = Integer.MAX_VALUE, bottomEdge = 0, bottomX = 0;
		for (ComponentsInterface c : Globals.componentList) {
			if (context.movingSet.contains(c)) {
				continue;
			}
			int overlapTop = Math.max(by, c.getY());
			int overlapBottom = Math.min(bottom, c.getY() + c.getHeight());
			if (overlapBottom > overlapTop) {
				int cRight = c.getX() + c.getWidth();
				if (cRight <= bx && bx - cRight < leftGap) {
					leftGap = bx - cRight;
					leftEdge = cRight;
					leftY = (overlapTop + overlapBottom) / 2;
				}
				if (c.getX() >= right && c.getX() - right < rightGap) {
					rightGap = c.getX() - right;
					rightEdge = c.getX();
					rightY = (overlapTop + overlapBottom) / 2;
				}
			}
			if (context.movingBands.contains(c.getBand())) {
				int overlapLeft = Math.max(bx, c.getX());
				int overlapRight = Math.min(right, c.getX() + c.getWidth());
				if (overlapRight > overlapLeft) {
					int cBottom = c.getY() + c.getHeight();
					if (cBottom <= by && by - cBottom < topGap) {
						topGap = by - cBottom;
						topEdge = cBottom;
						topX = (overlapLeft + overlapRight) / 2;
					}
					if (c.getY() >= bottom && c.getY() - bottom < bottomGap) {
						bottomGap = c.getY() - bottom;
						bottomEdge = c.getY();
						bottomX = (overlapLeft + overlapRight) / 2;
					}
				}
			}
		}
		if (leftGap > 0 && leftGap <= MAX_MEASURED_GAP_PX) {
			result.measurements.add(new SnapMeasurement(leftEdge, leftY, bx, leftY, formatGapLabel(leftGap)));
		}
		if (rightGap > 0 && rightGap <= MAX_MEASURED_GAP_PX) {
			result.measurements.add(new SnapMeasurement(right, rightY, rightEdge, rightY, formatGapLabel(rightGap)));
		}
		if (topGap > 0 && topGap <= MAX_MEASURED_GAP_PX) {
			result.measurements.add(new SnapMeasurement(topX, topEdge, topX, by, formatGapLabel(topGap)));
		}
		if (bottomGap > 0 && bottomGap <= MAX_MEASURED_GAP_PX) {
			result.measurements.add(new SnapMeasurement(bottomX, bottom, bottomX, bottomEdge,
					formatGapLabel(bottomGap)));
		}
	}

	/** Formats a gap in px as millimetres (1 decimal), using the report's decimal separator. */
	private static String formatGapLabel(int gapPx) {
		DecimalFormatSymbols symbols = new DecimalFormatSymbols(Locale.getDefault());
		symbols.setDecimalSeparator(Globals.getDecimalSeparator());
		return new DecimalFormat("0.#", symbols).format(gapPx / (double) Globals.PX_PER_MM) + " mm";
	}

	/**
	 * Finds the best correction that brings any anchor within {@code threshold} of a target
	 * (or of the nearest grid line). Target priority wins over correction size
	 * (components before band/page edges before grid); within one priority the smallest
	 * correction wins. Returns {@code {correction, guidePosition}} or null when nothing is close enough.
	 */
	private static int[] bestCorrection(int[] anchors, List<int[]> targets, int threshold) {
		int bestCorrection = 0;
		int bestGuide = 0;
		int bestAbs = Integer.MAX_VALUE;
		int bestPriority = Integer.MAX_VALUE;
		for (int anchor : anchors) {
			for (int[] target : targets) {
				int correction = target[0] - anchor;
				int abs = Math.abs(correction);
				if (abs <= threshold && (target[1] < bestPriority || (target[1] == bestPriority && abs < bestAbs))) {
					bestAbs = abs;
					bestPriority = target[1];
					bestCorrection = correction;
					bestGuide = target[0];
				}
			}
			int grid = (int) Math.round((double) anchor / GRID_STEP_PX) * GRID_STEP_PX;
			int correction = grid - anchor;
			int abs = Math.abs(correction);
			if (abs <= threshold && (2 < bestPriority || (2 == bestPriority && abs < bestAbs))) {
				bestAbs = abs;
				bestPriority = 2;
				bestCorrection = correction;
				bestGuide = grid;
			}
		}
		return bestAbs == Integer.MAX_VALUE ? null : new int[] { bestCorrection, bestGuide };
	}
}
