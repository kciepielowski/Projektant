package projektant.services;

import java.util.ArrayList;
import java.util.List;

import projektant.types.DBField;

public class DataService {
	static public List<DBField> FieldList = new ArrayList<DBField>();
	static public List<DBField> Parameters = new ArrayList<DBField>();
	public DataService(){
	}
	/**
	 * Adds or updates a report parameter, overriding a configuration entry with the same name.
	 */
	public static void setParameter(String name, String value) {
		DBField field = new DBField();
		field.Name = name;
		field.Type = isNumeric(value) ? "java.lang.Long" : "java.lang.String";
		field.Value = value;
		for (int i = 0; i < Parameters.size(); i++) {
			if (Parameters.get(i).Name.equalsIgnoreCase(name)) {
				Parameters.set(i, field);
				return;
			}
		}
		Parameters.add(field);
	}
	private static boolean isNumeric(String value) {
		if (value == null || value.isEmpty()) {
			return false;
		}
		try {
			return Long.toString(Long.parseLong(value)).equals(value);
		} catch (NumberFormatException e) {
			return false;
		}
	}

}
