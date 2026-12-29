package projektant.types;

import projektant.enums.FieldType;

public class ComponentFunction {
	public String name;
	@SuppressWarnings("rawtypes")
	public Class parameterType;
	public String FieldCaption;
	public int LabelLength;
	public int LabelHeight;
	public int FieldLength;
	public int FieldHeight;
	public FieldType fieldType;
	public String [] comboList;
	@SuppressWarnings("rawtypes")
	public ComponentFunction(String name, Class parameterType, String FieldCaption, int LabelLength, int LabelHeight, int FieldLength, int FieldHeight, FieldType fieldType, String [] comboList) {
		this.name = name;
		this.parameterType = parameterType;
		this.FieldCaption = FieldCaption;
		this.LabelLength = LabelLength;
		this.LabelHeight = LabelHeight;
		this.FieldLength = FieldLength;
		this.FieldHeight = FieldHeight;
		this.fieldType = fieldType;
		this.comboList = comboList;
	}
}