package projektant.component;

import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import javax.swing.JPanel;
import javax.swing.border.Border;

import projektant.Band;
import projektant.Globals;
import projektant.component.helpers.ComponentsInterface;
import projektant.enums.FieldType;
import projektant.types.ComponentFunction;
import uk.org.okapibarcode.backend.AztecCode;
import uk.org.okapibarcode.backend.Code128;
import uk.org.okapibarcode.backend.DataMatrix;
import uk.org.okapibarcode.backend.Ean;
import uk.org.okapibarcode.backend.HumanReadableLocation;
import uk.org.okapibarcode.backend.Pdf417;
import uk.org.okapibarcode.backend.QrCode;
import uk.org.okapibarcode.backend.Symbol;
import uk.org.okapibarcode.backend.Upc;
import uk.org.okapibarcode.output.Java2DRenderer;


public class Barcode extends JPanel implements ComponentsInterface{
	private static final long serialVersionUID = 4222003L;
	public static int count = 1;
	private static List<Integer> freeNumber = new ArrayList<Integer>();
	private static String codeTypeList[] = {"CODE128", "QR", "DATAMATRIX","EAN13","EAN8", "UPC", "AZTEC", "PDF447"};
	private static ComponentFunction[] componentsFunctions = {
			new ComponentFunction("CodeType", String.class, "CODE_TYPE", 80, 20,200, 20, FieldType.COMBO, codeTypeList)
	};
	public static List<Integer> getFreeNumber() {
		return freeNumber;
	}
	public static void setFreeNumber(List<Integer> freeNumber) {
		Barcode.freeNumber = freeNumber;
	}
	private Band band;
	private int rotation;
	private String fieldName = null;
	private String text = null;
	public Shape shape;
	private Color bgColor;
	private Color fgColor;
	private String codeType = "QR";
	private Font font = null;
	private boolean printVisible = true;
	public Barcode(int rot, int sx,int sy,int w, int h) {
		super();
		rotation=rot;
		setBounds(sx, sy, w, h);
		setOpaque(false);
		super.setBackground(Color.white);
		super.setForeground(Color.black);
		shape= new Rectangle(sx, sy, w, h);
		bgColor = Color.WHITE;
		fgColor = Color.BLACK;
		text = "1234";
		font= new Font("Arial", Font.PLAIN, 12);
		setDefaultName();
	}
	@Override
	public Object clone() throws CloneNotSupportedException {
		Barcode copy = (Barcode) super.clone();
		copy.fieldName = fieldName;
		copy.rotation = rotation;
		copy.text = text;
		copy.bgColor = bgColor;
		copy.fgColor = fgColor;
		copy.codeType = codeType;
		copy.font = font;
		return copy;
	}
	@Override
	public boolean contains(int x, int y) {
		return shape.contains(x-getX(), y-getY());
	}
	@Override
	public void disposeComponent() {
		if(this.fieldName.startsWith("Barcode")) {
			String number = this.fieldName.substring(7);
			try {
				Barcode.freeNumber.add(Integer.parseInt(number));
			}catch(Exception e)	{
			}
		}
	}
	@Override
	public Color getBackground() {
		return this.bgColor;
	}
	@Override
	public Band getBand() {
		return band;
	}
	public String getCodeType() {
		return Globals.trans.getString(this.codeType);
	}
	@Override
	public ComponentFunction[] GetComponentFunctions(){
		return componentsFunctions;
	}
	@Override
	public String getFontName() {
		return font.getName();
	}
	@Override
	public float getFontSize(){
		return font.getSize2D();
	}
	@Override
	public Color getForeground() {
		return this.fgColor;
	}
	@Override
	public String getName() {
		return fieldName;
	}
	@Override
	public int getRotation() {
		return rotation;
	}
	@Override
	public String getText() {
		return text;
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
	public boolean gotBorder(){return false;}
	public boolean gotFont(){return true;}
	public boolean gotForeground(){return true;}
	public boolean gotHorizontalAlignment(){return false;}
	public boolean gotRotation(){return true;}
	public boolean gotText() {return true;}
	public boolean gotVerticalAlignment(){return false;}
	@Override
	public boolean isFontBold(){
		return (font.getStyle()==Font.BOLD || font.getStyle()==(Font.ITALIC+Font.BOLD));
	}
	@Override
	public boolean isFontItalic() {
		return (font.getStyle()==Font.ITALIC || font.getStyle()==(Font.ITALIC+Font.BOLD));
	}
	@Override
	public void paintComponent(Graphics g) {
		if(rotation!=0){
			AffineTransform af = new AffineTransform();
			af.rotate(Math.toRadians(rotation), getWidth() / 2, getHeight() / 2);
			shape=af.createTransformedShape(new Rectangle(0, 0, getWidth(), getHeight()));
			g.setClip(shape);
			((Graphics2D)g).rotate(Math.toRadians(rotation), getWidth() / 2, getHeight() / 2);
		} else shape=getVisibleRect();
		switch (codeType) {
		case "QR":
			QrCode qrcode = new QrCode();
			qrcode.setModuleWidth(2);
			RanderCode(qrcode, g, false);
			break;
		case "CODE128":
			Code128 code128 = new Code128();
			code128.setModuleWidth(2);
			code128.setFont(font);
			code128.setBarHeight(getHeight()-(font.getSize()+4));
			code128.setHumanReadableLocation(HumanReadableLocation.BOTTOM);
			RanderCode(code128, g, true);
			break;
		case "DATAMATRIX":
			DataMatrix dataMatrix = new DataMatrix();
			dataMatrix.setModuleWidth(2);
			RanderCode(dataMatrix, g, false);
			break;
		case "UPC":
			Upc upc = new Upc();
			upc.setModuleWidth(2);
			upc.setFont(font);
			upc.setBarHeight(getHeight()-(font.getSize()+4));
			upc.setHumanReadableLocation(HumanReadableLocation.BOTTOM);
			RanderCode(upc, g, true);
			break;
		case "AZTEC":
			AztecCode aztec = new AztecCode();
			aztec.setModuleWidth(2);
			RanderCode(aztec, g, false);
			break;
		case "EAN13":
			Ean ean13 = new Ean();
			ean13.setModuleWidth(2);
			ean13.setFont(font);
			ean13.setBarHeight(getHeight()-(font.getSize()+4));
			ean13.setHumanReadableLocation(HumanReadableLocation.BOTTOM);
			ean13.setMode(Ean.Mode.EAN13);
			RanderCode(ean13, g, true);
			break;
		case "EAN8":
			Ean ean8 = new Ean();
			ean8.setModuleWidth(2);
			ean8.setFont(font);
			ean8.setBarHeight(getHeight()-(font.getSize()+4));
			ean8.setHumanReadableLocation(HumanReadableLocation.BOTTOM);
			ean8.setMode(Ean.Mode.EAN8);
			RanderCode(ean8, g, true);
			break;
		case "PDF447":
			Pdf417 pdf447 = new Pdf417();
			pdf447.setModuleWidth(2);
			pdf447.setMode(Pdf417.Mode.NORMAL);
			RanderCode(pdf447, g, false);
			break;
		default:
			break;
		}
		super.paintComponent(g);
	}
	private void RanderCode(Symbol s, Graphics g, boolean skipScale) {
		if(text != null && !text.isEmpty()) {
			try {
				s.setContent(text);
			} catch(Exception e) {
				if(text.contains("[")){
					s.setContent("1234");
				}
			}
			try {
				int width = s.getWidth();
				int height = s.getHeight();
				BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
				Graphics2D g2d = image.createGraphics();
				g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
				g2d.setColor(bgColor);
				g2d.fillRect(0, 0, getWidth(), getHeight());
				g2d.setColor(fgColor);
				g2d.setClip(shape);
				Java2DRenderer renderer = new Java2DRenderer(g2d);
				renderer.render(s);
				if (skipScale) {
					g.drawImage(image,(int)((getWidth()-width)/2),0,this);

				}else {
					double ws = getWidth()/width;
					double hs = getHeight()/height;
					double scale = (ws > hs)?hs:ws;
					width = (int)(width*scale);
					height = (int)(height*scale);
					if (width > 0 && height > 0) {
						g.drawImage(image.getScaledInstance(width, height, java.awt.Image.SCALE_DEFAULT),(int)((getWidth()-width)/2),(int)((getHeight()-height)/2),this);
					}
				}
			} catch(Exception e) {}
		}
	}
	@Override
	public void setBackground(Color c) {
		this.bgColor = c;
	}
	@Override
	public void setBand(Band b) {
		band = b;
	}
	@Override
	public void setBorder(Border border) {
		super.setBorder(border);
		if(rotation!=0)getParent().repaint(2000);
	}
	public void setCodeType(String codeType) {
		if(!Globals.trans.getString(this.codeType).equals(codeType)){
			for(String s : Barcode.codeTypeList) {
				if(Globals.trans.getString(s).equals(codeType)){
					this.codeType = s;
					break;
				}
			}
			this.repaint();
		}
	}
	public void setDefaultName(){
		String text = "Barcode";
		if(getFreeNumber().size() > 0) {
			Collections.sort(getFreeNumber());
			text += String.valueOf(getFreeNumber().get(0));
			getFreeNumber().remove(0);
		}else {
			text += String.valueOf(count++);
		}
		this.fieldName = text;
	}
	@Override
	public void setFontBold(boolean bold) {
		int oldFontStyle = font.getStyle();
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
		Font newFont = new Font(font.getName(), newFontStyle, font.getSize());
		font = newFont;
	}
	@Override
	public void setFontItalic(boolean italic) {
		int oldFontStyle = font.getStyle();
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
		Font newFont = new Font(font.getName(), newFontStyle, font.getSize());
		font = newFont;
	}
	@Override
	public void setFontName(String name) {
		Font newFont = new Font(name, font.getStyle(), font.getSize());
		font = newFont;
	}
	@Override
	public void setFontSize(float size) {
		Font newFont = new Font(font.getName(), font.getStyle(), (int)size);
		font = newFont.deriveFont(size*1.32f);
	}
	@Override
	public void setForeground(Color c) {
		this.fgColor = c;
	}
	@Override
	public void setHeight(int h) {
		setSize(getWidth(), h);
		getParent().repaint(2000);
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
		if (band != null){
			if(y2 < band.getY()  || y2 > band.getY() + band.getHeight()){
				band.remove((ComponentsInterface)this);
				searchBand = true;
			}
		}else {
			searchBand = true;
		}
		if(searchBand){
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
	public void setName(String fieldName) {
		if(!this.fieldName.equals(fieldName)){
			if(this.fieldName.startsWith("Shape")) {
				String number = this.fieldName.substring(5);
				try	{
					getFreeNumber().add(Integer.parseInt(number));
				}catch(Exception e) {}
			}
			this.fieldName = fieldName;
		}
	}
	@Override
	public void setRotation(int rot) {
		rotation=rot;
	}
	@Override
	public void setText(String text) {
		this.text = text;
	}
	@Override
	public void setWidth(int w) {
		setSize(w, getHeight());
		getParent().repaint(2000);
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