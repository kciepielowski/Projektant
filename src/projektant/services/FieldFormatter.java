package projektant.services;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeFormatterBuilder;
import java.time.temporal.ChronoField;
import java.time.temporal.TemporalAccessor;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import projektant.Globals;
import projektant.types.DBField;

/**
 * Substitutes {@code :COLUMN} placeholders in component text and formats
 * date/number values. Supported syntax:
 * <ul>
 * <li>{@code :COLUMN} - raw value, optionally formatted with component defaults</li>
 * <li>{@code :COLUMN{pattern}} - format inferred from the column value type</li>
 * <li>{@code :COLUMN{date:pattern}} - force date/time formatting</li>
 * <li>{@code :COLUMN{number:pattern}} - force number formatting</li>
 * </ul>
 * Patterns use Java {@link DateTimeFormatter} / {@link DecimalFormat} syntax.
 * Invalid patterns and unparsable values fall back to the raw column value.
 * Numbers use the report decimal separator ({@code Globals.decimalSeparator},
 * ',' or '.'), not the UI language; dates still follow the UI language.
 */
public final class FieldFormatter {
	private enum ValueKind {
		DATE, NUMBER, OTHER
	}

	private static final DateTimeFormatter LOCAL_DATE_TIME_SQL = new DateTimeFormatterBuilder()
			.appendPattern("yyyy-MM-dd HH:mm:ss")
			.optionalStart()
			.appendFraction(ChronoField.NANO_OF_SECOND, 0, 9, true)
			.optionalEnd()
			.toFormatter(Locale.ROOT);

	private static final DateTimeFormatter[] LOCAL_DATE_TIME_PATTERNS = {
			LOCAL_DATE_TIME_SQL,
			DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"),
			DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm:ss"),
			DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm"),
			DateTimeFormatter.ofPattern("dd-MM-yyyy HH:mm:ss"),
			DateTimeFormatter.ofPattern("dd-MM-yyyy HH:mm"),
			DateTimeFormatter.ofPattern("yyyy/MM/dd HH:mm:ss"),
			DateTimeFormatter.ofPattern("yyyy/MM/dd HH:mm")
	};

	private static final DateTimeFormatter[] LOCAL_DATE_PATTERNS = {
			DateTimeFormatter.ISO_LOCAL_DATE,
			DateTimeFormatter.ofPattern("dd.MM.yyyy"),
			DateTimeFormatter.ofPattern("dd-MM-yyyy"),
			DateTimeFormatter.ofPattern("yyyy/MM/dd"),
			DateTimeFormatter.ofPattern("yyyyMMdd")
	};

	private static final DateTimeFormatter[] LOCAL_TIME_PATTERNS = {
			DateTimeFormatter.ISO_LOCAL_TIME,
			DateTimeFormatter.ofPattern("HH:mm:ss"),
			DateTimeFormatter.ofPattern("HH:mm")
	};

	private static final Map<String, DateTimeFormatter> DATE_FORMATTER_CACHE = new ConcurrentHashMap<String, DateTimeFormatter>();

	private FieldFormatter() {
	}

	/**
	 * Replaces placeholders in {@code text} using the given fields (usually
	 * FieldList followed by Parameters). Matching is case-insensitive and the
	 * whole placeholder name must match (so :ID does not match :ID2).
	 */
	public static String applyPlaceholders(String text, List<DBField> fields,
			String defaultDateFormat, String defaultNumberFormat) {
		if (text == null || text.isEmpty()) {
			return text;
		}
		String dateDefault = defaultDateFormat == null ? "" : defaultDateFormat;
		String numberDefault = defaultNumberFormat == null ? "" : defaultNumberFormat;
		StringBuilder out = new StringBuilder(text.length() + 16);
		int i = 0;
		while (i < text.length()) {
			char c = text.charAt(i);
			if (c == ':' && i + 1 < text.length() && isWordChar(text.charAt(i + 1))) {
				int j = i + 1;
				while (j < text.length() && isWordChar(text.charAt(j))) {
					j++;
				}
				String name = text.substring(i + 1, j);
				boolean hasSpec = false;
				int specEnd = -1;
				if (j < text.length() && text.charAt(j) == '{') {
					specEnd = findSpecEnd(text, j + 1);
					if (specEnd < 0) {
						// Unclosed format specifier: keep the text unchanged.
						out.append(c);
						i++;
						continue;
					}
					hasSpec = true;
				}
				int end = hasSpec ? specEnd + 1 : j;
				DBField field = findField(fields, name);
				if (field == null) {
					out.append(text, i, end);
					i = end;
					continue;
				}
				String value;
				if (hasSpec) {
					value = applyInlineFormat(field, text.substring(j + 1, specEnd));
				} else {
					value = applyDefaultFormat(field, dateDefault, numberDefault);
				}
				out.append(value == null ? "" : value);
				i = end;
				continue;
			}
			out.append(c);
			i++;
		}
		return out.toString();
	}

	public static boolean isValidDateFormat(String pattern) {
		if (pattern == null || pattern.isEmpty()) {
			return true;
		}
		try {
			dateFormatter(pattern, dateLocale());
			return true;
		} catch (RuntimeException e) {
			return false;
		}
	}

	public static boolean isValidNumberFormat(String pattern) {
		if (pattern == null || pattern.isEmpty()) {
			return true;
		}
		try {
			new DecimalFormat(canonicalizeNumberPattern(pattern), numberFormatSymbols());
			return true;
		} catch (RuntimeException e) {
			return false;
		}
	}

	private static String applyInlineFormat(DBField field, String spec) {
		if (spec == null || spec.isEmpty()) {
			return rawValue(field);
		}
		String pattern = spec;
		if (startsWithIgnoreCase(spec, "date:")) {
			pattern = spec.substring(5);
			if (pattern.isEmpty()) {
				return rawValue(field);
			}
			return formatDate(field, pattern);
		}
		if (startsWithIgnoreCase(spec, "number:")) {
			pattern = spec.substring(7);
			if (pattern.isEmpty()) {
				return rawValue(field);
			}
			return formatNumber(field, pattern);
		}
		ValueKind kind = classify(field);
		if (kind == ValueKind.DATE) {
			return formatDate(field, pattern);
		}
		if (kind == ValueKind.NUMBER) {
			return formatNumber(field, pattern);
		}
		return rawValue(field);
	}

	private static String applyDefaultFormat(DBField field, String dateFormat, String numberFormat) {
		if (dateFormat.isEmpty() && numberFormat.isEmpty()) {
			return rawValue(field);
		}
		ValueKind kind = classify(field);
		if (kind == ValueKind.DATE && !dateFormat.isEmpty()) {
			return formatDate(field, dateFormat);
		}
		if (kind == ValueKind.NUMBER && !numberFormat.isEmpty()) {
			return formatNumber(field, numberFormat);
		}
		return rawValue(field);
	}

	private static String rawValue(DBField field) {
		return field == null || field.Value == null ? "" : field.Value;
	}

	private static boolean startsWithIgnoreCase(String text, String prefix) {
		return text.regionMatches(true, 0, prefix, 0, prefix.length());
	}

	private static boolean isWordChar(char c) {
		return Character.isLetterOrDigit(c) || c == '_';
	}

	private static DBField findField(List<DBField> fields, String name) {
		if (fields == null) {
			return null;
		}
		for (DBField field : fields) {
			if (field != null && field.Name != null && field.Name.equalsIgnoreCase(name)) {
				return field;
			}
		}
		return null;
	}

	/** Finds the closing brace of a format spec, ignoring braces inside single-quoted literals. */
	private static int findSpecEnd(String text, int start) {
		boolean quoted = false;
		for (int i = start; i < text.length(); i++) {
			char c = text.charAt(i);
			if (c == '\'') {
				if (quoted && i + 1 < text.length() && text.charAt(i + 1) == '\'') {
					i++;
					continue;
				}
				quoted = !quoted;
			} else if (c == '}' && !quoted) {
				return i;
			}
		}
		return -1;
	}

	private static ValueKind classify(DBField field) {
		if (field == null) {
			return ValueKind.OTHER;
		}
		Object raw = field.RawValue;
		if (raw instanceof Number) {
			return ValueKind.NUMBER;
		}
		if (raw instanceof Date || raw instanceof TemporalAccessor) {
			return ValueKind.DATE;
		}
		String type = field.Type == null ? "" : field.Type.toLowerCase(Locale.ROOT);
		if (type.contains("date") || type.contains("time") || type.contains("timestamp")) {
			return ValueKind.DATE;
		}
		if (isNumberType(type)) {
			return ValueKind.NUMBER;
		}
		String value = field.Value == null ? "" : field.Value.trim();
		if (!value.isEmpty()) {
			if (isNumericText(value)) {
				return ValueKind.NUMBER;
			}
			if (parseDateValue(value) != null) {
				return ValueKind.DATE;
			}
		}
		return ValueKind.OTHER;
	}

	private static boolean isNumberType(String lowerType) {
		if (lowerType.isEmpty()) {
			return false;
		}
		int dot = lowerType.lastIndexOf('.');
		String simple = dot >= 0 ? lowerType.substring(dot + 1) : lowerType;
		switch (simple) {
		case "byte":
		case "short":
		case "int":
		case "integer":
		case "long":
		case "float":
		case "double":
		case "number":
		case "bigdecimal":
		case "biginteger":
			return true;
		default:
			return false;
		}
	}

	private static boolean isNumericText(String value) {
		return parseDecimal(value) != null;
	}

	private static String formatDate(DBField field, String pattern) {
		TemporalAccessor temporal = toTemporal(field);
		if (temporal == null) {
			return rawValue(field);
		}
		try {
			return dateFormatter(pattern, dateLocale()).format(temporal);
		} catch (RuntimeException e) {
			return rawValue(field);
		}
	}

	private static String formatNumber(DBField field, String pattern) {
		BigDecimal number = toBigDecimal(field);
		if (number == null) {
			return rawValue(field);
		}
		try {
			DecimalFormat format = new DecimalFormat(canonicalizeNumberPattern(pattern),
					numberFormatSymbols());
			return format.format(number);
		} catch (RuntimeException e) {
			return rawValue(field);
		}
	}

	/**
	 * Accepts a decimal comma written in the pattern (e.g. {@code #,##0,00})
	 * in addition to the standard Java pattern ({@code #,##0.00}). A comma is
	 * treated as the decimal separator only when the pattern has no dot and the
	 * comma follows a zero placeholder, so grouping patterns like {@code #,##0}
	 * are left unchanged.
	 */
	private static String canonicalizeNumberPattern(String pattern) {
		if (pattern == null || pattern.isEmpty()) {
			return pattern;
		}
		StringBuilder result = new StringBuilder(pattern.length());
		int segmentStart = 0;
		boolean quoted = false;
		for (int i = 0; i < pattern.length(); i++) {
			char c = pattern.charAt(i);
			if (c == '\'') {
				if (quoted && i + 1 < pattern.length() && pattern.charAt(i + 1) == '\'') {
					i++;
					continue;
				}
				quoted = !quoted;
			} else if (c == ';' && !quoted) {
				result.append(canonicalizeSingleNumberPattern(pattern.substring(segmentStart, i)));
				result.append(';');
				segmentStart = i + 1;
			}
		}
		result.append(canonicalizeSingleNumberPattern(pattern.substring(segmentStart)));
		return result.toString();
	}

	private static String canonicalizeSingleNumberPattern(String segment) {
		boolean quoted = false;
		for (int i = 0; i < segment.length(); i++) {
			char c = segment.charAt(i);
			if (c == '\'') {
				if (quoted && i + 1 < segment.length() && segment.charAt(i + 1) == '\'') {
					i++;
					continue;
				}
				quoted = !quoted;
			} else if (!quoted && c == '.') {
				return segment;
			}
		}
		int replaceIndex = -1;
		quoted = false;
		for (int i = 0; i < segment.length(); i++) {
			char c = segment.charAt(i);
			if (c == '\'') {
				if (quoted && i + 1 < segment.length() && segment.charAt(i + 1) == '\'') {
					i++;
					continue;
				}
				quoted = !quoted;
			} else if (!quoted && c == ',' && i > 0 && i + 1 < segment.length()) {
				char prev = segment.charAt(i - 1);
				char next = segment.charAt(i + 1);
				if (prev == '0' && (next == '0' || next == '#')) {
					replaceIndex = i;
				}
			}
		}
		if (replaceIndex < 0) {
			return segment;
		}
		return segment.substring(0, replaceIndex) + '.' + segment.substring(replaceIndex + 1);
	}

	private static DateTimeFormatter dateFormatter(String pattern, Locale locale) {
		String key = locale.toLanguageTag() + '\u0000' + pattern;
		DateTimeFormatter cached = DATE_FORMATTER_CACHE.get(key);
		if (cached != null) {
			return cached;
		}
		DateTimeFormatter created = DateTimeFormatter.ofPattern(pattern, locale);
		if (DATE_FORMATTER_CACHE.size() < 256) {
			DATE_FORMATTER_CACHE.put(key, created);
		}
		return created;
	}

	private static Locale dateLocale() {
		return "pl".equalsIgnoreCase(Globals.lang.getLanguage())
				? Locale.forLanguageTag("pl-PL")
				: Locale.ENGLISH;
	}

	/**
	 * Symbols for number formatting: the decimal separator comes from the
	 * report setting ({@link Globals} decimal separator) instead of the UI
	 * language, and the grouping separator is the other character, so(',')
	 * gives e.g. {@code 1.234,56} and '.' gives {@code 1,234.56}.
	 */
	private static DecimalFormatSymbols numberFormatSymbols() {
		char decimalSeparator = Globals.getDecimalSeparator();
		DecimalFormatSymbols symbols = DecimalFormatSymbols.getInstance(Locale.ROOT);
		symbols.setDecimalSeparator(decimalSeparator);
		symbols.setGroupingSeparator(decimalSeparator == ',' ? '.' : ',');
		return symbols;
	}

	private static TemporalAccessor toTemporal(DBField field) {
		if (field == null) {
			return null;
		}
		TemporalAccessor fromRaw = temporalFrom(field.RawValue);
		if (fromRaw != null) {
			return fromRaw;
		}
		String value = field.Value == null ? "" : field.Value.trim();
		if (value.isEmpty()) {
			return null;
		}
		return parseDateValue(value);
	}

	private static TemporalAccessor temporalFrom(Object raw) {
		if (raw instanceof Instant) {
			return LocalDateTime.ofInstant((Instant) raw, ZoneId.systemDefault());
		}
		if (raw instanceof TemporalAccessor) {
			return (TemporalAccessor) raw;
		}
		if (raw instanceof java.sql.Timestamp) {
			return ((java.sql.Timestamp) raw).toLocalDateTime();
		}
		if (raw instanceof java.sql.Date) {
			return ((java.sql.Date) raw).toLocalDate();
		}
		if (raw instanceof java.sql.Time) {
			return ((java.sql.Time) raw).toLocalTime();
		}
		if (raw instanceof Date) {
			return LocalDateTime.ofInstant(Instant.ofEpochMilli(((Date) raw).getTime()), ZoneId.systemDefault());
		}
		return null;
	}

	private static TemporalAccessor parseDateValue(String value) {
		String text = value.trim();
		if (text.isEmpty()) {
			return null;
		}
		try {
			return OffsetDateTime.parse(text, DateTimeFormatter.ISO_OFFSET_DATE_TIME);
		} catch (RuntimeException ignored) {
		}
		try {
			return ZonedDateTime.parse(text, DateTimeFormatter.ISO_ZONED_DATE_TIME);
		} catch (RuntimeException ignored) {
		}
		try {
			return LocalDateTime.parse(text, DateTimeFormatter.ISO_LOCAL_DATE_TIME);
		} catch (RuntimeException ignored) {
		}
		for (DateTimeFormatter format : LOCAL_DATE_TIME_PATTERNS) {
			try {
				return LocalDateTime.parse(text, format);
			} catch (RuntimeException ignored) {
			}
		}
		for (DateTimeFormatter format : LOCAL_DATE_PATTERNS) {
			try {
				return LocalDate.parse(text, format);
			} catch (RuntimeException ignored) {
			}
		}
		for (DateTimeFormatter format : LOCAL_TIME_PATTERNS) {
			try {
				return LocalTime.parse(text, format);
			} catch (RuntimeException ignored) {
			}
		}
		return null;
	}

	private static BigDecimal toBigDecimal(DBField field) {
		if (field == null) {
			return null;
		}
		Object raw = field.RawValue;
		if (raw instanceof BigDecimal) {
			return (BigDecimal) raw;
		}
		if (raw instanceof BigInteger) {
			return new BigDecimal((BigInteger) raw);
		}
		if (raw instanceof Byte || raw instanceof Short || raw instanceof Integer || raw instanceof Long) {
			return BigDecimal.valueOf(((Number) raw).longValue());
		}
		if (raw instanceof Float || raw instanceof Double) {
			double d = ((Number) raw).doubleValue();
			if (Double.isNaN(d) || Double.isInfinite(d)) {
				return null;
			}
			return BigDecimal.valueOf(d);
		}
		if (raw instanceof Number) {
			try {
				return new BigDecimal(raw.toString());
			} catch (NumberFormatException e) {
				return null;
			}
		}
		String value = field.Value;
		if (value == null) {
			return null;
		}
		return parseDecimal(value);
	}

	/**
	 * Parses database/parameter text as a number, accepting both dot and comma
	 * decimal separators as well as spaces used as grouping separators.
	 */
	private static BigDecimal parseDecimal(String value) {
		if (value == null) {
			return null;
		}
		String text = value.trim();
		if (text.isEmpty()) {
			return null;
		}
		try {
			return new BigDecimal(text);
		} catch (NumberFormatException ignored) {
		}
		String compact = text.replace(" ", "").replace("\u00A0", "").replace("\u202F", "");
		if (compact.isEmpty()) {
			return null;
		}
		int lastDot = compact.lastIndexOf('.');
		int lastComma = compact.lastIndexOf(',');
		try {
			if (lastDot >= 0 && lastComma >= 0) {
				if (lastComma > lastDot) {
					return new BigDecimal(compact.replace(".", "").replace(',', '.'));
				}
				return new BigDecimal(compact.replace(",", ""));
			}
			if (lastComma >= 0) {
				if (compact.indexOf(',') == lastComma) {
					return new BigDecimal(compact.replace(',', '.'));
				}
				return new BigDecimal(compact.replace(",", ""));
			}
			return new BigDecimal(compact);
		} catch (NumberFormatException e) {
			return null;
		}
	}
}
