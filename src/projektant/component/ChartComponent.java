package projektant.component;

import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.geom.AffineTransform;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

import javax.swing.JPanel;
import javax.swing.border.Border;

import projektant.Band;
import projektant.Globals;
import projektant.component.helpers.ComponentsInterface;
import projektant.enums.FieldType;
import projektant.services.ChartDataService;
import projektant.types.ComponentFunction;

/**
 * Chart component (single series): bar, line or pie, fed by its own SQL query.
 * Data is loaded in the renderer (see {@link ChartDataService}); in the designer
 * sample data is shown so the chart can be laid out without a database.
 */
public class ChartComponent extends JPanel implements ComponentsInterface {
	private static final long serialVersionUID = 4222005L;
	public static int count = 1;
	private static List<Integer> freeNumber = new ArrayList<Integer>();
	private static String chartTypeList[] = { "BAR_CHART", "LINE_CHART", "PIE_CHART" };
	/** Alternate localized labels accepted on load, so a saved report survives a locale change. */
	private static final String[][] chartTypeAliases = {
			{ "BAR_CHART", "Słupkowy", "Bar", "Balken", "Barres" },
			{ "LINE_CHART", "Liniowy", "Line", "Linie", "Ligne" },
			{ "PIE_CHART", "Kołowy", "Pie", "Kreis", "Secteurs" } };
	private static ComponentFunction[] componentsFunctions = {
			new ComponentFunction("ChartType", String.class, "CHART_TYPE", 80, 20, 200, 20, FieldType.COMBO, chartTypeList),
			new ComponentFunction("Title", String.class, "CHART_TITLE", 80, 20, 200, 20, FieldType.TEXT, null),
			new ComponentFunction("Sql", String.class, "SQL_QUERY", 200, 20, 280, 20, FieldType.TEXT, null),
			new ComponentFunction("CategoryColumn", String.class, "CATEGORY_COLUMN", 80, 20, 200, 20, FieldType.TEXT, null),
			new ComponentFunction("ValueColumn", String.class, "VALUE_COLUMN", 80, 20, 200, 20, FieldType.TEXT, null),
			new ComponentFunction("NumberFormat", String.class, "NUMBER_FORMAT", 120, 20, 160, 20, FieldType.TEXT, null),
			new ComponentFunction("SeriesColor", Color.class, "SERIES_COLOR", 280, 20, 20, 20, FieldType.COLORCHOOSER, null),
			new ComponentFunction("ShowLegend", boolean.class, "SHOW_LEGEND", 140, 20, 20, 20, FieldType.CHECKBOX, null),
			new ComponentFunction("ShowValues", boolean.class, "SHOW_VALUES", 140, 20, 20, 20, FieldType.CHECKBOX, null),
			new ComponentFunction("ShowGrid", boolean.class, "SHOW_GRID", 140, 20, 20, 20, FieldType.CHECKBOX, null) };

	public static List<Integer> getFreeNumber() {
		return freeNumber;
	}

	public static void setFreeNumber(List<Integer> freeNumber) {
		ChartComponent.freeNumber = freeNumber;
	}

	private Band band;
	private int rotation;
	private String fieldName = null;
	public Shape shape;
	private Color bgColor;
	private Color fgColor;
	private Font font = null;
	private String chartType = "BAR_CHART";
	private String title = "";
	private String sql = "";
	private String categoryColumn = "";
	private String valueColumn = "";
	private String numberFormat = "";
	private Color seriesColor = new Color(51, 102, 204);
	private boolean showLegend = true;
	private boolean showValues = false;
	private boolean showGrid = true;
	private boolean printVisible = true;
	/** Loaded data points; {@code null} means "not loaded" (designer sample data). Never saved to XML. */
	private transient List<ChartDataService.ChartPoint> points;

	public ChartComponent(int rot, int sx, int sy, int w, int h) {
		super();
		rotation = rot;
		setBounds(sx, sy, w, h);
		setOpaque(false);
		super.setBackground(Color.white);
		super.setForeground(Color.black);
		shape = new Rectangle(sx, sy, w, h);
		bgColor = Color.WHITE;
		fgColor = Color.BLACK;
		font = new Font("Arial", Font.PLAIN, 12);
		setDefaultName();
	}

	@Override
	public Object clone() throws CloneNotSupportedException {
		ChartComponent copy = (ChartComponent) super.clone();
		copy.fieldName = fieldName;
		copy.rotation = rotation;
		copy.bgColor = bgColor;
		copy.fgColor = fgColor;
		copy.font = font;
		copy.chartType = chartType;
		copy.title = title;
		copy.sql = sql;
		copy.categoryColumn = categoryColumn;
		copy.valueColumn = valueColumn;
		copy.numberFormat = numberFormat;
		copy.seriesColor = seriesColor;
		copy.showLegend = showLegend;
		copy.showValues = showValues;
		copy.showGrid = showGrid;
		copy.points = points == null ? null : new ArrayList<ChartDataService.ChartPoint>(points);
		return copy;
	}

	@Override
	public boolean contains(int x, int y) {
		return shape.contains(x - getX(), y - getY());
	}

	@Override
	public void disposeComponent() {
		if (this.fieldName != null && this.fieldName.startsWith("Chart")) {
			String number = this.fieldName.substring(5);
			try {
				ChartComponent.freeNumber.add(Integer.parseInt(number));
			} catch (Exception e) {
			}
		}
	}

	/** Loads the chart data from its own SQL query. Called by the renderer, never from painting. */
	public void loadData() {
		points = ChartDataService.query(sql, categoryColumn, valueColumn);
	}

	public void setPoints(List<ChartDataService.ChartPoint> points) {
		this.points = points;
	}

	public List<ChartDataService.ChartPoint> getPoints() {
		return points;
	}

	private List<ChartDataService.ChartPoint> sampleData() {
		List<ChartDataService.ChartPoint> sample = new ArrayList<ChartDataService.ChartPoint>();
		sample.add(new ChartDataService.ChartPoint("A", 10));
		sample.add(new ChartDataService.ChartPoint("B", 25));
		sample.add(new ChartDataService.ChartPoint("C", 18));
		sample.add(new ChartDataService.ChartPoint("D", 32));
		sample.add(new ChartDataService.ChartPoint("E", 22));
		return sample;
	}

	@Override
	public Color getBackground() {
		return bgColor;
	}

	@Override
	public Band getBand() {
		return band;
	}

	public String getChartType() {
		return Globals.trans.getString(chartType);
	}

	@Override
	public ComponentFunction[] GetComponentFunctions() {
		return componentsFunctions;
	}

	@Override
	public String getFontName() {
		return font.getName();
	}

	@Override
	public float getFontSize() {
		return font.getSize2D();
	}

	@Override
	public Color getForeground() {
		return fgColor;
	}

	@Override
	public String getName() {
		return fieldName;
	}

	@Override
	public String getNumberFormat() {
		return numberFormat == null ? "" : numberFormat;
	}

	@Override
	public int getRotation() {
		return rotation;
	}

	public String getSql() {
		return sql == null ? "" : sql;
	}

	public String getCategoryColumn() {
		return categoryColumn == null ? "" : categoryColumn;
	}

	public String getValueColumn() {
		return valueColumn == null ? "" : valueColumn;
	}

	public String getTitle() {
		return title == null ? "" : title;
	}

	public Color getSeriesColor() {
		return seriesColor;
	}

	public boolean getShowLegend() {
		return showLegend;
	}

	public boolean getShowValues() {
		return showValues;
	}

	public boolean getShowGrid() {
		return showGrid;
	}

	@Override
	public int getX() {
		return getLocation().x;
	}

	@Override
	public int getY() {
		return getLocation().y;
	}

	public boolean gotBackground() {
		return true;
	}

	public boolean gotBorder() {
		return false;
	}

	public boolean gotFont() {
		return true;
	}

	public boolean gotForeground() {
		return true;
	}

	public boolean gotHorizontalAlignment() {
		return false;
	}

	public boolean gotRotation() {
		return true;
	}

	public boolean gotText() {
		return false;
	}

	public boolean gotVerticalAlignment() {
		return false;
	}

	@Override
	public boolean gotValueFormat() {
		return false;
	}

	@Override
	public boolean isFontBold() {
		return (font.getStyle() == Font.BOLD || font.getStyle() == (Font.ITALIC + Font.BOLD));
	}

	@Override
	public boolean isFontItalic() {
		return (font.getStyle() == Font.ITALIC || font.getStyle() == (Font.ITALIC + Font.BOLD));
	}

	@Override
	public void paintComponent(Graphics g) {
		super.paintComponent(g);
		Graphics2D g2 = (Graphics2D) g.create();
		try {
			g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
			g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
			if (rotation != 0) {
				AffineTransform af = new AffineTransform();
				af.rotate(Math.toRadians(rotation), getWidth() / 2, getHeight() / 2);
				shape = af.createTransformedShape(new Rectangle(0, 0, getWidth(), getHeight()));
				g2.setClip(shape);
				g2.rotate(Math.toRadians(rotation), getWidth() / 2, getHeight() / 2);
			} else {
				shape = getVisibleRect();
			}
			g2.setFont(font);
			g2.setColor(bgColor);
			g2.fillRect(0, 0, getWidth(), getHeight());
			g2.setColor(fgColor);
			if (getWidth() > 1 && getHeight() > 1) {
				g2.drawRect(0, 0, getWidth() - 1, getHeight() - 1);
			}
			List<ChartDataService.ChartPoint> data = points != null ? points : sampleData();
			if (data.isEmpty()) {
				drawCentered(g2, Globals.trans.getString("CHART_NO_DATA"), getWidth() / 2, getHeight() / 2);
				return;
			}
			if ("PIE_CHART".equals(chartType)) {
				drawPie(g2, data);
			} else if ("LINE_CHART".equals(chartType)) {
				drawBarLine(g2, data, true);
			} else {
				drawBarLine(g2, data, false);
			}
		} finally {
			g2.dispose();
		}
	}

	private void drawCentered(Graphics2D g2, String text, int cx, int cy) {
		FontMetrics fm = g2.getFontMetrics();
		g2.drawString(text, cx - fm.stringWidth(text) / 2, cy + fm.getHeight() / 4);
	}

	private String fitText(Graphics2D g2, String text, int maxWidth) {
		if (text == null) {
			return "";
		}
		FontMetrics fm = g2.getFontMetrics();
		if (fm.stringWidth(text) <= maxWidth) {
			return text;
		}
		String ellipsis = "...";
		int width = fm.stringWidth(ellipsis);
		int end = text.length();
		while (end > 0) {
			end--;
			width += fm.charWidth(text.charAt(end));
			if (width > maxWidth) {
				return text.substring(0, end) + ellipsis;
			}
		}
		return ellipsis;
	}

	private String formatValue(double value) {
		DecimalFormatSymbols symbols = new DecimalFormatSymbols(Locale.getDefault());
		char sep = Globals.decimalSeparator;
		symbols.setDecimalSeparator(sep == ',' || sep == '.' ? sep : '.');
		String pattern = getNumberFormat();
		try {
			if (pattern != null && !pattern.trim().isEmpty()) {
				return new DecimalFormat(pattern, symbols).format(value);
			}
			if (value == Math.rint(value) && Math.abs(value) < 1e15) {
				return Long.toString(Math.round(value));
			}
			return new DecimalFormat("#,##0.###", symbols).format(value);
		} catch (IllegalArgumentException e) {
			return Double.toString(value);
		}
	}

	/** Nice axis bounds/step: step of 1, 2, 5 or 5*2 times a power of ten. Returns {min, max, step}. */
	private double[] niceScale(double dataMin, double dataMax) {
		double min = Math.min(0, dataMin);
		double max = Math.max(0, dataMax);
		if (max - min <= 0) {
			max = min + 1;
		}
		double range = max - min;
		double step0 = range / 4;
		double mag = Math.pow(10, Math.floor(Math.log10(step0)));
		double norm = step0 / mag;
		double stepNorm = norm <= 1 ? 1 : norm <= 2 ? 2 : norm <= 5 ? 5 : 10;
		double step = stepNorm * mag;
		min = Math.floor(min / step) * step;
		max = Math.ceil(max / step) * step;
		if (max - min <= 0) {
			max = min + step;
		}
		return new double[] { min, max, step };
	}

	private int titleHeight(Graphics2D g2) {
		String t = getTitle();
		if (t == null || t.trim().isEmpty()) {
			return 4;
		}
		g2.setFont(font.deriveFont(Font.BOLD));
		int h = g2.getFontMetrics().getHeight() + 6;
		g2.setFont(font);
		return h;
	}

	private void drawTitle(Graphics2D g2) {
		String t = getTitle();
		if (t == null || t.trim().isEmpty()) {
			return;
		}
		Font old = g2.getFont();
		g2.setFont(font.deriveFont(Font.BOLD));
		FontMetrics fm = g2.getFontMetrics();
		String fitted = fitText(g2, t, Math.max(0, getWidth() - 8));
		g2.setColor(fgColor);
		g2.drawString(fitted, (getWidth() - fm.stringWidth(fitted)) / 2, fm.getHeight() + 2);
		g2.setFont(old);
	}

	private Color pieColor(int index) {
		float[] hsb = Color.RGBtoHSB(seriesColor.getRed(), seriesColor.getGreen(), seriesColor.getBlue(), null);
		float hue = (hsb[0] + index * 0.6180339f) % 1.0f;
		float saturation = Math.max(0.45f, hsb[1]);
		float brightness = Math.max(0.35f, Math.min(0.9f, hsb[2]));
		return Color.getHSBColor(hue, saturation, brightness);
	}

	private void drawBarLine(Graphics2D g2, List<ChartDataService.ChartPoint> data, boolean line) {
		drawTitle(g2);
		FontMetrics fm = g2.getFontMetrics();
		double dataMin = Double.POSITIVE_INFINITY;
		double dataMax = Double.NEGATIVE_INFINITY;
		for (ChartDataService.ChartPoint p : data) {
			dataMin = Math.min(dataMin, p.value);
			dataMax = Math.max(dataMax, p.value);
		}
		double[] scale = niceScale(dataMin, dataMax);
		double min = scale[0], max = scale[1], step = scale[2];

		int leftLabelWidth = 0;
		for (double v = min; v <= max + step * 0.001; v += step) {
			leftLabelWidth = Math.max(leftLabelWidth, fm.stringWidth(formatValue(v)));
		}
		int top = titleHeight(g2) + 2;
		int bottomReserve = fm.getHeight() + 6;
		int left = Math.max(6, leftLabelWidth + 8);
		int plotX = left;
		int plotY = top;
		int plotW = getWidth() - left - 6;
		int plotH = getHeight() - top - bottomReserve;
		if (plotW <= 10 || plotH <= 10) {
			return;
		}
		int zeroY = plotY + (int) Math.round((max - 0) / (max - min) * plotH);

		g2.setFont(font);
		// grid lines and y-axis labels
		for (double v = min; v <= max + step * 0.001; v += step) {
			int y = plotY + (int) Math.round((max - v) / (max - min) * plotH);
			String label = formatValue(v);
			g2.setColor(fgColor);
			g2.drawString(label, plotX - fm.stringWidth(label) - 4, y + fm.getHeight() / 4);
			if (showGrid) {
				g2.setColor(new Color(200, 200, 200));
				g2.drawLine(plotX, y, plotX + plotW, y);
			}
		}
		// axes and zero line
		g2.setColor(fgColor);
		g2.drawLine(plotX, plotY, plotX, plotY + plotH);
		g2.drawLine(plotX, plotY + plotH, plotX + plotW, plotY + plotH);
		g2.setStroke(new java.awt.BasicStroke(1.5f));
		g2.drawLine(plotX, zeroY, plotX + plotW, zeroY);
		g2.setStroke(new java.awt.BasicStroke(1));

		double slot = (double) plotW / data.size();
		int[] xs = new int[data.size()];
		int[] ys = new int[data.size()];
		for (int i = 0; i < data.size(); i++) {
			ChartDataService.ChartPoint p = data.get(i);
			xs[i] = (int) Math.round(plotX + slot * i + slot / 2);
			ys[i] = plotY + (int) Math.round((max - p.value) / (max - min) * plotH);
		}
		if (line) {
			g2.setColor(seriesColor);
			g2.setStroke(new java.awt.BasicStroke(2));
			for (int i = 1; i < data.size(); i++) {
				g2.drawLine(xs[i - 1], ys[i - 1], xs[i], ys[i]);
			}
			g2.setStroke(new java.awt.BasicStroke(1));
			for (int i = 0; i < data.size(); i++) {
				g2.fillOval(xs[i] - 3, ys[i] - 3, 6, 6);
			}
		} else {
			int barW = Math.max(1, (int) (slot * 0.65));
			g2.setColor(seriesColor);
			for (int i = 0; i < data.size(); i++) {
				int x = (int) Math.round(plotX + slot * i + (slot - barW) / 2);
				int y = Math.min(ys[i], zeroY);
				int h = Math.max(1, Math.abs(zeroY - ys[i]));
				g2.fillRect(x, y, barW, h);
			}
		}
		// category + value labels
		g2.setColor(fgColor);
		for (int i = 0; i < data.size(); i++) {
			ChartDataService.ChartPoint p = data.get(i);
			String label = fitText(g2, p.label, Math.max(8, (int) slot - 2));
			g2.drawString(label, xs[i] - fm.stringWidth(label) / 2, plotY + plotH + fm.getHeight() - 2);
			if (showValues) {
				String value = formatValue(p.value);
				int vy = line ? ys[i] - 6 : (p.value >= 0 ? ys[i] - 4 : ys[i] + fm.getHeight() + 2);
				g2.drawString(value, xs[i] - fm.stringWidth(value) / 2, vy);
			}
		}
	}

	private void drawPie(Graphics2D g2, List<ChartDataService.ChartPoint> data) {
		drawTitle(g2);
		FontMetrics fm = g2.getFontMetrics();
		List<ChartDataService.ChartPoint> positive = new ArrayList<ChartDataService.ChartPoint>();
		double total = 0;
		for (ChartDataService.ChartPoint p : data) {
			if (p.value > 0) {
				positive.add(p);
				total += p.value;
			}
		}
		if (positive.isEmpty() || total <= 0) {
			drawCentered(g2, Globals.trans.getString("CHART_NO_DATA"), getWidth() / 2, getHeight() / 2);
			return;
		}
		int top = titleHeight(g2) + 4;
		int legendW = 0;
		if (showLegend) {
			for (ChartDataService.ChartPoint p : positive) {
				String text = p.label + (showValues ? " (" + formatValue(p.value) + ")" : "");
				legendW = Math.max(legendW, fm.stringWidth(fitText(g2, text, getWidth() / 2)));
			}
			legendW = Math.min(getWidth() - 40, legendW + 22);
			if (legendW < 40) {
				legendW = 0;
			}
		}
		int areaX = 4;
		int areaY = top;
		int areaW = getWidth() - legendW - 8;
		int areaH = getHeight() - top - 4;
		if (areaW <= 10 || areaH <= 10) {
			return;
		}
		int diameter = Math.min(areaW, areaH);
		int x = areaX + (areaW - diameter) / 2;
		int y = areaY + (areaH - diameter) / 2;
		double start = -90.0;
		for (int i = 0; i < positive.size(); i++) {
			double sweep = positive.get(i).value / total * 360.0;
			double end = start + sweep;
			g2.setColor(pieColor(i));
			g2.fillArc(x, y, diameter, diameter, (int) Math.round(start), (int) Math.round(Math.min(sweep, 360)));
			g2.setColor(bgColor);
			g2.drawArc(x, y, diameter, diameter, (int) Math.round(start), (int) Math.round(Math.min(sweep, 360)));
			start = end;
		}
		if (legendW > 0) {
			int lx = areaX + areaW + 6;
			int ly = areaY + 4;
			for (int i = 0; i < positive.size() && ly + fm.getHeight() <= areaY + areaH; i++) {
				ChartDataService.ChartPoint p = positive.get(i);
				g2.setColor(pieColor(i));
				g2.fillRect(lx, ly, 10, 10);
				String text = p.label + (showValues ? " (" + formatValue(p.value) + ")" : "");
				text = fitText(g2, text, Math.max(0, getWidth() - lx - 16));
				g2.setColor(fgColor);
				g2.drawString(text, lx + 14, ly + fm.getHeight() - 3);
				ly += fm.getHeight() + 3;
			}
		}
	}

	@Override
	public void setBackground(Color c) {
		bgColor = c;
	}

	@Override
	public void setBand(Band b) {
		band = b;
	}

	@Override
	public void setBorder(Border border) {
		super.setBorder(border);
		if (rotation != 0 && getParent() != null) {
			getParent().repaint(2000);
		}
	}

	public void setChartType(String value) {
		if (value == null) {
			return;
		}
		for (String[] aliases : chartTypeAliases) {
			for (String alias : aliases) {
				if (alias.equalsIgnoreCase(value) || Globals.trans.getString(aliases[0]).equals(value)) {
					if (!chartType.equals(aliases[0])) {
						chartType = aliases[0];
						repaint();
					}
					return;
				}
			}
		}
	}

	public void setDefaultName() {
		String text = "Chart";
		if (getFreeNumber().size() > 0) {
			Collections.sort(getFreeNumber());
			text += String.valueOf(getFreeNumber().get(0));
			getFreeNumber().remove(0);
		} else {
			text += String.valueOf(count++);
		}
		this.fieldName = text;
	}

	@Override
	public void setFontBold(boolean bold) {
		int oldFontStyle = font.getStyle();
		int newFontStyle = Font.BOLD;
		if (bold) {
			newFontStyle = oldFontStyle == Font.ITALIC ? Font.ITALIC + Font.BOLD : Font.BOLD;
		} else {
			newFontStyle = oldFontStyle == Font.ITALIC || oldFontStyle == Font.ITALIC + Font.BOLD ? Font.ITALIC : Font.PLAIN;
		}
		font = new Font(font.getName(), newFontStyle, font.getSize());
	}

	@Override
	public void setFontItalic(boolean italic) {
		int oldFontStyle = font.getStyle();
		int newFontStyle = Font.ITALIC;
		if (italic) {
			newFontStyle = oldFontStyle == Font.BOLD ? Font.ITALIC + Font.BOLD : Font.ITALIC;
		} else {
			newFontStyle = oldFontStyle == Font.BOLD || oldFontStyle == Font.ITALIC + Font.BOLD ? Font.BOLD : Font.PLAIN;
		}
		font = new Font(font.getName(), newFontStyle, font.getSize());
	}

	@Override
	public void setFontName(String name) {
		font = new Font(name, font.getStyle(), font.getSize());
	}

	@Override
	public void setFontSize(float size) {
		font = new Font(font.getName(), font.getStyle(), (int) size).deriveFont(size * 1.32f);
	}

	@Override
	public void setForeground(Color c) {
		fgColor = c;
	}

	@Override
	public void setHeight(int h) {
		setSize(getWidth(), h);
		if (getParent() != null) {
			getParent().repaint(2000);
		}
	}

	@Override
	public void setLocation(int x, int y) {
		int y2 = Math.max(0, y);
		int x2 = Math.max(0, x);
		super.setLocation(x2, y2);
		boolean notfound = true;
		boolean searchBand = false;
		if (band != null) {
			if (y2 < band.getY() || y2 > band.getY() + band.getHeight()) {
				band.remove((ComponentsInterface) this);
				searchBand = true;
			}
		} else {
			searchBand = true;
		}
		if (searchBand) {
			for (Band b : Globals.bandList) {
				if (y2 >= b.getY() && y2 < b.getY() + b.getHeight()) {
					b.add((ComponentsInterface) this);
					setBand(b);
					notfound = false;
					break;
				}
			}
			if (notfound) {
				setBand(null);
			}
		}
	}

	@Override
	public void setName(String fieldName) {
		if (fieldName != null && !fieldName.equals(this.fieldName)) {
			if (this.fieldName != null && this.fieldName.startsWith("Chart")) {
				try {
					getFreeNumber().add(Integer.parseInt(this.fieldName.substring(5)));
				} catch (Exception e) {
				}
			}
			this.fieldName = fieldName;
		}
	}

	@Override
	public void setNumberFormat(String format) {
		numberFormat = format == null ? "" : format;
		repaint();
	}

	@Override
	public void setRotation(int rot) {
		rotation = rot;
	}

	public void setSql(String sql) {
		this.sql = sql == null ? "" : sql;
		points = null;
		repaint();
	}

	public void setCategoryColumn(String categoryColumn) {
		this.categoryColumn = categoryColumn == null ? "" : categoryColumn;
	}

	public void setValueColumn(String valueColumn) {
		this.valueColumn = valueColumn == null ? "" : valueColumn;
	}

	public void setTitle(String title) {
		this.title = title == null ? "" : title;
		repaint();
	}

	public void setSeriesColor(Color seriesColor) {
		if (seriesColor != null) {
			this.seriesColor = seriesColor;
			repaint();
		}
	}

	public void setShowLegend(boolean showLegend) {
		this.showLegend = showLegend;
		repaint();
	}

	public void setShowValues(boolean showValues) {
		this.showValues = showValues;
		repaint();
	}

	public void setShowGrid(boolean showGrid) {
		this.showGrid = showGrid;
		repaint();
	}

	@Override
	public void setText(String text) {
		setTitle(text);
	}

	@Override
	public void setWidth(int w) {
		setSize(w, getHeight());
		if (getParent() != null) {
			getParent().repaint(2000);
		}
	}

	@Override
	public void setX(int x) {
		setLocation(x, getY());
	}

	@Override
	public void setY(int y) {
		setLocation(getX(), y);
	}

	@Override
	public boolean getVisible() {
		return printVisible;
	}

	@Override
	public void setVisible(boolean value) {
		printVisible = value;
	}
}
