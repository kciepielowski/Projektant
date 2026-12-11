package projektant.services;

import java.util.ArrayList;
import java.util.List;

import projektant.types.DBField;

public class DataService {
	static public List<DBField> FieldList;
	static public List<DBField> Parameters;
	public DataService(){
		FieldList = new ArrayList<DBField>();
		Parameters = new ArrayList<DBField>();
	}

}
