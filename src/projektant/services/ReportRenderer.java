package projektant.services;

import java.awt.Dimension;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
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
	private ComponentsInterface componentPointer;
	private int YCorrection;
	private int lastHeight;
	private int reqHeight;
	private int pageCount;
	private int pageFooterSize;
	private int footerSize;
	@SuppressWarnings("unused")
	private boolean lastGotHeader;

	public ReportRenderer() {
		content = new ExtPanel();
		content.setOpaque(false);
		page = new ExtPanel();
		page.isPage = false;
		page.setOpaque(false);
		content.add(page, 0);
		pageWidth = Globals.page.getWidth();
		onePageHeight = Globals.page.getHeight() / Globals.page.pageCount;
		page.setBounds(0, 0, pageWidth, onePageHeight);
		page.setPreferredSize(new Dimension(pageWidth, onePageHeight));
		page.setLayout(null);
		page.setFocusable(false);

		CodeInterpreterService.beginRender();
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
				YCorrection = (reqHeight - Globals.pageFooterBand.getY() - pageFooterSize - footerSize);
				processBand(Globals.pageFooterBand, 2);
			}
			// PAGEH is drawn once on the first page above and repeated at the top of every
			// new page in handlePageBreak; drawing it again here would overprint HEADER
			// on single-page reports (where (pageCount - 1) * onePageHeight == 0).
			if (Globals.footerBand != null) {
				YCorrection = (reqHeight - Globals.footerBand.getY() - footerSize);
				processBand(Globals.footerBand, 2);
			}
			if (page.getHeight() < reqHeight) {
				page.pageCount = ((int) Math.ceil((double) reqHeight / (double) onePageHeight));
				int newHeight = page.pageCount * onePageHeight;
				page.setBounds(0, 0, pageWidth, newHeight);
				page.setPreferredSize(new Dimension(pageWidth, newHeight));
			}
			content.setSize(new Dimension(pageWidth, page.getHeight()));
			content.setPreferredSize(content.getSize());
			content.repaint(2000);
		} finally {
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

	private String setBindVariables(String sql, List<String> bindVariables) {
		bindVariables.clear();
		String newSql = sql;
		String word = "";
		boolean start = false;
		for(int i = 0; i < sql.length(); i++) {
			char c = sql.charAt(i);
			if(start) {
				if (Character.isLetterOrDigit(c) || c == '_') {
					word += c;
				} else {
					start = false;
					bindVariables.add(word);
					newSql = newSql.replaceFirst(":" + word, "?");
				}
			}
			if (c == ':') {
				word = "";
				start = true;
			}
		}
		if (start) {
			bindVariables.add(word);
			newSql = newSql.replaceFirst(":" + word, "?");
		}
		return newSql;
	}

	private PreparedStatement prepareStatmentWithBindVariables(String sqlTemplate) {
		Globals.ConnectToDB();
		List<String> bindVariables = new ArrayList<String>();
		String sql = setBindVariables(sqlTemplate, bindVariables);
		try {
			PreparedStatement pstmt = Globals.connection.prepareStatement(sql);
			int idx = 1;
			for (String s : bindVariables)
			{
				boolean found = false;
				for (DBField dbf : DataService.Parameters) {
					if (dbf.Name.toUpperCase().equals(s.toUpperCase()))
					{
						found = true;
						switch(dbf.Type) {
						case "java.lang.String":
							pstmt.setString(idx, dbf.Value);
							break;
						default :
							pstmt.setLong(idx, Long.parseLong(dbf.Value));
							break;
						}
						break;
					}
				}
				for (DBField dbf : DataService.FieldList) {
					if (dbf.Name.toUpperCase().equals(s.toUpperCase())) {
						found = true;
						switch(dbf.Type) {
						case "java.lang.String":
							pstmt.setString(idx, dbf.Value);
							break;
						default :
							pstmt.setLong(idx, Long.parseLong(dbf.Value));
							break;
						}
						break;
					}
				}
				if(!found) {
					pstmt.setNull(idx, java.sql.Types.NULL);
				}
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
		if (b == null || b.isHidden() || !visited.add(b)) {
			return 0;
		}
		int height = b.getHeight();
		Band child = Globals.getChildBand(b);
		if (child != null) {
			height += getChainHeight(child, visited);
		}
		return height;
	}

	/**
	 * Draws the band and, right below it, the whole chain of child bands using
	 * the same DataService.FieldList (child bands never run their own query).
	 */
	private void drawBandWithChild(Band b, Document doc, Element root, int yCorrection) {
		drawBandWithChild(b, doc, root, yCorrection, new HashSet<Band>());
	}

	private void drawBandWithChild(Band b, Document doc, Element root, int yCorrection, Set<Band> visited) {
		if (b == null || b.isHidden() || !visited.add(b)) {
			return;
		}
		drawComponents(b, doc, root, yCorrection);
		Band child = Globals.getChildBand(b);
		if (child != null) {
			int childYCorrection = yCorrection + b.getY() + b.getHeight() - child.getY();
			drawBandWithChild(child, doc, root, childYCorrection, visited);
		}
	}

	private void drawComponents(Band b, Document doc, Element root, int YCorrection) {
		while (root.hasChildNodes()) {
			root.removeChild(root.getFirstChild());
		}
		CodeInterpreterService.execute(b.getCode());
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
					// Substitute longer names first so a prefix (e.g. :ID) does not replace part of :ID2.
					replacements.sort((first, second) -> Integer.compare(second.Name.toUpperCase().length(), first.Name.toUpperCase().length()));
					for (DBField dbf : replacements) {
						text = text.replace(":"+dbf.Name.toUpperCase(), dbf.Value);
					}
					componentPointer.setText(text);
				}
				content.add((java.awt.Component) componentPointer);
				content.setComponentZOrder((java.awt.Component) componentPointer, 0);
				componentPointer.setBorder(null);
			} catch (NumberFormatException e) {
				e.printStackTrace();
			}
		}
	}

	private void handlePageBreak(Band b, int special) {
		lastGotHeader = false;
		if (pageFooterSize > 0 && Globals.pageFooterBand != null && !Globals.pageFooterBand.isHidden()) {
			YCorrection = ((pageCount * onePageHeight) - Globals.pageFooterBand.getY() - pageFooterSize - footerSize);
			processBand(Globals.pageFooterBand, 2);
		}
		if (Globals.pageHeaderBand != null && !Globals.pageHeaderBand.isHidden() && special != 3) {
			YCorrection = (reqHeight - Globals.pageHeaderBand.getY());
			processBand(Globals.pageHeaderBand, 3);
			lastGotHeader = true;
		} else {
			YCorrection = (reqHeight - b.getY());
		}
		pageCount++;
		reqHeight = pageCount * onePageHeight;
	}

	private void processBand(Band b, int special) {
		if (b == null || b.isHidden() || b.getBandTypeEnum() == BandType.CHILD || Band.isGroupBandType(b.getBandTypeEnum())) {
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
					List<String> previousGroupValues = null;
					List<DBField> previousRowFields = null;
					while (result.next()) {
						saveVariableToFieldList(result, resultmd);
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
							YCorrection += renderGroupBands(closingFooters, b, doc, root, YCorrection, lastHeight, previousRowFields);
						}
						if (nextResult) {
							YCorrection += lastHeight;
						}
						int startLevel = !nextResult ? 0 : changedLevel;
						List<Band> openingHeaders = (groupingActive && startLevel >= 0)
								? concatLevels(headersByLevel, startLevel, groupLevels - 1, 1) : new ArrayList<Band>();
						int groupHHeight = totalBandHeight(openingHeaders);
						if ((reqHeight) < (b.getY() + YCorrection + groupHHeight + totalHeight + pageFooterSize + footerSize) && special != 2) {
							handlePageBreak(b, special);
						}
						if (startLevel >= 0) {
							YCorrection += renderGroupBands(openingHeaders, b, doc, root, YCorrection, 0, null);
						}
						drawBandWithChild(b, doc, root, YCorrection);
						nextResult = true;
						lastHeight = totalHeight;
						previousGroupValues = currentGroupValues;
						previousRowFields = copyFields(DataService.FieldList);
					}
					if (nextResult && groupingActive) {
						List<Band> closingFooters = concatLevels(footersByLevel, groupLevels - 1, 0, -1);
						YCorrection += renderGroupBands(closingFooters, b, doc, root, YCorrection, lastHeight, previousRowFields);
					}
				} finally {
					stmt.close();
				}
			} else {
				if (special > 0) {
					if ((reqHeight) < (b.getY() + YCorrection + totalHeight + pageFooterSize + footerSize) && special != 2 && special != 3) {
						handlePageBreak(b, special);
					}
					drawBandWithChild(b, doc, root, YCorrection);
					if (special != 2) {
						lastHeight = totalHeight;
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
			if (!groupBand.isHidden()) {
				available.add(groupBand);
			}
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
			copy.add(item);
		}
		return copy;
	}

	/** Renders the given group bands; footers use the last row of the ending group for substitutions. */
	private int renderGroupBands(List<Band> bands, Band owner, Document doc, Element root, int baseYCorrection,
			int extraOffset, List<DBField> footerFields) {
		List<DBField> saved = footerFields == null ? null : copyFields(DataService.FieldList);
		try {
			if (footerFields != null) {
				DataService.FieldList.clear();
				DataService.FieldList.addAll(copyFields(footerFields));
			}
			int renderedHeight = 0;
			for (Band groupBand : bands) {
				int groupYCorrection = baseYCorrection + owner.getY() + extraOffset + renderedHeight - groupBand.getY();
				drawComponents(groupBand, doc, root, groupYCorrection);
				renderedHeight += groupBand.getHeight();
			}
			return renderedHeight;
		} finally {
			if (saved != null) {
				DataService.FieldList.clear();
				DataService.FieldList.addAll(saved);
			}
		}
	}

	private boolean BandToSkip(Band b) {
		if (b.isHidden()) return true;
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
