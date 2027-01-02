package projektant.services;

import java.awt.Dimension;
import java.math.BigDecimal;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;

import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;

import projektant.Band;
import projektant.ExtPanel;
import projektant.Globals;
import projektant.component.ChartComponent;
import projektant.component.RotatedLabel;
import projektant.component.helpers.ComponentsInterface;
import projektant.enums.BandType;
import projektant.types.DBField;

/**
 * Builds the rendered report panel (data substitution, band repeats, pagination).
 * Shared by the preview window and command-line printing.
 */
public class ReportRenderer {
	private final ExtPanel content;
	private final ExtPanel page;
	private final int pageWidth;
	private final int onePageHeight;
	private final int marginTop;
	private final int marginBottom;
	private ComponentsInterface componentPointer;
	/** One moment for the whole render, so :DATE/:TIME/:NOW agree on every page. */
	private final LocalDateTime renderTime;
	private int YCorrection;
	private int lastHeight;
	private int reqHeight;
	private int pageCount;
	private int pageFooterSize;
	private int footerSize;
	/** Report-wide aggregates over every detail row, exposed on the report footer band. */
	private final AggregateService.AggregateSet totals = new AggregateService.AggregateSet();
	/** Row-number fields injected for the current row; removed before the next band query is prepared. */
	private final List<DBField> injectedFields = new ArrayList<DBField>();
	@SuppressWarnings("unused")
	private boolean lastGotHeader;

	public ReportRenderer() {
		renderTime = LocalDateTime.now();
		content = new ExtPanel();
		content.setOpaque(false);
		page = new ExtPanel();
		page.isPage = false;
		page.setOpaque(false);
		content.add(page, 0);
		pageWidth = Globals.page.getWidth();
		onePageHeight = Globals.page.getHeight() / Globals.page.pageCount;
		marginTop = Globals.marginTop;
		marginBottom = Globals.marginBottom;
		page.setBounds(0, 0, pageWidth, onePageHeight);
		page.setPreferredSize(new Dimension(pageWidth, onePageHeight));
		page.setLayout(null);
		page.setFocusable(false);

		CodeInterpreterService.beginRender();
		ChartDataService.beginRender();
		try {
			YCorrection = 0;
			lastHeight = 0;
			pageCount = 1;
			pageFooterSize = 0;
			footerSize = 0;
			lastGotHeader = false;
			reqHeight = pageCount * onePageHeight;
			if (Globals.pageFooterBand != null) {
				pageFooterSize = getChainHeight(Globals.pageFooterBand);
			}
			if (Globals.footerBand != null) {
				footerSize = getChainHeight(Globals.footerBand);
			}
			DataService.FieldList.clear();
			if (Globals.headerBand != null) {
				processBand(Globals.headerBand, 1);
			}
			if (Globals.pageHeaderBand != null) {
				processBand(Globals.pageHeaderBand, 1);
			}
			for (Band b : Globals.bandList) {
				if (BandToSkip(b)) continue;
				processBand(b, 0);
			}
			reqHeight = pageCount * onePageHeight;
			if (Globals.pageFooterBand != null) {
				YCorrection = (reqHeight - marginBottom - Globals.pageFooterBand.getY() - pageFooterSize - footerSize);
				processBand(Globals.pageFooterBand, 2);
			}
			// PAGEH is drawn once on the first page above and repeated at the top of every
			// new page in handlePageBreak; drawing it again here would overprint HEADER
			// on single-page reports (where (pageCount - 1) * onePageHeight == 0).
			if (Globals.footerBand != null) {
				YCorrection = (reqHeight - marginBottom - Globals.footerBand.getY() - footerSize);
				appendTotals();
				processBand(Globals.footerBand, 2);
			}
			if (page.getHeight() < reqHeight) {
				page.pageCount = ((int) Math.ceil((double) reqHeight / (double) onePageHeight));
				int newHeight = page.pageCount * onePageHeight;
				page.setBounds(0, 0, pageWidth, newHeight);
				page.setPreferredSize(new Dimension(pageWidth, newHeight));
			}
			// Page/total placeholders can only be resolved now, once pagination is final.
			resolvePagePlaceholders();
			content.setSize(new Dimension(pageWidth, page.getHeight()));
			content.setPreferredSize(content.getSize());
			content.repaint(2000);
		} finally {
			ChartDataService.endRender();
			CodeInterpreterService.endRender();
		}
	}

	public ExtPanel getContent() {
		return content;
	}

	public ExtPanel getPage() {
		return page;
	}

	public int getPageWidth() {
		return pageWidth;
	}

	public int getOnePageHeight() {
		return onePageHeight;
	}

	public int getPageCount() {
		return page.pageCount;
	}

	public int getPageHeight() {
		return page.getHeight();
	}

	/**
	 * Resolves :PAGE/:PAGES placeholders left by the first pass in every placed
	 * component. The current page follows from the component's final Y
	 * position (each page is exactly onePageHeight tall in content
	 * coordinates), which also covers page headers/footers and components
	 * shifted by a page break after they were built.
	 */
	private void resolvePagePlaceholders() {
		if (onePageHeight <= 0) {
			return;
		}
		int totalPages = Math.max(1, Math.max(pageCount, page.pageCount));
		for (java.awt.Component comp : content.getComponents()) {
			if (!(comp instanceof ComponentsInterface c) || !c.gotText()) {
				continue;
			}
			String text = c.getText();
			if (text == null || text.indexOf(':') < 0) {
				continue;
			}
			int currentPage = comp.getY() / onePageHeight + 1;
			currentPage = Math.max(1, Math.min(totalPages, currentPage));
			String resolved = FieldFormatter.applyPagePlaceholders(text, currentPage, totalPages,
					c.getNumberFormat());
			if (!resolved.equals(text)) {
				c.setText(resolved);
			}
		}
	}

	/** A literal extracted from a parameter value, to be bound through a JDBC '?' placeholder. */
	private static class BindValue {
		final String value;
		final boolean numeric;
		final boolean decimal;

		private BindValue(String value, boolean numeric, boolean decimal) {
			this.value = value;
			this.numeric = numeric;
			this.decimal = decimal;
		}

		static BindValue text(String value) {
			return new BindValue(value, false, false);
		}

		static BindValue number(String value) {
			boolean decimal = value.indexOf('.') >= 0 || value.indexOf('e') >= 0 || value.indexOf('E') >= 0;
			return new BindValue(value, true, decimal);
		}

		static BindValue missing() {
			return new BindValue(null, false, false);
		}
	}

	private static boolean isWordChar(char c) {
		return Character.isLetterOrDigit(c) || c == '_';
	}

	private static boolean isNumericLiteral(String value) {
		if (value == null || value.isEmpty()) {
			return false;
		}
		int start = 0;
		char first = value.charAt(0);
		if (first == '-' || first == '+') {
			start = 1;
		}
		boolean numericStart = start < value.length() && (Character.isDigit(value.charAt(start))
				|| (value.charAt(start) == '.' && start + 1 < value.length()
						&& Character.isDigit(value.charAt(start + 1))));
		return numericStart && scanNumber(value, 0) == value.length();
	}

	/** True when a parameter value holds SQL syntax rather than a single scalar value. */
	private static boolean looksLikeSqlFragment(String value) {
		if (value.indexOf('\'') >= 0 || value.indexOf('=') >= 0 || value.indexOf('<') >= 0
				|| value.indexOf('>') >= 0 || value.indexOf('(') >= 0 || value.indexOf(')') >= 0) {
			return true;
		}
		String upper = " " + value.toUpperCase() + " ";
		for (String keyword : new String[] { "AND", "OR", "LIKE", "IN", "IS", "BETWEEN", "NOT", "NULL" }) {
			if (upper.contains(" " + keyword + " ")) {
				return true;
			}
		}
		return false;
	}

	private static DBField findByName(List<DBField> fields, String name) {
		for (DBField field : fields) {
			if (field.Name != null && field.Name.equalsIgnoreCase(name)) {
				return field;
			}
		}
		return null;
	}

	private static int copyQuotedLiteral(String sql, int start, StringBuilder out) {
		out.append('\'');
		int i = start + 1;
		while (i < sql.length()) {
			char c = sql.charAt(i);
			out.append(c);
			i++;
			if (c == '\'') {
				if (i < sql.length() && sql.charAt(i) == '\'') {
					out.append('\'');
					i++;
					continue;
				}
				break;
			}
		}
		return i;
	}

	/**
	 * Replaces {@code :NAME} placeholders in the SQL template and collects the
	 * literal values that must be bound through JDBC {@code ?} parameters.
	 * A DataService.Parameters entry may contain a whole WHERE fragment (e.g.
	 * {@code ID = 5 AND NAME = 'Jan'}): numeric and single-quoted literals become
	 * bind variables while the remaining SQL text goes straight into the query.
	 * FieldList values and plain scalar parameters stay bound as one value.
	 */
	static String setBindVariables(String sql, List<BindValue> bindVariables) {
		bindVariables.clear();
		StringBuilder newSql = new StringBuilder();
		int i = 0;
		while (i < sql.length()) {
			char c = sql.charAt(i);
			if (c == '\'') {
				i = copyQuotedLiteral(sql, i, newSql);
				continue;
			}
			if (c == ':' && i + 1 < sql.length() && isWordChar(sql.charAt(i + 1))) {
				int end = i + 1;
				while (end < sql.length() && isWordChar(sql.charAt(end))) {
					end++;
				}
				appendParameter(sql.substring(i + 1, end), newSql, bindVariables);
				i = end;
				continue;
			}
			newSql.append(c);
			i++;
		}
		return newSql.toString();
	}

	private static void appendParameter(String name, StringBuilder newSql, List<BindValue> bindVariables) {
		DBField field = findByName(DataService.FieldList, name);
		boolean fromParameters = false;
		if (field == null) {
			field = findByName(DataService.Parameters, name);
			fromParameters = true;
		}
		if (field == null || field.Value == null) {
			newSql.append('?');
			bindVariables.add(BindValue.missing());
			return;
		}
		String value = field.Value;
		if (fromParameters && looksLikeSqlFragment(value)) {
			appendSqlFragment(value, newSql, bindVariables);
		} else {
			newSql.append('?');
			boolean declaredString = "java.lang.String".equals(field.Type) || "String".equals(field.Type);
			if (!declaredString && isNumericLiteral(value)) {
				bindVariables.add(BindValue.number(value));
			} else {
				bindVariables.add(BindValue.text(value));
			}
		}
	}

	private static int scanNumber(String value, int start) {
		int i = start;
		if (value.charAt(i) == '-' || value.charAt(i) == '+') {
			i++;
		}
		int intStart = i;
		while (i < value.length() && Character.isDigit(value.charAt(i))) {
			i++;
		}
		int digits = i - intStart;
		if (i < value.length() && value.charAt(i) == '.') {
			int dot = i;
			i++;
			int fracStart = i;
			while (i < value.length() && Character.isDigit(value.charAt(i))) {
				i++;
			}
			if (i > fracStart) {
				digits += i - fracStart;
			} else {
				i = dot;
			}
		}
		if (digits == 0) {
			return start;
		}
		if (i < value.length() && (value.charAt(i) == 'e' || value.charAt(i) == 'E')) {
			int j = i + 1;
			if (j < value.length() && (value.charAt(j) == '+' || value.charAt(j) == '-')) {
				j++;
			}
			if (j < value.length() && Character.isDigit(value.charAt(j))) {
				i = j;
				while (i < value.length() && Character.isDigit(value.charAt(i))) {
					i++;
				}
			}
		}
		return i;
	}

	private static void appendSqlFragment(String value, StringBuilder newSql, List<BindValue> bindVariables) {
		int i = 0;
		while (i < value.length()) {
			char c = value.charAt(i);
			if (c == '\'') {
				StringBuilder literal = new StringBuilder();
				i++;
				while (i < value.length()) {
					char q = value.charAt(i);
					if (q == '\'') {
						if (i + 1 < value.length() && value.charAt(i + 1) == '\'') {
							literal.append('\'');
							i += 2;
							continue;
						}
						i++;
						break;
					}
					literal.append(q);
					i++;
				}
				newSql.append('?');
				bindVariables.add(BindValue.text(literal.toString()));
				continue;
			}
			boolean prevWordOrDot = i > 0 && (isWordChar(value.charAt(i - 1)) || value.charAt(i - 1) == '.');
			boolean numberStart = !prevWordOrDot && (Character.isDigit(c)
					|| (c == '.' && i + 1 < value.length() && Character.isDigit(value.charAt(i + 1)))
					|| (c == '-' && i + 1 < value.length() && Character.isDigit(value.charAt(i + 1))));
			if (numberStart) {
				int start = i;
				int end = scanNumber(value, i);
				if (end > start) {
					if (end < value.length() && isWordChar(value.charAt(end))) {
						while (end < value.length() && isWordChar(value.charAt(end))) {
							end++;
						}
						newSql.append(value, start, end);
					} else {
						newSql.append('?');
						bindVariables.add(BindValue.number(value.substring(start, end)));
					}
					i = end;
					continue;
				}
			}
			newSql.append(c);
			i++;
		}
	}

	static PreparedStatement prepareStatmentWithBindVariables(String sqlTemplate) {
		Globals.ConnectToDB();
		List<BindValue> bindVariables = new ArrayList<BindValue>();
		String sql = setBindVariables(sqlTemplate, bindVariables);
		try {
			PreparedStatement pstmt = Globals.connection.prepareStatement(sql);
			int idx = 1;
			for (BindValue bind : bindVariables) {
				if (bind.value == null) {
					pstmt.setNull(idx, java.sql.Types.NULL);
				} else if (bind.numeric) {
					if (bind.decimal) {
						pstmt.setBigDecimal(idx, new BigDecimal(bind.value));
					} else {
						pstmt.setLong(idx, Long.parseLong(bind.value));
					}
				} else {
					pstmt.setString(idx, bind.value);
				}
				idx++;
			}
			pstmt.execute();
			return pstmt;
		} catch (SQLException e) {
			e.printStackTrace();
			return null;
		}
	}

	private void saveVariableToFieldList(ResultSet result, ResultSetMetaData resultmd) {
		try {
			DataService.FieldList.clear();
			for (int j = 1; j <= resultmd.getColumnCount(); j++) {
				DBField field = new DBField();
				field.Name = resultmd.getColumnName(j);
				field.Type = resultmd.getColumnClassName(j);
				try {
					field.RawValue = result.getObject(j);
				} catch (SQLException e) {
					field.RawValue = null;
				}
				field.Value = result.getString(j);
				if (field.Value == null) {
					field.Value = "";
				}
				DataService.FieldList.add(field);
			}
		} catch (SQLException e) {
			e.printStackTrace();
		}
	}

	/** Total height of the band together with its whole child-band chain. */
	private int getChainHeight(Band b) {
		return getChainHeight(b, new HashSet<Band>());
	}

	private int getChainHeight(Band b, Set<Band> visited) {
		if (b == null || !visited.add(b)) {
			return 0;
		}
		int height = b.isHidden() ? 0 : b.getHeight();
		Band child = Globals.getChildBand(b);
		if (child != null) {
			height += getChainHeight(child, visited);
		}
		return height;
	}

	/** Cloned components of a rendered band (including its child-band chain), not yet placed on the page. */
	private static class RenderedBand {
		/** Actual rendered height: design height(s) plus any auto-expansion. */
		int height;
		/** Total auto-expansion along the chain (sum of per-band deltas). */
		int extraHeight;
		final List<ComponentsInterface> components = new ArrayList<ComponentsInterface>();
	}

	/**
	 * Aggregates and row counters of one NORMAL band while its result set is
	 * iterated. There is one accumulator set per group level (keyed by the
	 * lowercased grouping column), so every group footer sees the sums of its
	 * own group only; {@code GROUPROW} follows the row counts per level.
	 */
	private static class GroupingState {
		/** Grouping columns of the owner, ordered by level. */
		List<DBField> columns;
		/** Aggregate statistics per group level, keyed by lowercased grouping column name. */
		final Map<String, AggregateService.AggregateSet> aggregates = new HashMap<String, AggregateService.AggregateSet>();
		/** Rows seen per group level (GROUPROW), keyed by lowercased grouping column name. */
		final Map<String, Long> rowCounts = new HashMap<String, Long>();
		/** Group footer band to its level index. */
		final Map<Band, Integer> footerLevels = new HashMap<Band, Integer>();
		/** Whether GROUPROW was injected for the captured row (false when a real column of that name wins). */
		boolean groupRowInjected;
	}

	/**
	 * Builds (but does not place) the band and, right below it, the whole chain
	 * of child bands using the same DataService.FieldList (child bands never
	 * run their own query). Returns the actual rendered height so callers can
	 * advance YCorrection by the expanded height instead of the design height.
	 */
	private RenderedBand drawBandWithChild(Band b, Document doc, Element root, int yCorrection) {
		return drawBandWithChild(b, doc, root, yCorrection, new HashSet<Band>());
	}

	private RenderedBand drawBandWithChild(Band b, Document doc, Element root, int yCorrection, Set<Band> visited) {
		RenderedBand result = new RenderedBand();
		if (b == null || !visited.add(b)) {
			return result;
		}
		// Always execute band code so it can toggle hidden; rendering is skipped when hidden.
		CodeInterpreterService.execute(b.getCode());
		// Hidden band is skipped, but its child bands still print in its place.
		int bandHeight = b.isHidden() ? 0 : b.getHeight();
		int extra = 0;
		if (!b.isHidden()) {
			RenderedBand built = buildComponents(b, doc, root, yCorrection);
			result.components.addAll(built.components);
			extra = built.extraHeight;
		}
		int childHeight = 0;
		int childExtra = 0;
		Band child = Globals.getChildBand(b);
		if (child != null) {
			int childYCorrection = yCorrection + b.getY() + bandHeight + extra - child.getY();
			RenderedBand childRendered = drawBandWithChild(child, doc, root, childYCorrection, visited);
			result.components.addAll(childRendered.components);
			childHeight = childRendered.height;
			childExtra = childRendered.extraHeight;
		}
		result.height = bandHeight + extra + childHeight;
		result.extraHeight = extra + childExtra;
		return result;
	}

	/** Adds built clones to the page, optionally shifting them vertically (page break / footer anchoring). */
	private void placeComponents(List<ComponentsInterface> components, int deltaY) {
		for (ComponentsInterface c : components) {
			java.awt.Component comp = (java.awt.Component) c;
			if (deltaY != 0) {
				// setBounds bypasses RotatedLabel.setLocation (which reassigns the design band).
				comp.setBounds(comp.getX(), comp.getY() + deltaY, comp.getWidth(), comp.getHeight());
			}
			content.add(comp);
			content.setComponentZOrder(comp, 0);
			c.setBorder(null);
		}
	}

	/**
	 * Clones the band's visible components, substitutes field/parameter values
	 * and expands auto-expanding RotatedLabels whose substituted text does not
	 * fit. Band code must already have been executed by the caller.
	 */
	private RenderedBand buildComponents(Band b, Document doc, Element root, int YCorrection) {
		RenderedBand result = new RenderedBand();
		while (root.hasChildNodes()) {
			root.removeChild(root.getFirstChild());
		}
		for(ComponentsInterface c : b.componentsList){
			if (c.getVisible()) {
			    Element childElement = c.getAsXMLElement(doc);
			    root.appendChild(childElement);
			}
		}
		NodeList nodeList = doc.getElementsByTagName("COMPONENT");
		for (int i = 0; i < nodeList.getLength(); i++) {
			Node node = nodeList.item(i);
			String componentClass = node.getAttributes().getNamedItem("Class").getNodeValue();
			String x = node.getAttributes().getNamedItem("X").getNodeValue();
			String y = node.getAttributes().getNamedItem("Y").getNodeValue();
			String width = node.getAttributes().getNamedItem("Width").getNodeValue();
			String height = node.getAttributes().getNamedItem("Height").getNodeValue();
			try {
				@SuppressWarnings("rawtypes")
				Class[] parameterTypes = { int.class, int.class, int.class, int.class, int.class };
				try {
					componentPointer = (ComponentsInterface) Class.forName("projektant.component." + componentClass).getConstructor(parameterTypes).newInstance(0, Integer.parseInt(x), Integer.parseInt(y)+YCorrection, Integer.parseInt(width), Integer.parseInt(height));
				} catch (Exception e) {
					e.printStackTrace();
				}
				componentPointer.setFromNode(node);
				if(componentPointer.gotText()) {
					String text = componentPointer.getText();
					List<DBField> replacements = new ArrayList<DBField>(DataService.FieldList);
					replacements.addAll(DataService.Parameters);
					text = FieldFormatter.applyPlaceholders(text, replacements,
							componentPointer.getDateFormat(), componentPointer.getNumberFormat(), renderTime);
					componentPointer.setText(text);
				}
				if (componentPointer instanceof ChartComponent chart) {
					String chartTitle = chart.getTitle();
					if (chartTitle != null && chartTitle.indexOf(':') >= 0) {
						List<DBField> replacements = new ArrayList<DBField>(DataService.FieldList);
						replacements.addAll(DataService.Parameters);
						chart.setTitle(FieldFormatter.applyPlaceholders(chartTitle, replacements,
								"", chart.getNumberFormat(), renderTime));
					}
					chart.loadData();
				}
				if (componentPointer instanceof RotatedLabel label && label.getAutoExpandHeight()) {
					int designHeight = Integer.parseInt(height);
					int delta = Math.max(0, label.getRequiredTextHeight() - designHeight);
					if (delta > 0) {
						label.setHeight(designHeight + delta);
						result.extraHeight = Math.max(result.extraHeight, delta);
					}
				}
				result.components.add(componentPointer);
			} catch (NumberFormatException e) {
				e.printStackTrace();
			}
		}
		return result;
	}

	/**
	 * Vertical shift to apply to a just-built band before placing it:
	 * footers stay anchored to the page bottom, and a band whose expansion
	 * pushes it past the page bottom is moved to the next page.
	 */
	private int placementShift(Band b, int special, RenderedBand rendered) {
		if (rendered.extraHeight <= 0) {
			return 0;
		}
		if (special == 2) {
			return -rendered.extraHeight;
		}
		if (special != 3
				&& (reqHeight - marginBottom) < (b.getY() + YCorrection + rendered.height + pageFooterSize + footerSize)) {
			int oldYCorrection = YCorrection;
			handlePageBreak(b, special);
			return YCorrection - oldYCorrection;
		}
		return 0;
	}

	private void handlePageBreak(Band b, int special) {
		lastGotHeader = false;
		if (pageFooterSize > 0 && Globals.pageFooterBand != null && !Globals.pageFooterBand.isHidden()) {
			YCorrection = ((pageCount * onePageHeight) - marginBottom - Globals.pageFooterBand.getY() - pageFooterSize - footerSize);
			processBand(Globals.pageFooterBand, 2);
		} else if (pageFooterSize > 0 && Globals.pageFooterBand != null && Globals.pageFooterBand.isHidden() && Globals.getChildBand(Globals.pageFooterBand) != null) {
			YCorrection = ((pageCount * onePageHeight) - marginBottom - Globals.pageFooterBand.getY() - pageFooterSize - footerSize);
			processBand(Globals.pageFooterBand, 2);
		}
		if (Globals.pageHeaderBand != null && !Globals.pageHeaderBand.isHidden() && special != 3) {
			YCorrection = (reqHeight + marginTop - Globals.pageHeaderBand.getY());
			processBand(Globals.pageHeaderBand, 3);
			lastGotHeader = true;
		} else if (Globals.pageHeaderBand != null && Globals.pageHeaderBand.isHidden() && special != 3 && Globals.getChildBand(Globals.pageHeaderBand) != null) {
			YCorrection = (reqHeight + marginTop - Globals.pageHeaderBand.getY());
			processBand(Globals.pageHeaderBand, 3);
			lastGotHeader = true;
		} else {
			YCorrection = (reqHeight + marginTop - b.getY());
		}
		pageCount++;
		reqHeight = pageCount * onePageHeight;
	}

	private void processBand(Band b, int special) {
		if (b == null || b.getBandTypeEnum() == BandType.CHILD || Band.isGroupBandType(b.getBandTypeEnum())) {
			return;
		}
		DocumentBuilderFactory docFactory = DocumentBuilderFactory.newInstance();
		DocumentBuilder docBuilder;
		try {
			docBuilder = docFactory.newDocumentBuilder();
			Document doc = docBuilder.newDocument();
			Element root = doc.createElement("COPIED_COMPONENTS");
			doc.appendChild(root);
			int totalHeight = getChainHeight(b);
			if (b.getSql() != null && !b.getSql().isEmpty()) {
				// Row numbers injected for the previous band's rows must not bind
				// through this band's :NAME parameters.
				removeInjectedFields();
				PreparedStatement stmt = prepareStatmentWithBindVariables(b.getSql());
				if (stmt == null) {
					return;
				}
				try {
					ResultSet result = stmt.getResultSet();
					ResultSetMetaData resultmd = result.getMetaData();
					boolean nextResult = false;
					lastHeight = 0;
					List<DBField> groupColumns = b.getColumns();
					boolean groupingActive = !groupColumns.isEmpty();
					int groupLevels = groupColumns.size();
					List<List<Band>> headersByLevel = groupingActive ? groupBandsByLevel(b, BandType.GROUPH) : new ArrayList<List<Band>>();
					List<List<Band>> footersByLevel = groupingActive ? groupBandsByLevel(b, BandType.GROUPF) : new ArrayList<List<Band>>();
					GroupingState state = groupingActive ? buildGroupingState(groupColumns, footersByLevel) : null;
					List<String> previousGroupValues = null;
					List<DBField> previousRowFields = null;
					long rowNumber = 0;
					while (result.next()) {
						saveVariableToFieldList(result, resultmd);
						injectedFields.clear();
						List<String> currentGroupValues = groupingActive ? getGroupValues(b) : null;
						int changedLevel = -1;
						if (nextResult && groupingActive) {
							for (int i = 0; i < groupLevels; i++) {
								if (!Objects.equals(previousGroupValues.get(i), currentGroupValues.get(i))) {
									changedLevel = i;
									break;
								}
							}
						}
						if (changedLevel >= 0) {
							// close groups from the innermost changed level outwards
							List<Band> closingFooters = concatLevels(footersByLevel, groupLevels - 1, changedLevel, -1);
							YCorrection += renderGroupBands(closingFooters, b, doc, root, YCorrection, lastHeight, previousRowFields, state);
							resetGroupLevels(state, changedLevel);
						}
						if (nextResult) {
							YCorrection += lastHeight;
						}
						// The current row belongs to the (new) groups: advance the
						// counters after the closing footers consumed the old values.
						rowNumber++;
						accumulateRow(state);
						injectRowNumberFields(rowNumber, state);
						int startLevel = !nextResult ? 0 : changedLevel;
						List<Band> openingHeaders = (groupingActive && startLevel >= 0)
								? concatLevels(headersByLevel, startLevel, groupLevels - 1, 1) : new ArrayList<Band>();
						int groupHHeight = totalBandHeight(openingHeaders);
						if ((reqHeight - marginBottom) < (b.getY() + YCorrection + groupHHeight + totalHeight + pageFooterSize + footerSize) && special != 2) {
							handlePageBreak(b, special);
						}
						if (startLevel >= 0) {
							YCorrection += renderGroupBands(openingHeaders, b, doc, root, YCorrection, 0, null, state);
						}
						RenderedBand rendered = drawBandWithChild(b, doc, root, YCorrection);
						int shiftY = placementShift(b, special, rendered);
						placeComponents(rendered.components, shiftY);
						nextResult = true;
						lastHeight = rendered.height;
						previousGroupValues = currentGroupValues;
						previousRowFields = copyFields(DataService.FieldList);
					}
					if (nextResult && groupingActive) {
						List<Band> closingFooters = concatLevels(footersByLevel, groupLevels - 1, 0, -1);
						YCorrection += renderGroupBands(closingFooters, b, doc, root, YCorrection, lastHeight, previousRowFields, state);
					}
				} finally {
					stmt.close();
				}
			} else {
				if (special > 0) {
					if ((reqHeight - marginBottom) < (b.getY() + YCorrection + totalHeight + pageFooterSize + footerSize) && special != 2 && special != 3) {
						handlePageBreak(b, special);
					}
					RenderedBand rendered = drawBandWithChild(b, doc, root, YCorrection);
					int shiftY = placementShift(b, special, rendered);
					placeComponents(rendered.components, shiftY);
					if (special != 2) {
						lastHeight = rendered.height;
					}
					if (special == 1 || special == 3) {
						// HEADER/PAGEH sit above the following bands; push them down by the expansion.
						YCorrection += rendered.extraHeight;
					}
				}
			}
		} catch (Exception e) {
			e.printStackTrace();
		}
	}

	private List<String> getGroupValues(Band b) {
		List<String> values = new ArrayList<String>();
		for (DBField column : b.getColumns()) {
			String value = null;
			if (column.Name != null) {
				for (DBField field : DataService.FieldList) {
					if (field.Name != null && field.Name.equalsIgnoreCase(column.Name)) {
						value = field.Value;
						break;
					}
				}
			}
			values.add(value);
		}
		return values;
	}

	/** Groups the visible header/footer bands of the owner by their grouping column (i.e. group level). */
	private List<List<Band>> groupBandsByLevel(Band owner, BandType type) {
		List<DBField> columns = owner.getColumns();
		List<Band> available = new ArrayList<Band>();
		for (Band groupBand : Globals.getOrderedGroupBands(owner, type)) {
			available.add(groupBand);
		}
		List<List<Band>> byLevel = new ArrayList<List<Band>>();
		for (DBField column : columns) {
			List<Band> levelBands = new ArrayList<Band>();
			for (Band groupBand : new ArrayList<Band>(available)) {
				DBField bandColumn = groupBand.getGroupColumn();
				if (bandColumn != null && column.Name != null && column.Name.equalsIgnoreCase(bandColumn.Name)) {
					levelBands.add(groupBand);
					available.remove(groupBand);
				}
			}
			if (levelBands.isEmpty() && !available.isEmpty()) {
				levelBands.add(available.remove(0));
			}
			byLevel.add(levelBands);
		}
		return byLevel;
	}

	private List<Band> concatLevels(List<List<Band>> byLevel, int from, int to, int step) {
		List<Band> flat = new ArrayList<Band>();
		for (int i = from; step > 0 ? i <= to : i >= to; i += step) {
			if (i >= 0 && i < byLevel.size()) {
				flat.addAll(byLevel.get(i));
			}
		}
		return flat;
	}

	private int totalBandHeight(List<Band> bands) {
		int total = 0;
		for (Band b : bands) {
			total += b.getHeight();
		}
		return total;
	}

	private List<DBField> copyFields(List<DBField> fields) {
		List<DBField> copy = new ArrayList<DBField>();
		for (DBField field : fields) {
			DBField item = new DBField();
			item.Name = field.Name;
			item.Type = field.Type;
			item.Value = field.Value;
			item.RawValue = field.RawValue;
			copy.add(item);
		}
		return copy;
	}

	/**
	 * Renders the given group bands; footers use the last row of the ending group
	 * for substitutions. Each group footer additionally receives the aggregates
	 * and the row count of the group level it closes (see
	 * {@link #applyGroupFooterFields(Band, GroupingState)}). The saved list is a
	 * shallow copy: restoring it must keep the original field instances, because
	 * the renderer tracks the injected row-number fields by identity.
	 */
	private int renderGroupBands(List<Band> bands, Band owner, Document doc, Element root, int baseYCorrection,
			int extraOffset, List<DBField> footerFields, GroupingState state) {
		List<DBField> saved = footerFields == null ? null : new ArrayList<DBField>(DataService.FieldList);
		try {
			if (footerFields != null) {
				DataService.FieldList.clear();
				DataService.FieldList.addAll(copyFields(footerFields));
			}
			int renderedHeight = 0;
			for (Band groupBand : bands) {
				if (groupBand.getBandTypeEnum() == BandType.GROUPF && state != null) {
					applyGroupFooterFields(groupBand, state);
				}
				int groupYCorrection = baseYCorrection + owner.getY() + extraOffset + renderedHeight - groupBand.getY();
				RenderedBand rendered = drawBandWithChild(groupBand, doc, root, groupYCorrection);
				placeComponents(rendered.components, 0);
				renderedHeight += rendered.height;
			}
			return renderedHeight;
		} finally {
			if (saved != null) {
				DataService.FieldList.clear();
				DataService.FieldList.addAll(saved);
			}
		}
	}

	/**
	 * Makes the group aggregates of one footer available for substitution:
	 * GROUPROW becomes the number of rows of this group's level (instead of the
	 * innermost-group value inherited from the last row) and the SUM/AVG/MAX/MIN/
	 * COUNT fields of that level are appended, so :SUM(column) on a group footer
	 * totals the rows of the group it closes. The whole list is discarded when
	 * the caller restores the fields saved before the footer render.
	 */
	private void applyGroupFooterFields(Band groupBand, GroupingState state) {
		Integer level = state.footerLevels.get(groupBand);
		if (level == null || level.intValue() < 0 || level.intValue() >= state.columns.size()) {
			return;
		}
		String key = columnKey(state.columns.get(level.intValue()).Name);
		if (state.groupRowInjected) {
			for (int i = DataService.FieldList.size() - 1; i >= 0; i--) {
				DBField inherited = DataService.FieldList.get(i);
				if (inherited != null && "GROUPROW".equalsIgnoreCase(inherited.Name)) {
					DataService.FieldList.remove(i);
				}
			}
			Long rows = state.rowCounts.get(key);
			if (rows != null) {
				DBField groupRow = new DBField();
				groupRow.Name = "GROUPROW";
				groupRow.Type = "java.lang.Long";
				groupRow.Value = rows.toString();
				groupRow.RawValue = rows;
				DataService.FieldList.add(groupRow);
			}
		}
		AggregateService.AggregateSet aggregate = state.aggregates.get(key);
		if (aggregate != null) {
			DataService.FieldList.addAll(aggregate.toFields());
		}
	}

	/** Lowercased key under which a grouping column's accumulators are stored. */
	private static String columnKey(String name) {
		return name == null ? "" : name.toLowerCase(Locale.ROOT);
	}

	/** Builds the per-level accumulators of an owner band's grouping columns. */
	private static GroupingState buildGroupingState(List<DBField> groupColumns, List<List<Band>> footersByLevel) {
		GroupingState state = new GroupingState();
		state.columns = groupColumns;
		for (DBField column : groupColumns) {
			String key = columnKey(column.Name);
			state.aggregates.put(key, new AggregateService.AggregateSet());
			state.rowCounts.put(key, Long.valueOf(0));
		}
		for (int level = 0; level < footersByLevel.size(); level++) {
			for (Band footer : footersByLevel.get(level)) {
				state.footerLevels.put(footer, Integer.valueOf(level));
			}
		}
		return state;
	}

	/** Adds the current row to the report totals and to every group level. */
	private void accumulateRow(GroupingState state) {
		List<DBField> row = DataService.FieldList;
		totals.update(row);
		if (state == null) {
			return;
		}
		for (DBField column : state.columns) {
			String key = columnKey(column.Name);
			AggregateService.AggregateSet aggregate = state.aggregates.get(key);
			if (aggregate != null) {
				aggregate.update(row);
			}
			Long rows = state.rowCounts.get(key);
			state.rowCounts.put(key, Long.valueOf((rows == null ? 0 : rows.longValue()) + 1));
		}
	}

	/** Drops the accumulators of the group levels that just closed. */
	private static void resetGroupLevels(GroupingState state, int fromLevel) {
		for (int level = state.columns.size() - 1; level >= fromLevel; level--) {
			String key = columnKey(state.columns.get(level).Name);
			AggregateService.AggregateSet aggregate = state.aggregates.get(key);
			if (aggregate != null) {
				aggregate.clear();
			}
			state.rowCounts.put(key, Long.valueOf(0));
		}
	}

	/**
	 * Injects the row-number placeholders for the current row into FieldList:
	 * ROWNUM (aliases NR, LP) holds the row number of this band's query and
	 * GROUPROW the number of the row within its group (the row number itself
	 * when the band has no grouping). A real column or parameter of the same
	 * name wins: injection is skipped and the existing value keeps resolving.
	 */
	private void injectRowNumberFields(long rowNumber, GroupingState state) {
		injectRowNumberField("ROWNUM", rowNumber);
		injectRowNumberField("NR", rowNumber);
		injectRowNumberField("LP", rowNumber);
		long groupRow = rowNumber;
		if (state != null && !state.columns.isEmpty()) {
			Long rows = state.rowCounts.get(columnKey(state.columns.get(state.columns.size() - 1).Name));
			if (rows != null) {
				groupRow = rows.longValue();
			}
		}
		boolean injected = injectRowNumberField("GROUPROW", groupRow);
		if (state != null) {
			state.groupRowInjected = injected;
		}
	}

	/** Adds one synthetic long field unless a column/parameter of that name already exists. */
	private boolean injectRowNumberField(String name, long value) {
		if (containsName(DataService.FieldList, name) || containsName(DataService.Parameters, name)) {
			return false;
		}
		DBField field = new DBField();
		field.Name = name;
		field.Type = "java.lang.Long";
		field.Value = Long.toString(value);
		field.RawValue = Long.valueOf(value);
		DataService.FieldList.add(field);
		injectedFields.add(field);
		return true;
	}

	private static boolean containsName(List<DBField> fields, String name) {
		for (DBField field : fields) {
			if (field != null && field.Name != null && field.Name.equalsIgnoreCase(name)) {
				return true;
			}
		}
		return false;
	}

	/** Removes the fields injected for the previous row before a band query is prepared. */
	private void removeInjectedFields() {
		if (injectedFields.isEmpty()) {
			return;
		}
		DataService.FieldList.removeAll(injectedFields);
		injectedFields.clear();
	}

	/**
	 * Appends the report-wide aggregates before the report footer is built, so
	 * :SUM(column)/:COUNT(*) on the footer total every detail row of the report.
	 */
	private void appendTotals() {
		for (DBField field : totals.toFields()) {
			if (!containsName(DataService.FieldList, field.Name)) {
				DataService.FieldList.add(field);
			}
		}
	}

	private boolean BandToSkip(Band b) {
		BandType type = b.getBandTypeEnum();
		if (type == BandType.CHILD || type == BandType.GROUPH || type == BandType.GROUPF) return true;
		if (Globals.headerBand != null) {
			if(Globals.headerBand == b) return true;
		}
		if (Globals.pageHeaderBand != null) {
			if(Globals.pageHeaderBand == b) return true;
		}
		if (Globals.footerBand != null) {
			if(Globals.footerBand == b) return true;
		}
		if (Globals.pageFooterBand != null) {
			if(Globals.pageFooterBand == b) return true;
		}
		return false;
	}
}
