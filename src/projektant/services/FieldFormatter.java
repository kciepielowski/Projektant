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
 * <li>{@code :SUM(COLUMN)}, {@code :AVG(COLUMN)}, {@code :MAX(COLUMN)},
 * {@code :MIN(COLUMN)}, {@code :COUNT(COLUMN)} and {@code :COUNT(*)} -
 * aggregate values provided by {@link ReportRenderer} (group footers: the rows
 * of the closing group, report footer: all rows of the report); when the
 * renderer supplies no such field - e.g. on a detail band - the placeholder is
 * left unchanged like an unknown column</li>
 * </ul>
 * Patterns use Java {@link DateTimeFormatter} / {@link DecimalFormat} syntax.
 * Invalid patterns and unparsable values fall back to the raw column value.
 * Numbers use the report decimal separator ({@code Globals.decimalSeparator},
 * ',' or '.'), not the UI language; dates still follow the UI language.
 * <p>
 * Built-in placeholders that need no column: {@code :DATE}, {@code :TIME} and
 * {@code :NOW} (current date / time / date-time, captured once per render),
 * {@code :PAGE} (current page) and {@code :PAGES} (total pages; only known
 * after rendering, so {@link ReportRenderer} resolves them in a second pass
 * via {@link #applyPagePlaceholders}). Long forms {@code :CURRENT_DATE},
 * {@code :CURRENT_TIME}, {@code :CURRENT_DATETIME}, {@code :PAGE_NUMBER} and
 * {@code :TOTAL_PAGES} always mean the built-in value; for the short forms a
 * column/parameter of the same name (when present) takes precedence, which
 * keeps existing reports using e.g. a {@code DATE} column working. Without an
 * inline {@code {...}} pattern, built-in date/time placeholders use the
 * component date format (falling back to {@code dd.MM.yyyy}, {@code HH:mm:ss}
 * or {@code dd.MM.yyyy HH:mm:ss}) and page placeholders use the component
 * number format.
 */
public final class FieldFormatter {
	private enum ValueKind {
		DATE, NUMBER, OTHER
	}

	/** Built-in placeholders resolved without a database column/parameter. */
	private enum SpecialKind {
		DATE, TIME, NOW, PAGE, PAGES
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
	 * Built-in {@code :DATE}/{@code :TIME}/{@code :NOW} placeholders without a
	 * matching field are resolved against the current moment; page
	 * placeholders ({@code :PAGE}/{@code :PAGES}) are left unchanged because
	 * the page numbers are only known after rendering (see
	 * {@link #applyPagePlaceholders}).
	 */
	public static String applyPlaceholders(String text, List<DBField> fields,
			String defaultDateFormat, String defaultNumberFormat) {
		return applyPlaceholdersInternal(text, fields, defaultDateFormat, defaultNumberFormat,
				LocalDateTime.now(), false, false, 1, 1);
	}

	/**
	 * As {@link #applyPlaceholders(String, List, String, String)} but resolves
	 * built-in date/time placeholders against {@code renderTime}, so every
	 * component of one rendered report shows the same moment.
	 */
	public static String applyPlaceholders(String text, List<DBField> fields,
			String defaultDateFormat, String defaultNumberFormat, LocalDateTime renderTime) {
		return applyPlaceholdersInternal(text, fields, defaultDateFormat, defaultNumberFormat,
				renderTime == null ? LocalDateTime.now() : renderTime, false, false, 1, 1);
	}

	/**
	 * Second-pass substitution of page placeholders in already rendered text:
	 * {@code :PAGE} becomes {@code currentPage} and {@code :PAGES} becomes
	 * {@code totalPages} (plus their long/alias forms). Anything else,
	 * including column placeholders, is left unchanged.
	 */
	public static String applyPagePlaceholders(String text, int currentPage, int totalPages,
			String defaultNumberFormat) {
		return applyPlaceholdersInternal(text, null, "", defaultNumberFormat,
				null, true, true, currentPage, totalPages);
	}

	private static String applyPlaceholdersInternal(String text, List<DBField> fields,
			String defaultDateFormat, String defaultNumberFormat, LocalDateTime renderTime,
			boolean resolvePages, boolean pagesOnly, int currentPage, int totalPages) {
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
				if (j < text.length() && text.charAt(j) == '(' && AggregateService.isFunction(name)) {
					// Aggregate placeholder such as :SUM(KWOTA) or :COUNT(*); the whole
					// function call becomes the field name the renderer supplies.
					int close = text.indexOf(')', j + 1);
					if (close < 0) {
						// Unclosed function call: keep the text unchanged.
						out.append(c);
						i++;
						continue;
					}
					name = name + "(" + text.substring(j + 1, close).trim() + ")";
					j = close + 1;
				}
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
				String spec = hasSpec ? text.substring(j + 1, specEnd) : null;
				SpecialKind special = specialKind(name);
				boolean forced = special != null && isForcedSpecial(name);
				DBField field = pagesOnly ? null : findField(fields, name);
				String value = null;
				boolean leaveUnchanged = false;
				if (special == SpecialKind.PAGE || special == SpecialKind.PAGES) {
					if (pagesOnly || (resolvePages && (forced || field == null))) {
						value = formatPageNumber(special == SpecialKind.PAGE ? currentPage : totalPages,
								spec, hasSpec, numberDefault);
					} else if (field != null && !forced) {
						// A same-named column/parameter wins over the short built-in form.
						value = hasSpec ? applyInlineFormat(field, spec)
								: applyDefaultFormat(field, dateDefault, numberDefault);
					} else {
						// First render pass: keep page placeholders for the
						// post-render pass, when page numbers are known.
						leaveUnchanged = true;
					}
				} else if (special != null) {
					if (pagesOnly) {
						leaveUnchanged = true;
					} else if (forced || field == null) {
						value = formatSpecialDateTime(renderTime, special, spec, hasSpec, dateDefault);
					} else {
						value = hasSpec ? applyInlineFormat(field, spec)
								: applyDefaultFormat(field, dateDefault, numberDefault);
					}
				} else if (pagesOnly || field == null) {
					leaveUnchanged = true;
				} else {
					value = hasSpec ? applyInlineFormat(field, spec)
							: applyDefaultFormat(field, dateDefault, numberDefault);
				}
				if (leaveUnchanged) {
					out.append(text, i, end);
				} else {
					out.append(value == null ? "" : value);
				}
				i = end;
				continue;
			}
			out.append(c);
			i++;
		}
		return out.toString();
	}

	/** Built-in kind for a placeholder name, or null for a plain column/parameter name. */
	private static SpecialKind specialKind(String name) {
		switch (name.toUpperCase(Locale.ROOT).replace("_", "")) {
		case "DATE":
		case "CURRENTDATE":
		case "TODAY":
			return SpecialKind.DATE;
		case "TIME":
		case "CURRENTTIME":
			return SpecialKind.TIME;
		case "NOW":
		case "DATETIME":
		case "CURRENTDATETIME":
			return SpecialKind.NOW;
		case "PAGE":
		case "PAGENUMBER":
		case "CURRENTPAGE":
		case "PAGENO":
			return SpecialKind.PAGE;
		case "PAGES":
		case "TOTALPAGES":
		case "PAGECOUNT":
		case "TOTALPAGECOUNT":
		case "TOTALPAGE":
		case "PAGETOTAL":
			return SpecialKind.PAGES;
		default:
			return null;
		}
	}

	/**
	 * Long/alias forms that always mean the built-in value, even when a column
	 * or parameter of the same name exists. Short forms (:DATE, :TIME, :PAGE,
	 * :PAGES) only fall back to the built-in value when no field matches.
	 */
	private static boolean isForcedSpecial(String name) {
		switch (name.toUpperCase(Locale.ROOT).replace("_", "")) {
		case "CURRENTDATE":
		case "CURRENTTIME":
		case "NOW":
		case "DATETIME":
		case "CURRENTDATETIME":
		case "PAGENUMBER":
		case "CURRENTPAGE":
		case "TOTALPAGES":
		case "PAGECOUNT":
		case "TOTALPAGECOUNT":
			return true;
		default:
			return false;
		}
	}

	private static String formatSpecialDateTime(LocalDateTime renderTime, SpecialKind kind,
			String spec, boolean hasSpec, String dateDefault) {
		String pattern = null;
		if (hasSpec && spec != null && !spec.isEmpty()) {
			if (startsWithIgnoreCase(spec, "date:")) {
				pattern = spec.substring(5);
				if (pattern.isEmpty()) {
					pattern = null;
				}
			} else if (!startsWithIgnoreCase(spec, "number:")) {
				pattern = spec;
			}
		}
		if (pattern != null) {
			String formatted = tryFormatDateTime(renderTime, pattern);
			if (formatted != null) {
				return formatted;
			}
		}
		if (dateDefault != null && !dateDefault.isEmpty() && defaultApplies(kind, dateDefault)) {
			String formatted = tryFormatDateTime(renderTime, dateDefault);
			if (formatted != null) {
				return formatted;
			}
		}
		String fallback = tryFormatDateTime(renderTime, defaultDateTimePattern(kind));
		return fallback == null ? String.valueOf(renderTime) : fallback;
	}

	/**
	 * A component date format meant for dates (no time fields) should not turn
	 * :TIME into a date (and vice versa); :NOW accepts any date/time pattern.
	 */
	private static boolean defaultApplies(SpecialKind kind, String pattern) {
		if (kind == SpecialKind.TIME) {
			return patternHasLetter(pattern, "HhkmsSa");
		}
		if (kind == SpecialKind.DATE) {
			return patternHasLetter(pattern, "yYuMLdDEec");
		}
		return true;
	}

	private static boolean patternHasLetter(String pattern, String letters) {
		boolean quoted = false;
		for (int i = 0; i < pattern.length(); i++) {
			char c = pattern.charAt(i);
			if (c == '\'') {
				if (quoted && i + 1 < pattern.length() && pattern.charAt(i + 1) == '\'') {
					i++;
					continue;
				}
				quoted = !quoted;
			} else if (!quoted && letters.indexOf(c) >= 0) {
				return true;
			}
		}
		return false;
	}

	private static String defaultDateTimePattern(SpecialKind kind) {
		switch (kind) {
		case DATE:
			return "dd.MM.yyyy";
		case TIME:
			return "HH:mm:ss";
		default:
			return "dd.MM.yyyy HH:mm:ss";
		}
	}

	private static String tryFormatDateTime(LocalDateTime renderTime, String pattern) {
		if (renderTime == null || pattern == null || pattern.isEmpty()) {
			return null;
		}
		try {
			return dateFormatter(pattern, dateLocale()).format(renderTime);
		} catch (RuntimeException e) {
			return null;
		}
	}

	private static String formatPageNumber(int value, String spec, boolean hasSpec, String numberDefault) {
		String pattern = null;
		boolean mismatched = false;
		if (hasSpec && spec != null && !spec.isEmpty()) {
			if (startsWithIgnoreCase(spec, "number:")) {
				pattern = spec.substring(7);
				if (pattern.isEmpty()) {
					pattern = null;
				}
			} else if (startsWithIgnoreCase(spec, "date:")) {
				mismatched = true;
			} else {
				pattern = spec;
			}
		}
		if (mismatched) {
			return Integer.toString(value);
		}
		if (pattern != null) {
			String formatted = tryFormatPageNumber(value, pattern);
			if (formatted != null) {
				return formatted;
			}
		}
		if (numberDefault != null && !numberDefault.isEmpty()) {
			String formatted = tryFormatPageNumber(value, numberDefault);
			if (formatted != null) {
				return formatted;
			}
		}
		return Integer.toString(value);
	}

	private static String tryFormatPageNumber(int value, String pattern) {
		try {
			DecimalFormat format = new DecimalFormat(canonicalizeNumberPattern(pattern),
					numberFormatSymbols());
			return format.format(BigDecimal.valueOf(value));
		} catch (RuntimeException e) {
			return null;
		}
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

	/** Parses a field value as a decimal (native number or text), or null when it is not numeric. */
	static BigDecimal toBigDecimal(DBField field) {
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
