package projektant.services;

import java.awt.Color;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeSet;

import projektant.Band;
import projektant.Globals;
import projektant.component.helpers.ComponentsInterface;
import projektant.types.ComponentFunction;
import projektant.types.DBField;

/**
 * Interpreter for band code. Supports assigning component properties
 * (comp.property = value; or comp.setProperty(value);), reading/writing
 * DataService.FieldList and DataService.Parameters values, and evaluating
 * expressions in if / else if / else conditions.
 *
 * Property names come from ComponentsInterface getters/setters and from
 * GetComponentFunctions() of concrete components (e.g. ShapeType, CodeType).
 * Method-call syntax (comp.getVisible(), comp.setText("...")) is also accepted.
 * Band targets support the hidden property (e.g. band1.hidden = true;).
 * The built-in Contains(text, substring) function (also comp.text.Contains("..."))
 * checks whether one text contains another.
 * Data values are referenced as fields.NAME / params.NAME / DataService.FieldList.NAME /
 * DataService.Parameters.NAME or :NAME (FieldList first, then Parameters).
 *
 * Script variables can be assigned with name = value; (or declared with
 * var name = value; / let name = value;) and read by name or vars.name.
 * Variables are local to a single code execution and are case-insensitive.
 */
public class CodeInterpreterService {

	private static final int SOURCE_FIELD = 0;
	private static final int SOURCE_PARAM = 1;
	private static final int SOURCE_ANY = 2;
	private static final int SOURCE_VAR = 3;

	private static List<String> errorSink;

	/** Sentinel for properties whose original value cannot be read. */
	private static final Object NO_VALUE = new Object();

	/** Undo actions for component/band properties changed by executed band code. */
	private static final List<Runnable> RESTORE_ACTIONS = new ArrayList<Runnable>();
	private static int renderDepth;
	private static List<DBField> savedParameters;
	private static List<DBField> savedFields;

	/**
	 * Starts a render session. All component, band and data modifications made by
	 * {@link #execute(String)} are tracked and rolled back by {@link #endRender()},
	 * so preview code never leaks into the design state or a subsequent preview.
	 */
	public static void beginRender() {
		if (renderDepth++ > 0) {
			return;
		}
		RESTORE_ACTIONS.clear();
		savedParameters = copyFields(DataService.Parameters);
		savedFields = copyFields(DataService.FieldList);
	}

	/** Rolls back all modifications made since {@link #beginRender()}. */
	public static void endRender() {
		if (renderDepth == 0 || --renderDepth > 0) {
			return;
		}
		try {
			for (int i = RESTORE_ACTIONS.size() - 1; i >= 0; i--) {
				RESTORE_ACTIONS.get(i).run();
			}
		} finally {
			RESTORE_ACTIONS.clear();
			if (savedParameters != null) {
				DataService.Parameters.clear();
				DataService.Parameters.addAll(savedParameters);
				savedParameters = null;
			}
			if (savedFields != null) {
				DataService.FieldList.clear();
				DataService.FieldList.addAll(savedFields);
				savedFields = null;
			}
		}
	}

	private static List<DBField> copyFields(List<DBField> source) {
		List<DBField> copy = new ArrayList<DBField>();
		for (DBField field : source) {
			DBField item = new DBField();
			item.Name = field.Name;
			item.Type = field.Type;
			item.Value = field.Value;
			item.RawValue = field.RawValue;
			copy.add(item);
		}
		return copy;
	}

	private static void recordRestore(Runnable action) {
		if (renderDepth > 0) {
			RESTORE_ACTIONS.add(action);
		}
	}

	private static class DataRef {
		final int source;
		final String name;

		DataRef(int source, String name) {
			this.source = source;
			this.name = name;
		}
	}

	public static void execute(String code) {
		if (renderDepth == 0) {
			beginRender();
			try {
				run(code, true);
			} finally {
				endRender();
			}
		} else {
			run(code, true);
		}
	}

	public static void validate(String code) {
		validate(code, null);
	}

	public static java.util.List<String> validate(String code, java.util.List<String> errors) {
		errorSink = errors;
		try {
			run(code, false);
		} finally {
			errorSink = null;
		}
		return errors;
	}

	private static void run(String code, boolean is_execute) {
		if (code == null || code.trim().isEmpty()) {
			return;
		}
		Parser parser = new Parser(tokenize(code), is_execute, new HashMap<String, Object>());
		parser.parseStatements(false);
		if (parser.hasNext()) {
			parser.error("Unexpected token '" + parser.peek().value + "'");
		}
	}

	private static void error(String message) {
		if (errorSink != null) {
			errorSink.add(message);
		}
		System.err.println("CodeInterpreter: " + message);
	}

	private enum TokenType {
		WORD, NUMBER, STRING, SYMBOL
	}

	private static class Token {
		final TokenType type;
		final String value;

		Token(TokenType type, String value) {
			this.type = type;
			this.value = value;
		}
	}

	/** A readable/writable component property resolved via reflection. */
	private static class Property {
		final String name;
		final Class<?> type;
		final Method getter;
		final Method setter;

		Property(String name, Method getter, Method setter, Class<?> type) {
			this.name = name;
			this.getter = getter;
			this.setter = setter;
			this.type = type;
		}

		Object get(ComponentsInterface c) {
			if (getter == null) {
				error("property '" + name + "' cannot be read");
				return null;
			}
			try {
				return getter.invoke(c);
			} catch (IllegalAccessException | InvocationTargetException e) {
				error("cannot read '" + name + "': " + e.getMessage());
				return null;
			}
		}

		void set(ComponentsInterface c, Object value) {
			if (setter == null) {
				error("property '" + name + "' is read-only");
				return;
			}
			Object converted = convert(value, type, name);
			if (converted == null) {
				return;
			}
			final Object previous = renderDepth > 0 ? readOriginal(c) : NO_VALUE;
			if (previous != NO_VALUE) {
				recordRestore(new Runnable() {
					@Override
					public void run() {
						try {
							setter.invoke(c, previous);
						} catch (IllegalAccessException | InvocationTargetException e) {
							error("cannot restore '" + name + "': " + e.getMessage());
						}
					}
				});
			}
			try {
				setter.invoke(c, converted);
			} catch (IllegalAccessException | InvocationTargetException e) {
				error("cannot set '" + name + "': " + e.getMessage());
			}
		}

		private Object readOriginal(ComponentsInterface c) {
			if (getter != null) {
				return get(c);
			}
			// Fallback for setter-only properties (e.g. is<Name>()).
			String suffix = Character.toUpperCase(name.charAt(0)) + name.substring(1);
			try {
				return c.getClass().getMethod("is" + suffix).invoke(c);
			} catch (Exception e) {
				try {
					return c.getClass().getMethod("get" + suffix).invoke(c);
				} catch (Exception ignored) {
					return NO_VALUE;
				}
			}
		}
	}

	private static final Map<Class<?>, Map<String, Property>> PROPERTY_CACHE =
			new HashMap<Class<?>, Map<String, Property>>();
	private static final Map<String, String> ALIASES = new HashMap<String, String>();

	static {
		alias("bg", "background");
		alias("bgcolor", "background");
		alias("backgroundcolor", "background");
		alias("fg", "foreground");
		alias("fgcolor", "foreground");
		alias("foregroundcolor", "foreground");
		alias("font", "fontname");
		alias("bold", "fontbold");
		alias("italic", "fontitalic");
		alias("align", "horizontalalignment");
		alias("halign", "horizontalalignment");
		alias("valign", "verticalalignment");
		alias("angle", "rotation");
		alias("rotationangle", "rotation");
		alias("left", "x");
		alias("top", "y");
	}

	private static void alias(String alias, String target) {
		ALIASES.put(alias, target);
	}

	private static Map<String, Property> propertiesOf(ComponentsInterface c) {
		Class<?> cls = c.getClass();
		Map<String, Property> cached = PROPERTY_CACHE.get(cls);
		if (cached != null) {
			return cached;
		}
		Map<String, Method> getters = new HashMap<String, Method>();
		Map<String, Method> setters = new HashMap<String, Method>();
		for (Method m : ComponentsInterface.class.getMethods()) {
			String name = m.getName();
			if (m.getParameterTypes().length == 0
					&& (name.startsWith("get") || name.startsWith("is"))) {
				String key = propertyKey(name.startsWith("get") ? name.substring(3) : name.substring(2));
				if (!key.isEmpty()) {
					getters.put(key, m);
				}
			} else if (m.getParameterTypes().length == 1 && name.startsWith("set")) {
				String key = propertyKey(name.substring(3));
				if (!key.isEmpty()) {
					setters.put(key, m);
				}
			}
		}
		for (ComponentFunction cf : c.GetComponentFunctions()) {
			String key = propertyKey(cf.name);
			try {
				getters.put(key, cls.getMethod("get" + cf.name));
			} catch (NoSuchMethodException e) {
				// optional getter
			}
			try {
				setters.put(key, cls.getMethod("set" + cf.name, cf.parameterType));
			} catch (NoSuchMethodException e) {
				// optional setter
			}
		}
		Map<String, Property> props = new HashMap<String, Property>();
		for (Map.Entry<String, Method> entry : getters.entrySet()) {
			String key = entry.getKey();
			Method getter = isSupportedType(entry.getValue().getReturnType()) ? entry.getValue() : null;
			Method setter = setters.get(key);
			// Renaming a component at render time would break references to it.
			if ("name".equals(key)) {
				setter = null;
			}
			if (setter != null && !isSupportedType(setter.getParameterTypes()[0])) {
				setter = null;
			}
			if (getter != null || setter != null) {
				Class<?> type = setter != null ? setter.getParameterTypes()[0] : getter.getReturnType();
				props.put(key, new Property(key, getter, setter, type));
			}
		}
		for (Map.Entry<String, String> entry : ALIASES.entrySet()) {
			Property target = props.get(entry.getValue());
			if (target != null) {
				props.put(entry.getKey(), target);
			}
		}
		PROPERTY_CACHE.put(cls, props);
		return props;
	}

	private static String propertyKey(String name) {
		return name.replace("_", "").toLowerCase(Locale.ROOT);
	}

	private static boolean isSupportedType(Class<?> type) {
		return type == int.class || type == Integer.class
				|| type == long.class || type == Long.class
				|| type == float.class || type == Float.class
				|| type == double.class || type == Double.class
				|| type == boolean.class || type == Boolean.class
				|| type == String.class || type == Color.class;
	}

	private static Property findProperty(ComponentsInterface c, String name) {
		Map<String, Property> props = propertiesOf(c);
		String key = propertyKey(name);
		Property prop = props.get(key);
		if (prop == null && (key.startsWith("get") || key.startsWith("set"))) {
			prop = props.get(key.substring(3));
		}
		if (prop == null && key.startsWith("is")) {
			prop = props.get(key.substring(2));
		}
		if (prop == null) {
			error("unknown property '" + name + "' on '" + c.getName()
					+ "'; available: " + availableProperties(props));
		}
		return prop;
	}

	private static String availableProperties(Map<String, Property> props) {
		StringBuilder sb = new StringBuilder();
		for (String key : new TreeSet<String>(props.keySet())) {
			if (sb.length() > 0) {
				sb.append(", ");
			}
			sb.append(key);
		}
		return sb.toString();
	}

	public static java.util.List<String> getSuggestions(String componentName) {
		ComponentsInterface c = getComponent(componentName);
		if (c == null) {
			Band b = getBand(componentName);
			if(b==null) {
				return java.util.Collections.<String>emptyList();
			}else {
				ArrayList<String> names = new ArrayList<String>();
				names.add("hidden");
				return names;
			}
		}
		Map<String, Property> props = propertiesOf(c);
		TreeSet<String> names = new TreeSet<String>();
		for (String key : props.keySet()) {
			if ("name".equals(key) || ALIASES.containsKey(key)) {
				continue;
			}
			names.add(key);
		}
		return new ArrayList<String>(names);
	}

	private static class Parser {
		private final List<Token> tokens;
		private final boolean execute;
		private final Map<String, Object> variables;
		private int pos;

		Parser(List<Token> tokens, boolean execute, Map<String, Object> variables) {
			this.tokens = tokens;
			this.execute = execute;
			this.variables = variables;
		}

		boolean hasNext() {
			return pos < tokens.size();
		}

		Token peek() {
			return hasNext() ? tokens.get(pos) : null;
		}

		Token next() {
			return tokens.get(pos++);
		}

		boolean match(String symbol) {
			Token t = peek();
			if (t != null && t.type == TokenType.SYMBOL && symbol.equals(t.value)) {
				pos++;
				return true;
			}
			return false;
		}

		boolean peekSymbol(String symbol) {
			Token t = peek();
			return t != null && t.type == TokenType.SYMBOL && symbol.equals(t.value);
		}

		void expect(String symbol) {
			if (!match(symbol)) {
				error("Expected '" + symbol + "'");
			}
		}

		void error(String message) {
			String msg = message + " (token " + pos + ")";
			if (errorSink != null) {
				errorSink.add(msg);
			}
			System.err.println("CodeInterpreter: " + msg);
		}

		void parseStatements(boolean inBlock) {
			while (hasNext()) {
				Token t = peek();
				if (t.type == TokenType.SYMBOL && "}".equals(t.value)) {
					if (inBlock) {
						return;
					}
					error("Unexpected '}'");
					pos++;
					continue;
				}
				if (match(";")) {
					continue;
				}
				if (t.type == TokenType.WORD && "if".equalsIgnoreCase(t.value)) {
					pos++;
					parseIf();
					continue;
				}
				if (isVariableDeclaration()) {
					pos++;
					parseVariableDeclaration();
					continue;
				}
				if (isVariableAssignment()) {
					parseVariableAssignment();
					continue;
				}
				if (isDataStatement()) {
					parseDataStatement();
					continue;
				}
				if (isComponentReference()) {
					parseStatement();
					continue;
				}
				error("Unexpected token '" + t.value + "'");
				recover();
			}
		}

		private boolean isDataStatement() {
			Token t = peek();
			if (t.type == TokenType.SYMBOL && ":".equals(t.value)) {
				return pos + 1 < tokens.size() && tokens.get(pos + 1).type == TokenType.WORD;
			}
			return t.type == TokenType.WORD && isDataNamespace(t.value)
					&& pos + 1 < tokens.size()
					&& tokens.get(pos + 1).type == TokenType.SYMBOL
					&& ".".equals(tokens.get(pos + 1).value);
		}

		private boolean isVariableAssignment() {
			Token t = peek();
			if (t == null || t.type != TokenType.WORD || pos + 1 >= tokens.size()) {
				return false;
			}
			Token op = tokens.get(pos + 1);
			return op.type == TokenType.SYMBOL && isAssignmentOperator(op.value);
		}

		private boolean isVariableDeclaration() {
			Token t = peek();
			return t != null && t.type == TokenType.WORD
					&& ("var".equalsIgnoreCase(t.value) || "let".equalsIgnoreCase(t.value));
		}

		private void parseVariableDeclaration() {
			if (!hasNext() || peek().type != TokenType.WORD) {
				error("Expected variable name after var/let");
				recover();
				return;
			}
			Token nameToken = next();
			String name = nameToken.value;
			if (!isVariableName(name)) {
				error("Invalid variable name '" + name + "'");
				recover();
				return;
			}
			Object value = "";
			if (match("=")) {
				value = parseExpression();
			} else if (!peekSymbol(";")) {
				error("Expected '=' or ';' after variable name '" + name + "'");
			}
			expect(";");
			if (execute) {
				if (value != null) {
					variables.put(variableKey(name), value);
				}
			} else {
				variables.put(variableKey(name), value);
			}
		}

		private void parseVariableAssignment() {
			Token nameToken = next();
			String name = nameToken.value;
			String op = next().value;
			if (!isVariableName(name)) {
				error("Invalid variable name '" + name + "'");
				recover();
				return;
			}
			Object right = parseExpression();
			expect(";");
			if ("=".equals(op)) {
				if (execute) {
					if (right != null) {
						variables.put(variableKey(name), right);
					}
				} else {
					variables.put(variableKey(name), right);
				}
				return;
			}
			Object left = readVariable(name);
			Object result = applyCompound(op, left, right);
			if (result != null) {
				variables.put(variableKey(name), result);
			}
		}

		private Object applyCompound(String op, Object left, Object right) {
			switch (op) {
			case "+=": return add(left, right);
			case "-=": return arithmetic(left, right, "-");
			case "*=": return arithmetic(left, right, "*");
			case "/=": return arithmetic(left, right, "/");
			default: return null;
			}
		}

		private Object readVariable(String name) {
			String key = variableKey(name);
			if (!variables.containsKey(key)) {
				error("unknown variable '" + name + "'");
				return null;
			}
			return variables.get(key);
		}

		private void parseDataStatement() {
			DataRef ref = parseDataReference();
			if (ref == null) {
				recover();
				return;
			}
			if (!match("=")) {
				error("Expected '=' after '" + ref.name + "'");
				recover();
				return;
			}
			Object value = parseExpression();
			expect(";");
			if (ref.source == SOURCE_VAR) {
				if (execute) {
					if (value != null) {
						writeData(ref, value, variables);
					}
				} else {
					variables.put(variableKey(ref.name), value);
				}
			} else if (execute && value != null) {
				writeData(ref, value, variables);
			}
		}

		private boolean isComponentReference() {
			return peek().type == TokenType.WORD
					&& pos + 1 < tokens.size()
					&& tokens.get(pos + 1).type == TokenType.SYMBOL
					&& ".".equals(tokens.get(pos + 1).value);
		}

		private void parseIf() {
			if (!match("(")) {
				error("Expected '(' after if");
				recover();
				return;
			}
			Object condition = parseExpression();
			expect(")");
			boolean branch = truthy(condition);
			// In validate mode parse all branches so that syntax and property
			// names are checked everywhere, without modifying any component.
			parseBlock(execute ? branch : true);
			if (peek() != null && peek().type == TokenType.WORD
					&& "else".equalsIgnoreCase(peek().value)) {
				pos++;
				if (peek() != null && peek().type == TokenType.WORD
						&& "if".equalsIgnoreCase(peek().value)) {
					pos++;
					parseIf();
				} else {
					parseBlock(execute ? !branch : true);
				}
			}
		}

		private void parseBlock(boolean run) {
			if (!match("{")) {
				error("Expected '{' after if condition");
				return;
			}
			if (run) {
				parseStatements(true);
				expect("}");
			} else {
				skipBlock();
			}
		}

		private void skipBlock() {
			int depth = 1;
			while (hasNext() && depth > 0) {
				Token t = next();
				if (t.type == TokenType.SYMBOL) {
					if ("{".equals(t.value)) {
						depth++;
					} else if ("}".equals(t.value)) {
						depth--;
					}
				}
			}
			if (depth > 0) {
				error("Unclosed '{' block");
			}
		}

		private void parseStatement() {
			String componentName = next().value;
			expect(".");
			Token operation = next();
			if (operation.type != TokenType.WORD) {
				error("Expected property or method name after '" + componentName + ".'");
				recover();
				return;
			}
			Object value = null;
			boolean validSyntax = false;
			boolean getterCall = false;
			if (match("(")) {
				if (match(")")) {
					getterCall = true;
					validSyntax = isGetterCall(componentName, operation.value);
					if (!validSyntax) {
						error("Expected value for '" + componentName + "." + operation.value + "(...)'");
					}
				} else {
					value = parseExpression();
					expect(")");
					validSyntax = true;
				}
			} else if (match("=")) {
				validSyntax = true;
				value = parseExpression();
			} else {
				error("Expected '(' or '=' after '" + operation.value + "'");
			}
			expect(";");
			if (validSyntax && execute && value != null) {
				apply(componentName, operation.value, value);
			} else if (validSyntax && !execute && !getterCall) {
				validateTarget(componentName, operation.value);
			}
		}

		private Object parseExpression() {
			return parseOr();
		}

		private Object parseOr() {
			Object left = parseAnd();
			while (peekSymbol("||")) {
				pos++;
				Object right = parseAnd();
				left = Boolean.valueOf(truthy(left) || truthy(right));
			}
			return left;
		}

		private Object parseAnd() {
			Object left = parseEquality();
			while (peekSymbol("&&")) {
				pos++;
				Object right = parseEquality();
				left = Boolean.valueOf(truthy(left) && truthy(right));
			}
			return left;
		}

		private Object parseEquality() {
			Object left = parseComparison();
			while (peekSymbol("==") || peekSymbol("!=")) {
				String op = next().value;
				Object right = parseComparison();
				boolean equal = eq(left, right);
				left = Boolean.valueOf("==".equals(op) ? equal : !equal);
			}
			return left;
		}

		private Object parseComparison() {
			Object left = parseAdditive();
			while (peekSymbol("<") || peekSymbol("<=") || peekSymbol(">") || peekSymbol(">=")) {
				String op = next().value;
				Object right = parseAdditive();
				Integer cmp = compare(left, right);
				if (cmp == null) {
					left = Boolean.FALSE;
				} else {
					left = Boolean.valueOf(compareResult(cmp.intValue(), op));
				}
			}
			return left;
		}

		private Object parseAdditive() {
			Object left = parseMultiplicative();
			while (peekSymbol("+") || peekSymbol("-")) {
				String op = next().value;
				Object right = parseMultiplicative();
				Object result = "+".equals(op) ? add(left, right) : arithmetic(left, right, op);
				if (result != null) {
					left = result;
				}
			}
			return left;
		}

		private Object parseMultiplicative() {
			Object left = parseUnary();
			while (peekSymbol("*") || peekSymbol("/")) {
				String op = next().value;
				Object right = parseUnary();
				Object result = arithmetic(left, right, op);
				if (result != null) {
					left = result;
				}
			}
			return left;
		}

		private Object parseUnary() {
			if (match("!")) {
				return Boolean.valueOf(!truthy(parseUnary()));
			}
			if (match("-")) {
				Double n = toNumber(parseUnary());
				if (n == null) {
					error("Expected number after '-'");
					return null;
				}
				return Double.valueOf(-n.doubleValue());
			}
			if (match("+")) {
				return parseUnary();
			}
			return parsePrimary();
		}

		private Object parsePrimary() {
			if (!hasNext()) {
				error("Expected value");
				return null;
			}
			if (match("(")) {
				Object value = parseExpression();
				expect(")");
				return value;
			}
			Token t = next();
			if (t.type == TokenType.STRING) {
				return t.value;
			}
			if (t.type == TokenType.NUMBER) {
				return Double.valueOf(t.value);
			}
			if (t.type == TokenType.SYMBOL && ":".equals(t.value)
					&& hasNext() && peek().type == TokenType.WORD) {
				return readData(parseDataReference(t), variables, !execute);
			}
			if (t.type == TokenType.WORD) {
				if ("true".equalsIgnoreCase(t.value)) {
					return Boolean.TRUE;
				}
				if ("false".equalsIgnoreCase(t.value)) {
					return Boolean.FALSE;
				}
				if (isDataNamespace(t.value) && hasNext()
						&& peek().type == TokenType.SYMBOL && ".".equals(peek().value)) {
					return readData(parseDataReference(t), variables, !execute);
				}
				if (pos + 1 < tokens.size()
						&& tokens.get(pos).type == TokenType.SYMBOL
						&& ".".equals(tokens.get(pos).value)) {
					pos++; // '.'
					Token property = next();
					if (property.type != TokenType.WORD) {
						error("Expected property name after '" + t.value + ".'");
						return null;
					}
					if (match("(")) {
						expect(")");
					}
					Object value = readProperty(t.value, property.value);
					while (peekSymbol(".")) {
						pos++; // '.'
						Token method = next();
						if (method.type != TokenType.WORD) {
							error("Expected function name after '.'");
							return null;
						}
						List<Object> args = parseArguments();
						args.add(0, value);
						value = callBuiltin(method.value, args);
					}
					return value;
				}
				if (isBuiltinFunction(t.value) && hasNext() && peekSymbol("(")) {
					String fn = t.value.toLowerCase(Locale.ROOT);
					if ("iif".equals(fn) || "if".equals(fn)) {
						return parseIif();
					}
					return callBuiltin(t.value, parseArguments());
				}
				String variableName = variableKey(t.value);
				if (variables.containsKey(variableName)) {
					return variables.get(variableName);
				}
				Color named = namedColor(t.value);
				if (named != null) {
					return named;
				}
				error("Unexpected token '" + t.value + "' in expression");
				return null;
			}
			error("Expected value, got '" + t.value + "'");
			return null;
		}

		private List<Object> parseArguments() {
			expect("(");
			List<Object> args = new ArrayList<Object>();
			if (!peekSymbol(")")) {
				args.add(parseExpression());
				while (match(",")) {
					args.add(parseExpression());
				}
			}
			expect(")");
			return args;
		}

		private Object parseIif() {
			expect("(");
			Object condition = parseExpression();
			expect(",");
			Object whenTrue = parseExpression();
			expect(",");
			Object whenFalse = parseExpression();
			expect(")");
			boolean cond = truthy(condition);
			if (!execute) {
				// In validate mode keep both branches evaluated (above) so errors are reported.
				return cond ? whenTrue : whenFalse;
			}
			return cond ? whenTrue : whenFalse;
		}

		private boolean isBuiltinFunction(String name) {
			String n = name.toLowerCase(Locale.ROOT);
			return "contains".equals(n) || "containsignorecase".equals(n)
					|| "iif".equals(n) || "if".equals(n)
					|| "coalesce".equals(n) || "nvl".equals(n)
					|| "isempty".equals(n) || "isblank".equals(n) || "isnumber".equals(n)
					|| "len".equals(n) || "length".equals(n)
					|| "trim".equals(n) || "upper".equals(n) || "lower".equals(n)
					|| "substring".equals(n) || "substr".equals(n)
					|| "replace".equals(n) || "startswith".equals(n) || "endswith".equals(n)
					|| "indexof".equals(n)
					|| "round".equals(n) || "floor".equals(n) || "ceil".equals(n) || "ceiling".equals(n)
					|| "abs".equals(n) || "min".equals(n) || "max".equals(n)
					|| "tonumber".equals(n) || "toint".equals(n) || "tostring".equals(n)
					|| "formatnumber".equals(n) || "formatdate".equals(n)
					|| "now".equals(n) || "today".equals(n);
		}

		private Object callBuiltin(String name, List<Object> args) {
			String n = name.toLowerCase(Locale.ROOT);
			switch (n) {
			case "iif":
			case "if":
				if (!requireArgCount(name, args, 3)) return null;
				return truthy(args.get(0)) ? args.get(1) : args.get(2);
			case "contains":
				if (!requireArgCount(name, args, 2)) return Boolean.FALSE;
				return Boolean.valueOf(asText(args.get(0)).contains(asText(args.get(1))));
			case "containsignorecase":
				if (!requireArgCount(name, args, 2)) return Boolean.FALSE;
				return Boolean.valueOf(asText(args.get(0)).toLowerCase(Locale.ROOT)
						.contains(asText(args.get(1)).toLowerCase(Locale.ROOT)));
			case "coalesce":
				return coalesce(args);
			case "nvl":
				if (!requireArgCount(name, args, 2)) return null;
				return isEmptyValue(args.get(0)) ? args.get(1) : args.get(0);
			case "isempty":
				if (!requireArgCount(name, args, 1)) return Boolean.FALSE;
				return Boolean.valueOf(isEmptyValue(args.get(0)));
			case "isblank":
				if (!requireArgCount(name, args, 1)) return Boolean.FALSE;
				return Boolean.valueOf(asText(args.get(0)).trim().isEmpty());
			case "isnumber":
				if (!requireArgCount(name, args, 1)) return Boolean.FALSE;
				return Boolean.valueOf(toNumber(args.get(0)) != null);
			case "len":
			case "length":
				if (!requireArgCount(name, args, 1)) return Double.valueOf(0);
				return Double.valueOf(asText(args.get(0)).length());
			case "trim":
				if (!requireArgCount(name, args, 1)) return "";
				return asText(args.get(0)).trim();
			case "upper":
				if (!requireArgCount(name, args, 1)) return "";
				return asText(args.get(0)).toUpperCase(Locale.ROOT);
			case "lower":
				if (!requireArgCount(name, args, 1)) return "";
				return asText(args.get(0)).toLowerCase(Locale.ROOT);
			case "substring":
			case "substr":
				return substring(args);
			case "replace":
				if (!requireArgCount(name, args, 3)) return "";
				return asText(args.get(0)).replace(asText(args.get(1)), asText(args.get(2)));
			case "startswith":
				if (!requireArgCount(name, args, 2)) return Boolean.FALSE;
				return Boolean.valueOf(asText(args.get(0)).startsWith(asText(args.get(1))));
			case "endswith":
				if (!requireArgCount(name, args, 2)) return Boolean.FALSE;
				return Boolean.valueOf(asText(args.get(0)).endsWith(asText(args.get(1))));
			case "indexof":
				if (!requireArgCount(name, args, 2)) return Double.valueOf(-1);
				return Double.valueOf(asText(args.get(0)).indexOf(asText(args.get(1))));
			case "round":
				return roundNumber(args);
			case "floor":
				return unaryMath(name, args, Math::floor);
			case "ceil":
			case "ceiling":
				return unaryMath(name, args, Math::ceil);
			case "abs":
				return unaryMath(name, args, Math::abs);
			case "min":
				return minMax(name, args, true);
			case "max":
				return minMax(name, args, false);
			case "tonumber":
				return toNumberFunc(args);
			case "toint":
				return toIntFunc(args);
			case "tostring":
				if (!requireArgCount(name, args, 1)) return "";
				return asText(args.get(0));
			case "formatnumber":
				return formatNumber(args);
			case "formatdate":
				return formatDate(args);
			case "now":
				if (!requireArgCount(name, args, 0)) return "";
				return new java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.ROOT).format(new java.util.Date());
			case "today":
				if (!requireArgCount(name, args, 0)) return "";
				return new java.text.SimpleDateFormat("yyyy-MM-dd", Locale.ROOT).format(new java.util.Date());
			default:
				error("Unknown function '" + name + "'");
				return null;
			}
		}

		private DataRef parseDataReference() {
			return parseDataReference(hasNext() ? next() : null);
		}

		private DataRef parseDataReference(Token first) {
			if (first == null) {
				error("Expected field or parameter name");
				return null;
			}
			if (first.type == TokenType.SYMBOL && ":".equals(first.value)) {
				if (!hasNext() || peek().type != TokenType.WORD) {
					error("Expected field or parameter name after ':'");
					return null;
				}
				return new DataRef(SOURCE_ANY, next().value);
			}
			String ns = first.value.toLowerCase(Locale.ROOT);
			expect(".");
			int source;
			if ("dataservice".equals(ns)) {
				if (!hasNext() || peek().type != TokenType.WORD) {
					error("Expected 'FieldList' or 'Parameters' after 'DataService.'");
					return null;
				}
				String list = next().value.toLowerCase(Locale.ROOT);
				if ("fieldlist".equals(list)) {
					source = SOURCE_FIELD;
				} else if ("parameters".equals(list)) {
					source = SOURCE_PARAM;
				} else {
					error("Expected 'FieldList' or 'Parameters' after 'DataService.', got '" + list + "'");
					return null;
				}
				expect(".");
			} else if ("field".equals(ns) || "fields".equals(ns) || "fieldlist".equals(ns)) {
				source = SOURCE_FIELD;
			} else if (isVariableNamespace(ns)) {
				source = SOURCE_VAR;
			} else {
				source = SOURCE_PARAM;
			}
			if (!hasNext() || peek().type != TokenType.WORD) {
				error("Expected field or parameter name");
				return null;
			}
			return new DataRef(source, next().value);
		}

		private void recover() {
			while (hasNext()) {
				Token t = next();
				if (t.type == TokenType.SYMBOL
						&& (";".equals(t.value) || "}".equals(t.value))) {
					return;
				}
			}
		}
	}

	private static boolean isDataNamespace(String word) {
		String ns = word.toLowerCase(Locale.ROOT);
		return "field".equals(ns) || "fields".equals(ns) || "fieldlist".equals(ns)
				|| "param".equals(ns) || "params".equals(ns) || "parameters".equals(ns)
				|| "dataservice".equals(ns) || isVariableNamespace(ns);
	}

	private static boolean isVariableNamespace(String ns) {
		return "var".equals(ns) || "vars".equals(ns)
				|| "variable".equals(ns) || "variables".equals(ns);
	}

	private static boolean isAssignmentOperator(String symbol) {
		return "=".equals(symbol) || "+=".equals(symbol) || "-=".equals(symbol)
				|| "*=".equals(symbol) || "/=".equals(symbol);
	}

	private static boolean isVariableName(String name) {
		if (name == null || name.isEmpty()) {
			return false;
		}
		String lower = name.toLowerCase(Locale.ROOT);
		return !"true".equals(lower) && !"false".equals(lower)
				&& !"null".equals(lower) && !"if".equals(lower)
				&& !"else".equals(lower) && !"var".equals(lower)
				&& !"let".equals(lower);
	}

	private static String variableKey(String name) {
		return name.toLowerCase(Locale.ROOT);
	}

	private static Object readData(DataRef ref, Map<String, Object> variables, boolean validate) {
		if (ref == null) {
			return null;
		}
		if (ref.source == SOURCE_VAR) {
			String key = variableKey(ref.name);
			if (!variables.containsKey(key)) {
				error("unknown variable '" + ref.name + "'");
				return null;
			}
			return variables.get(key);
		}
		DBField field = findField(ref);
		if (field == null) {
			// Database columns and externally supplied parameters may not be loaded
			// yet while validating code in the editor, so accept them as placeholders.
			if (validate) {
				return "1";
			}
			error("unknown " + sourceName(ref.source) + " '" + ref.name + "'");
			return null;
		}
		return field.Value == null ? "" : field.Value;
	}

	private static void writeData(DataRef ref, Object value, Map<String, Object> variables) {
		if (ref.source == SOURCE_VAR) {
			variables.put(variableKey(ref.name), value);
			return;
		}
		String text = valueToText(value);
		if (text == null) {
			return;
		}
		if (ref.source == SOURCE_PARAM) {
			DataService.setParameter(ref.name, text);
		} else if (ref.source == SOURCE_FIELD) {
			setFieldValue(DataService.FieldList, ref.name, text);
		} else {
			DBField field = findField(ref);
			if (field != null) {
				field.Value = text;
				field.RawValue = null;
			} else {
				DataService.setParameter(ref.name, text);
			}
		}
	}

	private static DBField findField(DataRef ref) {
		if (ref.source == SOURCE_FIELD || ref.source == SOURCE_ANY) {
			DBField field = findByName(DataService.FieldList, ref.name);
			if (field != null || ref.source == SOURCE_FIELD) {
				return field;
			}
		}
		if (ref.source == SOURCE_PARAM || ref.source == SOURCE_ANY) {
			return findByName(DataService.Parameters, ref.name);
		}
		return null;
	}

	private static DBField findByName(List<DBField> list, String name) {
		for (DBField f : list) {
			if (f.Name != null && f.Name.equalsIgnoreCase(name)) {
				return f;
			}
		}
		return null;
	}

	private static void setFieldValue(List<DBField> list, String name, String value) {
		DBField field = findByName(list, name);
		if (field == null) {
			field = new DBField();
			field.Name = name;
			field.Type = isIntegerText(value) ? "java.lang.Long" : "java.lang.String";
			list.add(field);
		}
		field.Value = value;
		field.RawValue = null;
	}

	private static boolean isIntegerText(String value) {
		if (value == null || value.isEmpty()) {
			return false;
		}
		try {
			return Long.toString(Long.parseLong(value)).equals(value);
		} catch (NumberFormatException e) {
			return false;
		}
	}

	private static String sourceName(int source) {
		switch (source) {
		case SOURCE_FIELD: return "field in DataService.FieldList";
		case SOURCE_PARAM: return "parameter in DataService.Parameters";
		case SOURCE_VAR: return "variable";
		default: return "field or parameter";
		}
	}

	private static String valueToText(Object value) {
		if (value instanceof Color) {
			return colorToString((Color) value);
		}
		if (value instanceof Number) {
			double d = ((Number) value).doubleValue();
			if (!Double.isNaN(d) && !Double.isInfinite(d) && d == Math.rint(d)
					&& d >= Long.MIN_VALUE && d <= Long.MAX_VALUE) {
				return Long.toString((long) d);
			}
		}
		return String.valueOf(value);
	}

	private static void apply(String targetName, String operation, Object value) {
		ComponentsInterface c = getComponent(targetName);
		if (c != null) {
			Property prop = findProperty(c, operation);
			if (prop != null) {
				prop.set(c, value);
			}
			return;
		}
		Band b = getBand(targetName);
		if (b != null) {
			applyBandProperty(b, operation, value);
			return;
		}
		error("unknown component or band '" + targetName + "'");
	}

	private static boolean isGetterCall(String targetName, String operation) {
		ComponentsInterface c = getComponent(targetName);
		if (c != null) {
			Property prop = findProperty(c, operation);
			return prop != null && prop.getter != null;
		}
		Band b = getBand(targetName);
		if (b != null) {
			return isBandGetterCall(b, operation);
		}
		error("unknown component or band '" + targetName + "'");
		return false;
	}

	private static void validateTarget(String targetName, String operation) {
		ComponentsInterface c = getComponent(targetName);
		if (c != null) {
			findProperty(c, operation);
			return;
		}
		Band b = getBand(targetName);
		if (b != null) {
			validateBandProperty(b, operation);
			return;
		}
		error("unknown component or band '" + targetName + "'");
	}

	private static Object readProperty(String targetName, String operation) {
		ComponentsInterface c = getComponent(targetName);
		if (c != null) {
			Property prop = findProperty(c, operation);
			return prop == null ? null : prop.get(c);
		}
		Band b = getBand(targetName);
		if (b != null) {
			return readBandProperty(b, operation);
		}
		error("unknown component or band '" + targetName + "'");
		return null;
	}

	private static ComponentsInterface getComponent(String name) {
		for (ComponentsInterface c : Globals.componentList) {
			if (name.equals(c.getName())) {
				return c;
			}
		}
		return null;
	}

	private static Band getBand(String name) {
		for (Band b : Globals.bandList) {
			if (name.equals(b.getName())) {
				return b;
			}
		}
		return null;
	}

	private static void applyBandProperty(Band b, String operation, Object value) {
		String key = normalizeBandPropertyKey(operation);
		if ("hidden".equals(key)) {
			final boolean previous = b.isHidden();
			recordRestore(new Runnable() {
				@Override
				public void run() {
					b.setHidden(previous);
				}
			});
			b.setHidden(toBooleanValue(value, operation));
			return;
		}
		error("unknown or read-only band property '" + operation + "' on '" + b.getName() + "'; available: hidden");
	}

	private static boolean isBandGetterCall(Band b, String operation) {
		String key = normalizeBandPropertyKey(operation);
		if ("hidden".equals(key)) {
			return true;
		}
		error("unknown band property '" + operation + "' on '" + b.getName() + "'; available: hidden");
		return false;
	}

	private static void validateBandProperty(Band b, String operation) {
		String key = normalizeBandPropertyKey(operation);
		if ("hidden".equals(key)) {
			return;
		}
		error("unknown band property '" + operation + "' on '" + b.getName() + "'; available: hidden");
	}

	private static Object readBandProperty(Band b, String operation) {
		String key = normalizeBandPropertyKey(operation);
		if ("hidden".equals(key)) {
			return Boolean.valueOf(b.isHidden());
		}
		error("unknown band property '" + operation + "' on '" + b.getName() + "'; available: hidden");
		return null;
	}

	private static String normalizeBandPropertyKey(String operation) {
		String key = propertyKey(operation);
		if (key.startsWith("get") || key.startsWith("set")) {
			key = key.substring(3);
		} else if (key.startsWith("is")) {
			key = key.substring(2);
		}
		return key;
	}

	private static boolean toBooleanValue(Object value, String propertyName) {
		return truthy(value);
	}

	private static boolean truthy(Object value) {
		if (value == null) {
			return false;
		}
		if (value instanceof Boolean) {
			return ((Boolean) value).booleanValue();
		}
		Double n = toNumber(value);
		if (n != null) {
			return n.doubleValue() != 0;
		}
		String text = asText(value);
		return !text.isEmpty() && !"false".equalsIgnoreCase(text);
	}

	private static Double toNumber(Object value) {
		if (value instanceof Number) {
			return Double.valueOf(((Number) value).doubleValue());
		}
		if (value instanceof Boolean) {
			return Double.valueOf(((Boolean) value).booleanValue() ? 1 : 0);
		}
		if (value instanceof String) {
			try {
				return Double.valueOf(((String) value).trim());
			} catch (NumberFormatException e) {
				return null;
			}
		}
		return null;
	}

	private static boolean eq(Object a, Object b) {
		if (a == null || b == null) {
			return a == b;
		}
		Double na = toNumber(a);
		Double nb = toNumber(b);
		if (na != null && nb != null) {
			return na.doubleValue() == nb.doubleValue();
		}
		if (a instanceof Color || b instanceof Color) {
			Color ca = a instanceof Color ? (Color) a : parseColor(String.valueOf(a));
			Color cb = b instanceof Color ? (Color) b : parseColor(String.valueOf(b));
			if (ca != null && cb != null) {
				return ca.getRGB() == cb.getRGB();
			}
		}
		return asText(a).equals(asText(b));
	}

	private static Integer compare(Object a, Object b) {
		Double na = toNumber(a);
		Double nb = toNumber(b);
		if (na != null && nb != null) {
			return Double.compare(na.doubleValue(), nb.doubleValue());
		}
		if (a instanceof String && b instanceof String) {
			return ((String) a).compareTo((String) b);
		}
		error("cannot compare '" + asText(a) + "' and '" + asText(b) + "'");
		return null;
	}

	private static boolean compareResult(int cmp, String op) {
		switch (op) {
		case "<": return cmp < 0;
		case "<=": return cmp <= 0;
		case ">": return cmp > 0;
		case ">=": return cmp >= 0;
		default: return false;
		}
	}

	private static Object add(Object a, Object b) {
		if (a instanceof String || b instanceof String) {
			return asText(a) + asText(b);
		}
		return arithmetic(a, b, "+");
	}

	private static Object arithmetic(Object a, Object b, String op) {
		Double na = toNumber(a);
		Double nb = toNumber(b);
		if (na == null || nb == null) {
			error("expected numbers for '" + op + "', got '" + asText(a) + "' and '" + asText(b) + "'");
			return null;
		}
		double x = na.doubleValue();
		double y = nb.doubleValue();
		switch (op) {
		case "+": return Double.valueOf(x + y);
		case "-": return Double.valueOf(x - y);
		case "*": return Double.valueOf(x * y);
		case "/":
			if (y == 0) {
				error("division by zero");
				return null;
			}
			return Double.valueOf(x / y);
		default: return null;
		}
	}

	private static boolean requireArgCount(String name, List<Object> args, int expected) {
		if (args.size() != expected) {
			error(name + " expects " + expected + " argument" + (expected == 1 ? "" : "s") + ", got " + args.size());
			return false;
		}
		return true;
	}

	private static boolean requireArgRange(String name, List<Object> args, int min, int max) {
		if (args.size() < min || args.size() > max) {
			error(name + " expects " + min + ".." + max + " arguments, got " + args.size());
			return false;
		}
		return true;
	}

	private static boolean isEmptyValue(Object value) {
		return value == null || asText(value).trim().isEmpty();
	}

	private static Object coalesce(List<Object> args) {
		if (args.isEmpty()) {
			error("Coalesce expects at least 1 argument");
			return null;
		}
		for (Object arg : args) {
			if (!isEmptyValue(arg)) {
				return arg;
			}
		}
		return args.get(args.size() - 1);
	}

	private static Object substring(List<Object> args) {
		if (!requireArgRange("Substring", args, 2, 3)) {
			return "";
		}
		String text = asText(args.get(0));
		Double startNum = toNumber(args.get(1));
		if (startNum == null) {
			error("Substring expects numeric start index");
			return "";
		}
		int start = Math.max(0, startNum.intValue());
		if (start >= text.length()) {
			return "";
		}
		int end = text.length();
		if (args.size() == 3) {
			Double lenNum = toNumber(args.get(2));
			if (lenNum == null) {
				error("Substring expects numeric length");
				return "";
			}
			end = Math.min(text.length(), start + Math.max(0, lenNum.intValue()));
		}
		return text.substring(start, end);
	}

	private static Object roundNumber(List<Object> args) {
		if (!requireArgRange("Round", args, 1, 2)) {
			return null;
		}
		Double n = toNumber(args.get(0));
		if (n == null) {
			error("Round expects a numeric value");
			return null;
		}
		int decimals = 0;
		if (args.size() == 2) {
			Double d = toNumber(args.get(1));
			if (d == null) {
				error("Round expects numeric decimals");
				return null;
			}
			decimals = Math.max(0, d.intValue());
		}
		java.math.BigDecimal bd = java.math.BigDecimal.valueOf(n.doubleValue())
				.setScale(decimals, java.math.RoundingMode.HALF_UP);
		return Double.valueOf(bd.doubleValue());
	}

	private interface DoubleUnary {
		double apply(double v);
	}

	private static Object unaryMath(String name, List<Object> args, DoubleUnary op) {
		if (!requireArgCount(name, args, 1)) {
			return null;
		}
		Double n = toNumber(args.get(0));
		if (n == null) {
			error(name + " expects a numeric value");
			return null;
		}
		return Double.valueOf(op.apply(n.doubleValue()));
	}

	private static Object minMax(String name, List<Object> args, boolean min) {
		if (args.isEmpty()) {
			error(name + " expects at least 1 argument");
			return null;
		}
		Double best = null;
		for (Object arg : args) {
			Double n = toNumber(arg);
			if (n == null) {
				error(name + " expects numeric arguments");
				return null;
			}
			if (best == null || (min ? n.doubleValue() < best.doubleValue() : n.doubleValue() > best.doubleValue())) {
				best = n;
			}
		}
		return best;
	}

	private static Object toNumberFunc(List<Object> args) {
		if (!requireArgRange("ToNumber", args, 1, 2)) {
			return null;
		}
		Double n = toNumber(args.get(0));
		if (n != null) {
			return n;
		}
		if (args.size() == 2) {
			return args.get(1);
		}
		error("ToNumber cannot convert '" + asText(args.get(0)) + "'");
		return null;
	}

	private static Object toIntFunc(List<Object> args) {
		if (!requireArgRange("ToInt", args, 1, 2)) {
			return null;
		}
		Double n = toNumber(args.get(0));
		if (n != null) {
			return Double.valueOf((double) n.longValue());
		}
		if (args.size() == 2) {
			Double def = toNumber(args.get(1));
			return def == null ? args.get(1) : Double.valueOf((double) def.longValue());
		}
		error("ToInt cannot convert '" + asText(args.get(0)) + "'");
		return null;
	}

	private static Object formatNumber(List<Object> args) {
		if (!requireArgRange("FormatNumber", args, 1, 2)) {
			return "";
		}
		Double n = toNumber(args.get(0));
		if (n == null) {
			error("FormatNumber expects a numeric value");
			return asText(args.get(0));
		}
		String pattern = args.size() == 2 ? asText(args.get(1)) : "0.##";
		try {
			java.text.DecimalFormatSymbols symbols = java.text.DecimalFormatSymbols.getInstance(reportLocale());
			java.text.DecimalFormat df = new java.text.DecimalFormat(pattern, symbols);
			return df.format(n.doubleValue());
		} catch (IllegalArgumentException e) {
			error("FormatNumber invalid pattern '" + pattern + "'");
			return String.valueOf(n.doubleValue());
		}
	}

	private static Object formatDate(List<Object> args) {
		if (!requireArgRange("FormatDate", args, 2, 3)) {
			return "";
		}
		String value = asText(args.get(0));
		String inputPattern = asText(args.get(1));
		String outputPattern = args.size() == 3 ? asText(args.get(2)) : inputPattern;
		try {
			java.text.SimpleDateFormat in = new java.text.SimpleDateFormat(inputPattern, Locale.ROOT);
			in.setLenient(false);
			java.util.Date date = in.parse(value.trim());
			java.text.SimpleDateFormat out = new java.text.SimpleDateFormat(outputPattern, reportLocale());
			return out.format(date);
		} catch (Exception e) {
			error("FormatDate cannot parse '" + value + "' with '" + inputPattern + "'");
			return value;
		}
	}

	private static Locale reportLocale() {
		if (Globals.lang != null && Globals.lang.getLanguage() != null && !Globals.lang.getLanguage().isEmpty()) {
			return Globals.lang;
		}
		return Locale.ROOT;
	}

	private static String asText(Object value) {
		if (value instanceof Color) {
			return colorToString((Color) value);
		}
		if (value == null) {
			return "";
		}
		return String.valueOf(value);
	}

	private static Object convert(Object value, Class<?> type, String propertyName) {
		if (type == Color.class) {
			return toColor(value, propertyName);
		}
		if (type == String.class) {
			return asText(value);
		}
		if (type == boolean.class || type == Boolean.class) {
			return Boolean.valueOf(truthy(value));
		}
		Double n = toNumber(value);
		if (n == null) {
			error("expected number for '" + propertyName + "', got '" + value + "'");
			return null;
		}
		if (type == int.class || type == Integer.class) {
			return Integer.valueOf(n.intValue());
		}
		if (type == long.class || type == Long.class) {
			return Long.valueOf(n.longValue());
		}
		if (type == float.class || type == Float.class) {
			return Float.valueOf(n.floatValue());
		}
		if (type == double.class || type == Double.class) {
			return n;
		}
		return null;
	}

	private static Color toColor(Object value, String propertyName) {
		if (value instanceof Color) {
			return (Color) value;
		}
		Color color = parseColor(String.valueOf(value));
		if (color == null) {
			error("invalid color '" + value + "' for '" + propertyName
					+ "' (use #RRGGBB, #RRGGBBAA, R,G,B[,A] or a color name)");
		}
		return color;
	}

	private static Color parseColor(String text) {
		if (text == null) {
			return null;
		}
		String s = text.trim();
		Color named = namedColor(s);
		if (named != null) {
			return named;
		}
		if (s.startsWith("#")) {
			s = s.substring(1);
		}
		if (s.matches("[0-9a-fA-F]{6}|[0-9a-fA-F]{8}")) {
			int rgb = (int) Long.parseLong(s, 16);
			return s.length() == 8 ? new Color(rgb, true) : new Color(rgb);
		}
		if (s.matches("\\d{1,3},\\s*\\d{1,3},\\s*\\d{1,3}(\\s*,\\s*\\d{1,3})?")) {
			String[] parts = s.split(",");
			int r = Integer.parseInt(parts[0].trim());
			int g = Integer.parseInt(parts[1].trim());
			int b = Integer.parseInt(parts[2].trim());
			int a = parts.length > 3 ? Integer.parseInt(parts[3].trim()) : 255;
			if (r <= 255 && g <= 255 && b <= 255 && a <= 255) {
				return new Color(r, g, b, a);
			}
		}
		return null;
	}

	private static Color namedColor(String text) {
		switch (text.toLowerCase(Locale.ROOT)) {
		case "black": return Color.BLACK;
		case "white": return Color.WHITE;
		case "red": return Color.RED;
		case "green": return Color.GREEN;
		case "blue": return Color.BLUE;
		case "yellow": return Color.YELLOW;
		case "cyan": return Color.CYAN;
		case "magenta": return Color.MAGENTA;
		case "orange": return Color.ORANGE;
		case "pink": return Color.PINK;
		case "gray":
		case "grey": return Color.GRAY;
		case "lightgray":
		case "lightgrey": return Color.LIGHT_GRAY;
		case "darkgray":
		case "darkgrey": return Color.DARK_GRAY;
		default: return null;
		}
	}

	private static String colorToString(Color c) {
		if (c.getAlpha() == 255) {
			return String.format(Locale.ROOT, "#%02X%02X%02X",
					Integer.valueOf(c.getRed()), Integer.valueOf(c.getGreen()), Integer.valueOf(c.getBlue()));
		}
		return String.format(Locale.ROOT, "#%02X%02X%02X%02X",
				Integer.valueOf(c.getRed()), Integer.valueOf(c.getGreen()),
				Integer.valueOf(c.getBlue()), Integer.valueOf(c.getAlpha()));
	}

	private static List<Token> tokenize(String code) {
		List<Token> tokens = new ArrayList<Token>();
		int i = 0;
		while (i < code.length()) {
			char c = code.charAt(i);
			if (Character.isWhitespace(c)) {
				i++;
				continue;
			}
			if (c == '/' && i + 1 < code.length() && code.charAt(i + 1) == '/') {
				i += 2;
				while (i < code.length() && code.charAt(i) != '\n' && code.charAt(i) != '\r') {
					i++;
				}
				continue;
			}
			if (c == '"' || c == '\'') {
				char quote = c;
				StringBuilder sb = new StringBuilder();
				i++;
				boolean closed = false;
				while (i < code.length()) {
					char s = code.charAt(i++);
					if (s == quote) {
						closed = true;
						break;
					}
					if (s == '\\' && i < code.length()) {
						char esc = code.charAt(i++);
						switch (esc) {
						case 'n': sb.append('\n'); break;
						case 'r': sb.append('\r'); break;
						case 't': sb.append('\t'); break;
						case '\\': sb.append('\\'); break;
						case '"': sb.append('"'); break;
						case '\'': sb.append('\''); break;
						default: sb.append('\\').append(esc); break;
						}
					} else {
						sb.append(s);
					}
				}
				if (!closed) {
					error("unterminated string literal");
				}
				tokens.add(new Token(TokenType.STRING, sb.toString()));
				continue;
			}
			if (c == '#') {
				int start = i++;
				while (i < code.length() && wordAllowedChar(code.charAt(i))) {
					i++;
				}
				tokens.add(new Token(TokenType.STRING, code.substring(start, i)));
				continue;
			}
			if (wordStartAllowedChar(c)) {
				int start = i++;
				while (i < code.length() && wordAllowedChar(code.charAt(i))) {
					i++;
				}
				tokens.add(new Token(TokenType.WORD, code.substring(start, i)));
				continue;
			}
			if (Character.isDigit(c)) {
				int start = i++;
				while (i < code.length() && Character.isDigit(code.charAt(i))) {
					i++;
				}
				if (i + 1 < code.length() && code.charAt(i) == '.'
						&& Character.isDigit(code.charAt(i + 1))) {
					i++;
					while (i < code.length() && Character.isDigit(code.charAt(i))) {
						i++;
					}
				}
				tokens.add(new Token(TokenType.NUMBER, code.substring(start, i)));
				continue;
			}
			String two = i + 1 < code.length() ? code.substring(i, i + 2) : "";
			if ("==".equals(two) || "!=".equals(two) || "<=".equals(two)
					|| ">=".equals(two) || "&&".equals(two) || "||".equals(two)
					|| "+=".equals(two) || "-=".equals(two) || "*=".equals(two)
					|| "/=".equals(two)) {
				tokens.add(new Token(TokenType.SYMBOL, two));
				i += 2;
				continue;
			}
			tokens.add(new Token(TokenType.SYMBOL, String.valueOf(c)));
			i++;
		}
		return tokens;
	}

	private static boolean wordAllowedChar(char c) {
		return ((c >= '0' && c <= '9') || (c >= 'A' && c <= 'Z')
				|| (c >= 'a' && c <= 'z') || c == '_');
	}

	private static boolean wordStartAllowedChar(char c) {
		return ((c >= 'A' && c <= 'Z') || (c >= 'a' && c <= 'z'));
	}
}
