package projektant;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.EventQueue;
import java.awt.FlowLayout;
import java.awt.GraphicsEnvironment;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;
import java.io.File;
import java.lang.reflect.InvocationTargetException;
import java.util.ArrayList;
import java.util.Locale;
import java.util.ResourceBundle;

import javax.swing.AbstractAction;
import javax.swing.ActionMap;
import javax.swing.BorderFactory;
import javax.swing.ImageIcon;
import javax.swing.InputMap;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JFileChooser;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JLayeredPane;
import javax.swing.JMenu;
import javax.swing.JMenuBar;
import javax.swing.JMenuItem;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JViewport;
import javax.swing.SpinnerNumberModel;
import javax.swing.KeyStroke;
import javax.swing.ScrollPaneConstants;
import javax.swing.ScrollPaneLayout;

import projektant.component.Barcode;
import projektant.component.ChartComponent;
import projektant.component.GraphicComponent;
import projektant.component.LineComponent;
import projektant.component.RotatedLabel;
import projektant.component.ShapeComponent;
import projektant.component.helpers.ComponentsInterface;
import projektant.enums.BandType;
import projektant.enums.MouseMode;
import projektant.listeners.KeyCheck;
import projektant.listeners.MouseCheck;
import projektant.services.AlignmentService;
import projektant.services.AppProperties;
import projektant.services.DataService;
import projektant.services.FilesService;
import projektant.services.ReportPdfService;
import projektant.services.ReportPrintService;
import projektant.services.UndoService;
import projektant.windows.ComponentsListWindow;
import projektant.windows.FormatHelpWindow;
import projektant.windows.ReportSettingsWindow;
import projektant.windows.TableGeneratorWindow;
import projektant.windows.ParametersWindow;
import projektant.windows.PreviewWindow;
import projektant.windows.PropertiesEditorWindow;

public class PMainWindow extends JFrame {
	private static final long serialVersionUID = 1L;
	// private JFrame windowFrame;
	public static JScrollPane scrollPanel;
	static MouseCheck mouseActionCheck;
	private JSpinner resizeMoveStepSpinner;
	private static JMenuBar menuBar;
	private static JMenuItem undoMenuItem, redoMenuItem;
	protected static JLayeredPane propertiesPanel;
	public static void updateUndoRedoMenu() {
		if (undoMenuItem != null) {
			undoMenuItem.setEnabled(UndoService.canUndo());
		}
		if (redoMenuItem != null) {
			redoMenuItem.setEnabled(UndoService.canRedo());
		}
	}
	public static void addBand(int height) {
		addBand(height, -1, BandType.NORMAL.name());
	}
	public static void addBand(int height, String type) {
		addBand(height, -1, type);
	}
	public static void addBand(int height, int index) {
		addBand(height, index, BandType.NORMAL.name());
	}
	public static void addBand(int height, int index, String type) {
		int bandY = Globals.getContentTopPx();
		if (index == -1) {
			for (Band b : Globals.bandList) {
				bandY += b.getHeight();
			}
		}
		else {
			int CurIndex = 0;
			for (Band b : Globals.bandList) {
				if (CurIndex++ < index) {
					bandY += b.getHeight();
				}else {
					b.setY(b.getY()+height);
					for (ComponentsInterface l : b.componentsList) {
						l.setY(l.getY()+height);
					}
				}
			}
		}
		for (ComponentsInterface l : Globals.componentList) {
			if (l.getBand() == null) {
				l.setY(l.getY()+height);
			}
		}
		Globals.bandPointer = new Band();
		Globals.bandPointer.setBackground(Color.white);
		Globals.bandPointer.setBorder(Globals.borderDefault);
		Globals.bandPointer.setLayout(null);
		Globals.bandPointer.setBackground(Color.WHITE);
		if (index == -1) Globals.bandList.add(Globals.bandPointer);
		else Globals.bandList.add(index, Globals.bandPointer);
		Globals.content.add(Globals.bandPointer, 0);
		Globals.bandPointer.setBounds(Globals.getContentLeftPx(), bandY, Globals.getContentWidthPx(), height);
		Globals.bandPointer.setBandTypeXML(type);
		Globals.orderBands();
		Globals.setPages(false);
	}
	public static void addBandAfter(int height, Band b) {
		addBand(height, Globals.bandList.indexOf(b)+1);
	}
	public static void addBandBefore(int height, Band b) {
		addBand(height, Globals.bandList.indexOf(b));
	};

	public static void addComponent(int rot, int sx, int sy, int w, int h, Class<?> c) {
		@SuppressWarnings("rawtypes")
		Class[] parameterTypes = { int.class, int.class, int.class, int.class, int.class };
		try {
			Globals.componentPointer = (ComponentsInterface) c.getConstructor(parameterTypes).newInstance(rot, sx, sy, w, h);
			Globals.applyDefaultFont(Globals.componentPointer);
		} catch (Exception e) {
			e.printStackTrace();
		}
		Globals.componentList.add(Globals.componentPointer);
		Globals.content.add((Component) Globals.componentPointer);
		Globals.content.setComponentZOrder((Component) Globals.componentPointer, 0);
		Globals.componentPointer.setBorder(Globals.borderDefault);
		Globals.content.repaint();
		for (Band b : Globals.bandList) {
			int bY = b.getY();
			int bY2 = bY + b.getHeight();
			if(sy >= bY  && sy <= bY2) {
				b.add(Globals.componentPointer);
				Globals.componentPointer.setBand(b);
				break;
			}
		}
	}
	/**
	 * Launch the application, or print/export a report when called with
	 * {@code <report.zrpt> <printer name>} (optionally prefixed with {@code --print})
	 * or {@code --pdf <report.zrpt> <output.pdf>}. Called with only
	 * {@code <report.zrpt>}, the report is opened in the editor.
	 * Additional {@code name=value} (or {@code name = value}) arguments are saved
	 * to {@link DataService#Parameters}.
	 */
	public static void main(String[] args) {
		String reportFile = null;
		String reportToOpen = null;
		String printerName = null;
		String pdfFile = null;
		int paramStart = 0;
		DataService.setParameter("WHERE", "1=1");
		if (args.length > 0 && "--pdf".equalsIgnoreCase(args[0])) {
			if (args.length < 3) {
				printUsageAndExit();
				return;
			}
			reportFile = args[1];
			pdfFile = args[2];
			paramStart = 3;
		} else if (args.length > 0 && "--print".equalsIgnoreCase(args[0])) {
			if (args.length < 3) {
				printUsageAndExit();
				return;
			}
			reportFile = args[1];
			printerName = args[2];
			paramStart = 3;
		} else if (args.length >= 2 && !looksLikeParameter(args[0]) && !looksLikeParameter(args[1])) {
			reportFile = args[0];
			printerName = args[1];
			paramStart = 2;
		} else if (args.length >= 1 && !looksLikeParameter(args[0])
				&& (args.length == 1 || looksLikeParameter(args[1]))) {
			reportToOpen = args[0];
			paramStart = 1;
		} else if ((args.length > 0 && looksLikeParameter(args[0])) || args.length == 0) {
			paramStart = 0;
		} else {
			printUsageAndExit();
			return;
		}
		if (!parseCommandLineParameters(args, paramStart)) {
			printUsageAndExit();
			return;
		}
		if (reportFile != null) {
			System.setProperty("java.awt.headless", "true");
			try {
				if (pdfFile != null) {
					ReportPdfService.exportPdf(reportFile, pdfFile);
				} else {
					ReportPrintService.printReport(reportFile, printerName);
				}
			} catch (Exception e) {
				System.err.println((pdfFile != null ? "PDF export failed: " : "Print failed: ") + e.getMessage());
				e.printStackTrace();
				System.exit(1);
			}
			System.exit(0);
			return;
		}
		final String fileToOpen = reportToOpen;
		EventQueue.invokeLater(new Runnable() {
			public void run() {
				try {
					Globals.mainWindow = new PMainWindow(); // konstruktor
					Globals.mainWindow.windowInitialize();
					Globals.mainWindow.addListeners();
					if (fileToOpen != null) {
						FilesService.OpenReport(new File(fileToOpen));
					}
				} catch (Exception e) {
					e.printStackTrace();
				}
			}
		});
	}
	private static void printUsageAndExit() {
		System.err.println("Usage: java projektant.PMainWindow [--pdf <report.zrpt> <output.pdf> | <report.zrpt> [<printer name>] | --print <report.zrpt> <printer name>] [param=value ...]");
		System.exit(2);
	}
	private static boolean looksLikeParameter(String arg) {
		return arg.contains("=") || arg.startsWith("--");
	}
	private static String stripParamPrefix(String name) {
		String result = name.trim();
		if (result.startsWith("--")) {
			result = result.substring(2).trim();
		}
		return result;
	}
	private static boolean parseCommandLineParameters(String[] args, int start) {
		int i = start;
		while (i < args.length) {
			int eq = args[i].indexOf('=');
			if (eq >= 0) {
				String name = stripParamPrefix(args[i].substring(0, eq));
				String value = args[i].substring(eq + 1).trim();
				if (value.isEmpty() && i + 1 < args.length && !looksLikeParameter(args[i + 1])) {
					value = args[++i].trim();
				}
				if (name.isEmpty()) {
					return false;
				}
				DataService.setParameter(name, value);
			} else {
				String name = stripParamPrefix(args[i]);
				if (name.isEmpty() || i + 1 >= args.length || !"=".equals(args[i + 1].trim())) {
					return false;
				}
				i += 2;
				StringBuilder value = new StringBuilder();
				while (i < args.length && !looksLikeParameter(args[i])) {
					if (value.length() > 0) {
						value.append(' ');
					}
					value.append(args[i]);
					i++;
				}
				DataService.setParameter(name, value.toString().trim());
				continue;
			}
			i++;
		}
		return true;
	}
	public static void refreshPropertiesPanel() {
		if (propertiesPanel == null) {
			return;
		}
		try {
			PropertiesPanel.setPropertiesPanel();
		} catch (IllegalAccessException | IllegalArgumentException | InvocationTargetException e) {
			e.printStackTrace();
		}
	}
	public static void applyLocale() {
		String lang = AppProperties.properties.getProperty("LANG");
		if(lang != null) {
			switch(lang.toUpperCase()) {
			case "PL":
				Globals.lang = new Locale.Builder()
					    .setLanguage("pl")
					    .setRegion("PL")
					    .build();
				Globals.trans = ResourceBundle.getBundle("locale/text", Globals.lang);
				Locale.setDefault(Locale.forLanguageTag("PL"));
				if (!GraphicsEnvironment.isHeadless()) {
					JFileChooser.setDefaultLocale(new Locale.Builder()
						    .setLanguage("pl")
						    .setRegion("PL")
						    .build());
				}
				Globals.pageSizeList = new String [] { "Niestandardowe", "A0", "A1", "A2", "A3", "A4", "A5", "A6"
						,"B0", "B1", "B2", "B3", "B4", "B5"
						,"C0", "C1", "C2", "C3", "C4", "C5", "C6"
						,"DL", "Wizytówka 85x55", "Wizytówka 90x50"
						,"List", "F4"};
				break;
			case "DE":
				Globals.lang = new Locale.Builder()
					    .setLanguage("de")
					    .setRegion("DE")
					    .build();
				Globals.trans = ResourceBundle.getBundle("locale/text", Globals.lang);
				Locale.setDefault(Locale.GERMAN);
				if (!GraphicsEnvironment.isHeadless()) {
					JFileChooser.setDefaultLocale(new Locale.Builder()
						    .setLanguage("de")
						    .setRegion("DE")
						    .build());
				}
				Globals.pageSizeList = new String [] {"Benutzerdefiniert", "A0", "A1", "A2", "A3", "A4", "A5", "A6"
						,"B0", "B1", "B2", "B3", "B4", "B5"
						,"C0", "C1", "C2", "C3", "C4", "C5", "C6"
						,"DL", "Visitenkarte 85x55", "Visitenkarte 90x50"
						,"Letter", "F4"};
				break;
			case "FR":
				Globals.lang = new Locale.Builder()
					    .setLanguage("fr")
					    .setRegion("FR")
					    .build();
				Globals.trans = ResourceBundle.getBundle("locale/text", Globals.lang);
				Locale.setDefault(Locale.FRENCH);
				if (!GraphicsEnvironment.isHeadless()) {
					JFileChooser.setDefaultLocale(new Locale.Builder()
						    .setLanguage("fr")
						    .setRegion("FR")
						    .build());
				}
				Globals.pageSizeList = new String [] {"Personnalisé", "A0", "A1", "A2", "A3", "A4", "A5", "A6"
						,"B0", "B1", "B2", "B3", "B4", "B5"
						,"C0", "C1", "C2", "C3", "C4", "C5", "C6"
						,"DL", "Carte de visite 85x55", "Carte de visite 90x50"
						,"Letter", "F4"};
				break;
			case "EN":
			default:
				Globals.lang = new Locale.Builder()
					    .setLanguage("en")
					    .setRegion("EN")
					    .build();
				Globals.trans = ResourceBundle.getBundle("locale/text", Globals.lang);
				Locale.setDefault(Locale.ENGLISH);
				if (!GraphicsEnvironment.isHeadless()) {
					JFileChooser.setDefaultLocale(Locale.ENGLISH);
				}
				Globals.pageSizeList = new String [] {"Custom", "A0", "A1", "A2", "A3", "A4", "A5", "A6"
						,"B0", "B1", "B2", "B3", "B4", "B5"
						,"C0", "C1", "C2", "C3", "C4", "C5", "C6"
						,"DL", "Buisness Card 85x55", "Buisness Card 90x50"
						,"Letter", "F4"};
				break;
			}
		}
	}

	protected JLayeredPane menu, upperMenu;
	/**
	 * Create the application.
	 */
	public PMainWindow() {
		Globals.selectionList = new ArrayList<ComponentsInterface>();
		menu = new JLayeredPane();
		propertiesPanel = new JLayeredPane();
		Globals.content = new ExtPanel();
		Globals.content.drawPageGuides = true;
		Globals.content.drawMarginWarnings = true;
		Globals.page = new ExtPanel();
		scrollPanel = new JScrollPane();
		AppProperties.readProperties();
		String snap = AppProperties.properties.getProperty("SNAP");
		if (snap != null) {
			Globals.snapEnabled = !"false".equalsIgnoreCase(snap.trim());
		}
		String moveStep = AppProperties.properties.getProperty("MOVE_STEP");
		if (moveStep != null) {
			try {
				double step = Double.parseDouble(moveStep.trim());
				if (step > 0) {
					Globals.resizeMoveStep = step;
				}
			} catch (NumberFormatException e) {
				// keep the default step
			}
		} else {
			// no saved step yet: keep the legacy 1px step, expressed in the current unit
			Globals.resizeMoveStep = Globals.convertPxToUnitValue(1,
					AppProperties.properties.getProperty("UNIT"));
		}
		String defaultFontName = AppProperties.properties.getProperty("DEFAULT_FONT_NAME");
		if (defaultFontName != null && !defaultFontName.trim().isEmpty()) {
			Globals.defaultFontName = defaultFontName.trim();
		}
		String defaultFontSize = AppProperties.properties.getProperty("DEFAULT_FONT_SIZE");
		if (defaultFontSize != null) {
			try {
				float size = Float.parseFloat(defaultFontSize.trim());
				if (size > 0) {
					Globals.defaultFontSize = size;
				}
			} catch (NumberFormatException e) {
				// keep the default font size
			}
		}
		String defaultFontBold = AppProperties.properties.getProperty("DEFAULT_FONT_BOLD");
		if (defaultFontBold != null) {
			Globals.defaultFontBold = !"false".equalsIgnoreCase(defaultFontBold.trim());
		}
		String defaultFontItalic = AppProperties.properties.getProperty("DEFAULT_FONT_ITALIC");
		if (defaultFontItalic != null) {
			Globals.defaultFontItalic = !"false".equalsIgnoreCase(defaultFontItalic.trim());
		}
		applyLocale();
		createMenuBar();
		installFormatHelpShortcut();
		installCopyPasteShortcuts();
		installDeleteShortcut();
		setFocusable(true);
		Globals.content.setFocusable(true);
		Globals.content.isZoomed = true;
		requestFocusInWindow();
	}
	private void installFormatHelpShortcut() {
		getRootPane().getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW)
				.put(KeyStroke.getKeyStroke(KeyEvent.VK_F1, 0), "formatHelp");
		getRootPane().getActionMap().put("formatHelp", new AbstractAction() {
			private static final long serialVersionUID = 1L;

			@Override
			public void actionPerformed(ActionEvent e) {
				new FormatHelpWindow();
			}
		});
	}
	private void installCopyPasteShortcuts() {
		InputMap inputMap = getRootPane().getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW);
		ActionMap actionMap = getRootPane().getActionMap();
		inputMap.put(KeyStroke.getKeyStroke(KeyEvent.VK_C, InputEvent.CTRL_DOWN_MASK), "copyComponents");
		actionMap.put("copyComponents", new AbstractAction() {
			private static final long serialVersionUID = 1L;

			@Override
			public void actionPerformed(ActionEvent e) {
				Globals.copySelection();
			}
		});
		inputMap.put(KeyStroke.getKeyStroke(KeyEvent.VK_V, InputEvent.CTRL_DOWN_MASK), "pasteComponents");
		actionMap.put("pasteComponents", new AbstractAction() {
			private static final long serialVersionUID = 1L;

			@Override
			public void actionPerformed(ActionEvent e) {
				Globals.pasteSelection();
			}
		});
	}
	private void installDeleteShortcut() {
		InputMap inputMap = getRootPane().getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW);
		ActionMap actionMap = getRootPane().getActionMap();
		inputMap.put(KeyStroke.getKeyStroke(KeyEvent.VK_DELETE, 0), "deleteComponents");
		actionMap.put("deleteComponents", new AbstractAction() {
			private static final long serialVersionUID = 1L;

			@Override
			public void actionPerformed(ActionEvent e) {
				Globals.deleteSelectedComponents();
			}
		});
	}
	private void addListeners() {
		addKeyListener(new KeyCheck());
		mouseActionCheck = new MouseCheck();
		Globals.content.addMouseListener(mouseActionCheck);
		Globals.content.addMouseMotionListener(mouseActionCheck);
		Globals.content.addMouseWheelListener(mouseActionCheck);
	}
	private void addMenuButton(String icon, String tooltip, MouseMode mode, Class<?> componentClass) {
		JButton tmpButton;
		tmpButton = new JButton("");
		ImageIcon iconPointer = new ImageIcon(PMainWindow.class.getResource(icon));
		tmpButton.setIcon(iconPointer);
		tmpButton.setBorder(Globals.borderSelected);
		tmpButton.setContentAreaFilled(false);
		tmpButton.setToolTipText(tooltip);
		tmpButton.addActionListener(new ActionListener() {
			@Override
			public void actionPerformed(ActionEvent e) {
				for (Component c : menu.getComponents()) {
					if (c instanceof JButton) {
						((JButton) c).setBorder(null);
					}
				}
				((JButton) e.getSource()).setBorder(Globals.borderSelected);
				MouseCheck.mouseMode = mode;
				MouseCheck.selectedComponentMode = componentClass;
				requestFocusInWindow();
			}
		});
		menu.add(tmpButton);
	}
	private void createMenu() {
		menu.setBounds(0, 0, 40, getHeight());
		menu.setPreferredSize(new Dimension(40, getHeight()));
		menu.setBorder(BorderFactory.createRaisedBevelBorder());
		menu.setLayout(new FlowLayout());
		add(menu, BorderLayout.WEST);
		((FlowLayout) menu.getLayout()).setVgap(5);
		addMenuButton("/move.png", "Move", MouseMode.MOVE, null);
		addMenuButton("/resize.png", "Resize", MouseMode.RESIZE, null);
		addMenuButton("/label.png", "Label", MouseMode.COMPONENT, RotatedLabel.class);
		addMenuButton("/shape.png", "Shape", MouseMode.COMPONENT, ShapeComponent.class);
		addMenuButton("/line.png", "Line", MouseMode.COMPONENT, LineComponent.class);
		addMenuButton("/barcode.png", "Barcode", MouseMode.COMPONENT, Barcode.class);
		addMenuButton("/graphics.png", "Graphics", MouseMode.COMPONENT, GraphicComponent.class);
		addMenuButton("/chart.png", "Chart", MouseMode.COMPONENT, ChartComponent.class);
	}
	@SuppressWarnings("unused")
	private void createMenuBar() {
		if (menuBar != null) {
			requestFocusInWindow();
			menuBar.removeAll();
		} else
			menuBar = new JMenuBar();
		JMenu jMenu = new JMenu(Globals.trans.getString("FILE"));
		JMenuItem menuItem = new JMenuItem(Globals.trans.getString("NEW"));
		menuItem.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_N, InputEvent.CTRL_DOWN_MASK));
		menuItem.addActionListener((e) -> {
			FilesService.NewReport();
		});
		jMenu.add(menuItem);
		menuItem = new JMenuItem(Globals.trans.getString("OPEN"));
		menuItem.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_O, InputEvent.CTRL_DOWN_MASK));
		menuItem.addActionListener((e) -> {
			FilesService.OpenReport();
		});
		jMenu.add(menuItem);
		menuItem = new JMenuItem(Globals.trans.getString("SAVE"));
		menuItem.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_S, InputEvent.CTRL_DOWN_MASK));
		menuItem.addActionListener(e -> {
			FilesService.SaveReport();
		});
		jMenu.add(menuItem);
		menuItem = new JMenuItem(Globals.trans.getString("SAVE_AS"));
		menuItem.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_S,
				InputEvent.CTRL_DOWN_MASK | InputEvent.SHIFT_DOWN_MASK));
		menuItem.addActionListener(e -> {
			FilesService.SaveReportAs();
		});
		jMenu.add(menuItem);
		menuItem = new JMenuItem(Globals.trans.getString("EXPORT_PDF"));
		menuItem.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_E, InputEvent.CTRL_DOWN_MASK));
		menuItem.addActionListener(e -> {
			FilesService.ExportReportToPdf();
		});
		jMenu.add(menuItem);
		jMenu.add(new JMenuItem("--"));
		menuItem = new JMenuItem(Globals.trans.getString("EXIT"));
		menuItem.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_F4, InputEvent.ALT_DOWN_MASK));
		menuItem.addActionListener(e -> {
			System.exit(0);
		});
		jMenu.add(menuItem);
		menuBar.add(jMenu);

		jMenu = new JMenu(Globals.trans.getString("EDIT"));
		undoMenuItem = new JMenuItem(Globals.trans.getString("UNDO"));
		undoMenuItem.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_Z, InputEvent.CTRL_DOWN_MASK));
		undoMenuItem.addActionListener(e -> {
			UndoService.undo();
		});
		jMenu.add(undoMenuItem);
		redoMenuItem = new JMenuItem(Globals.trans.getString("REDO"));
		redoMenuItem.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_Y, InputEvent.CTRL_DOWN_MASK));
		redoMenuItem.addActionListener(e -> {
			UndoService.redo();
		});
		jMenu.add(redoMenuItem);
		JMenu alignMenu = new JMenu(Globals.trans.getString("ALIGN_COMPONENTS"));
		AlignmentService.AlignMode[] alignModes = AlignmentService.AlignMode.values();
		for (int i = 0; i < alignModes.length; i++) {
			if (i == 3) {
				alignMenu.addSeparator();
			}
			AlignmentService.AlignMode mode = alignModes[i];
			JMenuItem alignItem = new JMenuItem(Globals.trans.getString(mode.getLabelKey()));
			alignItem.setAccelerator(mode.getAccelerator());
			alignItem.addActionListener(e -> AlignmentService.runAlign(mode));
			alignMenu.add(alignItem);
		}
		alignMenu.addSeparator();
		for (AlignmentService.DistributeMode mode : AlignmentService.DistributeMode.values()) {
			JMenuItem distributeItem = new JMenuItem(Globals.trans.getString(mode.getLabelKey()));
			distributeItem.addActionListener(e -> AlignmentService.runDistribute(mode));
			alignMenu.add(distributeItem);
		}
		jMenu.add(alignMenu);
		menuItem = new JMenuItem(Globals.trans.getString("TABLE_GENERATOR"));
		menuItem.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_T, InputEvent.CTRL_DOWN_MASK));
		menuItem.addActionListener(e -> {
			new TableGeneratorWindow();
		});
		jMenu.add(menuItem);
		menuBar.add(jMenu);
		updateUndoRedoMenu();

		jMenu = new JMenu(Globals.trans.getString("SETTINGS"));
		menuItem = new JMenuItem(Globals.trans.getString("CONNECTION_SETTINGS"));
		menuItem.addActionListener(e -> {
			new PropertiesEditorWindow();
		});
		jMenu.add(menuItem);
		menuItem = new JMenuItem(Globals.trans.getString("REPORT_SETTINGS"));
		menuItem.addActionListener(e -> {
			new ReportSettingsWindow();
		});
		jMenu.add(menuItem);
		menuItem = new JMenuItem(Globals.trans.getString("PARAMETERS"));
		menuItem.addActionListener(e -> {
			new ParametersWindow();
		});
		jMenu.add(menuItem);
		menuBar.add(jMenu);

		jMenu = new JMenu(Globals.trans.getString("VIEW"));
		menuItem = new JMenuItem(Globals.trans.getString("TOGGLE_FULLSCREEN"));
		menuItem.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_F11, 0));
		menuItem.addActionListener(e -> {
			toggleFullscreen();
		});
		jMenu.add(menuItem);
		menuItem = new JMenuItem(Globals.trans.getString("ZOOM_IN"));
		menuItem.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_PLUS, InputEvent.CTRL_DOWN_MASK));
		menuItem.addActionListener(e -> {
			Globals.zoomLevel += 0.15;
			int w = (int)(Globals.page.getWidth()*Globals.zoomLevel);
			int h = (int)(Globals.page.getHeight()*Globals.zoomLevel);
			Globals.content.setSize(w, h);
			Globals.content.setPreferredSize(Globals.content.getSize());
		});
		jMenu.add(menuItem);
		menuItem = new JMenuItem(Globals.trans.getString("ZOOM_OUT"));
		menuItem.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_MINUS, InputEvent.CTRL_DOWN_MASK));
		menuItem.addActionListener(e -> {
			Globals.zoomLevel -= 0.15;
			if (Globals.zoomLevel <= 0.30)
				Globals.zoomLevel = 0.30;
			int w = (int)(Globals.page.getWidth()*Globals.zoomLevel);
			int h = (int)(Globals.page.getHeight()*Globals.zoomLevel);
			Globals.content.setSize(w, h);
			Globals.content.setPreferredSize(Globals.content.getSize());
		});
		jMenu.add(menuItem);
		menuItem = new JMenuItem(Globals.trans.getString("PREVIEW"));
		menuItem.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_F5, 0));
		menuItem.addActionListener(e -> {
			new PreviewWindow();
		});
		jMenu.add(menuItem);
		menuItem = new JMenuItem(Globals.trans.getString("COMPONENT_LIST"));
		menuItem.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_F8, 0));
		menuItem.addActionListener(e -> {
			new ComponentsListWindow();
		});
		jMenu.add(menuItem);
		menuBar.add(jMenu);
		jMenu = new JMenu(Globals.trans.getString("LANGUAGE"));
		menuItem = new JMenuItem("English");
		menuItem.addActionListener(e -> {
			Globals.lang = new Locale.Builder()
				    .setLanguage("en")
				    .setRegion("EN")
				    .build();
			Globals.trans = ResourceBundle.getBundle("locale/text", Globals.lang);
			AppProperties.properties.setProperty("LANG", "EN");
			AppProperties.saveProperties();
			Locale.setDefault(Locale.ENGLISH);
			JFileChooser.setDefaultLocale(Locale.ENGLISH);
			Globals.pageSizeList = new String [] {"Custom", "A0", "A1", "A2", "A3", "A4", "A5", "A6"
					,"B0", "B1", "B2", "B3", "B4", "B5"
					,"C0", "C1", "C2", "C3", "C4", "C5", "C6"
					,"DL", "Buisness Card 85x55", "Buisness Card 90x50"
					,"Letter", "F4"};
			createMenuBar();
			createUpperMenu();
			try {
				PropertiesPanel.setPropertiesPanel();
			} catch (IllegalAccessException | IllegalArgumentException | InvocationTargetException e1) {
				e1.printStackTrace();
			}
		});
		jMenu.add(menuItem);
		menuItem = new JMenuItem("Polski");
		menuItem.addActionListener(e -> {
			Globals.lang = new Locale.Builder()
				    .setLanguage("pl")
				    .setRegion("PL")
				    .build();
			Globals.trans = ResourceBundle.getBundle("locale/text", Globals.lang);
			AppProperties.properties.setProperty("LANG", "PL");
			AppProperties.saveProperties();
			Locale.setDefault(Locale.forLanguageTag("PL"));
			JFileChooser.setDefaultLocale(new Locale.Builder()
				    .setLanguage("pl")
				    .setRegion("PL")
				    .build());
			Globals.pageSizeList = new String [] { "Niestandardowe", "A0", "A1", "A2", "A3", "A4", "A5", "A6"
					,"B0", "B1", "B2", "B3", "B4", "B5"
					,"C0", "C1", "C2", "C3", "C4", "C5", "C6"
					,"DL", "Wizytówka 85x55", "Wizytówka 90x50"
					,"List", "F4"};
			createMenuBar();
			createUpperMenu();
			try {
				PropertiesPanel.setPropertiesPanel();
			} catch (IllegalAccessException | IllegalArgumentException | InvocationTargetException e1) {
				e1.printStackTrace();
			}
		});
		jMenu.add(menuItem);
		menuItem = new JMenuItem("Deutsch");
		menuItem.addActionListener(e -> {
			Globals.lang = new Locale.Builder()
				    .setLanguage("de")
				    .setRegion("DE")
				    .build();
			Globals.trans = ResourceBundle.getBundle("locale/text", Globals.lang);
			AppProperties.properties.setProperty("LANG", "DE");
			AppProperties.saveProperties();
			Locale.setDefault(Locale.GERMAN);
			JFileChooser.setDefaultLocale(new Locale.Builder()
				    .setLanguage("de")
				    .setRegion("DE")
				    .build());
			Globals.pageSizeList = new String [] {"Benutzerdefiniert", "A0", "A1", "A2", "A3", "A4", "A5", "A6"
					,"B0", "B1", "B2", "B3", "B4", "B5"
					,"C0", "C1", "C2", "C3", "C4", "C5", "C6"
					,"DL", "Visitenkarte 85x55", "Visitenkarte 90x50"
					,"Letter", "F4"};
			createMenuBar();
			createUpperMenu();
			try {
				PropertiesPanel.setPropertiesPanel();
			} catch (IllegalAccessException | IllegalArgumentException | InvocationTargetException e1) {
				e1.printStackTrace();
			}
		});
		jMenu.add(menuItem);
		menuItem = new JMenuItem("Français");
		menuItem.addActionListener(e -> {
			Globals.lang = new Locale.Builder()
				    .setLanguage("fr")
				    .setRegion("FR")
				    .build();
			Globals.trans = ResourceBundle.getBundle("locale/text", Globals.lang);
			AppProperties.properties.setProperty("LANG", "FR");
			AppProperties.saveProperties();
			Locale.setDefault(Locale.FRENCH);
			JFileChooser.setDefaultLocale(new Locale.Builder()
				    .setLanguage("fr")
				    .setRegion("FR")
				    .build());
			Globals.pageSizeList = new String [] {"Personnalisé", "A0", "A1", "A2", "A3", "A4", "A5", "A6"
					,"B0", "B1", "B2", "B3", "B4", "B5"
					,"C0", "C1", "C2", "C3", "C4", "C5", "C6"
					,"DL", "Carte de visite 85x55", "Carte de visite 90x50"
					,"Letter", "F4"};
			createMenuBar();
			createUpperMenu();
			try {
				PropertiesPanel.setPropertiesPanel();
			} catch (IllegalAccessException | IllegalArgumentException | InvocationTargetException e1) {
				e1.printStackTrace();
			}
		});
		jMenu.add(menuItem);
		menuBar.add(jMenu);
		setJMenuBar(menuBar);
	}
	private void createPage() {
		Globals.page.setBounds(0, 0, 1050, 1485);
		Globals.page.setPreferredSize(new Dimension(Globals.page.getWidth(), Globals.page.getHeight()));
		Globals.page.setBorder(Globals.borderDefault);
		Globals.page.setLayout(null);
		Globals.page.setOpaque(false);
		Globals.page.setFocusable(false);
		Globals.page.drawGrid = true;
		Globals.page.isPage = true;
		Globals.content.add(Globals.page);
		Globals.content.setOpaque(false);
		Globals.content.setSize(Globals.page.getSize());
	}
	private void createPropertiesPanel() {
		propertiesPanel.setBounds(0, 0, 300, getHeight());
		propertiesPanel.setPreferredSize(new Dimension(300, getHeight()));
		propertiesPanel.setBorder(BorderFactory.createRaisedBevelBorder());
		propertiesPanel.setLayout(new FlowLayout());
		((FlowLayout) propertiesPanel.getLayout()).setVgap(Globals.VERTIVAL_SPACE_BETWEEN_FIELDS);
		add(propertiesPanel, BorderLayout.EAST);
		JLabel panelHeader = new JLabel(Globals.trans.getString("COMPONENT_PROPERTIES"));
		propertiesPanel.add(panelHeader);;
		propertiesPanel.setOpaque(true);
	}
	private void createScrollPanel() {
		scrollPanel.setLayout(new ScrollPaneLayout());
		scrollPanel.setViewportView(Globals.content);

		// set scroll mode to repaint all components,
		// needed for rotation repaint
		scrollPanel.getViewport().setScrollMode(JViewport.BLIT_SCROLL_MODE);
		scrollPanel.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_ALWAYS);
		scrollPanel.setVerticalScrollBarPolicy(ScrollPaneConstants.VERTICAL_SCROLLBAR_ALWAYS);
		add(scrollPanel);
	}
	private void createUpperMenu() {
		if (upperMenu != null) {
			((JLabel)upperMenu.getComponent(0)).setText(Globals.trans.getString("UNIT"));
			((JCheckBox)upperMenu.getComponent(2)).setText(Globals.trans.getString("SNAP"));
			((JLabel)upperMenu.getComponent(3)).setText(Globals.trans.getString("MOVE_RESIZE_STEP"));
			((JLabel)upperMenu.getComponent(3))
					.setToolTipText(Globals.trans.getString("MOVE_RESIZE_STEP_TIP"));
			((JSpinner)upperMenu.getComponent(4))
					.setToolTipText(Globals.trans.getString("MOVE_RESIZE_STEP_TIP"));
			((JLabel)upperMenu.getComponent(5)).setText(Globals.trans.getString("DEFAULT_FONT"));
			((JLabel)upperMenu.getComponent(5))
					.setToolTipText(Globals.trans.getString("DEFAULT_FONT_TIP"));
			((JCheckBox)upperMenu.getComponent(8)).setText(Globals.trans.getString("BOLD"));
			((JCheckBox)upperMenu.getComponent(9)).setText(Globals.trans.getString("ITALIC"));
		} else {
			upperMenu = new JLayeredPane();
			upperMenu.setBounds(0, 0, getWidth(), 20);
			upperMenu.setPreferredSize(new Dimension(getWidth(), 28));
			upperMenu.setBorder(BorderFactory.createRaisedBevelBorder());
			upperMenu.setLayout(new FlowLayout());
			add(upperMenu, BorderLayout.NORTH);
			FlowLayout layout = (FlowLayout) upperMenu.getLayout();
			layout.setHgap(5);
			layout.setVgap(0);
			layout.setAlignment(FlowLayout.LEFT);
			JLabel lab = new JLabel(Globals.trans.getString("UNIT"));
			lab.setSize(40, 20);
			lab.setPreferredSize(lab.getSize());
			upperMenu.add(lab);
			JComboBox<String> jm = new JComboBox<String>();
			jm.addItem("px");
			jm.addItem("mm");
			jm.addItem("cm");
			jm.setSize(60, 20);
			jm.setPreferredSize(jm.getSize());
			upperMenu.add(jm);
			String unit = AppProperties.properties.getProperty("UNIT");
			if (unit != null){
				jm.setSelectedItem(unit);
			}
			jm.addActionListener(new ActionListener() {
				@Override
				public void actionPerformed(ActionEvent e) {
					int stepPx = Globals.getResizeMoveStepPx();
					String newUnit = (String)jm.getSelectedItem();
					AppProperties.properties.setProperty("UNIT", newUnit);
					// preserve the px equivalent of the step in the new unit
					double step = Math.round(Globals.convertPxToUnitValue(stepPx, newUnit) * 1000) / 1000.0;
					Globals.resizeMoveStep = step;
					AppProperties.properties.setProperty("MOVE_STEP", Double.toString(step));
					if (resizeMoveStepSpinner != null) {
						double increment = Globals.convertPxToUnitValue(1, newUnit);
						resizeMoveStepSpinner
								.setModel(new SpinnerNumberModel(step, increment, null, increment));
					}
					AppProperties.saveProperties();
					try {
						PropertiesPanel.setPropertiesPanel();
					} catch (IllegalAccessException e1) {
						e1.printStackTrace();
					} catch (IllegalArgumentException e1) {
						e1.printStackTrace();
					} catch (InvocationTargetException e1) {
						e1.printStackTrace();
					}
				}
			});
			JCheckBox snapCheckBox = new JCheckBox(Globals.trans.getString("SNAP"), Globals.snapEnabled);
			snapCheckBox.addActionListener(_ -> {
				Globals.snapEnabled = snapCheckBox.isSelected();
				AppProperties.properties.setProperty("SNAP", Boolean.toString(Globals.snapEnabled));
				AppProperties.saveProperties();
			});
			upperMenu.add(snapCheckBox);
			JLabel stepLab = new JLabel(Globals.trans.getString("MOVE_RESIZE_STEP"));
			stepLab.setToolTipText(Globals.trans.getString("MOVE_RESIZE_STEP_TIP"));
			upperMenu.add(stepLab);
			double increment = Globals.convertPxToUnitValue(1, AppProperties.properties.getProperty("UNIT"));
			double step = Math.max(Math.round(Globals.resizeMoveStep * 1000) / 1000.0, increment);
			Globals.resizeMoveStep = step;
			resizeMoveStepSpinner = new JSpinner(new SpinnerNumberModel(step, increment, null, increment));
			resizeMoveStepSpinner.setToolTipText(Globals.trans.getString("MOVE_RESIZE_STEP_TIP"));
			resizeMoveStepSpinner.setSize(70, 20);
			resizeMoveStepSpinner.setPreferredSize(resizeMoveStepSpinner.getSize());
			((JSpinner.NumberEditor) resizeMoveStepSpinner.getEditor()).getFormat()
					.setMaximumFractionDigits(3);
			resizeMoveStepSpinner.addChangeListener(_ -> {
				double value = Math.round(((Number) resizeMoveStepSpinner.getValue()).doubleValue() * 1000)
						/ 1000.0;
				Globals.resizeMoveStep = value;
				AppProperties.properties.setProperty("MOVE_STEP", Double.toString(value));
				AppProperties.saveProperties();
			});
			upperMenu.add(resizeMoveStepSpinner);
			JLabel fontLab = new JLabel(Globals.trans.getString("DEFAULT_FONT"));
			fontLab.setToolTipText(Globals.trans.getString("DEFAULT_FONT_TIP"));
			upperMenu.add(fontLab);
			JComboBox<String> fontCombo = new JComboBox<String>(
					GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames());
			fontCombo.setSelectedItem(Globals.defaultFontName);
			if (fontCombo.getSelectedItem() == null) {
				fontCombo.addItem(Globals.defaultFontName);
				fontCombo.setSelectedItem(Globals.defaultFontName);
			}
			fontCombo.setToolTipText(Globals.trans.getString("DEFAULT_FONT_TIP"));
			fontCombo.setSize(160, 20);
			fontCombo.setPreferredSize(fontCombo.getSize());
			fontCombo.addActionListener(_ -> {
				if (fontCombo.getSelectedItem() != null) {
					Globals.defaultFontName = (String) fontCombo.getSelectedItem();
					AppProperties.properties.setProperty("DEFAULT_FONT_NAME", Globals.defaultFontName);
					AppProperties.saveProperties();
				}
			});
			upperMenu.add(fontCombo);
			JSpinner fontSizeSpinner = new JSpinner(
					new SpinnerNumberModel((double) Globals.defaultFontSize, 0.5, null, 0.5));
			fontSizeSpinner.setToolTipText(Globals.trans.getString("DEFAULT_FONT_TIP"));
			fontSizeSpinner.setSize(60, 20);
			fontSizeSpinner.setPreferredSize(fontSizeSpinner.getSize());
			fontSizeSpinner.addChangeListener(_ -> {
				double value = ((Number) fontSizeSpinner.getValue()).doubleValue();
				Globals.defaultFontSize = (float) value;
				AppProperties.properties.setProperty("DEFAULT_FONT_SIZE", Double.toString(value));
				AppProperties.saveProperties();
			});
			upperMenu.add(fontSizeSpinner);
			JCheckBox defaultBoldCheckBox = new JCheckBox(Globals.trans.getString("BOLD"),
					Globals.defaultFontBold);
			defaultBoldCheckBox.addActionListener(_ -> {
				Globals.defaultFontBold = defaultBoldCheckBox.isSelected();
				AppProperties.properties.setProperty("DEFAULT_FONT_BOLD",
						Boolean.toString(Globals.defaultFontBold));
				AppProperties.saveProperties();
			});
			upperMenu.add(defaultBoldCheckBox);
			JCheckBox defaultItalicCheckBox = new JCheckBox(Globals.trans.getString("ITALIC"),
					Globals.defaultFontItalic);
			defaultItalicCheckBox.addActionListener(_ -> {
				Globals.defaultFontItalic = defaultItalicCheckBox.isSelected();
				AppProperties.properties.setProperty("DEFAULT_FONT_ITALIC",
						Boolean.toString(Globals.defaultFontItalic));
				AppProperties.saveProperties();
			});
			upperMenu.add(defaultItalicCheckBox);
		}
	}
	private void createWindow() {
		setTitle("Projektant");
		setBounds(100, 100, 900, 300);
		setExtendedState(JFrame.MAXIMIZED_BOTH);
		setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
		setLayout(new BorderLayout());
	}
	public void toggleFullscreen() {
		setExtendedState(JFrame.MAXIMIZED_BOTH);
		dispose();
		if (isUndecorated() == false)
			setUndecorated(true);
		else
			setUndecorated(false);
		setVisible(true);
	}
	private void windowInitialize() {
		createWindow();
		createUpperMenu();
		createMenu();
		createPropertiesPanel();
		createScrollPanel();
		createPage();
		FilesService.NewReport();
		Globals.activeComponent = null;
		MouseCheck.mouseMode = MouseMode.MOVE;
		setVisible(true);
	}
}