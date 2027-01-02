package projektant;

import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Point;
import java.awt.Toolkit;
import java.awt.datatransfer.Clipboard;
import java.awt.datatransfer.DataFlavor;
import java.awt.datatransfer.StringSelection;
import java.awt.datatransfer.UnsupportedFlavorException;
import java.awt.geom.Rectangle2D;
import java.io.IOException;
import java.io.StringReader;
import java.io.StringWriter;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.security.GeneralSecurityException;
import java.sql.Connection;
import java.sql.Driver;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.Properties;
import java.util.ResourceBundle;

import javax.swing.BorderFactory;
import javax.swing.SwingUtilities;
import javax.swing.border.Border;
import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.parsers.ParserConfigurationException;
import javax.xml.transform.Transformer;
import javax.xml.transform.TransformerException;
import javax.xml.transform.TransformerFactory;
import javax.xml.transform.dom.DOMSource;
import javax.xml.transform.stream.StreamResult;

import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;
import org.xml.sax.InputSource;
import org.xml.sax.SAXException;

import projektant.component.helpers.ComponentsInterface;
import projektant.component.helpers.ZIndexComparator;
import projektant.enums.BandType;
import projektant.enums.Directions;
import projektant.enums.MouseMode;
import projektant.listeners.MouseCheck;
import projektant.services.AppProperties;
import projektant.services.DataService;
import projektant.services.PasswordEncryption;
import projektant.services.UndoService;
import projektant.types.DBField;

public class Globals {
	static final int TEXT_FIELD_HEIGHT = 20;
	static final int SMALL_TEXT_FIELD_WIDTH = 70;
	static final int VERTIVAL_SPACE_BETWEEN_FIELDS = 5;
	/**
	 * Locale with current language
	 */
	public static Locale lang = new Locale.Builder()
		    .setLanguage("en")
		    .setRegion("EN")
		    .build();
	/**
	 * Zoom level
	 */
	public static double zoomLevel = 1;
	public static double previewZoomLevel = 1;
	/**
	 * Snapping of dragged components to other components, band/page edges and grid
	 */
	public static boolean snapEnabled = true;
	/**
	 * Resize/Move step (Ctrl+arrows move, Shift+arrows resize), in the current display unit (UNIT)
	 */
	public static double resizeMoveStep = 1;
	/**
	 * Font applied to newly added components (labels, barcodes)
	 */
	public static String defaultFontName = "Arial";
	public static float defaultFontSize = 12;
	public static boolean defaultFontBold = false;
	public static boolean defaultFontItalic = false;
	/**
	 * Main window pointer
	 */
	public static PMainWindow mainWindow;
	/**
	 * Selection List
	 */
	public static List<ComponentsInterface> selectionList = new ArrayList<ComponentsInterface>();
	/**
	 * Resource to main translation file for .getString function
	 */

	public static String[] pageSizeList = {"Custom", "A0", "A1", "A2", "A3", "A4", "A5", "A6"
			,"B0", "B1", "B2", "B3", "B4", "B5"
			,"C0", "C1", "C2", "C3", "C4", "C5", "C6"
			,"DL", "Buisness Card 85x55", "Buisness Card 90x50"
			,"Letter", "F4"};
	public static int[][] pageSizeParams = {{-1,-1},
			{841,1189}, {594,841}, {420,594}, {297,420}, {210,297}, {148,210}, {105,148},
			{1000,1400}, {680,980}, {480,680}, {340,480}, {240,170}, {85,120},
			{917,1279}, {648,917}, {458,648}, {324,458}, {229,324}, {164,229}, {114,162},
			{210,99},{85,55},{90,50},{216,279},{215,330}};
	public static final int PX_PER_MM = 5;
	/** Page margins in pixels (5 px = 1 mm), measured from each edge of a single page. */
	public static int marginLeft = 0, marginRight = 0, marginTop = 0, marginBottom = 0;
	/**
	 * Decimal separator ('.' or ',') for numbers formatted in this report,
	 * saved in the report file. Zero means "not set yet" and
	 * {@link #getDecimalSeparator()} then falls back to the UI language.
	 */
	public static char decimalSeparator;
	public static ResourceBundle trans = ResourceBundle.getBundle("locale/text", Globals.lang);
	public static Border borderSelected = BorderFactory.createDashedBorder(Color.blue, 5, 5);
	public static Border borderDefault = BorderFactory.createDashedBorder(Color.lightGray, 1, 3);
	public static ExtPanel content, page;
	public static ComponentsInterface componentPointer;
	public static Band bandPointer, headerBand, footerBand, pageHeaderBand, pageFooterBand;
	public static List<ComponentsInterface> componentList = new ArrayList<ComponentsInterface>();
	public static List<Band> bandList = new ArrayList<Band>();
	public static ComponentsInterface activeComponent;
	public static Band activeBand;
	public static Band nextBand;
	public static Directions lastBorderSet = Directions.NONE;
	public static PasswordEncryption passwordEncryption = new PasswordEncryption("GlobalPassword123");
	public static Connection connection;
	private static String lastFailedJdbcUrl;
	public static DataService data = new DataService();

	/** Drops the current DB connection so the next operation uses updated settings. */
	public static void resetDbConnection() {
		if (connection != null) {
			try {
				connection.close();
			} catch (SQLException ignored) {
			}
			connection = null;
		}
		lastFailedJdbcUrl = null;
	}

	public static void ConnectToDB() {
		if(connection == null)
		{
			boolean isLogin = true;
			AppProperties.readProperties();
			/*
		 org.sqlite.JDBC
		 - jdbc:sqlite:biblioteka.db
		 com.mysql.jdbc.Driver
		 - jdbc:mysql://localhost:3306/myDBName
		 oracle.jdbc.driver.OracleDriver
		 - jdbc:oracle:thin:@localhost:1521:xe
		 com.microsoft.sqlserver.jdbc.SQLServerDriver
		 - jdbc:sqlserver://localhost:1433;databaseName=myDBName
		 org.postgresql.Driver
		 - jdbc:postgresql://localhost:5432/myDBName
		 sun.jdbc.odbc.JdbcOdbcDrive
		 - jdbc:odbc:Driver={Driver Name}; DBQ=name
			 */
			List<URL> urls = new ArrayList<>();
			try(DirectoryStream<Path> directoryStream = Files.newDirectoryStream(Paths.get(System.getProperty("user.dir")+"\\drivers"), "*.jar")) {
				for (Path path : directoryStream) {
					urls.add(path.toUri().toURL());
				}
			} catch (IOException e2) {
				System.err.println("No JDBC Driver");
				e2.printStackTrace();
			}
			@SuppressWarnings("rawtypes")
			Class c = null;
			URLClassLoader urlClassLoader = new URLClassLoader(urls.toArray(new URL[urls.size()]));
			String oracleJdbcUrl = AppProperties.properties.getProperty("JDBC.URL");
			if (oracleJdbcUrl == null || oracleJdbcUrl.trim().isEmpty()) {
				System.err.println("No JDBC URL configured");
				return;
			}
			oracleJdbcUrl = oracleJdbcUrl.trim();
			String username = AppProperties.properties.getProperty("USERNAME");
			String attemptKey = oracleJdbcUrl + "\n" + (username == null ? "" : username);
			if (attemptKey.equals(lastFailedJdbcUrl)) {
				return;
			}
			try {
				// Prevent UI freeze when the DB host is unreachable.
				java.sql.DriverManager.setLoginTimeout(10);
				if(oracleJdbcUrl.startsWith("jdbc:sqlite")){
					c =	Class.forName("org.sqlite.JDBC", true, urlClassLoader);
					isLogin = false;
				}else if(oracleJdbcUrl.startsWith("jdbc:mysql")){
					c =	Class.forName("com.mysql.jdbc.Driver", true, urlClassLoader);
				}else if(oracleJdbcUrl.startsWith("jdbc:oracle")){
					c =	Class.forName("oracle.jdbc.driver.OracleDriver", true, urlClassLoader);
					try {
						Class.forName("oracle.i18n.util.LocaleMapper", true, urlClassLoader);
					} catch (ClassNotFoundException e) {
						// language drivers, may work without it
					}
				}else if(oracleJdbcUrl.startsWith("jdbc:sqlserver")){
					c =	Class.forName("com.microsoft.sqlserver.jdbc.SQLServerDriver", true, urlClassLoader);
				}else if(oracleJdbcUrl.startsWith("jdbc:postgresql")){
					c =	Class.forName("org.postgresql.Driver", true, urlClassLoader);
				}else if(oracleJdbcUrl.startsWith("jdbc:odbc")){
					c =	Class.forName("sun.jdbc.odbc.JdbcOdbcDrive", true, urlClassLoader);
				}else {
					throw new ClassNotFoundException();
				}
			} catch (ClassNotFoundException e) {
				System.err.println("No JDBC Driver");
				e.printStackTrace();
			}
			if (c == null) {
				lastFailedJdbcUrl = attemptKey;
				return;
			}
			if(isLogin) {
				String prop = AppProperties.properties.getProperty("PASSWORD");
				if(prop != null && !"".equals(prop)){
					try {
						String password = Globals.passwordEncryption.decrypt(prop);
						@SuppressWarnings("unchecked")
						Driver driver = (Driver) c.getDeclaredConstructor().newInstance();
						Properties properties = new Properties();
						properties.setProperty("user", username);
						properties.setProperty("password", password);
						applyConnectionTimeouts(properties, oracleJdbcUrl);
						connection = driver.connect(oracleJdbcUrl, properties);
					} catch (GeneralSecurityException | IOException e1) {
						e1.printStackTrace();
					} catch (SQLException e) {
						System.err.format("SQL State: %s\n%s", e.getSQLState(), e.getMessage());
					} catch (InstantiationException | IllegalAccessException | IllegalArgumentException | InvocationTargetException
							| NoSuchMethodException| SecurityException e) {
						e.printStackTrace();
					}
				}
			}else {
				try {
					@SuppressWarnings("unchecked")
					Driver driver = (Driver) c.getDeclaredConstructor().newInstance();
					Properties properties = new Properties();
					applyConnectionTimeouts(properties, oracleJdbcUrl);
					connection = driver.connect(oracleJdbcUrl, properties);
				} catch (SQLException e) {
					System.err.format("SQL State: %s\n%s", e.getSQLState(), e.getMessage());
				} catch (InstantiationException | IllegalAccessException | IllegalArgumentException | InvocationTargetException
						| NoSuchMethodException| SecurityException e) {
					e.printStackTrace();
				}
			}
			if (connection == null) {
				lastFailedJdbcUrl = attemptKey;
			} else {
				lastFailedJdbcUrl = null;
			}
		}
	}

	/**
	 * Sets driver-specific connect timeouts so a wrong/unreachable JDBC URL fails fast
	 * instead of blocking the UI indefinitely.
	 */
	private static void applyConnectionTimeouts(Properties properties, String jdbcUrl) {
		if (jdbcUrl.startsWith("jdbc:postgresql")) {
			// PostgreSQL uses seconds.
			properties.setProperty("loginTimeout", "10");
			properties.setProperty("connectTimeout", "10");
		} else if (jdbcUrl.startsWith("jdbc:mysql")) {
			// MySQL Connector/J uses milliseconds.
			properties.setProperty("connectTimeout", "10000");
		} else if (jdbcUrl.startsWith("jdbc:sqlserver")) {
			// SQL Server uses seconds.
			properties.setProperty("loginTimeout", "10");
		} else if (jdbcUrl.startsWith("jdbc:oracle")) {
			// Oracle thin driver uses milliseconds.
			properties.setProperty("oracle.net.CONNECT_TIMEOUT", "10000");
		}
	}
	public static void copySelection() {
		try {
			DocumentBuilderFactory docFactory = DocumentBuilderFactory.newInstance();
			DocumentBuilder docBuilder = docFactory.newDocumentBuilder();
			Document doc = docBuilder.newDocument();
			Element root = doc.createElement("COPIED_COMPONENTS");
			doc.appendChild(root);
			for (ComponentsInterface c : selectionList) {
				c.setBorder(borderDefault);
				Element childElement = c.getAsXMLElement(doc);
				childElement.setAttribute("ZOrder",
						Integer.toString(Globals.content.getComponentZOrder((Component) c)));
				root.appendChild(childElement);
			}
			TransformerFactory transformerFactory = TransformerFactory.newInstance();
			Transformer transformer = transformerFactory.newTransformer();
			StringWriter stringWriter = new StringWriter();
			transformer.transform(new DOMSource(doc), new StreamResult(stringWriter));
			StringSelection stringSelection = new StringSelection(stringWriter.toString());
			Clipboard clipboard = Toolkit.getDefaultToolkit().getSystemClipboard();
			clipboard.setContents(stringSelection, null);
		} catch (ParserConfigurationException | TransformerException e) {
			e.printStackTrace();
		}
	}
	public static void deselectAllComponents() {
		activeComponent = null;
		for (ComponentsInterface l : selectionList) {
			l.setBorder(borderDefault);
		}
		selectionList.clear();
		content.repaint();
	}
	public static void deleteSelectedComponents() {
		if (selectionList.isEmpty()) {
			return;
		}
		UndoService.execute(() -> {
			activeComponent = null;
			lastBorderSet = Directions.NONE;
			for (ComponentsInterface l : new ArrayList<ComponentsInterface>(selectionList)) {
				content.remove((Component) l);
				componentList.remove(l);
				if (l.getBand() != null) {
					l.getBand().componentsList.remove(l);
				}
				l.disposeComponent();
			}
			selectionList.clear();
			try {
				PropertiesPanel.setPropertiesPanel();
			} catch (IllegalAccessException | IllegalArgumentException | InvocationTargetException e) {
				e.printStackTrace();
			}
			if (mainWindow != null) {
				mainWindow.repaint(200);
			}
		});
	}
	public static List<DBField> getSelectDescription(String sql) {
		List<DBField> FieldList = new ArrayList<DBField>();
		if (connection == null || sql == null || sql.trim().isEmpty()) {
			return FieldList;
		}
		try (Statement stat = connection.createStatement();
				ResultSet result = stat.executeQuery(replaceBindVariablesForDescription(sql))) {
			ResultSetMetaData resultmd = result.getMetaData();
			int cc= resultmd.getColumnCount();
			for(int i = 1; i <= cc; i++) {
				DBField field = new DBField();
				field.Name = resultmd.getColumnName(i);
				field.Type = resultmd.getColumnClassName(i);
				FieldList.add(field);
			}
			return FieldList;
		} catch (SQLException e) {
			e.printStackTrace();
			return FieldList;
		}
	}
	/** Replaces :PARAM placeholders with NULL so column metadata can be read without parameter values. */
	private static String replaceBindVariablesForDescription(String sql) {
		StringBuilder sb = new StringBuilder(sql.length());
		boolean inQuotes = false;
		for (int i = 0; i < sql.length(); i++) {
			char c = sql.charAt(i);
			if (c == '\'') {
				if (inQuotes && i + 1 < sql.length() && sql.charAt(i + 1) == '\'') {
					sb.append("''");
					i++;
					continue;
				}
				inQuotes = !inQuotes;
				sb.append(c);
			} else if (!inQuotes && c == ':' && i + 1 < sql.length()
					&& (Character.isLetter(sql.charAt(i + 1)) || sql.charAt(i + 1) == '_')) {
				int end = i + 1;
				while (end < sql.length()
						&& (Character.isLetterOrDigit(sql.charAt(end)) || sql.charAt(end) == '_')) {
					end++;
				}
				sb.append("NULL");
				i = end - 1;
			} else {
				sb.append(c);
			}
		}
		return sb.toString();
	}
	public static ArrayList<Object> getSelectTestResult(String sql) {
		ArrayList<Object> arrays = new ArrayList<Object>(2);
		if (connection == null || sql == null || sql.trim().isEmpty()) {
			return null;
		}
		try {
			Statement stat = connection.createStatement();
			ResultSet result = stat.executeQuery(sql);
			ResultSetMetaData resultmd = result.getMetaData();
			int cc= resultmd.getColumnCount();
			String [] columns = new String[cc];
			String[][] fields = new String[100][cc];
			List<DBField> FieldList = new ArrayList<DBField>();
			for(int i = 1; i <= cc; i++) {
				DBField field = new DBField();
				field.Name = resultmd.getColumnName(i);
				field.Type = resultmd.getColumnClassName(i);
				FieldList.add(field);
				columns[i-1] = field.Name;
			}
			arrays.add(columns);
			int i = 0;
			while(result.next()) {
				for (int j = 1; j <= FieldList.size(); j++) {
					fields[i][j-1] = result.getString(j);
				}
				i++;
				if(i == 100) break;
			}
			String[][] fields2 = new String[i][cc];
			if(i < 100) {
				for(int x = 0; x<i; x++) {
					fields2[x] = fields[x];
				}
				arrays.add(fields2);
			}else {
				arrays.add(fields);
			}
			return arrays;
		} catch (SQLException e) {
			e.printStackTrace();
			return null;
		}
	}
	public static void parseDocToBands(Document doc) {
		NodeList nodeList = doc.getElementsByTagName("BAND");
		for (int i = 0; i < nodeList.getLength(); i++) {
			Node node = nodeList.item(i);
			String height = node.getAttributes().getNamedItem("Height").getNodeValue();
			String type = node.getAttributes().getNamedItem("Type").getNodeValue();
			PMainWindow.addBand(Integer.parseInt(height), type);
			bandPointer.setFromNode(node);
		}
		for (Band b : new ArrayList<Band>(bandList)) {
			String fatherName = b.getFatherBandName();
			if (fatherName != null && !fatherName.isEmpty()) {
				for (Band candidate : bandList) {
					if (candidate != b && candidate.getName().equals(fatherName)) {
						b.setFatherBand(candidate);
						break;
					}
				}
			}
			b.setFatherBandName(null);
		}
		orderBands();
	}
	/** Decimal separator implied by the current UI language (Polish/German/French reports use ','). */
	public static char getDefaultDecimalSeparator() {
		if (lang == null) {
			return '.';
		}
		String language = lang.getLanguage();
		if ("pl".equalsIgnoreCase(language) || "de".equalsIgnoreCase(language) || "fr".equalsIgnoreCase(language)) {
			return ',';
		}
		return '.';
	}
	/** Report decimal separator; falls back to the UI language when not set or invalid. */
	public static char getDecimalSeparator() {
		return decimalSeparator == ',' || decimalSeparator == '.' ? decimalSeparator
				: getDefaultDecimalSeparator();
	}
	public static void setDecimalSeparator(char separator) {
		decimalSeparator = separator == ',' ? ',' : '.';
	}
	/** Writes the page size, page count, margins (all in mm) and the decimal separator to a REPORT element. */
	public static void setReportPageAttributes(Element root) {
		root.setAttribute("X", Integer.toString(page.getWidth() / PX_PER_MM));
		root.setAttribute("Y", Integer.toString(page.getHeight() / PX_PER_MM));
		root.setAttribute("pageCount", Integer.toString(Math.max(1, page.pageCount)));
		root.setAttribute("MarginLeft", Integer.toString(marginLeft / PX_PER_MM));
		root.setAttribute("MarginRight", Integer.toString(marginRight / PX_PER_MM));
		root.setAttribute("MarginTop", Integer.toString(marginTop / PX_PER_MM));
		root.setAttribute("MarginBottom", Integer.toString(marginBottom / PX_PER_MM));
		root.setAttribute("DecimalSeparator", Character.toString(getDecimalSeparator()));
	}
	private static int getReportIntAttribute(Node node, String name, int defaultValue) {
		Node attribute = node.getAttributes().getNamedItem(name);
		if (attribute == null || attribute.getNodeValue() == null || attribute.getNodeValue().isEmpty()) {
			return defaultValue;
		}
		try {
			return Integer.parseInt(attribute.getNodeValue().trim());
		} catch (NumberFormatException e) {
			return defaultValue;
		}
	}
	/**
	 * Applies page size, page count, margins and the decimal separator from a
	 * REPORT element. Missing Margin* attributes mean 0 and a missing or
	 * invalid DecimalSeparator falls back to the UI language, both for
	 * backward compatibility with old reports.
	 */
	public static void applyReportGeometry(Node root) {
		if (root == null) {
			throw new IllegalArgumentException("Missing REPORT element");
		}
		int pageX = getReportIntAttribute(root, "X", -1) * PX_PER_MM;
		int pageY = getReportIntAttribute(root, "Y", -1) * PX_PER_MM;
		int pageCount = Math.max(1, getReportIntAttribute(root, "pageCount", 1));
		if (pageX <= 0 || pageY <= 0) {
			throw new IllegalArgumentException("Invalid page size");
		}
		int newLeft = Math.max(0, getReportIntAttribute(root, "MarginLeft", 0) * PX_PER_MM);
		int newRight = Math.max(0, getReportIntAttribute(root, "MarginRight", 0) * PX_PER_MM);
		int newTop = Math.max(0, getReportIntAttribute(root, "MarginTop", 0) * PX_PER_MM);
		int newBottom = Math.max(0, getReportIntAttribute(root, "MarginBottom", 0) * PX_PER_MM);
		if (newLeft >= pageX) {
			newLeft = Math.max(0, pageX - PX_PER_MM);
		}
		if (newLeft + newRight >= pageX) {
			newRight = Math.max(0, pageX - newLeft - PX_PER_MM);
		}
		if (newTop >= pageY) {
			newTop = Math.max(0, pageY - PX_PER_MM);
		}
		if (newTop + newBottom >= pageY) {
			newBottom = Math.max(0, pageY - newTop - PX_PER_MM);
		}
		marginLeft = newLeft;
		marginRight = newRight;
		marginTop = newTop;
		marginBottom = newBottom;
		Node separatorAttribute = root.getAttributes() == null ? null
				: root.getAttributes().getNamedItem("DecimalSeparator");
		String separatorValue = separatorAttribute == null || separatorAttribute.getNodeValue() == null
				? "" : separatorAttribute.getNodeValue().trim();
		if (",".equals(separatorValue)) {
			decimalSeparator = ',';
		} else if (".".equals(separatorValue)) {
			decimalSeparator = '.';
		} else {
			decimalSeparator = getDefaultDecimalSeparator();
		}
		page.pageCount = pageCount;
		page.setBounds(0, 0, pageX, pageY);
		page.setPreferredSize(new Dimension(pageX, pageY));
		orderBands();
		updateBandGeometry();
	}
	/** Width of a single physical page in pixels. */
	public static int getPageWidthPx() {
		return page.getWidth();
	}
	/** Height of a single physical page in pixels. */
	public static int getOnePageHeightPx() {
		return page.getHeight() / Math.max(1, page.pageCount);
	}
	/** Left edge of the usable page area (content box). */
	public static int getContentLeftPx() {
		return marginLeft;
	}
	/** Top edge of the usable page area (content box). */
	public static int getContentTopPx() {
		return marginTop;
	}
	/** Width of the usable page area (content box). */
	public static int getContentWidthPx() {
		return Math.max(1, getPageWidthPx() - marginLeft - marginRight);
	}
	/** Height of the usable page area (content box) on a single page. */
	public static int getContentHeightPx() {
		return Math.max(1, getOnePageHeightPx() - marginTop - marginBottom);
	}
	/** Converts a px amount to a value in the given display unit. */
	public static double convertPxToUnitValue(int px, String unit) {
		return "mm".equals(unit) ? px / 5.0 : "cm".equals(unit) ? px / 50.0 : px;
	}
	/** Applies the default font settings to a newly added component (no-op if it has no font). */
	public static void applyDefaultFont(ComponentsInterface component) {
		if (component == null || !component.gotFont()) {
			return;
		}
		component.setFontName(defaultFontName);
		component.setFontBold(defaultFontBold);
		component.setFontItalic(defaultFontItalic);
		// size last: the bold/italic setters rebuild the font with its int size, which would lose the fraction
		component.setFontSize(defaultFontSize);
	}
	/** Current resize/move step converted from the display unit to px (at least 1px). */
	public static int getResizeMoveStepPx() {
		String unit = AppProperties.properties.getProperty("UNIT");
		double pxPerUnit = "mm".equals(unit) ? 5 : "cm".equals(unit) ? 50 : 1;
		return Math.max(1, (int) Math.round(resizeMoveStep * pxPerUnit));
	}
	/** Aligns every band to the usable area horizontally, preserving its Y and height. */
	public static void updateBandGeometry() {
		int left = getContentLeftPx();
		int width = getContentWidthPx();
		for (Band b : bandList) {
			if (b.getX() != left || b.getWidth() != width) {
				b.setBounds(left, b.getY(), width, b.getHeight());
			}
		}
	}
	@SuppressWarnings("unchecked")
	public static void parseDocToComponents(Document doc, boolean setZorder, boolean select) {
		List<String> zOrdersList = new ArrayList<String>();
		Node root = doc.getElementsByTagName("REPORT").item(0);
		try {
			applyReportGeometry(root);
		} catch (Exception e) {
		}
		NodeList nodeList = doc.getElementsByTagName("COMPONENT");
		for (int i = 0; i < nodeList.getLength(); i++) {
			Node node = nodeList.item(i);
			String componentClass = node.getAttributes().getNamedItem("Class").getNodeValue();
			String x = node.getAttributes().getNamedItem("X").getNodeValue();
			String y = node.getAttributes().getNamedItem("Y").getNodeValue();
			String width = node.getAttributes().getNamedItem("Width").getNodeValue();
			String height = node.getAttributes().getNamedItem("Height").getNodeValue();
			String zOrder = node.getAttributes().getNamedItem("ZOrder").getNodeValue();
			try {
				PMainWindow.addComponent(0, Integer.parseInt(x), Integer.parseInt(y), Integer.parseInt(width),
						Integer.parseInt(height), Class.forName("projektant.component." + componentClass));
				componentPointer.setFromNode(node);
				zOrdersList.add(zOrder);
				for (ComponentsInterface cl : componentList) {
					if (componentPointer.getName().equals(cl.getName())
							&& !cl.equals(componentPointer)) {
						Method method;
						try {
							method = componentPointer.getClass().getMethod("setDefaultName");
							method.invoke(componentPointer);
						} catch (NoSuchMethodException | SecurityException | IllegalAccessException
								| IllegalArgumentException | InvocationTargetException e) {
							e.printStackTrace();
						}
						break;
					}
				}
				if (select) {
					selectionList.add(componentPointer);
					activeComponent = componentPointer;
					componentPointer.setBorder(borderSelected);
				}
			} catch (NumberFormatException e) {
				e.printStackTrace();
			} catch (ClassNotFoundException e) {
				e.printStackTrace();
			}
		}
		int counter = 0;
		if (setZorder) {
			for (ComponentsInterface c : componentList) {
				Globals.content.setComponentZOrder((Component) c, Integer.parseInt(zOrdersList.get(counter++)));
			}
			for (Band b : bandList) {
				b.componentsList.sort(new ZIndexComparator());
			}
		}
		Globals.content.repaint();
	}
	public static void pasteSelection() {
		pasteSelection(null);
	}
	/**
	 * Pastes copied components from the clipboard. When {@code target} is not null (in
	 * internal component coordinates), the pasted group is centered on that point,
	 * preserving the relative offsets between components.
	 */
	public static void pasteSelection(Point target) {
		UndoService.execute(() -> {
			for (ComponentsInterface selected : selectionList) {
				selected.setBorder(borderDefault);
			}
			selectionList.clear();
			Clipboard systemClipboard = Toolkit.getDefaultToolkit().getSystemClipboard();
			DataFlavor dataFlavor = DataFlavor.stringFlavor;
			if (systemClipboard.isDataFlavorAvailable(dataFlavor)) {
				try {
					String text = (String) systemClipboard.getData(dataFlavor);
					Document doc = DocumentBuilderFactory.newInstance().newDocumentBuilder()
							.parse(new InputSource(new StringReader(text)));
					parseDocToComponents(doc, false, true);
					if (target != null && !selectionList.isEmpty()) {
						int minX = Integer.MAX_VALUE, minY = Integer.MAX_VALUE;
						int maxX = Integer.MIN_VALUE, maxY = Integer.MIN_VALUE;
						for (ComponentsInterface c : selectionList) {
							minX = Math.min(minX, c.getX());
							minY = Math.min(minY, c.getY());
							maxX = Math.max(maxX, c.getX() + c.getWidth());
							maxY = Math.max(maxY, c.getY() + c.getHeight());
						}
						int dx = target.x - (minX + maxX) / 2;
						int dy = target.y - (minY + maxY) / 2;
						if (minX + dx < 0) {
							dx = -minX;
						}
						if (minY + dy < 0) {
							dy = -minY;
						}
						for (ComponentsInterface c : selectionList) {
							c.setLocation(c.getX() + dx, c.getY() + dy);
						}
					}
				} catch (UnsupportedFlavorException | IOException | SAXException | ParserConfigurationException e) {
					//e.printStackTrace();
				}
			}
			MouseCheck.mouseMode = MouseMode.MOVE;
			content.repaint();
		});
	}
	public static void selectComponent(ComponentsInterface c) {
		selectComponent(c,false);
	}
	public static void selectComponent(ComponentsInterface c, boolean onlyThis) {
		activeComponent = c;
		activeComponent.setBorder(borderSelected);
		if (!selectionList.contains(c) || onlyThis) {
			for (ComponentsInterface l : selectionList) {
				l.setBorder(borderDefault);
			}
			selectionList.clear();
			selectionList.add(c);
			content.repaint();
		}
	}
	public static void setPages(boolean pageSizeChange) {
		int width = Globals.page.getWidth();
		int onePageHeight = getOnePageHeightPx();
		int contentHeight = Math.max(1, onePageHeight - marginTop - marginBottom);
		int neededContentHeight = 0;
		if (Globals.bandList.size() > 0) {
			Band b  = Globals.bandList.get(Globals.bandList.size()-1);
			int bandEnd = b.getHeight() + b.getY();
			neededContentHeight = Math.max(0, bandEnd - marginTop);
		}
		int newPageCount = Math.max(1, (int)Math.ceil((double)neededContentHeight/(double)contentHeight));
		page.pageCount = newPageCount;
		page.setSize(new Dimension(width, onePageHeight * page.pageCount));
		// Content is painted scaled by zoomLevel (see ExtPanel), so its size and
		// preferred size must carry the zoom as the zoom handlers set them;
		// otherwise the scroll bars keep the extent of the previous page/zoom.
		Dimension contentSize = new Dimension((int) (width * zoomLevel),
				(int) (onePageHeight * page.pageCount * zoomLevel));
		content.setSize(contentSize);
		content.setPreferredSize(contentSize);
		updateBandGeometry();
		if (PMainWindow.scrollPanel != null) {
			PMainWindow.scrollPanel.revalidate();
			PMainWindow.scrollPanel.repaint();
		}
	}
	public static void setSelectionRectangle(Rectangle2D r) {
		Globals.content.setSelectionRectangle(r);
		Globals.page.setSelectionRectangle(r);
	}
	/**
	 * Restores the required band order and Y coordinates: report header with its
	 * child chain first, then page header with its child chain, normal bands with
	 * their child chains, page footer with its child chain and finally report
	 * footer with its child chain.
	 */
	public static void orderBands() {
		if (bandList.isEmpty()) {
			return;
		}
		List<Band> ordered = new ArrayList<Band>();
		Set<Band> used = new HashSet<Band>();
		appendBandChain(headerBand, ordered, used);
		appendBandChain(pageHeaderBand, ordered, used);
		List<Band> tail = new ArrayList<Band>();
		Set<Band> tailUsed = new HashSet<Band>();
		appendBandChain(pageFooterBand, tail, tailUsed);
		appendBandChain(footerBand, tail, tailUsed);
		used.addAll(tailUsed);

		List<Band> remaining = new ArrayList<Band>(bandList);
		remaining.removeAll(used);
		boolean progress = true;
		while (progress && !remaining.isEmpty()) {
			progress = false;
			for (int i = 0; i < remaining.size(); i++) {
				Band b = remaining.get(i);
				// group bands are placed together with their owner
				if (Band.isGroupBandType(b.getBandTypeEnum())) {
					continue;
				}
				Band father = b.getFatherBand();
				if (father == null || used.contains(father)) {
					remaining.remove(i);
					appendGroupBands(b, BandType.GROUPH, ordered, used);
					appendBandChain(b, ordered, used);
					appendGroupBands(b, BandType.GROUPF, ordered, used);
					progress = true;
					break;
				}
			}
			// if only group bands remain whose owners were not placeable, place them
			if (!progress) {
				boolean onlyGroups = true;
				for (Band b : remaining) {
					if (!Band.isGroupBandType(b.getBandTypeEnum())) { onlyGroups = false; break; }
				}
				if (onlyGroups) break;
			}
		}
		// Keep orphaned child/group bands (or cyclic links) in their original order.
		for (Band b : remaining) {
			if (used.add(b)) {
				ordered.add(b);
			}
		}
		ordered.addAll(tail);

		relayoutBands(ordered);
	}

	private static void appendGroupBands(Band owner, BandType type, List<Band> ordered, Set<Band> used) {
		for (Band b : getOrderedGroupBands(owner, type)) {
			if (used.add(b)) {
				ordered.add(b);
			}
		}
	}
	/**
	 * Returns the grouping header/footer bands of the given owner ordered by grouping level:
	 * headers outer -> inner, footers inner -> outer (matching the preview order).
	 */
	public static List<Band> getOrderedGroupBands(Band owner, BandType type) {
		List<Band> attached = new ArrayList<Band>();
		if (owner != null) {
			for (Band b : bandList) {
				if (b.getBandTypeEnum() == type && b.getFatherBand() == owner) {
					attached.add(b);
				}
			}
		}
		List<Band> ordered = new ArrayList<Band>();
		List<DBField> cols = owner == null ? new ArrayList<DBField>() : owner.getColumns();
		for (DBField col : cols) {
			for (Band b : new ArrayList<Band>(attached)) {
				DBField bandColumn = b.getGroupColumn();
				if (bandColumn != null && col.Name != null && col.Name.equalsIgnoreCase(bandColumn.Name)) {
					ordered.add(b);
					attached.remove(b);
					break;
				}
			}
		}
		if (type == BandType.GROUPF) {
			Collections.reverse(ordered);
		}
		ordered.addAll(attached);
		return ordered;
	}
	/**
	 * Reconciles the group header/footer bands of a NORMAL band with its grouping columns:
	 * creates missing pairs, updates the column of existing bands when a column changes,
	 * and detaches surplus bands when a column is removed.
	 */
	public static void ensureGroupBands(Band owner) {
		if (owner == null || !bandList.contains(owner) || owner.getBandTypeEnum() != BandType.NORMAL) {
			return;
		}
		List<DBField> columns = owner.getColumns();
		// non-short-circuit OR so both header and footer bands are reconciled
		boolean changed = reconcileGroupBands(owner, BandType.GROUPH, columns)
				| reconcileGroupBands(owner, BandType.GROUPF, columns);
		if (changed) {
			orderBands();
			setPages(false);
			if (content != null) {
				content.repaint();
			}
			if (PMainWindow.scrollPanel != null) {
				PMainWindow.scrollPanel.repaint();
			}
			if (PMainWindow.propertiesPanel != null) {
				SwingUtilities.invokeLater(PMainWindow::refreshPropertiesPanel);
			}
		}
	}
	private static boolean reconcileGroupBands(Band owner, BandType type, List<DBField> columns) {
		List<Band> pool = new ArrayList<Band>(getOrderedGroupBands(owner, type));
		List<DBField> unassigned = new ArrayList<DBField>();
		boolean changed = false;
		// first keep bands whose column is unchanged (and update their type metadata if needed)
		for (DBField column : columns) {
			Band match = findGroupBandForColumn(pool, column);
			if (match == null) {
				unassigned.add(column);
			} else {
				pool.remove(match);
				DBField bandColumn = match.getGroupColumn();
				if (bandColumn == null || (column.Type != null && !column.Type.equals(bandColumn.Type))) {
					setGroupBandColumn(match, column);
					changed = true;
				}
			}
		}
		// then update the column of existing bands in group-level order to preserve their content
		for (DBField column : unassigned) {
			Band match = pool.isEmpty() ? null : pool.remove(0);
			if (match == null) {
				createGroupBand(owner, type, column);
				changed = true;
			} else if (!sameColumnName(match.getGroupColumn(), column)) {
				setGroupBandColumn(match, column);
				changed = true;
			}
		}
		// delete surplus bands when their grouping column was set to None or removed
		for (Band leftover : pool) {
			deleteBand(leftover);
			changed = true;
		}
		return changed;
	}
	private static boolean sameColumnName(DBField a, DBField b) {
		return a != null && b != null && a.Name != null && b.Name != null
				&& a.Name.equalsIgnoreCase(b.Name);
	}
	private static void setGroupBandColumn(Band band, DBField column) {
		DBField updated = new DBField();
		updated.Name = column.Name;
		updated.Type = column.Type;
		band.setColumns(Collections.singletonList(updated));
	}
	private static Band findGroupBandForColumn(List<Band> pool, DBField column) {
		for (Band b : pool) {
			if (sameColumnName(b.getGroupColumn(), column)) {
				return b;
			}
		}
		return null;
	}
	private static void createGroupBand(Band owner, BandType type, DBField column) {
		Band b = new Band();
		b.setBackground(Color.WHITE);
		b.setBorder(borderDefault);
		b.setLayout(null);
		b.setBounds(getContentLeftPx(), getContentTopPx(), getContentWidthPx(), 100);
		// assign the column before adding to bandList so this NORMAL band does not trigger ensureGroupBands on itself
		setGroupBandColumn(b, column);
		bandList.add(b);
		content.add(b, 0);
		b.setBandType(type);
		b.setFatherBand(owner);
	}
	/** Removes a band together with its components and any father/child links. */
	public static void deleteBand(Band band) {
		if (band == null || !bandList.contains(band)) {
			return;
		}
		for (ComponentsInterface c : new ArrayList<ComponentsInterface>(band.componentsList)) {
			selectionList.remove(c);
			if (activeComponent == c) {
				activeComponent = null;
			}
			if (content != null) {
				content.remove((Component) c);
			}
			componentList.remove(c);
			c.disposeComponent();
		}
		band.componentsList.clear();
		if (activeBand == band) {
			activeBand = null;
		}
		band.setFatherBand(null);
		band.setChildBand(null);
		if (headerBand == band) headerBand = null;
		if (footerBand == band) footerBand = null;
		if (pageHeaderBand == band) pageHeaderBand = null;
		if (pageFooterBand == band) pageFooterBand = null;
		bandList.remove(band);
		if (content != null) {
			content.remove(band);
		}
		band.disposeComponent();
	}
	/** Returns the direct child band attached to the given father, or null. */
	public static Band getChildBand(Band b) {
		Band child = b == null ? null : b.getChildBand();
		if (child != null && child.getBandTypeEnum() == BandType.CHILD
				&& child.getFatherBand() == b && bandList.contains(child)) {
			return child;
		}
		return null;
	}
	private static void appendBandChain(Band root, List<Band> ordered, Set<Band> used) {
		Band current = root;
		while (current != null && bandList.contains(current) && used.add(current)) {
			ordered.add(current);
			current = getChildBand(current);
		}
	}
	private static void relayoutBands(List<Band> ordered) {
		int y = getContentTopPx();
		int left = getContentLeftPx();
		int width = getContentWidthPx();
		for (Band b : ordered) {
			int delta = y - b.getY();
			if (delta != 0) {
				b.setY(y);
				for (ComponentsInterface c : b.componentsList) {
					c.setY(c.getY() + delta);
				}
			}
			if (b.getX() != left || b.getWidth() != width) {
				b.setBounds(left, y, width, b.getHeight());
			}
			y += b.getHeight();
		}
		bandList.clear();
		bandList.addAll(ordered);
		if (content != null) {
			content.repaint();
		}
	}
	public static void moveBand(Band band, int index) {
		int bandY = getContentTopPx();
		int height = band.getHeight();
		int orgY = band.getY();
		int orgIndex = bandList.indexOf(band);
		List<ComponentsInterface> bandComponents = band.componentsList.subList(0, band.componentsList.size());
		int CurIndex = 0;
		int targetIndex = index;
		for (Band b : bandList) {
			if (CurIndex < targetIndex && CurIndex != orgIndex) {
				bandY += b.getHeight();
			}
			if (CurIndex < orgIndex && CurIndex >= targetIndex && orgIndex > targetIndex){
				b.setY(b.getY()+height);
				for (ComponentsInterface l : b.componentsList) {
					l.setY(l.getY()+height);
				}
			}else if(CurIndex > orgIndex && CurIndex <= targetIndex && orgIndex < targetIndex){
				b.setY(b.getY()-height);
				for (ComponentsInterface l : b.componentsList) {
					l.setY(l.getY()-height);
				}
			}
			CurIndex++;
		}
		band.setBounds(getContentLeftPx(), bandY, getContentWidthPx(), height);
		for (ComponentsInterface l : bandComponents) {
			int y = l.getY();
			l.setY(y - orgY + bandY);
		}
		bandList.remove(orgIndex);
		if (targetIndex > bandList.size()) {
		    bandList.add(band);
		} else {
		    bandList.add(targetIndex, band);
		}
	}
}