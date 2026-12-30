package projektant;

import java.awt.Color;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import javax.swing.SwingUtilities;

import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;

import projektant.component.helpers.ComponentsInterface;
import projektant.component.helpers.ZIndexComparator;
import projektant.enums.BandType;
import projektant.types.DBField;

public class Band extends ExtPanel {
	private static final long serialVersionUID = 1L;
	public static int count = 1;
	private static List<Integer> freeNumber = new ArrayList<Integer>();
	private String name;
	private String sql;
	private String code;
	private Band fatherBand;
	private Band childBand;
	private String fatherBandName;
	private BandType bandType;
	private boolean hidden;
	/** Grouping columns of a NORMAL band (ordered by group level), or the single column of a GROUPH/GROUPF band. */
	private List<DBField> columns = new ArrayList<DBField>();
	public List<ComponentsInterface> componentsList = new ArrayList<ComponentsInterface>();
	public Band() {
		super();
		setDefaultName();
		super.isBackground = false;
		bandType = BandType.NORMAL;
	}
	@SuppressWarnings("unchecked")
	public void add(ComponentsInterface c) {
		componentsList.add(c);
		componentsList.sort(new ZIndexComparator());
	}
	@Override
	public boolean contains(int x, int y) {
		return (x >= getX() && x <= getX()+getWidth() && y >= getY() && y <= getY()+getHeight());
	}
	public void disposeComponent() {
		if (this.name.startsWith("band")) {
			String number = this.name.substring(4);
			try {
				Band.freeNumber.add(Integer.parseInt(number));
			} catch (Exception e) {
			}
		}
	}
	public Element getAsXMLElement(Document document) {
		try {
			Element root = document.createElement("BAND");
			root.setAttribute("Name", getName());
			root.setAttribute("Height", Integer.toString(getHeight()));
			root.setAttribute("Type", getBandTypeXML());
			if (hidden) {
				root.setAttribute("Hidden", "true");
			}
			if (fatherBand != null) {
				root.setAttribute("Father", fatherBand.getName());
			} else if (fatherBandName != null && !fatherBandName.isEmpty()) {
				root.setAttribute("Father", fatherBandName);
			}
			root.setTextContent(sql);
			if (!columns.isEmpty()) {
				Element columnsElement = document.createElement("COLUMNS");
				for (DBField column : columns) {
					Element columnElement = document.createElement("COLUMN");
					columnElement.setAttribute("Name", column.Name);
					if (column.Type != null) {
						columnElement.setAttribute("Type", column.Type);
					}
					columnsElement.appendChild(columnElement);
				}
				root.appendChild(columnsElement);
			}
			if (code != null && !code.isEmpty()) {
				Element codeElement = document.createElement("CODE");
				codeElement.setTextContent(code);
				root.appendChild(codeElement);
			}
			return root;
		} catch (Exception e) {
			e.printStackTrace();
		}
		return null;
	}
	public BandType getBandTypeEnum() {
		return bandType;
	}
	public Band getFatherBand() {
		return fatherBand;
	}
	public int getHeight() {
		return super.getHeight();
	}
	public boolean isHidden() {
		return hidden;
	}
	public void setHidden(boolean hidden) {
		this.hidden = hidden;
		if (PMainWindow.scrollPanel != null) {
			PMainWindow.scrollPanel.repaint();
		}
	}
	public int getMinSize() {
		int minSize = 1;
		int bY = getY();
		for(ComponentsInterface c: componentsList) {
			int cY = c.getY() + 1 - bY;
			if (minSize < cY) {
				minSize = cY;
			}
		}
		return minSize;
	}
	public String getName() {
		return name;
	}
	public String getSql() {
		return sql;
	}
	public List<DBField> getColumns() {
		return new ArrayList<DBField>(columns);
	}
	public void setColumns(List<DBField> columns) {
		List<DBField> unique = new ArrayList<DBField>();
		for (DBField field : copyColumns(columns)) {
			boolean duplicate = false;
			for (DBField existing : unique) {
				if (existing.Name.equalsIgnoreCase(field.Name)) {
					duplicate = true;
					break;
				}
			}
			if (!duplicate) {
				unique.add(field);
			}
		}
		this.columns = unique;
		if (bandType == BandType.NORMAL) {
			Globals.ensureGroupBands(this);
		}
	}
	public DBField getGroupColumn() {
		return columns.isEmpty() ? null : columns.get(0);
	}
	public void setGroupColumn(DBField column) {
		List<DBField> list = new ArrayList<DBField>();
		if (column != null && column.Name != null && !column.Name.isEmpty()) {
			list.add(column);
		}
		setColumns(list);
	}
	public void setGroupColumnByName(String name) {
		DBField selected = null;
		if (name != null && !name.isEmpty() && !Globals.trans.getString("NONE").equals(name)) {
			selected = new DBField();
			selected.Name = name;
			for (DBField available : Globals.getSelectDescription(sql)) {
				if (available.Name != null && available.Name.equalsIgnoreCase(name)) {
					selected.Type = available.Type;
					break;
				}
			}
		}
		setGroupColumn(selected);
		if (PMainWindow.propertiesPanel != null) {
			SwingUtilities.invokeLater(PMainWindow::refreshPropertiesPanel);
		}
	}
	public boolean isGroupingActive() {
		return !columns.isEmpty();
	}
	private static List<DBField> copyColumns(List<DBField> source) {
		List<DBField> copy = new ArrayList<DBField>();
		if (source != null) {
			for (DBField field : source) {
				if (field != null && field.Name != null && !field.Name.isEmpty()) {
					DBField item = new DBField();
					item.Name = field.Name;
					item.Type = field.Type;
					copy.add(item);
				}
			}
		}
		return copy;
	}
	@Override
	protected void paintComponent(Graphics g) {
		super.paintComponent(g);
		if (hidden) {
			Graphics2D g2 = (Graphics2D) g.create();
			try {
				int w = getWidth();
				int h = getHeight();
				g2.clipRect(0, 0, w, h);
				g2.setColor(new Color(140, 140, 140, 100));
				for (int x = -h; x <= w; x += 10) {
					g2.drawLine(x, h, x + h, 0);
				}
			} finally {
				g2.dispose();
			}
		}
		g.setColor(hidden ? new Color(180, 80, 80, 140) : new Color(100, 100, 100, 100));
		String label = name + " (" + getBandCaption();
		if (hidden) {
			label += ", " + Globals.trans.getString("HIDDEN");
		}
		g.drawString(label + ")", 5, getHeight() - 5);
	}
	public void remove(ComponentsInterface cp) {
		componentsList.remove(cp);
	}
	public void removeAll() {
		componentsList.clear();
	};
	public void setBandType(BandType bandType) {
		BandType oldBandType = this.bandType;
		if (bandType != BandType.CHILD && bandType != BandType.GROUPH && bandType != BandType.GROUPF) {
			setFatherBand(null);
		}
		this.bandType = bandType;
		processSpecialBandTypes(bandType);
		switch (bandType) {
		case CHILD:
			if (fatherBand == null) {
				attachDefaultFather();
			}
			break;
		case GROUPH:
		case GROUPF:
			if (fatherBand == null) {
				attachDefaultGroupFather();
			}
			break;
		case FOOTER:
			demoteSpecialBand(Globals.footerBand);
			Globals.footerBand = this;
			break;
		case HEADER:
			demoteSpecialBand(Globals.headerBand);
			Globals.headerBand = this;
			break;
		case PAGEF:
			demoteSpecialBand(Globals.pageFooterBand);
			Globals.pageFooterBand = this;
			break;
		case PAGEH:
			demoteSpecialBand(Globals.pageHeaderBand);
			Globals.pageHeaderBand = this;
			break;
		case NORMAL:
		default:
			break;
		}
		if (oldBandType != bandType) {
			switch (oldBandType) {
			case HEADER:
				if (Globals.headerBand == this) Globals.headerBand = null;
				break;
			case FOOTER:
				if (Globals.footerBand == this) Globals.footerBand = null;
				break;
			case PAGEH:
				if (Globals.pageHeaderBand == this) Globals.pageHeaderBand = null;
				break;
			case PAGEF:
				if (Globals.pageFooterBand == this) Globals.pageFooterBand = null;
				break;
			default:
				break;
			}
		}
		Globals.orderBands();
	}
	private void demoteSpecialBand(Band previous) {
		if (previous != null && previous != this) {
			previous.bandType = BandType.NORMAL;
		}
	}
	private void attachDefaultFather() {
		int index = Globals.bandList.indexOf(this);
		for (int i = index - 1; i >= 0; i--) {
			Band candidate = Globals.bandList.get(i);
			if (!candidate.isDescendantOf(this)) {
				setFatherBand(candidate);
				return;
			}
		}
	}
	private void attachDefaultGroupFather() {
		for (Band candidate : Globals.bandList) {
			if (candidate != this && candidate.getBandTypeEnum() == BandType.NORMAL) {
				setFatherBand(candidate);
				return;
			}
		}
	}
	/** True when this band is a child (directly or transitively) of the given band. */
	public boolean isDescendantOf(Band ancestor) {
		Band current = fatherBand;
		while (current != null) {
			if (current == ancestor) {
				return true;
			}
			current = current.fatherBand;
		}
		return false;
	}
	private void processSpecialBandTypes(BandType bandType) {
		if(Globals.headerBand != null && bandType != BandType.HEADER) {
			if(Globals.headerBand == this) {
				Globals.headerBand = null;
			}
		}
		if(Globals.footerBand != null && bandType != BandType.FOOTER) {
			if(Globals.footerBand == this) {
				Globals.footerBand = null;
			}
		}
		if(Globals.pageHeaderBand != null && bandType != BandType.PAGEH) {
			if(Globals.pageHeaderBand == this) {
				Globals.pageHeaderBand = null;
			}
		}
		if(Globals.pageFooterBand != null && bandType != BandType.PAGEF) {
			if(Globals.pageFooterBand == this) {
				Globals.pageFooterBand = null;
			}
		}
	}
	public void setDefaultName() {
		String text = "band";
		if (freeNumber.size() > 0) {
			Collections.sort(freeNumber);
			text += String.valueOf(freeNumber.get(0));
			freeNumber.remove(0);
		} else {
			text += String.valueOf(count++);
		}
		this.name = text;
	}
	public void setFatherBand(Band fatherBand) {
		if ((this.bandType != BandType.CHILD && this.bandType != BandType.GROUPH && this.bandType != BandType.GROUPF) || fatherBand == this
				|| (fatherBand != null && fatherBand.isDescendantOf(this))) {
			return;
		}
		if (this.fatherBand == fatherBand) {
			return;
		}
		Band oldFather = this.fatherBand;
		this.fatherBand = null;
		if (oldFather != null && oldFather.childBand == this) {
			oldFather.childBand = null;
		}
		this.fatherBand = fatherBand;
		if (isGroupBand() && fatherBand != null) {
			DBField ownColumn = getGroupColumn();
			for (Band b : new ArrayList<Band>(Globals.bandList)) {
				if (b != this && b.getBandTypeEnum() == bandType && b.getFatherBand() == fatherBand) {
					DBField otherColumn = b.getGroupColumn();
					if (ownColumn == null || otherColumn == null || ownColumn.Name == null
							|| ownColumn.Name.equalsIgnoreCase(otherColumn.Name)) {
						b.setFatherBand(null);
					}
				}
			}
		}
		if (fatherBand != null && this.bandType == BandType.CHILD) {
			Band oldChild = fatherBand.childBand;
			if (oldChild != null && oldChild != this) {
				oldChild.fatherBand = null;
			}
			fatherBand.childBand = this;
			Globals.orderBands();
		}
	}
	public void setFatherBandByName(String name) {
		Band father = null;
		if (name != null && !name.isEmpty() && !Globals.trans.getString("NONE").equals(name)) {
			for (Band b : Globals.bandList) {
				if (b.getName().equals(name)) {
					father = b;
					break;
				}
			}
		}
		setFatherBand(father);
		if (isGroupBand()) {
			Globals.orderBands();
		}
		if (PMainWindow.propertiesPanel != null) {
			SwingUtilities.invokeLater(PMainWindow::refreshPropertiesPanel);
		}
	}
	public void setFromNode(Node node) {
		Node nameNode = node.getAttributes().getNamedItem("Name");
		if (nameNode != null) {
			String name = nameNode.getNodeValue();
			this.name = name;
		}
		Node heightNode = node.getAttributes().getNamedItem("Height");
		if (heightNode != null) {
			setHeight(Integer.parseInt(heightNode.getNodeValue()));
		}
		Node hiddenNode = node.getAttributes().getNamedItem("Hidden");
		hidden = hiddenNode != null && Boolean.parseBoolean(hiddenNode.getNodeValue());
		Node fatherNode = node.getAttributes().getNamedItem("Father");
		if (fatherNode != null) {
			this.fatherBandName = fatherNode.getNodeValue();
		}
		StringBuilder sqlText = new StringBuilder();
		NodeList children = node.getChildNodes();
		for (int i = 0; i < children.getLength(); i++) {
			Node child = children.item(i);
			if (child.getNodeType() == Node.TEXT_NODE || child.getNodeType() == Node.CDATA_SECTION_NODE) {
				sqlText.append(child.getNodeValue());
			}
		}
		this.sql = sqlText.toString();
		columns.clear();
		code = null;
		if (node instanceof Element) {
			NodeList codeNodes = ((Element) node).getElementsByTagName("CODE");
			if (codeNodes.getLength() > 0) {
				code = codeNodes.item(0).getTextContent();
			}
			NodeList columnNodes = ((Element) node).getElementsByTagName("COLUMN");
			for (int i = 0; i < columnNodes.getLength(); i++) {
				Node columnNode = columnNodes.item(i);
				Node colNameNode = columnNode.getAttributes().getNamedItem("Name");
				if (colNameNode != null) {
					DBField field = new DBField();
					field.Name = colNameNode.getNodeValue();
					Node colTypeNode = columnNode.getAttributes().getNamedItem("Type");
					field.Type = colTypeNode != null ? colTypeNode.getNodeValue() : null;
					columns.add(field);
				}
			}
		}
	}
	public String getFatherBandName() {
		return fatherBandName;
	}
	public void setFatherBandName(String fatherBandName) {
		this.fatherBandName = fatherBandName;
	}
	public void setHeight(int h) {
		int bY = getY();
		int newH = h;
		int mSize = getMinSize();
		if (newH < mSize) newH = mSize;
		int bH = getHeight();
		setSize(getWidth(), newH);
		int bHchange = newH - bH;
		int pos = Globals.getContentTopPx();
		for (Band b1 : Globals.bandList) {
			b1.setY(pos);
			pos = pos + b1.getHeight();
		}
		for (ComponentsInterface c : Globals.componentList) {
			int cY = c.getY();
			if (cY > (bH + bY)) {
				c.setY(cY + bHchange);
			}
		}
		if (PMainWindow.scrollPanel != null) {
			PMainWindow.scrollPanel.repaint();
		}
	}
	public void setName(String n) {
		name = n;
	}
	public void setSql(String sql) {
		this.sql = sql;
		Globals.ConnectToDB();
		if (!isGroupBand() && isGroupingActive()) {
			// keep only grouping columns that still exist in the new SQL
			List<DBField> available = Globals.getSelectDescription(sql);
			List<DBField> filtered = new ArrayList<DBField>();
			for (DBField sel : columns) {
				for (DBField a : available) {
					if (a.Name != null && sel.Name != null && a.Name.equalsIgnoreCase(sel.Name)) {
						DBField kept = new DBField();
						kept.Name = a.Name;
						kept.Type = a.Type;
						filtered.add(kept);
						break;
					}
				}
			}
			columns = filtered;
			Globals.ensureGroupBands(this);
		}
	}
	public void setWidth(int w) {
		setSize(w, getHeight());
	}
	public void setY(int y) {
		setLocation(getX(), y);
	}
	public void setBandType(String bandType) {
		if(!Globals.trans.getString(this.bandType.name()).equals(bandType)){
			for (BandType bt : BandType.values()) {
				if(Globals.trans.getString(bt.name()).equals(bandType)){
					setBandType(bt);
					if (PMainWindow.propertiesPanel != null) {
						SwingUtilities.invokeLater(PMainWindow::refreshPropertiesPanel);
					}
					break;
				}
			}
		}
	}
	public void setBandTypeXML(String bandType) {
		if(!this.bandType.name().equals(bandType)){
			for (BandType bt : BandType.values()) {
				if(bt.name().equals(bandType)){
					setBandType(bt);
					break;
				}
			}
		}
	}
	public String getBandTypeXML() {
		return this.bandType.name();
	}
	public String getBandType() {
		return Globals.trans.getString(this.bandType.name());
	}
	/** Caption shown on the band in the designer; group bands also name their grouping column. */
	public String getBandCaption() {
		String caption = getBandType();
		if (isGroupBand()) {
			DBField column = getGroupColumn();
			if (column != null && column.Name != null && !column.Name.isEmpty()) {
				caption += ": " + column.Name;
			}
		}
		return caption;
	}
	public Band getChildBand() {
		return childBand;
	}
	public void setChildBand(Band childBand) {
		if (childBand == null) {
			if (this.childBand != null && this.childBand.fatherBand == this) {
				this.childBand.fatherBand = null;
			}
			this.childBand = null;
		} else if (childBand != this && childBand.getBandTypeEnum() == BandType.CHILD) {
			childBand.setFatherBand(this);
		}
	}
	public void setChildBandByName(String name) {
		Band child = null;
		if (name != null && !name.isEmpty() && !Globals.trans.getString("NONE").equals(name)) {
			for (Band b : Globals.bandList) {
				if (b.getName().equals(name) && b.getBandTypeEnum() == BandType.CHILD) {
					child = b;
					break;
				}
			}
		}
		setChildBand(child);
		if (PMainWindow.propertiesPanel != null) {
			SwingUtilities.invokeLater(PMainWindow::refreshPropertiesPanel);
		}
	}
	public String getCode() {
		return code;
	}
	public void setCode(String code) {
		this.code = code;
	}
	public boolean isGroupBand() {
		return bandType == BandType.GROUPH || bandType == BandType.GROUPF;
	}
	public static boolean isGroupBandType(BandType type) {
		return type == BandType.GROUPH || type == BandType.GROUPF;
	}
}
