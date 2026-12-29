package projektant.component;

import java.awt.Color;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.Shape;
import java.awt.geom.AffineTransform;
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

public class ShapeComponent extends JPanel implements ComponentsInterface{
	private static final long serialVersionUID = 4222002L;
	public static int count = 1;
	private static List<Integer> freeNumber = new ArrayList<Integer>();
	private static String shapeList[] = {"RECTANGLE", "CIRCLE", "ROUNDRECTANGLE"};
	private static ComponentFunction[] componentsFunctions = {
			new ComponentFunction("ShapeType", String.class, "SHAPE_TYPE", 80, 20,200, 20, FieldType.COMBO, shapeList)
	};
	public static List<Integer> getFreeNumber() {
		return freeNumber;
	}
	public static void setFreeNumber(List<Integer> freeNumber) {
		ShapeComponent.freeNumber = freeNumber;
	}
	private Band band;
	private int rotation;
	private String fieldName = null;
	public Shape shape;
	private String shapeType = "RECTANGLE";
	private Color bgColor;
	private Color fgColor;
	private boolean printVisible = true;
	public ShapeComponent(int rot, int sx,int sy,int w, int h) {
		super();
		rotation=rot;
		setBounds(sx, sy, w, h);
		setOpaque(false);
		super.setBackground(Color.white);
		super.setForeground(Color.white);
		bgColor = Color.lightGray;
		fgColor = Color.black;
		shape= new Rectangle(sx, sy, w, h);
		setDefaultName();
	}
	@Override
	public ShapeComponent clone() throws CloneNotSupportedException {
		ShapeComponent copy = (ShapeComponent) super.clone();
		copy.fieldName = fieldName;
		copy.rotation = rotation;
		copy.shapeType = shapeType;
		copy.bgColor = bgColor;
		copy.fgColor = fgColor;
		return copy;
	}
	@Override
	public boolean contains(int x, int y) {
		return shape.contains(x-getX(), y-getY());
	}
	@Override
	public void disposeComponent() {
		if(this.fieldName.startsWith("Shape")) {
			String number = this.fieldName.substring(5);
			try {
				ShapeComponent.freeNumber.add(Integer.parseInt(number));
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
	@Override
	public ComponentFunction[] GetComponentFunctions(){
		return componentsFunctions;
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
	public String getShapeType() {
		return Globals.trans.getString(this.shapeType);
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
	public boolean gotFont(){return false;}
	public boolean gotForeground(){return true;}
	public boolean gotHorizontalAlignment(){return false;}
	public boolean gotLocation(){return true;}
	public boolean gotRotation(){return true;}
	public boolean gotSize(){return true;}
	public boolean gotText() {return false;}
	public boolean gotVerticalAlignment(){return false;}
	@Override
	public void paintComponent(Graphics g) {
		if(rotation!=0){
			AffineTransform af = new AffineTransform();
			af.rotate(Math.toRadians(rotation), getWidth() / 2, getHeight() / 2);
			shape=af.createTransformedShape(new Rectangle(0, 0, getWidth(), getHeight()));
			g.setClip(shape);
			((Graphics2D)g).rotate(Math.toRadians(rotation), getWidth() / 2, getHeight() / 2);
		} else shape=getVisibleRect();
		if (this.shapeType.equals("CIRCLE")){
			g.setColor(bgColor);
			g.fillOval(0, 0, getWidth(), getHeight());
			g.setColor(fgColor);
			g.drawOval(0, 0, getWidth()-1, getHeight()-1);
		}else{
			if (this.shapeType.equals("RECTANGLE")){
				g.setColor(bgColor);
				g.fillRect(0, 0, getWidth(), getHeight());
				g.setColor(fgColor);
				g.drawRect(0, 0, getWidth()-1, getHeight()-1);
			}else{
				if (this.shapeType.equals("ROUNDRECTANGLE")){
					g.setColor(bgColor);
					g.fillRoundRect(0, 0, getWidth(), getHeight(),50, 50);
					g.setColor(fgColor);
					g.drawRoundRect(0, 0, getWidth()-1, getHeight()-1,50,50);
				}
			}
		}
		super.paintComponent(g);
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
	public void setDefaultName(){
		String text = "Shape";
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
		if(!this.fieldName.equals(fieldName))
		{
			if(this.fieldName.startsWith("Shape")) {
				String number = this.fieldName.substring(5);
				try	{
					getFreeNumber().add(Integer.parseInt(number));
				}catch(Exception e) {
				}
			}
			this.fieldName = fieldName;
		}
	}
	@Override
	public void setRotation(int rot) {
		rotation=rot;
	}
	public void setShapeType(String shapeType) {
		if(!Globals.trans.getString(this.shapeType).equals(shapeType)){
			for(String s : ShapeComponent.shapeList) {
				if(Globals.trans.getString(s).equals(shapeType)){
					this.shapeType = s;
					break;
				}
			}
			this.repaint();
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