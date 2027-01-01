package projektant.component;

import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.Shape;
import java.awt.event.MouseEvent;
import java.awt.event.MouseListener;
import java.awt.event.MouseMotionListener;
import java.awt.event.MouseWheelEvent;
import java.awt.event.MouseWheelListener;
import java.awt.geom.AffineTransform;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import javax.swing.JTextPane;
import javax.swing.border.Border;
import javax.swing.text.Document;
import javax.swing.text.MutableAttributeSet;
import javax.swing.text.SimpleAttributeSet;
import javax.swing.text.StyleConstants;
import javax.swing.text.StyledDocument;

import projektant.Band;
import projektant.Globals;
import projektant.component.helpers.ComponentsInterface;
import projektant.component.helpers.VerticalAlignmentEditorKit;
import projektant.component.helpers.VerticalAlignmentEditorKitRTF;
import projektant.enums.FieldType;
import projektant.enums.VerticalAlignment;
import projektant.types.ComponentBorder;
import projektant.types.ComponentFunction;

public class RotatedLabel extends JTextPane implements ComponentsInterface{
	private static final long serialVersionUID = 4222001L;
	public static int count = 1;
	private static List<Integer> freeNumber = new ArrayList<Integer>();
	private static String contentTypeList[] = {"TEXT", "HTML", "RTF"};
	private static ComponentFunction[] componentsFunctions = {
			new ComponentFunction("TextContentType", String.class, "CONTENT_TYPE", 80, 20,200, 20, FieldType.COMBO, contentTypeList),
			new ComponentFunction("LineSpacing", float.class, "LINE_SPACING", 80, 20,200, 20, FieldType.TEXT, null),
			new ComponentFunction("AutoExpandHeight", boolean.class, "AUTO_EXPAND_HEIGHT", 200, 20,20, 20, FieldType.CHECKBOX, null)
	};
	
	public static List<Integer> getFreeNumber() {
		return freeNumber;
	}
	public static void setFreeNumber(List<Integer> freeNumber) {
		RotatedLabel.freeNumber = freeNumber;
	}
	private Band band;
	private int rotation;
	private String fieldName = null;
	private String textContent = null;
	private VerticalAlignment valigmnet = VerticalAlignment.TOP;
	private int aligment = StyleConstants.ALIGN_LEFT;
	public Shape shape;
	private ComponentBorder borderU, borderD, borderL, borderR;
	private String contentType = "TEXT";
	private String dateFormat = "";
	private String numberFormat = "";
	private boolean printVisible = true;
	private float lineSpacing = 1;
	private boolean autoExpandHeight = false;
	public RotatedLabel(int rot, int sx,int sy,int w, int h) {
		super();
		rotation=rot;
		setBounds(sx, sy, w, h);
		shape= new Rectangle(sx, sy, w, h);
		setEditorKit(new VerticalAlignmentEditorKit(valigmnet));
		super.setEditable(false);
		borderU = new ComponentBorder();
		borderD = new ComponentBorder();
		borderL = new ComponentBorder();
		borderR = new ComponentBorder();
		setDefaultName();
		setText(fieldName);
		setFontName("Arial");
		setFontSize(12);
		super.setEditable(false);
		super.setFocusable(false);
		super.addMouseListener(new MouseListener() {
			@Override
			public void mouseClicked(MouseEvent e) {
				e.translatePoint(getX(), getY());
				getParent().dispatchEvent(e);
			}
			@Override
			public void mouseEntered(MouseEvent e) {
				e.translatePoint(getX(), getY());
				getParent().dispatchEvent(e);
			}
			@Override
			public void mouseExited(MouseEvent e) {
				e.translatePoint(getX(), getY());
				getParent().dispatchEvent(e);
			}
			@Override
			public void mousePressed(MouseEvent e) {
				e.translatePoint(getX(), getY());
				getParent().dispatchEvent(e);
			}
			@Override
			public void mouseReleased(MouseEvent e) {
				e.translatePoint(getX(), getY());
				getParent().dispatchEvent(e);
			}
		});
		super.addMouseMotionListener(new MouseMotionListener() {
			@Override
			public void mouseDragged(MouseEvent e) {
				e.translatePoint(getX(), getY());
				getParent().dispatchEvent(e);
			}
			@Override
			public void mouseMoved(MouseEvent e) {
				e.translatePoint(getX(), getY());
				getParent().dispatchEvent(e);
			}
		});
		super.addMouseWheelListener(new MouseWheelListener() {
			@Override
			public void mouseWheelMoved(MouseWheelEvent e) {
				e.translatePoint(getX(), getY());
				getParent().dispatchEvent(e);
			}
		});
	}
	@Override
	public RotatedLabel clone() throws CloneNotSupportedException {
		final RotatedLabel copy = (RotatedLabel) super.clone();
		copy.rotation = rotation;
		copy.fieldName = fieldName;
		copy.valigmnet = valigmnet;
		copy.lineSpacing = lineSpacing;
		copy.autoExpandHeight = autoExpandHeight;
		copy.shape = shape;
		copy.borderU = borderU;
		copy.borderD = borderD;
		copy.borderL = borderL;
		copy.borderR = borderR;
		return copy;
	}
	@Override
	public boolean contains(int x, int y) {
		return shape.contains(x-getX(), y-getY());
	}
	@Override
	public void disposeComponent() {
		if(this.fieldName.startsWith("Label")){
			String number = this.fieldName.substring(5);
			try
			{
				RotatedLabel.freeNumber.add(Integer.parseInt(number));
			}catch(Exception e)
			{
			}
		}
	}
	void DrawBorders(Graphics g, int h, int w) {
		if(borderU.acive)
		{
			g.setColor(borderU.color);
			g.fillRect(0, 0, w, borderU.width);
		}
		if(borderD.acive)
		{
			g.setColor(borderD.color);
			g.fillRect(0, h-borderD.width, w, borderD.width);
		}
		if(borderL.acive)
		{
			g.setColor(borderL.color);
			g.fillRect(0, 0, borderL.width, h);
		}
		if(borderR.acive)
		{
			g.setColor(borderR.color);
			g.fillRect(w-borderR.width, 0, borderR.width, h);
		}
	}
	@Override
	public Band getBand() {
		return band;
	}
	@Override
	public ComponentFunction[] GetComponentFunctions(){
		return componentsFunctions;
	}
	@Override
	public ComponentBorder getDownBorder() {
		return borderD;
	}
	@Override
	public String getDateFormat() {
		return dateFormat;
	}
	@Override
	public String getFontName() {
		Font font = super.getFont();
		return font.getName();
	}
	@Override
	public float getFontSize() {
		Font font = super.getFont();
		return ((int)(font.getSize2D()/0.132f))/10f;
	}
	@Override
	public String getHorizontalAlignment() {
		MutableAttributeSet set = new SimpleAttributeSet(this.getParagraphAttributes());
		int alignment = StyleConstants.getAlignment(set);

		String result = "Right";
		if (alignment == StyleConstants.ALIGN_LEFT) result =  Globals.trans.getString("A_LEFT");
		else if (alignment == StyleConstants.ALIGN_CENTER) result = Globals.trans.getString("A_CENTER");
		else if (alignment == StyleConstants.ALIGN_RIGHT) result = Globals.trans.getString("A_RIGHT");
		return result;
	}
	@Override
	public ComponentBorder getLeftBorder() {
		return borderL;
	}
	public float getLineSpacing() {
		return lineSpacing;
	}
	public boolean getAutoExpandHeight() {
		return autoExpandHeight;
	}
	public void setAutoExpandHeight(boolean autoExpandHeight) {
		this.autoExpandHeight = autoExpandHeight;
	}
	/**
	 * Height (in local, unrotated coordinates) needed to display the current
	 * text at the current width. Never returns less than the current height.
	 */
	public int getRequiredTextHeight() {
		int w = getWidth();
		int h = getHeight();
		if (w <= 0 || h <= 0) {
			return h;
		}
		try {
			// The view lays out (and reports its preferred height) against the
			// current allocation, so give it a generous height while measuring
			// and restore the real size afterwards.
			setSize(w, Math.max(h, 100000));
			int required = getPreferredSize().height;
			return Math.max(h, required);
		} finally {
			setSize(w, h);
		}
	}
	
	@Override
	public String getName() {
		return fieldName;
	}
	@Override
	public String getNumberFormat() {
		return numberFormat;
	}
	@Override
	public ComponentBorder getRightBorder() {
		return borderR;
	}
	@Override
	public int getRotation() {
		return rotation;
	}
	@Override
	public String getText() {
		return textContent;
	}
	public String getTextContentType() {
		return Globals.trans.getString(this.contentType);
	}
	@Override
	public ComponentBorder getUpBorder() {
		return borderU;
	}
	@Override
	public String getVerticalAlignment() {
		String result = Globals.trans.getString("A_TOP");
		if (valigmnet == VerticalAlignment.BOTTOM) result = Globals.trans.getString("A_BOTTOM");
		else if (valigmnet == VerticalAlignment.CENTER) result = Globals.trans.getString("A_CENTER");
		else if (valigmnet == VerticalAlignment.TOP) result = Globals.trans.getString("A_TOP");
		return result;
	}
	@Override
	public int getX() {
		return getLocation().x;
	}
	@Override
	public int getY() {
		return getLocation().y;
	}
	public boolean gotBackground(){return true;}
	public boolean gotBorder(){return true;}
	public boolean gotFont(){return true;}
	public boolean gotForeground(){return true;}
	public boolean gotHorizontalAlignment(){return true;}
	public boolean gotLocation(){return true;}
	public boolean gotRotation(){return true;}
	public boolean gotSize(){return true;}
	public boolean gotText() {return true;}
	public boolean gotValueFormat(){return true;}
	public boolean gotVerticalAlignment(){return true;}
	@Override
	public boolean isFontBold() {
		int fontStyle = super.getFont().getStyle();
		return (fontStyle == Font.BOLD || fontStyle == (Font.BOLD + Font.ITALIC));
	}
	@Override
	public boolean isFontItalic() {
		int fontStyle = super.getFont().getStyle();
		return (fontStyle == Font.ITALIC || fontStyle == (Font.BOLD + Font.ITALIC));
	}
	@Override
	public void paintComponent(Graphics g) {
		int h = getHeight();
		int w = getWidth();
		if(rotation!=0){
			AffineTransform af = new AffineTransform();
			af.rotate(Math.toRadians(rotation), w / 2, h / 2);
			shape=af.createTransformedShape(new Rectangle(0, 0, w, h));
			g.setClip(shape);
			((Graphics2D)g).rotate(Math.toRadians(rotation), w / 2, h / 2);
		} else shape=getVisibleRect();
		super.paintComponent(g);
		DrawBorders(g, h, w);
		// if don't rotate selection border
		// ((Graphics2D)g).rotate(Math.toRadians(-rotation), getWidth() / 2, getHeight() / 2);
	}
	@Override
	public void setAllBorders(ComponentBorder cb) {
		borderU = cb;
		borderD = cb;
		borderL = cb;
		borderR = cb;
	}
	@Override
	public void setBand(Band b) {
		band = b;
	}
	@Override
	public void setBorder(Border border) {
		super.setBorder(border);
	}
	public void setDefaultName(){
		String text = "Label";
		if(getFreeNumber().size() > 0) {
			Collections.sort(getFreeNumber());
			text += String.valueOf(getFreeNumber().get(0));
			getFreeNumber().remove(0);
		}
		else {
			text += String.valueOf(count++);
		}
		this.fieldName = text;
	}
	@Override
	public void setDateFormat(String format) {
		dateFormat = format == null ? "" : format;
	}
	@Override
	public void setDownBorder(ComponentBorder cb) {
		borderD = cb;
	}
	@Override
	public void setFontBold(boolean bold) {
		int oldFontStyle = super.getFont().getStyle();
		int newFontStyle = Font.BOLD;
		if(bold) {
			switch(oldFontStyle){
			case Font.ITALIC:
				newFontStyle = Font.ITALIC + Font.BOLD;
				break;
			default:
				newFontStyle = Font.BOLD;
				break;
			}
		}else {
			switch(oldFontStyle){
			case Font.ITALIC + Font.BOLD:
			case Font.ITALIC:
				newFontStyle = Font.ITALIC;
				break;
			default:
				newFontStyle = Font.PLAIN;
				break;
			}
		}
		Font newFont = new Font(super.getFont().getName(), newFontStyle, super.getFont().getSize());
		super.setFont(newFont);
		if(!"TEXT".equals(contentType))setText(textContent);
	}
	@Override
	public void setFontItalic(boolean italic) {
		int oldFontStyle = super.getFont().getStyle();
		int newFontStyle = Font.ITALIC;
		if(italic){
			switch(oldFontStyle){
			case Font.BOLD:
				newFontStyle = Font.ITALIC + Font.BOLD;
				break;
			default:
				newFontStyle = Font.ITALIC;
				break;
			}
		}else{
			switch(oldFontStyle){
			case Font.ITALIC + Font.BOLD:
			case Font.BOLD:
				newFontStyle = Font.BOLD;
				break;
			default:
				newFontStyle = Font.PLAIN;
				break;
			}
		}
		Font newFont = new Font(super.getFont().getName(), newFontStyle, super.getFont().getSize());
		super.setFont(newFont);
		if(!"TEXT".equals(contentType))setText(textContent);
	}
	@Override
	public void setFontName(String name) {
		Font newFont = new Font(name, super.getFont().getStyle(), super.getFont().getSize());
		super.setFont(newFont);
		if("HTML".equals(contentType))setText(textContent);
	}
	@Override
	public void setFontSize(float size) {
		Font newFont = new Font(super.getFont().getName(), super.getFont().getStyle(), (int)size);
		super.setFont(newFont.deriveFont(size*1.32f));
		if("HTML".equals(contentType))setText(textContent);
	}
	@Override
	public void setHeight(int h) {
		setSize(getWidth(), h);
	}
	public void setHorizontalAlignment(int alignment) {
		StyledDocument doc = this.getStyledDocument();

		MutableAttributeSet set = new SimpleAttributeSet(this.getParagraphAttributes());
		StyleConstants.setAlignment(set,alignment);
		//	aligment = alignment;
		doc.setParagraphAttributes(0, doc.getLength(), set, false);
	}
	@Override
	public void setHorizontalAlignment(String alignment) {
		int result = StyleConstants.ALIGN_LEFT;
		StyledDocument doc = this.getStyledDocument();

		MutableAttributeSet set = new SimpleAttributeSet(this.getParagraphAttributes());
		if ( Globals.trans.getString("A_LEFT").equals(alignment) ) result = StyleConstants.ALIGN_LEFT;
		else if (Globals.trans.getString("A_CENTER").equals(alignment)) result = StyleConstants.ALIGN_CENTER;
		else if (Globals.trans.getString("A_RIGHT").equals(alignment)) result = StyleConstants.ALIGN_RIGHT;
		StyleConstants.setAlignment(set,result);
		aligment = result;
		setText(textContent);
		doc.setParagraphAttributes(0, doc.getLength(), set, false);
		/*if("HTML".equals(contentType))*/
	}
	@Override
	public void setLeftBorder(ComponentBorder cb) {
		borderL = cb;
	}
	public void setLineSpacing(float lineSpacing) {
		this.lineSpacing = lineSpacing;
		applyLineSpacing();
		repaint();
	}
	
	@Override
	public void setLocation(int x, int y) {
		int y2 = y;
		if(y<0) y2 = 0;
		int x2 = x;
		if(x<0) x2 = 0;
		super.setLocation(x2, y2);
		boolean notfound = true;
		boolean searchBand = false;
		if (band != null) {
			if(y2 < band.getY()  || y2 > band.getY() + band.getHeight()){
				band.remove((ComponentsInterface)this);
				searchBand = true;
			}
		}else {
			searchBand = true;
		}
		if(searchBand) {
			for (Band b : Globals.bandList) {
				int bY = b.getY();
				int bY2 = bY + b.getHeight();
				if(y2 >= bY  && y2 < bY2) {
					b.add((ComponentsInterface)this);
					this.setBand(b);
					notfound = false;
					break;
				}
			}
			if(notfound) {
				this.setBand(null);
			}
		}
	}
	@Override
	public void setNumberFormat(String format) {
		numberFormat = format == null ? "" : format;
	}
	@Override
	public void setName(String fieldName) {
		if(!this.fieldName.equals(fieldName)){
			if(this.fieldName.startsWith("Label")){
				String number = this.fieldName.substring(5);
				try{
					getFreeNumber().add(Integer.parseInt(number));
				}catch(Exception e){

				}
			}
			this.fieldName = fieldName;
		}
	}
	@Override
	public void setRightBorder(ComponentBorder cb) {
		borderR = cb;
	}
	@Override
	public void setRotation(int rot) {
		rotation=rot;
	}
	@Override
	public void setText(String text){
		Font f = super.getFont();
		if("RTF".equals(contentType)) {
			String start ="{\\rtf1";
			String end = "";

			if(f.isBold()){
				start += "\\b";
				end += "\\b0";
			}
			if(f.isItalic()){
				start += "\\i";
				end += "\\i00";
			}
			super.setText(start +" "+text.replace("\n", "\\par ")+end+" }");
		}else if("HTML".equals(contentType)) {
			String style = "margin: 0;";
			switch (aligment) {
			case StyleConstants.ALIGN_LEFT:
				style += "text-align:left;";
				break;
			case StyleConstants.ALIGN_RIGHT:
				style += "text-align:right;";
				break;
			case StyleConstants.ALIGN_CENTER:
				style += "text-align:center;";
				break;
			default:
				break;
			}
			style += "font-family: "+ f.getFontName()+";";
			style += "font-size: "+ f.getSize()+"px;";
			if(f.isItalic()) style += "font-style: italic;";
			if(f.isBold()) style += "font-weight: bold";
			super.setText("<p style=\""+style+"\">"+text.replace("\n", "<br\\>")+"</p>");
		}else {
			super.setText(text);
		}
		textContent = text;
		applyLineSpacing();
	}
	private void applyLineSpacing() {
		try {
			Document doc = getStyledDocument();
			if (doc == null || !(doc instanceof StyledDocument)) {
				return;
			}
			StyledDocument sdoc = (StyledDocument) doc;
			if (sdoc.getLength() <= 0) {
				return;
			}
			this.selectAll();
			MutableAttributeSet style = new SimpleAttributeSet();
			StyleConstants.setLineSpacing(style, (lineSpacing-1));
			sdoc.setParagraphAttributes(0, sdoc.getLength(), style, false);
		} catch (Exception e) {
			// ignore
		}
	}
	public void setTextContentType(String contentType) {
		if(!Globals.trans.getString(this.contentType).equals(contentType)){
			for(String s : RotatedLabel.contentTypeList) {
				if(Globals.trans.getString(s).equals(contentType)){
					this.contentType = s;
					switch(s) {
					case "TEXT":
						setEditorKit(new VerticalAlignmentEditorKit(valigmnet));
						setHorizontalAlignment(aligment);
						setText(textContent);
						break;
					case "HTML":
						setEditorKit(createEditorKitForContentType("text/html"));
						setText(textContent);
						break;
					case "RTF":
						setEditorKit(new VerticalAlignmentEditorKitRTF(valigmnet));
						setText(textContent);
						setHorizontalAlignment(aligment);
						break;
					default:
						setEditorKit(new VerticalAlignmentEditorKit(valigmnet));
						setText(textContent);
						break;
					}
				}
			}
			this.repaint();
		}
	}
	@Override
	public void setUpBorder(ComponentBorder cb) {
		borderU = cb;
	}
	@Override
	public void setVerticalAlignment(String alignment) {
		if ( Globals.trans.getString("A_BOTTOM").equals(alignment) ) valigmnet = VerticalAlignment.BOTTOM;
		else if (Globals.trans.getString("A_CENTER").equals(alignment)) valigmnet = VerticalAlignment.CENTER;
		else if (Globals.trans.getString("A_TOP").equals(alignment)) valigmnet = VerticalAlignment.TOP;
		switch(contentType) {
		case "TEXT":
			setEditorKit(new VerticalAlignmentEditorKit(valigmnet));
			setText(textContent);
			setHorizontalAlignment(aligment);
			break;
		case "HTML":
			break;
		case "RTF":
			setEditorKit(new VerticalAlignmentEditorKitRTF(valigmnet));
			setText(textContent);
			setHorizontalAlignment(aligment);
			break;
		default:
			setEditorKit(new VerticalAlignmentEditorKit(valigmnet));
			break;
		}
	}
	@Override
	public void setWidth(int w) {
		setSize(w, getHeight());
	}
	@Override
	public void setX(int x) {
		setLocation(x, getY());
	}
	@Override
	public void setY(int y) {
		setLocation(getX(), y);
	}
	@Override
	public boolean getVisible() {
		return this.printVisible;
	}
	@Override
	public void setVisible(boolean value) {
		printVisible = value;
	}
}