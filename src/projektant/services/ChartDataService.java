package projektant.services;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import projektant.Globals;
import projektant.types.DBField;

/**
 * Executes a chart component's own SQL query and turns rows into chart points.
 * Reuses the renderer's {@code :PARAM} binding (FieldList first, then
 * Parameters). Results are cached for the duration of one report render, so a
 * chart repeated on every page (PAGEH/PAGEF) or in a detail band does not
 * re-run the same query with the same parameter values.
 */
public final class ChartDataService {
	private ChartDataService() {
	}

	public static final class ChartPoint {
		public final String label;
		public final double value;

		public ChartPoint(String label, double value) {
			this.label = label == null ? "" : label;
			this.value = value;
		}
	}

	private static final int MAX_POINTS = 1000;
	private static final Map<String, List<ChartPoint>> cache = new HashMap<String, List<ChartPoint>>();

	public static void beginRender() {
		cache.clear();
	}

	public static void endRender() {
		cache.clear();
	}

	/**
	 * Runs {@code sql} and reads the label/value columns (matched case-insensitively
	 * against column name or alias; blank names fall back to columns 1 and 2).
	 * Any failure — no connection, bad SQL, missing column, unparsable value —
	 * yields an empty list instead of breaking the whole report.
	 */
	public static List<ChartPoint> query(String sql, String categoryColumn, String valueColumn) {
		List<ChartPoint> empty = new ArrayList<ChartPoint>();
		if (sql == null || sql.trim().isEmpty()) {
			return empty;
		}
		String normalizedSql = sql.trim().replaceAll("\\s+", " ");
		String key = normalizedSql + "\u0001" + nullToEmpty(categoryColumn) + "\u0001" + nullToEmpty(valueColumn)
				+ "\u0001" + snapshot(DataService.FieldList) + "\u0001" + snapshot(DataService.Parameters);
		List<ChartPoint> cached = cache.get(key);
		if (cached != null) {
			return new ArrayList<ChartPoint>(cached);
		}
		List<ChartPoint> result = empty;
		try {
			Globals.ConnectToDB();
			if (Globals.connection == null) {
				cache.put(key, result);
				return result;
			}
			PreparedStatement stmt = ReportRenderer.prepareStatmentWithBindVariables(normalizedSql);
			if (stmt == null) {
				cache.put(key, result);
				return result;
			}
			try {
				ResultSet rs = stmt.getResultSet();
				if (rs == null) {
					cache.put(key, result);
					return result;
				}
				ResultSetMetaData md = rs.getMetaData();
				int categoryIndex = findColumn(md, categoryColumn, 1);
				int valueIndex = findColumn(md, valueColumn, md.getColumnCount() >= 2 ? 2 : 1);
				result = new ArrayList<ChartPoint>();
				while (rs.next() && result.size() < MAX_POINTS) {
					Object rawValue = rs.getObject(valueIndex);
					Double value = toDouble(rawValue);
					if (value == null) {
						continue;
					}
					Object rawLabel = rs.getObject(categoryIndex);
					String label = rawLabel == null ? "" : String.valueOf(rawLabel);
					result.add(new ChartPoint(label, value.doubleValue()));
				}
			} finally {
				stmt.close();
			}
		} catch (Exception e) {
			e.printStackTrace();
			result = empty;
		}
		cache.put(key, new ArrayList<ChartPoint>(result));
		return result;
	}

	private static String nullToEmpty(String s) {
		return s == null ? "" : s.trim();
	}

	private static String snapshot(List<DBField> fields) {
		StringBuilder sb = new StringBuilder();
		if (fields != null) {
			for (DBField f : fields) {
				if (f != null) {
					sb.append(f.Name).append('=').append(f.Value).append(';');
				}
			}
		}
		return sb.toString();
	}

	private static int findColumn(ResultSetMetaData md, String name, int fallback) throws Exception {
		String wanted = nullToEmpty(name);
		if (wanted.isEmpty()) {
			return fallback;
		}
		for (int i = 1; i <= md.getColumnCount(); i++) {
			if (wanted.equalsIgnoreCase(md.getColumnLabel(i)) || wanted.equalsIgnoreCase(md.getColumnName(i))) {
				return i;
			}
		}
		return fallback;
	}

	static Double toDouble(Object raw) {
		if (raw == null) {
			return null;
		}
		if (raw instanceof Number) {
			return Double.valueOf(((Number) raw).doubleValue());
		}
		String s = String.valueOf(raw).trim();
		if (s.isEmpty()) {
			return null;
		}
		try {
			return Double.valueOf(s);
		} catch (NumberFormatException e) {
			String normalized = s.replace("\u00A0", "").replace(" ", "").replace(",", ".");
			try {
				return Double.valueOf(normalized);
			} catch (NumberFormatException e2) {
				return null;
			}
		}
	}
}
