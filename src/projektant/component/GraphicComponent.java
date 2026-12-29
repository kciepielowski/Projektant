package projektant.component;

import java.awt.Color;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.Shape;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Collections;
import java.util.List;

import javax.imageio.ImageIO;
import javax.swing.JPanel;
import javax.swing.border.Border;

import projektant.Band;
import projektant.Globals;
import projektant.component.helpers.ComponentsInterface;
import projektant.enums.FieldType;
import projektant.types.ComponentFunction;

public class GraphicComponent extends JPanel implements ComponentsInterface{
	private static final long serialVersionUID = 4222004L;
	public static int count = 1;
	private static List<Integer> freeNumber = new ArrayList<Integer>();
	private static ComponentFunction[] componentsFunctions = {
			new ComponentFunction("GraphicFile", String.class, "FILE", 80, 20,200, 20, FieldType.GRAPHICFILE, null)
	};
	public static List<Integer> getFreeNumber() {
		return freeNumber;
	}
	public static void setFreeNumber(List<Integer> freeNumber) {
		GraphicComponent.freeNumber = freeNumber;
	}
	private Band band;
	private int rotation;
	private String fieldName = null;
	public Shape shape;
	private BufferedImage bufferedImage;
	private String imageBase64;
	private boolean printVisible = true;
	public GraphicComponent(int rot, int sx,int sy,int w, int h) {
		super();
		rotation=rot;
		setBounds(sx, sy, w, h);
		setOpaque(false);
		super.setBackground(Color.white);
		super.setForeground(Color.white);
		shape= new Rectangle(sx, sy, w, h);
		setDefaultName();
	}
	@Override
	public GraphicComponent clone() throws CloneNotSupportedException {
		GraphicComponent copy = (GraphicComponent) super.clone();
		copy.fieldName = fieldName;
		copy.rotation = rotation;
		copy.bufferedImage = bufferedImage;
		return copy;
	}
	@Override
	public boolean contains(int x, int y) {
		return shape.contains(x-getX(), y-getY());
	}
	private void createImageFromBytes(byte[] imageData) {
		ByteArrayInputStream bais = new ByteArrayInputStream(imageData);
		try {
			bufferedImage = ImageIO.read(bais);
		} catch (IOException e) {
		}
	}
	@Override
	public void disposeComponent() {
		if(this.fieldName.startsWith("Graphic")) {
			String number = this.fieldName.substring(7);
			try {
				GraphicComponent.freeNumber.add(Integer.parseInt(number));
			}catch(Exception e)	{
			}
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

	public String getGraphicFile() {
		return imageBase64;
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
	public int getX() {
		return getLocation().x;
	}
	@Override
	public int getY() {
		return getLocation().y;
	}
	public boolean gotBackground(){return false;}
	public boolean gotBorder(){return false;}
	public boolean gotFont(){return false;}
	public boolean gotForeground(){return false;}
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
		if (bufferedImage != null) {
			((Graphics2D)g).drawImage(bufferedImage.getScaledInstance(getWidth(), getHeight(), 0), 0, 0, this);
		}
		super.paintComponent(g);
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
		String text = "Graphic";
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
	public void setGraphicFile(Path graphicFile) {
		byte[] fileContent;
		try {
			fileContent = Files.readAllBytes(graphicFile);
			imageBase64 = Base64.getEncoder().encodeToString(fileContent);
			createImageFromBytes(fileContent);
		} catch (IOException e) {
			e.printStackTrace();
		}

	}
	public void setGraphicFile(String graphicFile) {
		imageBase64 = graphicFile;
		createImageFromBytes(Base64.getDecoder().decode(graphicFile));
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
			if(this.fieldName.startsWith("Graphic")) {
				String number = this.fieldName.substring(7);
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