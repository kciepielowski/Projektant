package projektant.component.helpers;

import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Point;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;

import javax.swing.border.Border;

import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;

import projektant.Band;
import projektant.types.ComponentBorder;
import projektant.types.ComponentFunction;

/**
 * Interface with function for all components
 */
public abstract interface ComponentsInterface extends Cloneable {
	public abstract boolean contains(int x, int y);
	public default void disposeComponent() {}
	public default Element getAsXMLElement (Document document){
		try {
			Element root = document.createElement("COMPONENT");
			root.setAttribute("Name", getName());
			root.setAttribute("X", Integer.toString(getX()));
			root.setAttribute("Y", Integer.toString(getY()));
			root.setAttribute("Width", Integer.toString(getWidth()));
			root.setAttribute("Height", Integer.toString(getHeight()));
			root.setAttribute("Class", this.getClass().getSimpleName());
			if(gotRotation()) {
				root.setAttribute("Rotation", Integer.toString(getRotation()));
			}
			if(gotText()) {
				Element name = document.createElement("TEXT");
				name.appendChild(document.createTextNode(getText()));
				root.appendChild(name);
			}
			if(gotText() && gotValueFormat()) {
				String dateFormat = getDateFormat();
				if(dateFormat != null && !dateFormat.isEmpty()) {
					Element el = document.createElement("DATEFORMAT");
					el.setAttribute("Value", dateFormat);
					root.appendChild(el);
				}
				String numberFormat = getNumberFormat();
				if(numberFormat != null && !numberFormat.isEmpty()) {
					Element el = document.createElement("NUMBERFORMAT");
					el.setAttribute("Value", numberFormat);
					root.appendChild(el);
				}
			}
			if(gotFont()) {
				Element font = document.createElement("FONT");
				font.setAttribute("Name", getFontName());
				font.setAttribute("Size", Float.toString(getFontSize()));
				font.setAttribute("Bold", isFontBold()?"T":"N");
				font.setAttribute("Italic", isFontItalic()?"T":"N");
				root.appendChild(font);
			}
			if(gotBackground()) {
				Element background = document.createElement("BACKGROUND");
				Color c = getBackground();
				background.setAttribute("R", Integer.toString(c.getRed()));
				background.setAttribute("G", Integer.toString(c.getGreen()));
				background.setAttribute("B", Integer.toString(c.getBlue()));
				background.setAttribute("A", Integer.toString(c.getAlpha()));
				root.appendChild(background);
			}
			if(gotForeground()) {
				Element foreground = document.createElement("FOREGROUND");
				Color c = getForeground();
				foreground.setAttribute("R", Integer.toString(c.getRed()));
				foreground.setAttribute("G", Integer.toString(c.getGreen()));
				foreground.setAttribute("B", Integer.toString(c.getBlue()));
				foreground.setAttribute("A", Integer.toString(c.getAlpha()));
				root.appendChild(foreground);
			}
			if(gotVerticalAlignment()) {
				Element valigment = document.createElement("VALIGMENT");
				valigment.setAttribute("Aligment", getVerticalAlignment());
				root.appendChild(valigment);
			}
			if(gotHorizontalAlignment()) {
				Element haligment = document.createElement("HALIGMENT");
				haligment.setAttribute("Aligment", getHorizontalAlignment());
				root.appendChild(haligment);
			}
			if(gotBorder()) {
				Element borders = document.createElement("BORDERS");
				Element up = document.createElement("UP");
				ComponentBorder cborder = getUpBorder();
				up.setAttribute("isActive", cborder.acive?"T":"N");
				up.setAttribute("Width", Integer.toString(cborder.width));
				Color c = cborder.color;
				up.setAttribute("R", Integer.toString(c.getRed()));
				up.setAttribute("G", Integer.toString(c.getGreen()));
				up.setAttribute("B", Integer.toString(c.getBlue()));
				up.setAttribute("A", Integer.toString(c.getAlpha()));
				borders.appendChild(up);
				Element down = document.createElement("DOWN");
				cborder = getDownBorder();
				down.setAttribute("isActive", cborder.acive?"T":"N");
				down.setAttribute("Width", Integer.toString(cborder.width));
				c = cborder.color;
				down.setAttribute("R", Integer.toString(c.getRed()));
				down.setAttribute("G", Integer.toString(c.getGreen()));
				down.setAttribute("B", Integer.toString(c.getBlue()));
				down.setAttribute("A", Integer.toString(c.getAlpha()));
				borders.appendChild(down);
				Element left = document.createElement("LEFT");
				cborder = getLeftBorder();
				left.setAttribute("isActive", cborder.acive?"T":"N");
				left.setAttribute("Width", Integer.toString(cborder.width));
				c = cborder.color;
				left.setAttribute("R", Integer.toString(c.getRed()));
				left.setAttribute("G", Integer.toString(c.getGreen()));
				left.setAttribute("B", Integer.toString(c.getBlue()));
				left.setAttribute("A", Integer.toString(c.getAlpha()));
				borders.appendChild(left);
				Element right = document.createElement("RIGHT");
				cborder = getRightBorder();
				right.setAttribute("isActive", cborder.acive?"T":"N");
				right.setAttribute("Width", Integer.toString(cborder.width));
				c = cborder.color;
				right.setAttribute("R", Integer.toString(c.getRed()));
				right.setAttribute("G", Integer.toString(c.getGreen()));
				right.setAttribute("B", Integer.toString(c.getBlue()));
				right.setAttribute("A", Integer.toString(c.getAlpha()));
				borders.appendChild(right);
				root.appendChild(borders);
			}
			ComponentFunction [] funcList = GetComponentFunctions();
			for(ComponentFunction cf: funcList) {
				Element el = document.createElement(cf.name);
				@SuppressWarnings("rawtypes")
				Class[] parameterTypes = new Class[1];
				parameterTypes[0] = cf.parameterType;
				String sVal = null;
				boolean bVal = false;
				Color cVal = null;
				try {
					Method method = this.getClass().getMethod("get"+cf.name);
					try {
						if (parameterTypes[0] == float.class) {
							sVal = Float.toString((float)method.invoke(this));
							el.setAttribute("Value", sVal);
						}else{
						if (parameterTypes[0] == int.class) {
							sVal = Integer.toString((int)method.invoke(this));
							el.setAttribute("Value", sVal);
						}else{
							if (parameterTypes[0] == boolean.class) {
								bVal = (boolean) method.invoke(this);
								el.setAttribute("Value", bVal?"T":"N");
							} else {
								if (parameterTypes[0] == Color.class){
									cVal = (Color) method.invoke(this);
									el.setAttribute("R", Integer.toString(cVal.getRed()));
									el.setAttribute("G", Integer.toString(cVal.getGreen()));
									el.setAttribute("B", Integer.toString(cVal.getBlue()));
									el.setAttribute("A", Integer.toString(cVal.getAlpha()));
								} else {
									sVal = (String) method.invoke(this);
									el.setAttribute("Value", sVal);
								}
							}
						}
						}
					} catch (IllegalAccessException | IllegalArgumentException | InvocationTargetException e1) {
						e1.printStackTrace();
					}
				} catch (NoSuchMethodException | SecurityException e) {
					e.printStackTrace();
				}
				root.appendChild(el);
			}
			return root;
		} catch (Exception e) {
			e.printStackTrace();
		}
		return null;
	}
	public abstract Color getBackground();
	public abstract Band getBand();
	public default ComponentFunction[] GetComponentFunctions() {return new ComponentFunction[0];}
	public default ComponentBorder getDownBorder() {return new ComponentBorder();}
	public default String getFontName(){return "";}
	public default float getFontSize(){return 0;}
	public abstract Color getForeground();
	public default String getDateFormat(){return "";}
	public default String getNumberFormat(){return "";}
	public default boolean gotValueFormat(){return false;}
	public abstract int getHeight();
	public default String getHorizontalAlignment() {return "";}
	public default ComponentBorder getLeftBorder() {return new ComponentBorder();}
	public abstract Point getLocation();
	public abstract String getName();
	public default ComponentBorder getRightBorder() {return new ComponentBorder();}
	public default int getRotation(){return 0;}
	public default String getText(){return null; }
	public default ComponentBorder getUpBorder() {return new ComponentBorder();}
	public default String getVerticalAlignment() {return "";}
	public abstract boolean getVisible();
	public abstract int getWidth();
	public abstract int getX();
	public abstract int getY();
	public default boolean gotBackground(){return false;}
	public default boolean gotBorder(){return false;}
	public default boolean gotFont(){return false;}
	public default boolean gotForeground(){return false;}
	public default boolean gotHorizontalAlignment(){return false;}
	public default boolean gotRotation(){return false;}
	public default boolean gotText(){return false;}
	public default boolean gotVerticalAlignment(){return false;}
	public default boolean isFontBold(){return false;}
	public default boolean isFontItalic() {return false;}
	public abstract void paintComponent(Graphics g);
	public default void setAllBorders(ComponentBorder cb) {}
	public abstract void setBackground(Color color);
	public abstract void setBand(Band b);
	public abstract void setBorder(Border b);
	public default void setDateFormat(String format){}
	public default void setDownBorder(ComponentBorder cb) {}
	public default void setFont(Font font){}
	public default void setFontBold(boolean bold){}
	public default void setFontItalic(boolean italic){}
	public default void setFontName(String name){}
	public default void setFontSize(float size){}
	public abstract void setForeground(Color color);
	public default void setNumberFormat(String format){}
	public default void setFromNode (Node node){
		try {
			if(gotValueFormat()) {
				setDateFormat("");
				setNumberFormat("");
			}
			if(gotRotation()) {
				Node rot = node.getAttributes().getNamedItem("Rotation");
				if( rot != null) {
					String rotation = rot.getNodeValue();
					this.setRotation(Integer.parseInt(rotation));
				}
			}
			NodeList nodeList = node.getChildNodes();
			for (int i = 0; i < nodeList.getLength(); i++) {
				Node childNode = nodeList.item(i);
				switch(childNode.getNodeName()) {
				case "TEXT":
					if(gotText()) {
						setText(childNode.getTextContent());
					}
					break;
				case "DATEFORMAT":
					if(gotValueFormat()) {
						Node value = childNode.getAttributes().getNamedItem("Value");
						if(value != null) {
							setDateFormat(value.getNodeValue());
						}
					}
					break;
				case "NUMBERFORMAT":
					if(gotValueFormat()) {
						Node value = childNode.getAttributes().getNamedItem("Value");
						if(value != null) {
							setNumberFormat(value.getNodeValue());
						}
					}
					break;
				case "FONT":
					if(gotFont()) {
						String val = childNode.getAttributes().getNamedItem("Name").getNodeValue();
						setFontName(val);
						val = childNode.getAttributes().getNamedItem("Size").getNodeValue();
						setFontSize(Float.parseFloat(val));
						val = childNode.getAttributes().getNamedItem("Bold").getNodeValue();
						setFontBold("T".equals(val));
						val = childNode.getAttributes().getNamedItem("Italic").getNodeValue();
						setFontItalic("T".equals(val));
					}
					break;
				case "BACKGROUND":
					if(gotBackground()) {
						String r = childNode.getAttributes().getNamedItem("R").getNodeValue();
						String g = childNode.getAttributes().getNamedItem("G").getNodeValue();
						String b = childNode.getAttributes().getNamedItem("B").getNodeValue();
						String a = childNode.getAttributes().getNamedItem("A").getNodeValue();
						Color c = new Color(Integer.parseInt(r), Integer.parseInt(g), Integer.parseInt(b), Integer.parseInt(a));
						setBackground(c);
					}
					break;
				case "FOREGROUND":
					if(gotForeground()) {
						String r = childNode.getAttributes().getNamedItem("R").getNodeValue();
						String g = childNode.getAttributes().getNamedItem("G").getNodeValue();
						String b = childNode.getAttributes().getNamedItem("B").getNodeValue();
						String a = childNode.getAttributes().getNamedItem("A").getNodeValue();
						Color c = new Color(Integer.parseInt(r), Integer.parseInt(g), Integer.parseInt(b), Integer.parseInt(a));
						setForeground(c);
					}
					break;
				case "VALIGMENT":
					if(gotVerticalAlignment()) {
						String val = childNode.getAttributes().getNamedItem("Aligment").getNodeValue();
						setVerticalAlignment(val);
					}
					break;
				case "HALIGMENT":
					if(gotHorizontalAlignment()) {
						String val = childNode.getAttributes().getNamedItem("Aligment").getNodeValue();
						setHorizontalAlignment(val);
					}
					break;
				case "BORDERS":
					if(gotBorder()) {
						NodeList bordersNodeList = childNode.getChildNodes();
						for (int j = 0; j < bordersNodeList.getLength(); j++) {
							Node borderNode = bordersNodeList.item(j);
							ComponentBorder cborder = new ComponentBorder();
							String val = borderNode.getAttributes().getNamedItem("isActive").getNodeValue();
							cborder.acive = ("T".equals(val));
							val = borderNode.getAttributes().getNamedItem("Width").getNodeValue();
							cborder.width = Integer.parseInt(val);
							String r = borderNode.getAttributes().getNamedItem("R").getNodeValue();
							String g = borderNode.getAttributes().getNamedItem("G").getNodeValue();
							String b = borderNode.getAttributes().getNamedItem("B").getNodeValue();
							String a = borderNode.getAttributes().getNamedItem("A").getNodeValue();
							cborder.color = new Color(Integer.parseInt(r), Integer.parseInt(g), Integer.parseInt(b), Integer.parseInt(a));
							switch(borderNode.getNodeName()) {
							case "UP":
								setUpBorder(cborder);
								break;
							case "DOWN":
								setDownBorder(cborder);
								break;
							case "LEFT":
								setLeftBorder(cborder);
								break;
							case "RIGHT":
								setRightBorder(cborder);
								break;
							default:
								break;
							}
						}
					}
					break;
				default:
					ComponentFunction [] funcList = GetComponentFunctions();
					for(ComponentFunction cf: funcList) {
						if(childNode.getNodeName().equals(cf.name))
						{
						@SuppressWarnings("rawtypes")
						Class[] parameterTypes = new Class[1];
		 				parameterTypes[0] = cf.parameterType;
						String sVal = null;
						try {
							Method method = this.getClass().getMethod("set"+cf.name, parameterTypes);
							try {
								if (parameterTypes[0] == float.class){
									 sVal = childNode.getAttributes().getNamedItem("Value").getNodeValue();
									 method.invoke(this, Float.parseFloat(sVal));
								}else {
								if (parameterTypes[0] == int.class){
									 sVal = childNode.getAttributes().getNamedItem("Value").getNodeValue();
									 method.invoke(this, Integer.parseInt(sVal));
								}else{
									if (parameterTypes[0] == boolean.class){
										sVal = childNode.getAttributes().getNamedItem("Value").getNodeValue();
										method.invoke(this, "T".equals(sVal));
									} else {
										if (parameterTypes[0] == Color.class){
											String r = childNode.getAttributes().getNamedItem("R").getNodeValue();
											String g = childNode.getAttributes().getNamedItem("G").getNodeValue();
											String b = childNode.getAttributes().getNamedItem("B").getNodeValue();
											String a = childNode.getAttributes().getNamedItem("A").getNodeValue();
											Color cVal = new Color(Integer.parseInt(r), Integer.parseInt(g), Integer.parseInt(b), Integer.parseInt(a));
											method.invoke(this, cVal);
										} else {
											sVal = childNode.getAttributes().getNamedItem("Value").getNodeValue();
											method.invoke(this, sVal);
										}
									}
								}
								}
							} catch (IllegalAccessException | IllegalArgumentException | InvocationTargetException e1) {
								e1.printStackTrace();
							}
						} catch (NoSuchMethodException | SecurityException e) {
							e.printStackTrace();
						}
						break;
						}
					}
					break;
				}
			}
		} catch (Exception e) {
			e.printStackTrace();
		}
	}
	public abstract void setHeight(int h);
	public default void setHorizontalAlignment(String alignment){}
	public default void setLeftBorder(ComponentBorder cb) {}
	public default void setLocation(int x, int y){}
	public abstract void setName(String s);
	public default void setRightBorder(ComponentBorder cb) {}
	public default void setRotation(int rot){}
	public default void setSize(int width, int heigth){}
	public default void setText(String text) {}
	public default void setUpBorder(ComponentBorder cb) {}
	public default void setVerticalAlignment(String alignment) {}
	public abstract void setVisible(boolean value);
	public abstract void setWidth(int w);
	public abstract void setX(int x);
	public abstract void setY(int y);
}