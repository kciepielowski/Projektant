package projektant.services;

import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.Properties;

import projektant.types.DBField;

public class AppProperties {
	public static Properties properties = new Properties();
	public static void readProperties() {
		try {
			FileInputStream stream = new FileInputStream("projektant.config");
			properties.load(stream);
	        properties.forEach(
		            (k, v) -> {
		            	if(!"PASSWORD".equals(k)) {
							DBField field = new DBField();
							field.Type = "projektant.config";
							field.Name = (String) k;
							field.Value = (String) v;
							boolean newOne = true;
		            		for (DBField param : DataService.Parameters) {
		            			if(((String) k).equalsIgnoreCase(param.Name)) {
		            				newOne = false;
		            				break;
		            			}
		            		}
		            		if (newOne) {
		            			DataService.Parameters.add(field);
		            		}
		            	}
		            });
		} catch(FileNotFoundException e) {
			properties.setProperty("UNIT", "px");
			properties.setProperty("SNAP", "true");
			properties.setProperty("MOVE_STEP", "1.0");
			saveProperties();
		} catch (IOException e) {
		
			 e.printStackTrace();
		}
	}
	static void readProperties(String filename) {
		try {
			FileInputStream stream = new FileInputStream(filename);
			properties.load(stream);
		} catch (IOException e) {
			 e.printStackTrace();
		}
	}
	public static void saveProperties() {
		try {
			FileOutputStream stream = new FileOutputStream("projektant.config");
			properties.store(stream,"Projektant setting file");
		} catch (IOException e) {
			 e.printStackTrace();
		}
	}
	static void saveProperties(String filename) {
		try {
			FileOutputStream stream = new FileOutputStream(filename);
			properties.store(stream,"Projektant setting file");
		} catch (IOException e) {
			 e.printStackTrace();
		}
	}
}