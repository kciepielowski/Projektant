package projektant;

import java.awt.Color;
import java.awt.Graphics;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;

import projektant.component.helpers.ComponentsInterface;
import projektant.component.helpers.ZIndexComparator;
import projektant.enums.BandType;

public class Band extends ExtPanel {
	private static final long serialVersionUID = 1L;
	public static int count = 1;
	private static List<Integer> freeNumber = new ArrayList<Integer>();
	private String name;
	private String sql;
	private String code;
	private Band fatherBand;
	private Band childBand;
	private BandType bandType;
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
		return (x <= getWidth() && y >= getY() && y <= getY()+getHeight());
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
			root.setTextContent(sql);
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
	@Override
	protected void paintComponent(Graphics g) {
		super.paintComponent(g);
		g.setColor(new Color(100, 100, 100, 100));
		g.drawString(name, 5, getHeight() - 5);
	}
	public void remove(ComponentsInterface cp) {
		componentsList.remove(cp);
	}
	public void removeAll() {
		componentsList.clear();
	};
	public void setBandType(BandType bandType) {
		BandType oldBandType = this.bandType;
		this.bandType = bandType;
		processSpecialBandTypes(bandType);
		switch (bandType) {
		case CHILD:
			break;
		case FOOTER:
			if(Globals.footerBand != null) {
				if(Globals.footerBand == this) {
					break;
				}
			}
			setFatherBand(null);
			if (Globals.footerBand != null) {
				Globals.footerBand.setBandType(BandType.NORMAL);
			}else {
				if(Globals.pageFooterBand != null) {
					if(Globals.pageFooterBand == this) {
						Globals.footerBand = this;
						break;
					}
				}
			}
			Globals.footerBand = this;
			Globals.moveBand(this, Globals.bandList.size());
			break;
		case HEADER:
			if(Globals.headerBand != null) {
				if(Globals.headerBand == this) {
					break;
				}
			}
			setFatherBand(null);
			if (Globals.headerBand != null) {
				Globals.headerBand.setBandType(BandType.NORMAL);
			} else {
				if(Globals.pageHeaderBand != null) {
					if(Globals.pageHeaderBand == this) {
						Globals.headerBand = this;
						break;
					}
				}
			}
			Globals.headerBand = this;
			Globals.moveBand(this, 0);
			break;
		case NORMAL:
			setFatherBand(null);
			break;
		case PAGEF:
			if(Globals.pageFooterBand != null) {
				if(Globals.pageFooterBand == this) {
					break;
				}
			}
			setFatherBand(null);
			if (Globals.pageFooterBand != null) {
				Globals.pageFooterBand.setBandType(BandType.NORMAL);
			}
			if (Globals.footerBand != null) {
				if (Globals.footerBand != this) {
					Globals.moveBand(this, Globals.bandList.indexOf(Globals.footerBand)-1);
				}
			}else {
				Globals.moveBand(this, Globals.bandList.size());
			}
			Globals.pageFooterBand = this;
			break;
		case PAGEH:
			if(Globals.pageHeaderBand != null) {
				if(Globals.pageHeaderBand == this) {
					break;
				}
			}
			setFatherBand(null);
			if (Globals.pageHeaderBand != null) {
				Globals.pageHeaderBand.setBandType(BandType.NORMAL);
			}
			if (Globals.headerBand != null) {
				if (Globals.headerBand != this) {
					Globals.moveBand(this, 1);
				}
			}else {
				Globals.moveBand(this, 0);
			}
			Globals.pageHeaderBand = this;
			break;
		default:
			break;
		}
		if (oldBandType != bandType) {
			switch (oldBandType) {
			case HEADER:
				Globals.headerBand = null;
				break;
			case FOOTER:
				Globals.footerBand = null;
				break;
			case PAGEH:
				Globals.pageHeaderBand = null;
				break;
			case PAGEF:
				Globals.pageFooterBand = null;
				break;
			default:
				break;
			}
		}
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
		if (fatherBand != null) {
			this.fatherBand.setChildBand(null);
		}
		this.fatherBand = fatherBand;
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
		this.sql = node.getTextContent();
	}
	public void setHeight(int h) {
		int bY = getY();
		int newH = h;
		int mSize = getMinSize();
		if (newH < mSize) newH = mSize;
		int bH = getHeight();
		setSize(getWidth(), newH);
		int bHchange = newH - bH;
		int pos = 0;
		for (Band b1 : Globals.bandList) {
			int b1Y = b1.getY();
			if (b1Y == 0) {
				pos = b1.getHeight();
				continue;
			}
			b1.setY(pos);
			pos = pos + b1.getHeight();
		}
		for (ComponentsInterface c : Globals.componentList) {
			int cY = c.getY();
			if (cY > (bH + bY)) {
				c.setY(cY + bHchange);
			}
		}
		PMainWindow.scrollPanel.repaint();
	}
	public void setName(String n) {
		name = n;
	}
	public void setSql(String sql) {
		this.sql = sql;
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
	public Band getChildBand() {
		return childBand;
	}
	public void setChildBand(Band childBand) {
		this.childBand = childBand;
	}
	public String getCode() {
		return code;
	}
	public void setCode(String code) {
		this.code = code;
	}
}