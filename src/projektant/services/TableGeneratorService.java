package projektant.services;

import java.awt.Color;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

import projektant.Band;
import projektant.Globals;
import projektant.PMainWindow;
import projektant.component.RotatedLabel;
import projektant.component.helpers.ComponentsInterface;
import projektant.enums.BandType;
import projektant.types.ComponentBorder;
import projektant.types.DBField;

/**
 * Builds a table (column headers / data rows / group summaries) on an existing
 * NORMAL band and its grouping bands. Data cells go on the NORMAL band, the
 * column headers only on the outermost GROUPH band, and one aggregation row
 * per grouping level on each GROUPF band (aggregates are scoped to the group
 * level being closed, see {@link AggregateService}).
 */
public final class TableGeneratorService {

	public static final String AGG_NONE = "NONE";
	public static final String AGG_SUM = "SUM";
	public static final String AGG_AVG = "AVG";
	public static final String AGG_MAX = "MAX";
	public static final String AGG_MIN = "MIN";
	public static final String AGG_COUNT = "COUNT";
	public static final String AGG_COUNT_STAR = "COUNT(*)";
	public static final String[] AGGREGATIONS = { AGG_NONE, AGG_SUM, AGG_AVG, AGG_MAX, AGG_MIN, AGG_COUNT,
			AGG_COUNT_STAR };

	private static final Pattern ORDER_BY = Pattern.compile("(?i)\\border\\s+by\\b");

	private TableGeneratorService() {
	}

	/** One query column in the generated table. */
	public static final class ColumnSpec {
		public DBField field;
		public boolean show = true;
		public String header;
		/** Requested width in px; scaled to the content width on generation. */
		public int widthPx;
		public String aggregation = AGG_NONE;
		/** 0-based grouping level (0 = outermost), or -1 when the column does not group. */
		public int groupLevel = -1;

		public ColumnSpec(DBField field) {
			this.field = field;
			this.header = field != null && field.Name != null ? field.Name : "";
			this.widthPx = 100;
			this.aggregation = defaultAggregation(field);
		}
	}

	public static final class Options {
		public int headerHeight = 25;
		public int dataHeight = 20;
		public int footerHeight = 25;
		public boolean clearExisting = true;
		public boolean appendOrderBy = true;
		/** Optional leading "Lp." column: {@code :LP} on data rows, header text on the outer GROUPH, empty in summaries. */
		public boolean addLpColumn = false;
		public int lpWidthPx = 40;
		public String lpHeader = "Lp.";
	}

	/** Grouping columns of the given specs, outermost first. */
	public static List<DBField> groupColumnsOf(List<ColumnSpec> specs) {
		List<ColumnSpec> grouped = new ArrayList<ColumnSpec>();
		if (specs != null) {
			for (ColumnSpec spec : specs) {
				if (spec != null && spec.groupLevel >= 0 && spec.field != null
						&& spec.field.Name != null && !spec.field.Name.isEmpty()) {
					grouped.add(spec);
				}
			}
		}
		grouped.sort((a, b) -> Integer.compare(a.groupLevel, b.groupLevel));
		List<DBField> result = new ArrayList<DBField>();
		for (ColumnSpec spec : grouped) {
			DBField copy = new DBField();
			copy.Name = spec.field.Name;
			copy.Type = spec.field.Type;
			result.add(copy);
		}
		return result;
	}

	/**
	 * @return an i18n key describing the problem, or {@code null} when the
	 *         table can be generated.
	 */
	public static String validate(Band owner, List<ColumnSpec> specs) {
		if (owner == null || owner.getBandTypeEnum() != BandType.NORMAL) {
			return "TABLE_GEN_NEEDS_NORMAL_BAND";
		}
		if (owner.getSql() == null || owner.getSql().trim().isEmpty()) {
			return "TABLE_GEN_NEEDS_SQL";
		}
		boolean anyShown = false;
		boolean anyWidth = false;
		for (ColumnSpec spec : specs) {
			if (spec != null && spec.show) {
				anyShown = true;
				if (spec.widthPx > 0) {
					anyWidth = true;
				}
			}
		}
		if (!anyShown) {
			return "TABLE_GEN_NO_COLUMNS_SELECTED";
		}
		if (!anyWidth) {
			return "TABLE_GEN_NO_WIDTH";
		}
		if (groupColumnsOf(specs).isEmpty()) {
			return "TABLE_GEN_NO_GROUP_COLUMN";
		}
		return null;
	}

	public static void generate(Band owner, List<ColumnSpec> specs, Options options) {
		if (owner == null || specs == null) {
			return;
		}
		Options opts = options != null ? options : new Options();
		List<DBField> groupColumns = groupColumnsOf(specs);
		List<ColumnSpec> shown = new ArrayList<ColumnSpec>();
		for (ColumnSpec spec : specs) {
			if (spec != null && spec.show) {
				shown.add(spec);
			}
		}
		int contentWidth = Globals.getContentWidthPx();
		int lpWidth = opts.addLpColumn ? lpColumnWidth(opts, contentWidth, shown.size()) : 0;
		int[] widths = scaledWidths(shown, contentWidth - lpWidth);

		UndoService.execute(() -> {
			if (opts.clearExisting) {
				clearBandComponents(owner);
				for (Band b : Globals.getOrderedGroupBands(owner, BandType.GROUPH)) {
					clearBandComponents(b);
				}
				for (Band b : Globals.getOrderedGroupBands(owner, BandType.GROUPF)) {
					clearBandComponents(b);
				}
			}
			if (opts.appendOrderBy && !groupColumns.isEmpty() && hasSql(owner)) {
				String sql = appendOrderBy(owner.getSql(), groupColumns);
				if (!sql.equals(owner.getSql())) {
					owner.setSql(sql);
				}
			}
			owner.setColumns(groupColumns);
			Globals.orderBands();

			List<Band> headers = Globals.getOrderedGroupBands(owner, BandType.GROUPH);
			List<Band> footers = Globals.getOrderedGroupBands(owner, BandType.GROUPF);

			owner.setHeight(Math.max(1, opts.dataHeight));
			for (int i = 0; i < headers.size(); i++) {
				// Only the outermost group header carries the column captions;
				// inner group headers stay empty (1px) unless the user fills them.
				headers.get(i).setHeight(i == 0 ? Math.max(1, opts.headerHeight) : 1);
			}
			for (Band footer : footers) {
				footer.setHeight(Math.max(1, opts.footerHeight));
			}
			Globals.orderBands();

			addRow(owner, shown, widths, RowKind.DATA, opts, lpWidth);
			if (!headers.isEmpty()) {
				addRow(headers.get(0), shown, widths, RowKind.HEADER, opts, lpWidth);
			}
			for (Band footer : footers) {
				addRow(footer, shown, widths, RowKind.FOOTER, opts, lpWidth);
			}

			Globals.activeBand = owner;
			Globals.orderBands();
			Globals.setPages(false);
			if (Globals.content != null) {
				Globals.content.repaint();
			}
			javax.swing.SwingUtilities.invokeLater(PMainWindow::refreshPropertiesPanel);
		});
	}

	private enum RowKind {
		HEADER, DATA, FOOTER
	}

	private static void addRow(Band band, List<ColumnSpec> shown, int[] widths, RowKind kind, Options opts,
			int lpWidth) {
		int x = Globals.getContentLeftPx();
		int y = band.getY();
		int h = band.getHeight();
		if (opts.addLpColumn && lpWidth > 0) {
			RotatedLabel lpLabel = createCell(band, x, y, lpWidth, h);
			if (lpLabel != null) {
				configureLpCell(lpLabel, kind, opts);
			}
			x += lpWidth;
		}
		for (int i = 0; i < shown.size(); i++) {
			ColumnSpec spec = shown.get(i);
			int w = widths[i];
			RotatedLabel label = createCell(band, x, y, w, h);
			if (label != null) {
				configureCell(label, spec, kind);
			}
			x += w;
		}
	}

	private static RotatedLabel createCell(Band band, int x, int y, int w, int h) {
		PMainWindow.addComponent(0, x, y, w, h, RotatedLabel.class);
		ComponentsInterface component = Globals.componentPointer;
		if (!(component instanceof RotatedLabel)) {
			return null;
		}
		RotatedLabel label = (RotatedLabel) component;
		// addComponent may have attached the label to another band when
		// bands overlap; force the intended one.
		if (label.getBand() != band) {
			if (label.getBand() != null) {
				label.getBand().remove((ComponentsInterface) label);
			}
			band.add((ComponentsInterface) label);
			label.setBand(band);
		}
		return label;
	}

	private static int lpColumnWidth(Options opts, int contentWidth, int shownCount) {
		int width = Math.max(1, opts.lpWidthPx);
		// keep at least 1px per data column
		return Math.min(width, Math.max(1, contentWidth - Math.max(1, shownCount)));
	}

	private static void configureLpCell(RotatedLabel label, RowKind kind, Options opts) {
		switch (kind) {
		case HEADER:
			label.setText(opts.lpHeader != null && !opts.lpHeader.trim().isEmpty() ? opts.lpHeader : "Lp.");
			label.setFontBold(true);
			label.setBackground(new Color(220, 220, 220));
			break;
		case FOOTER:
			label.setText("");
			label.setFontBold(true);
			break;
		default:
			// :LP is the per-band row number injected by the renderer (1..N over the whole query)
			label.setText(":LP");
			break;
		}
		label.setVerticalAlignment(Globals.trans.getString("A_CENTER"));
		label.setHorizontalAlignment(Globals.trans.getString("A_CENTER"));
		ComponentBorder border = new ComponentBorder();
		border.acive = true;
		border.width = 1;
		border.color = Color.BLACK;
		label.setAllBorders(border);
	}

	private static void configureCell(RotatedLabel label, ColumnSpec spec, RowKind kind) {
		String column = spec.field.Name;
		switch (kind) {
		case HEADER:
			label.setText(spec.header != null && !spec.header.trim().isEmpty() ? spec.header : column);
			label.setFontBold(true);
			label.setBackground(new Color(220, 220, 220));
			label.setHorizontalAlignment(Globals.trans.getString(isNumericType(spec.field.Type) ? "A_RIGHT" : "A_LEFT"));
			break;
		case FOOTER:
			label.setText(aggregationText(spec.aggregation, column));
			label.setFontBold(true);
			label.setHorizontalAlignment(Globals.trans.getString("A_RIGHT"));
			break;
		default:
			label.setText(":" + column);
			label.setHorizontalAlignment(
					Globals.trans.getString(isNumericType(spec.field.Type) ? "A_RIGHT" : "A_LEFT"));
			break;
		}
		label.setVerticalAlignment(Globals.trans.getString("A_CENTER"));
		ComponentBorder border = new ComponentBorder();
		border.acive = true;
		border.width = 1;
		border.color = Color.BLACK;
		label.setAllBorders(border);
	}

	private static String aggregationText(String aggregation, String column) {
		if (aggregation == null || AGG_NONE.equals(aggregation)) {
			return "";
		}
		if (AGG_COUNT_STAR.equals(aggregation)) {
			return ":COUNT(*)";
		}
		switch (aggregation) {
		case AGG_SUM:
		case AGG_AVG:
		case AGG_MAX:
		case AGG_MIN:
		case AGG_COUNT:
			return ":" + aggregation + "(" + column + ")";
		default:
			return "";
		}
	}

	private static void clearBandComponents(Band band) {
		if (band == null) {
			return;
		}
		for (ComponentsInterface c : new ArrayList<ComponentsInterface>(band.componentsList)) {
			Globals.selectionList.remove(c);
			if (Globals.activeComponent == c) {
				Globals.activeComponent = null;
			}
			if (Globals.content != null) {
				Globals.content.remove((java.awt.Component) c);
			}
			Globals.componentList.remove(c);
			c.disposeComponent();
		}
		band.componentsList.clear();
	}

	private static boolean hasSql(Band band) {
		return band.getSql() != null && !band.getSql().trim().isEmpty();
	}

	/** Appends {@code ORDER BY} over the grouping columns when the query has none. */
	static String appendOrderBy(String sql, List<DBField> groupColumns) {
		if (sql == null || ORDER_BY.matcher(sql).find()) {
			return sql;
		}
		StringBuilder result = new StringBuilder(sql.trim());
		if (result.length() > 0 && result.charAt(result.length() - 1) == ';') {
			result.setLength(result.length() - 1);
		}
		result.append("\nORDER BY ");
		for (int i = 0; i < groupColumns.size(); i++) {
			if (i > 0) {
				result.append(", ");
			}
			result.append(groupColumns.get(i).Name);
		}
		return result.toString();
	}

	/** Scales requested widths proportionally so they fill the content width exactly. */
	static int[] scaledWidths(List<ColumnSpec> shown, int totalWidth) {
		int[] widths = new int[shown.size()];
		if (shown.isEmpty()) {
			return widths;
		}
		long sum = 0;
		for (ColumnSpec spec : shown) {
			sum += Math.max(0, spec.widthPx);
		}
		if (sum <= 0) {
			int each = Math.max(1, totalWidth / shown.size());
			for (int i = 0; i < widths.length; i++) {
				widths[i] = each;
			}
			widths[widths.length - 1] += totalWidth - each * widths.length;
			return widths;
		}
		int assigned = 0;
		for (int i = 0; i < shown.size(); i++) {
			if (i == shown.size() - 1) {
				widths[i] = Math.max(1, totalWidth - assigned);
			} else {
				widths[i] = Math.max(1, (int) Math.round((double) Math.max(0, shown.get(i).widthPx) * totalWidth / sum));
				assigned += widths[i];
			}
		}
		return widths;
	}

	public static boolean isNumericType(String type) {
		if (type == null) {
			return false;
		}
		String t = type.toLowerCase(Locale.ROOT);
		return t.contains("int") || t.contains("long") || t.contains("double") || t.contains("float")
				|| t.contains("decimal") || t.contains("numeric") || t.contains("number") || t.contains("short")
				|| t.contains("byte") || t.contains("bigdecimal") || t.contains("biginteger");
	}

	public static String defaultAggregation(DBField field) {
		if (field == null) {
			return AGG_NONE;
		}
		if (isNumericType(field.Type)) {
			return AGG_SUM;
		}
		if (field.Type != null && field.Type.toLowerCase(Locale.ROOT).contains("bool")) {
			return AGG_NONE;
		}
		return AGG_NONE;
	}
}
