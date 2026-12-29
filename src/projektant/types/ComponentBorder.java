package projektant.types;

import java.awt.Color;

import projektant.enums.BorderStyle;

public class ComponentBorder {
	public Color color = Color.black;
	public int width = 2 ;
	public BorderStyle borderStyle;
	public boolean acive = false;
	public ComponentBorder(){
		color = Color.black;
		width = 2 ;
		borderStyle = BorderStyle.STRAIT;
		acive = false;
	};
	public ComponentBorder(ComponentBorder cb){
		color = cb.color;
		width = cb.width ;
		borderStyle = cb.borderStyle;
		acive = cb.acive;
	};
}