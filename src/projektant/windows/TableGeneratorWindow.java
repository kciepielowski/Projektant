package projektant.windows;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.util.ArrayList;
import java.util.List;

import javax.swing.BoxLayout;
import javax.swing.DefaultCellEditor;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JTable;
import javax.swing.SpinnerNumberModel;
import javax.swing.table.DefaultTableModel;

import projektant.Band;
import projektant.Globals;
import projektant.enums.BandType;
import projektant.services.TableGeneratorService;
import projektant.services.TableGeneratorService.ColumnSpec;
import projektant.services.TableGeneratorService.Options;
import projektant.types.DBField;

/**
 * Wizard that turns the SQL result columns of the active NORMAL band into a
 * table: data cells on the NORMAL band, column headers on the outermost
 * GROUPH band and per-level aggregations on every GROUPF band.
 */
public class TableGeneratorWindow extends JDialog {
	private static final long serialVersionUID = 1L;

	private static final int COL_SHOW = 0;
	private static final int COL_NAME = 1;
	private static final int COL_TYPE = 2;
	private static final int COL_HEADER = 3;
	private static final int COL_WIDTH = 4;
	private static final int COL_AGGREGATION = 5;
	private static final int COL_GROUP = 6;
	private static final int COL_GROUP_LEVEL = 7;

	private final Band band;
	private final List<ColumnSpec> specs = new ArrayList<ColumnSpec>();
	private DefaultTableModel model;
	private JTable table;
	private boolean refreshing;
	private JSpinner headerHeightSpinner;
	private JSpinner dataHeightSpinner;
	private JSpinner footerHeightSpinner;
	private JCheckBox clearCheckBox;
	private JCheckBox orderByCheckBox;
	private JCheckBox lpCheckBox;
	private JSpinner lpWidthSpinner;

	public TableGeneratorWindow() {
		super(Globals.mainWindow);
		this.band = Globals.activeBand;
		setTitle(Globals.trans.getString("TABLE_GENERATOR"));
		setBounds(25, 25, 1400, 600);
		setLocationRelativeTo(Globals.mainWindow);
		setLayout(new BorderLayout());

		if (band == null || band.getBandTypeEnum() != BandType.NORMAL) {
			showMessage("TABLE_GEN_NEEDS_NORMAL_BAND");
			dispose();
			return;
		}
		if (band.getSql() == null || band.getSql().trim().isEmpty()) {
			showMessage("TABLE_GEN_NEEDS_SQL");
			dispose();
			return;
		}
		Globals.ConnectToDB();
		List<DBField> fields = Globals.getSelectDescription(band.getSql());
		if (fields == null || fields.isEmpty()) {
			showMessage("NO_COLUMNS");
			dispose();
			return;
		}
		int defaultWidth = Math.max(50, Globals.getContentWidthPx() / fields.size());
		for (DBField field : fields) {
			ColumnSpec spec = new ColumnSpec(field);
			spec.widthPx = defaultWidth;
			specs.add(spec);
		}

		add(createOptionsPanel(), BorderLayout.NORTH);
		add(createTablePanel(), BorderLayout.CENTER);
		add(createButtonsPanel(), BorderLayout.SOUTH);
		setVisible(true);
	}

	private JPanel createOptionsPanel() {
		JPanel panel = new JPanel(new FlowLayout(FlowLayout.LEFT));
		headerHeightSpinner = heightSpinner(25);
		dataHeightSpinner = heightSpinner(20);
		footerHeightSpinner = heightSpinner(25);
		panel.add(new JLabel(Globals.trans.getString("TABLE_GEN_HEADER_HEIGHT")));
		panel.add(headerHeightSpinner);
		panel.add(new JLabel(Globals.trans.getString("TABLE_GEN_DATA_HEIGHT")));
		panel.add(dataHeightSpinner);
		panel.add(new JLabel(Globals.trans.getString("TABLE_GEN_FOOTER_HEIGHT")));
		panel.add(footerHeightSpinner);
		clearCheckBox = new JCheckBox(Globals.trans.getString("TABLE_GEN_CLEAR"), true);
		orderByCheckBox = new JCheckBox(Globals.trans.getString("TABLE_GEN_ORDER_BY"), true);
		panel.add(clearCheckBox);
		panel.add(orderByCheckBox);
		lpCheckBox = new JCheckBox(Globals.trans.getString("TABLE_GEN_LP"), false);
		lpWidthSpinner = new JSpinner(new SpinnerNumberModel(40, 1, 1000, 1));
		panel.add(lpCheckBox);
		panel.add(new JLabel(Globals.trans.getString("TABLE_GEN_LP_WIDTH")));
		panel.add(lpWidthSpinner);
		return panel;
	}

	private static JSpinner heightSpinner(int value) {
		return new JSpinner(new SpinnerNumberModel(value, 1, 1000, 1));
	}

	private JPanel createTablePanel() {
		model = new DefaultTableModel(new Object[] {
				Globals.trans.getString("TABLE_GEN_SHOW"),
				Globals.trans.getString("TABLE_GEN_COLUMN"),
				Globals.trans.getString("TYPE"),
				Globals.trans.getString("TABLE_GEN_HEADER"),
				Globals.trans.getString("TABLE_GEN_WIDTH"),
				Globals.trans.getString("TABLE_GEN_AGGREGATION"),
				Globals.trans.getString("TABLE_GEN_GROUP"),
				Globals.trans.getString("TABLE_GEN_GROUP_LEVEL") }, 0) {
			private static final long serialVersionUID = 1L;

			@Override
			public Class<?> getColumnClass(int column) {
				if (column == COL_SHOW || column == COL_GROUP) {
					return Boolean.class;
				}
				if (column == COL_WIDTH || column == COL_GROUP_LEVEL) {
					return Integer.class;
				}
				return String.class;
			}

			@Override
			public boolean isCellEditable(int row, int column) {
				return column != COL_NAME && column != COL_TYPE && column != COL_GROUP_LEVEL;
			}
		};
		refreshModel();

		table = new JTable(model);
		table.getColumnModel().getColumn(COL_TYPE).setPreferredWidth(140);
		table.getColumnModel().getColumn(COL_WIDTH).setPreferredWidth(70);
		JComboBox<String> aggregationCombo = new JComboBox<String>(TableGeneratorService.AGGREGATIONS);
		aggregationCombo.setRenderer(new javax.swing.DefaultListCellRenderer() {
			private static final long serialVersionUID = 1L;

			@Override
			public java.awt.Component getListCellRendererComponent(javax.swing.JList<?> list, Object value, int index,
					boolean isSelected, boolean cellHasFocus) {
				String text = TableGeneratorService.AGG_NONE.equals(value)
						? Globals.trans.getString("NONE")
						: String.valueOf(value);
				return super.getListCellRendererComponent(list, text, index, isSelected, cellHasFocus);
			}
		});
		table.getColumnModel().getColumn(COL_AGGREGATION)
				.setCellEditor(new DefaultCellEditor(aggregationCombo));
		model.addTableModelListener(evt -> {
			if (refreshing || evt.getColumn() < 0 || evt.getFirstRow() < 0 || evt.getFirstRow() >= specs.size()) {
				return;
			}
			int row = evt.getFirstRow();
			ColumnSpec spec = specs.get(row);
			Object value = model.getValueAt(row, evt.getColumn());
			switch (evt.getColumn()) {
			case COL_SHOW:
				spec.show = Boolean.TRUE.equals(value);
				break;
			case COL_HEADER:
				spec.header = value != null ? value.toString() : "";
				break;
			case COL_WIDTH:
				spec.widthPx = toInt(value, spec.widthPx);
				break;
			case COL_AGGREGATION:
				spec.aggregation = value != null ? value.toString() : TableGeneratorService.AGG_NONE;
				break;
			case COL_GROUP:
				setGrouped(spec, Boolean.TRUE.equals(value));
				refreshGroupLevels();
				break;
			default:
				break;
			}
		});

		JPanel buttons = new JPanel();
		buttons.setLayout(new BoxLayout(buttons, BoxLayout.Y_AXIS));
		buttons.add(sideButton("TABLE_GEN_MOVE_UP", () -> moveRow(-1)));
		buttons.add(sideButton("TABLE_GEN_MOVE_DOWN", () -> moveRow(1)));
		buttons.add(sideButton("TABLE_GEN_GROUP_UP", () -> moveGroupLevel(-1)));
		buttons.add(sideButton("TABLE_GEN_GROUP_DOWN", () -> moveGroupLevel(1)));
		buttons.add(sideButton("TABLE_GEN_SHOW_ALL", () -> setAllShown(true)));
		buttons.add(sideButton("TABLE_GEN_SHOW_NONE", () -> setAllShown(false)));
		buttons.add(sideButton("TABLE_GEN_EQUAL_WIDTHS", this::equalizeWidths));

		JPanel panel = new JPanel(new BorderLayout());
		panel.add(new JScrollPane(table), BorderLayout.CENTER);
		panel.add(buttons, BorderLayout.EAST);
		return panel;
	}

	private JButton sideButton(String key, Runnable action) {
		JButton button = new JButton(Globals.trans.getString(key));
		button.addActionListener(_ -> {
			stopEditing();
			action.run();
		});
		return button;
	}

	private JPanel createButtonsPanel() {
		JPanel panel = new JPanel(new FlowLayout(FlowLayout.RIGHT));
		JButton generate = new JButton(Globals.trans.getString("TABLE_GENERATOR"));
		generate.addActionListener(_ -> generate());
		panel.add(generate);
		JButton cancel = new JButton(Globals.trans.getString("CANCEL"));
		cancel.addActionListener(_ -> dispose());
		panel.add(cancel);
		return panel;
	}

	private void generate() {
		stopEditing();
		String error = TableGeneratorService.validate(band, specs);
		if (error != null) {
			showMessage(error);
			return;
		}
		Options options = new Options();
		options.headerHeight = getSpinnerValue(headerHeightSpinner, options.headerHeight);
		options.dataHeight = getSpinnerValue(dataHeightSpinner, options.dataHeight);
		options.footerHeight = getSpinnerValue(footerHeightSpinner, options.footerHeight);
		options.clearExisting = clearCheckBox.isSelected();
		options.appendOrderBy = orderByCheckBox.isSelected();
		options.addLpColumn = lpCheckBox.isSelected();
		options.lpWidthPx = getSpinnerValue(lpWidthSpinner, options.lpWidthPx);
		options.lpHeader = Globals.trans.getString("TABLE_GEN_LP_HEADER");
		TableGeneratorService.generate(band, specs, options);
		dispose();
	}

	private void showMessage(String key) {
		JOptionPane.showMessageDialog(this, Globals.trans.getString(key), getTitle(), JOptionPane.WARNING_MESSAGE);
	}

	private void stopEditing() {
		if (table != null && table.isEditing()) {
			table.getCellEditor().stopCellEditing();
		}
	}

	private static int getSpinnerValue(JSpinner spinner, int fallback) {
		Object value = spinner.getValue();
		return value instanceof Number ? ((Number) value).intValue() : fallback;
	}

	private static int toInt(Object value, int fallback) {
		if (value instanceof Number) {
			return ((Number) value).intValue();
		}
		try {
			return Integer.parseInt(String.valueOf(value).trim());
		} catch (Exception e) {
			return fallback;
		}
	}

	private void refreshModel() {
		refreshing = true;
		try {
			model.setRowCount(0);
			for (ColumnSpec spec : specs) {
				model.addRow(new Object[] { spec.show, spec.field.Name, spec.field.Type, spec.header,
						spec.widthPx, spec.aggregation, spec.groupLevel >= 0,
						spec.groupLevel >= 0 ? spec.groupLevel + 1 : null });
			}
		} finally {
			refreshing = false;
		}
	}

	private void refreshGroupLevels() {
		refreshing = true;
		try {
			for (int i = 0; i < specs.size(); i++) {
				ColumnSpec spec = specs.get(i);
				model.setValueAt(spec.groupLevel >= 0 ? spec.groupLevel + 1 : null, i, COL_GROUP_LEVEL);
			}
		} finally {
			refreshing = false;
		}
	}

	/** Marks/unmarks a column as grouping; new groups append as the innermost level. */
	private void setGrouped(ColumnSpec spec, boolean grouped) {
		if (grouped) {
			if (spec.groupLevel < 0) {
				int max = -1;
				for (ColumnSpec s : specs) {
					max = Math.max(max, s.groupLevel);
				}
				spec.groupLevel = max + 1;
			}
		} else {
			spec.groupLevel = -1;
			renumberGroups();
		}
	}

	private void renumberGroups() {
		List<ColumnSpec> grouped = new ArrayList<ColumnSpec>();
		for (ColumnSpec s : specs) {
			if (s.groupLevel >= 0) {
				grouped.add(s);
			}
		}
		grouped.sort((a, b) -> Integer.compare(a.groupLevel, b.groupLevel));
		for (int i = 0; i < grouped.size(); i++) {
			grouped.get(i).groupLevel = i;
		}
	}

	private void moveRow(int direction) {
		int row = table.getSelectedRow();
		int target = row + direction;
		if (row < 0 || target < 0 || target >= specs.size()) {
			return;
		}
		ColumnSpec moved = specs.remove(row);
		specs.add(target, moved);
		refreshModel();
		table.setRowSelectionInterval(target, target);
	}

	private void moveGroupLevel(int direction) {
		int row = table.getSelectedRow();
		if (row < 0 || row >= specs.size()) {
			return;
		}
		ColumnSpec selected = specs.get(row);
		if (selected.groupLevel < 0) {
			return;
		}
		for (ColumnSpec s : specs) {
			if (s != selected && s.groupLevel == selected.groupLevel + direction) {
				s.groupLevel = selected.groupLevel;
				selected.groupLevel += direction;
				refreshGroupLevels();
				return;
			}
		}
	}

	private void setAllShown(boolean shown) {
		for (ColumnSpec spec : specs) {
			spec.show = shown;
		}
		refreshModel();
	}

	private void equalizeWidths() {
		if (specs.isEmpty()) {
			return;
		}
		int width = Math.max(1, Globals.getContentWidthPx() / specs.size());
		for (ColumnSpec spec : specs) {
			spec.widthPx = width;
		}
		refreshModel();
	}
}
