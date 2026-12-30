package projektant.types;

public class DBField {
 public String Name;
 public String Type;
 public String Value;
 /** Native value from ResultSet.getObject when available, used for formatting. */
 public Object RawValue;
}