package projektant.services;

import java.math.BigDecimal;
import java.math.MathContext;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import projektant.types.DBField;

/**
 * Accumulates aggregate statistics (SUM/AVG/MAX/MIN/COUNT) over the result rows
 * of a band and exposes them as synthetic {@link DBField}s named
 * {@code SUM(COLUMN)}, {@code AVG(COLUMN)}, {@code MAX(COLUMN)},
 * {@code MIN(COLUMN)}, {@code COUNT(COLUMN)} and {@code COUNT(*)}, so
 * {@link FieldFormatter} resolves {@code :SUM(COLUMN)} placeholders like any
 * other field. The synthetic fields carry a numeric {@code RawValue}, which
 * makes the existing number formatting (component format, {@code {number:...}}
 * inline spec) apply to them unchanged.
 * <p>
 * Row-number placeholders ({@code ROWNUM}/{@code NR}/{@code LP}/{@code GROUPROW})
 * are injected into {@code DataService.FieldList} by {@link ReportRenderer},
 * which also removes them again (by instance identity) before a band query is
 * prepared, so a leftover {@code :NR} in SQL keeps binding from
 * {@code DataService.Parameters}.
 */
public final class AggregateService {
	/** Aggregate functions usable as {@code :NAME(column)} placeholders. */
	private static final String[] FUNCTIONS = { "SUM", "AVG", "MAX", "MIN", "COUNT" };

	private AggregateService() {
	}

	/** True when {@code name} (ignoring case) is an aggregate function that may take a {@code (column)} argument. */
	public static boolean isFunction(String name) {
		if (name == null) {
			return false;
		}
		for (String function : FUNCTIONS) {
			if (function.equalsIgnoreCase(name)) {
				return true;
			}
		}
		return false;
	}

	/**
	 * Accumulates per-column statistics over a stream of result rows. Keys are
	 * the lowercased column names; every column of every row is tracked so that
	 * {@code COUNT(column)} works for text columns as well.
	 */
	public static final class AggregateSet {
		/** Statistics of one column. */
		private static final class Stats {
			/** Original column name, kept for the synthetic field names. */
			String name;
			BigDecimal sum = BigDecimal.ZERO;
			BigDecimal min;
			BigDecimal max;
			/** Rows with a parseable numeric value (SUM/AVG/MAX/MIN). */
			long numericCount;
			/** Rows with a non-empty value (COUNT(column)). */
			long nonEmptyCount;
		}

		private final Map<String, Stats> byColumn = new LinkedHashMap<String, Stats>();
		/** Rows seen since the last {@link #clear()} (COUNT(*)). */
		private long rowCount;

		/** Adds one result row (all its fields) to the statistics. */
		public void update(List<DBField> row) {
			if (row == null) {
				return;
			}
			rowCount++;
			for (DBField field : row) {
				if (field == null || field.Name == null || field.Name.isEmpty()) {
					continue;
				}
				accumulate(statsFor(field.Name), field);
			}
		}

		/** Drops all accumulated values (a new group starts). */
		public void clear() {
			byColumn.clear();
			rowCount = 0;
		}

		/**
		 * Synthetic fields for every accumulated column plus {@code COUNT(*)},
		 * in insertion order. Columns without any numeric value yield empty
		 * SUM/AVG/MAX/MIN values (like SQL NULL), COUNT always yields a number.
		 */
		public List<DBField> toFields() {
			List<DBField> fields = new ArrayList<DBField>();
			for (Stats stats : byColumn.values()) {
				String column = stats.name;
				fields.add(numberField("SUM(" + column + ")",
						stats.numericCount > 0 ? stats.sum : null));
				fields.add(numberField("AVG(" + column + ")",
						stats.numericCount > 0
								? stats.sum.divide(BigDecimal.valueOf(stats.numericCount), MathContext.DECIMAL64)
								: null));
				fields.add(numberField("MAX(" + column + ")", stats.max));
				fields.add(numberField("MIN(" + column + ")", stats.min));
				fields.add(countField("COUNT(" + column + ")", stats.nonEmptyCount));
			}
			fields.add(countField("COUNT(*)", rowCount));
			return fields;
		}

		private Stats statsFor(String name) {
			String key = name.toLowerCase(Locale.ROOT);
			Stats stats = byColumn.get(key);
			if (stats == null) {
				stats = new Stats();
				stats.name = name;
				byColumn.put(key, stats);
			}
			return stats;
		}

		/** Adds the row value to the column statistics when it parses as a number. */
		private static void accumulate(Stats stats, DBField field) {
			if (field.Value != null && !field.Value.trim().isEmpty()) {
				stats.nonEmptyCount++;
			}
			BigDecimal value = FieldFormatter.toBigDecimal(field);
			if (value == null) {
				return;
			}
			stats.numericCount++;
			stats.sum = stats.sum.add(value);
			stats.min = stats.min == null || value.compareTo(stats.min) < 0 ? value : stats.min;
			stats.max = stats.max == null || value.compareTo(stats.max) > 0 ? value : stats.max;
		}

		private static DBField numberField(String name, BigDecimal value) {
			DBField field = new DBField();
			field.Name = name;
			field.Type = "java.math.BigDecimal";
			field.Value = value == null ? "" : value.stripTrailingZeros().toPlainString();
			field.RawValue = value;
			return field;
		}

		private static DBField countField(String name, long value) {
			DBField field = new DBField();
			field.Name = name;
			field.Type = "java.lang.Long";
			field.Value = Long.toString(value);
			field.RawValue = Long.valueOf(value);
			return field;
		}
	}
}
