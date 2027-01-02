package projektant;

import java.awt.Color;
import java.awt.Component;
import java.awt.FlowLayout;
import java.awt.Graphics;
import java.awt.GraphicsEnvironment;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.FocusEvent;
import java.awt.event.FocusListener;
import java.awt.event.KeyEvent;
import java.awt.event.KeyListener;
import java.io.File;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JColorChooser;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JLayeredPane;
import javax.swing.JOptionPane;
import javax.swing.JScrollPane;
import javax.swing.JTextPane;
import javax.swing.ScrollPaneConstants;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;

import projektant.component.ChartComponent;
import projektant.component.helpers.ComponentsInterface;
import projektant.component.helpers.ZIndexComparator;
import projektant.enums.BandType;
import projektant.enums.Directions;
import projektant.services.AppProperties;
import projektant.services.FieldFormatter;
import projektant.services.FilesService;
import projektant.services.UndoService;
import projektant.types.ComponentBorder;
import projektant.types.ComponentFunction;
import projektant.windows.SqlFieldDescriptionWindow;
import projektant.windows.SqlSelectResultWindow;
import projektant.windows.TextEditorWindow;
import projektant.windows.TextEditorWindow.EditorWindowType;

public class PropertiesPanel {
	private static JButton btnBorderUp, btnBorderDown, btnBorderLeft, btnBorderRight;
	private static ComponentBorder borderUp, borderDown, borderLeft, borderRight;
	private static TextEdit activeEdit;

	/** A text field edit bound to the selection/band that was active when the field was created. */
	private static class TextEdit {
		final JTextPane field;
		final List<ComponentsInterface> selection;
		final Band band;
		final String unit;
		Runnable focusLostCommit;
		String committedText;
		boolean disposed;

		TextEdit(JTextPane field) {
			this.field = field;
			this.selection = new ArrayList<ComponentsInterface>(Globals.selectionList);
			this.band = Globals.activeBand;
			this.unit = AppProperties.properties.getProperty("UNIT");
			this.committedText = field.getText();
		}

		void commit(Runnable action) {
			if (disposed || activeEdit != this || action == null) {
				return;
			}
			String current = field.getText();
			if (current.equals(committedText)) {
				return;
			}
			action.run();
			committedText = field.getText();
		}
	}

	private static void activateEdit(TextEdit edit) {
		if (activeEdit != null && activeEdit != edit) {
			commitPendingEdit();
		}
		activeEdit = edit;
	}

	/** Commits the pending text field edit before the properties panel is rebound to another selection. */
	public static void commitPendingEdit() {
		TextEdit edit = activeEdit;
		if (edit != null) {
			edit.commit(edit.focusLostCommit);
			edit.disposed = true;
			activeEdit = null;
		}
	}

	static void addControlPanelBorderSelector(ComponentBorder u, ComponentBorder d, ComponentBorder l,
			ComponentBorder r) {
		JLabel lab = new JLabel(Globals.trans.getString("BORDERS"));
		JButton btnc = new JButton();
		JTextPane fieldWidth = new JTextPane();
		lab.setSize(290, Globals.TEXT_FIELD_HEIGHT);
		lab.setPreferredSize(lab.getSize());
		lab.setHorizontalAlignment(SwingConstants.CENTER);
		PMainWindow.propertiesPanel.add(lab);
		borderUp = u;
		borderDown = d;
		borderLeft = l;
		borderRight = r;
		btnBorderUp = new JButton() {
			@Override
			protected void paintComponent(Graphics g) {
				super.paintComponent(g);
				if (borderUp.acive) {
					g.setColor(borderUp.color);
					g.fillRect(0, this.getHeight() / 2, this.getWidth(), borderUp.width);
				}
			}
		};
		btnBorderUp.setSize(290, Globals.TEXT_FIELD_HEIGHT);
		btnBorderUp.setPreferredSize(btnBorderUp.getSize());
		btnBorderUp.setBorder(Globals.borderDefault);
		btnBorderUp.setBackground(Color.white);
		PMainWindow.propertiesPanel.add(btnBorderUp);
		btnBorderUp.addActionListener(new ActionListener() {
			@Override
			public void actionPerformed(ActionEvent e) {
				UndoService.execute(() -> {
					ComponentBorder cb = new ComponentBorder();
					cb.acive = !borderUp.acive;
					cb.color = btnc.getBackground();
					cb.width = Integer.parseInt(fieldWidth.getText());
					Globals.lastBorderSet = Directions.UP;
					for (ComponentsInterface l : Globals.selectionList) {
						l.setUpBorder(cb);
					}
					borderUp = cb;
					Globals.content.repaint();
					btnBorderUp.repaint();
				});
			}
		});
		btnBorderLeft = new JButton() {
			@Override
			protected void paintComponent(Graphics g) {
				super.paintComponent(g);
				if (borderLeft.acive) {
					g.setColor(borderLeft.color);
					g.fillRect(this.getWidth() / 2, 0, borderLeft.width, this.getHeight());
				}
			}
		};
		btnBorderLeft.setSize(Globals.TEXT_FIELD_HEIGHT, Globals.TEXT_FIELD_HEIGHT * 2 + 2 * Globals.VERTIVAL_SPACE_BETWEEN_FIELDS);
		btnBorderLeft.setPreferredSize(btnBorderLeft.getSize());
		btnBorderLeft.setBorder(Globals.borderDefault);
		btnBorderLeft.setBackground(Color.white);
		PMainWindow.propertiesPanel.add(btnBorderLeft);
		btnBorderLeft.addActionListener(new ActionListener() {
			@Override
			public void actionPerformed(ActionEvent e) {
				UndoService.execute(() -> {
					ComponentBorder cb = new ComponentBorder();
					cb.acive = !borderLeft.acive;
					cb.color = btnc.getBackground();
					cb.width = Integer.parseInt(fieldWidth.getText());
					Globals.lastBorderSet = Directions.LEFT;
					for (ComponentsInterface l : Globals.selectionList) {
						l.setLeftBorder(cb);
					}
					borderLeft = cb;
					Globals.content.repaint();
					btnBorderLeft.repaint();
				});
			}
		});
		JLayeredPane midFields = new JLayeredPane();
		midFields.setLayout(new FlowLayout());
		((FlowLayout) midFields.getLayout()).setVgap(0);
		midFields.setSize(280 - (Globals.TEXT_FIELD_HEIGHT * 2), Globals.TEXT_FIELD_HEIGHT * 2 + 2 * Globals.VERTIVAL_SPACE_BETWEEN_FIELDS);
		midFields.setPreferredSize(midFields.getSize());
		btnc.setText(Globals.trans.getString("COLOR"));
		btnc.setSize(270 - (Globals.TEXT_FIELD_HEIGHT * 2), Globals.TEXT_FIELD_HEIGHT);
		btnc.setPreferredSize(btnc.getSize());
		Color col;
		int width = 1;
		switch (Globals.lastBorderSet) {
		case UP:
			col = u.color;
			width = u.width;
			break;
		case DOWN:
			col = d.color;
			width = d.width;
			break;
		case LEFT:
			col = l.color;
			width = l.width;
			break;
		case RIGHT:
			col = r.color;
			width = r.width;
			break;
		default:
			col = (u.acive ? u.color : l.acive ? l.color : d.acive ? d.color : r.acive ? r.color : Color.black);
			width = (u.acive ? u.width : l.acive ? l.width : d.acive ? d.width : r.acive ? r.width : 1);
			break;
		}
		if ((col.getBlue() + col.getGreen() + col.getRed()) < 390 && col.getAlpha() > 80) {
			btnc.setForeground(Color.WHITE);
		} else {
			btnc.setForeground(Color.BLACK);
		}
		btnc.setBackground(col);
		midFields.add(btnc);
		btnc.addActionListener(new ActionListener() {
			@Override
			public void actionPerformed(ActionEvent e) {
				Color newColor = JColorChooser.showDialog(PMainWindow.propertiesPanel, Globals.trans.getString("COLOR"), col);
				if (newColor != null) {
					btnc.setBackground(newColor);
					if ((newColor.getBlue() + newColor.getGreen() + newColor.getRed()) < 390
							&& newColor.getAlpha() > 80) {
						btnc.setForeground(Color.WHITE);
					} else {
						btnc.setForeground(Color.BLACK);
					}
				}
			}
		});
		lab = new JLabel(Globals.trans.getString("WIDTH"));
		lab.setSize(140, Globals.TEXT_FIELD_HEIGHT);
		lab.setPreferredSize(lab.getSize());
		lab.setHorizontalAlignment(SwingConstants.LEFT);
		midFields.add(lab);
		fieldWidth.setSize(Globals.SMALL_TEXT_FIELD_WIDTH, Globals.TEXT_FIELD_HEIGHT);
		fieldWidth.setPreferredSize(fieldWidth.getSize());
		fieldWidth.setText(Integer.toString(width));
		midFields.add(fieldWidth);
		PMainWindow.propertiesPanel.add(midFields);
		btnBorderRight = new JButton() {
			@Override
			protected void paintComponent(Graphics g) {
				super.paintComponent(g);
				if (borderRight.acive) {
					g.setColor(borderRight.color);
					g.fillRect(this.getWidth() / 2, 0, borderRight.width, this.getHeight());
				}
			}
		};
		btnBorderRight.setSize(Globals.TEXT_FIELD_HEIGHT, Globals.TEXT_FIELD_HEIGHT * 2 + 2 * Globals.VERTIVAL_SPACE_BETWEEN_FIELDS);
		btnBorderRight.setPreferredSize(btnBorderRight.getSize());
		btnBorderRight.setBorder(Globals.borderDefault);
		btnBorderRight.setBackground(Color.white);
		PMainWindow.propertiesPanel.add(btnBorderRight);
		btnBorderRight.addActionListener(new ActionListener() {
			@Override
			public void actionPerformed(ActionEvent e) {
				UndoService.execute(() -> {
					ComponentBorder cb = new ComponentBorder();
					cb.acive = !borderRight.acive;
					cb.color = btnc.getBackground();
					cb.width = Integer.parseInt(fieldWidth.getText());
					Globals.lastBorderSet = Directions.RIGHT;
					for (ComponentsInterface l : Globals.selectionList) {
						l.setRightBorder(cb);
						((Component) l).repaint();
					}
					borderRight = cb;
					btnBorderRight.repaint();
					Globals.content.repaint();
				});
			}
		});
		btnBorderDown = new JButton() {
			@Override
			protected void paintComponent(Graphics g) {
				super.paintComponent(g);
				if (borderDown.acive) {
					g.setColor(borderDown.color);
					g.fillRect(0, this.getHeight() / 2, this.getWidth(), borderDown.width);
				}
			}
		};
		btnBorderDown.setSize(290, Globals.TEXT_FIELD_HEIGHT);
		btnBorderDown.setPreferredSize(btnBorderDown.getSize());
		btnBorderDown.setBorder(Globals.borderDefault);
		btnBorderDown.setBackground(Color.white);
		PMainWindow.propertiesPanel.add(btnBorderDown);
		btnBorderDown.addActionListener(new ActionListener() {
			@Override
			public void actionPerformed(ActionEvent e) {
				UndoService.execute(() -> {
					ComponentBorder cb = new ComponentBorder();
					cb.acive = !borderDown.acive;
					cb.color = btnc.getBackground();
					cb.width = Integer.parseInt(fieldWidth.getText());
					Globals.lastBorderSet = Directions.DOWN;
					for (ComponentsInterface l : Globals.selectionList) {
						l.setDownBorder(cb);
						((Component) l).repaint();
					}
					borderDown = cb;
					btnBorderDown.repaint();
					Globals.content.repaint();
				});
			}
		});

	}
	static void addControlPanelCheckBox(final String text, final int labLength, final int labHeigth, JCheckBox field,
			final int fieldLength, final int fieldHeight, Boolean fieldValue, Method fieldMethod) {
		addControlPanelCheckBox(text, labLength, labHeigth, field, fieldLength, fieldHeight, fieldValue, fieldMethod, false);
	}
	static void addControlPanelCheckBox(final String text, final int labLength, final int labHeigth, JCheckBox field,
			final int fieldLength, final int fieldHeight, Boolean fieldValue, Method fieldMethod, boolean isBand) {
		JLabel lab = new JLabel(text);
		lab.setSize(labLength, labHeigth);
		lab.setPreferredSize(lab.getSize());
		PMainWindow.propertiesPanel.add(lab);
		field.setSize(fieldLength, fieldHeight);
		field.setPreferredSize(field.getSize());
		field.setSelected(fieldValue);
		PMainWindow.propertiesPanel.add(field);
		field.addActionListener(new ActionListener() {
			@Override
			public void actionPerformed(ActionEvent e) {
				UndoService.execute(() -> {
					Boolean val;
					val = field.isSelected();
					if (isBand) {
						try {
							fieldMethod.invoke(Globals.activeBand, val);
						} catch (IllegalAccessException | IllegalArgumentException | InvocationTargetException e1) {
							e1.printStackTrace();
						}
					} else {
						for (ComponentsInterface l : Globals.selectionList) {
							try {
								fieldMethod.invoke(l, val);
							} catch (IllegalAccessException | IllegalArgumentException | InvocationTargetException e1) {
								e1.printStackTrace();
							}
						}
					}
					field.setSelected(val);
					Globals.content.repaint();
				});
			}
		});
	}
	static void addControlPanelColorChooser(final String text, final int labLength, final int labHeigth,
			JButton button, Color fieldValue, Method fieldMethod) {
		button.setText(text);
		button.setSize(labLength, labHeigth);
		button.setPreferredSize(button.getSize());
		button.setBackground(fieldValue);
		if ((fieldValue.getBlue() + fieldValue.getGreen() + fieldValue.getRed()) < 390 && fieldValue.getAlpha() > 80) {
			button.setForeground(Color.WHITE);
		} else {
			button.setForeground(Color.BLACK);
		}
		PMainWindow.propertiesPanel.add(button);
		button.addActionListener(new ActionListener() {
			@Override
			public void actionPerformed(ActionEvent e) {
				Color newColor = JColorChooser.showDialog(PMainWindow.propertiesPanel, text, fieldValue);
				if (newColor != null) {
					UndoService.execute(() -> {
						for (ComponentsInterface l : Globals.selectionList) {
							try {
								fieldMethod.invoke(l, newColor);
								Globals.content.repaint(1000);
							} catch (IllegalAccessException | IllegalArgumentException | InvocationTargetException e1) {
								e1.printStackTrace();
							}
						}
						button.setBackground(newColor);
						if ((newColor.getBlue() + newColor.getGreen() + newColor.getRed()) < 390
								&& newColor.getAlpha() > 80) {
							button.setForeground(Color.WHITE);
						} else {
							button.setForeground(Color.BLACK);
						}
					});
				}
			}
		});
	}
	static void addControlPanelComboBoxField(final String text, final int labLength, final int labHeigth,
			JComboBox<String> field, String[] fieldsValuesList, final int fieldLength, final int fieldHeight,
			String fieldValue, Method fieldMethod) {
		addControlPanelComboBoxField(text, labLength, labHeigth, field, fieldsValuesList, fieldLength, fieldHeight,
				fieldValue, fieldMethod, false, false);
	}
	static void addControlPanelComboBoxField(final String text, final int labLength, final int labHeigth,
			JComboBox<String> field, String[] fieldsValuesList, final int fieldLength, final int fieldHeight,
			String fieldValue, Method fieldMethod, boolean isBand, boolean skipTrans) {
		JLabel lab = new JLabel(text);
		lab.setSize(labLength, labHeigth);
		lab.setPreferredSize(lab.getSize());
		PMainWindow.propertiesPanel.add(lab);
		field.setSize(fieldLength, fieldHeight);
		field.setPreferredSize(field.getSize());
		if (skipTrans) {
			for (String value : fieldsValuesList) {
				field.addItem(value);
			}
		} else {
			for (String value : fieldsValuesList) {
				field.addItem(Globals.trans.getString(value));
			}
		}
		field.setSelectedItem(fieldValue);
		PMainWindow.propertiesPanel.add(field);
		if(!isBand) {
			field.addActionListener(new ActionListener() {
				@Override
				public void actionPerformed(ActionEvent e) {
					UndoService.execute(() -> {
						String val;
						val = field.getSelectedItem().toString();
						for (ComponentsInterface l : Globals.selectionList) {
							try {
								fieldMethod.invoke(l, val);
							} catch (IllegalAccessException | IllegalArgumentException | InvocationTargetException e1) {
								e1.printStackTrace();
							}
						}
						field.setSelectedItem(val);
						Globals.content.repaint();
					});
				}
			});
		} else {
			field.addActionListener(new ActionListener() {
				@Override
				public void actionPerformed(ActionEvent e) {
					UndoService.execute(() -> {
						String val;
						val = field.getSelectedItem().toString();
						try {
							fieldMethod.invoke(Globals.activeBand, val);
						} catch (IllegalAccessException | IllegalArgumentException | InvocationTargetException e1) {
							e1.printStackTrace();
						}
						field.setSelectedItem(val);
					});
				}
			});
		}
	}

	/** SQL field of a chart component plus editor / result-fields / test-select buttons (mirrors the band SQL controls). */
	static JTextPane addChartSqlControls(ChartComponent chart, Method fieldMethod) {
		JTextPane sql = new JTextPane();
		addControlPanelTextField(Globals.trans.getString("SQL_QUERY"), 280, Globals.TEXT_FIELD_HEIGHT, sql, 280,
				Globals.TEXT_FIELD_HEIGHT * 3, chart.getSql(), fieldMethod, false, false, false);
		JButton editBtn = new JButton();
		editBtn.setSize(120, Globals.TEXT_FIELD_HEIGHT);
		editBtn.setPreferredSize(editBtn.getSize());
		editBtn.setText(Globals.trans.getString("SQL_EDITOR"));
		editBtn.addActionListener(_ -> {
			commitPendingEdit();
			new TextEditorWindow(EditorWindowType.CHART_SQL);
		});
		PMainWindow.propertiesPanel.add(editBtn);
		JButton fieldBtn = new JButton();
		fieldBtn.setSize(120, Globals.TEXT_FIELD_HEIGHT);
		fieldBtn.setPreferredSize(fieldBtn.getSize());
		fieldBtn.setText(Globals.trans.getString("RESULT_FIELDS"));
		fieldBtn.addActionListener(_ -> {
			Globals.ConnectToDB();
			new SqlFieldDescriptionWindow(sql.getText());
		});
		PMainWindow.propertiesPanel.add(fieldBtn);
		JButton testBtn = new JButton();
		testBtn.setSize(220, Globals.TEXT_FIELD_HEIGHT);
		testBtn.setPreferredSize(testBtn.getSize());
		testBtn.setText(Globals.trans.getString("TEST_SELECT"));
		testBtn.addActionListener(_ -> {
			Globals.ConnectToDB();
			new SqlSelectResultWindow(sql.getText());
		});
		PMainWindow.propertiesPanel.add(testBtn);
		return sql;
	}

	/**
	 * Editable combo with the column names offered by the chart's own SQL
	 * ({@link Globals#getSelectDescription}). An empty entry keeps the default
	 * column (1st for the category, 2nd for the value); free text stays possible
	 * for columns not covered by the current query. Items are rebuilt when the
	 * combo gains focus, so a SQL typed into the panel field is picked up.
	 */
	static void addChartColumnCombo(ChartComponent chart, ComponentFunction cf, JTextPane sqlField, Method fieldMethod) {
		JLabel lab = new JLabel(Globals.trans.getString(cf.FieldCaption));
		lab.setSize(120, cf.LabelHeight);
		lab.setPreferredSize(lab.getSize());
		PMainWindow.propertiesPanel.add(lab);
		JComboBox<String> combo = new JComboBox<String>();
		combo.setEditable(true);
		combo.setSize(160, cf.FieldHeight);
		combo.setPreferredSize(combo.getSize());
		boolean category = "CategoryColumn".equals(cf.name);
		Runnable rebuild = () -> {
			String current = category ? chart.getCategoryColumn() : chart.getValueColumn();
			Object editorValue = combo.getEditor() != null ? combo.getEditor().getItem() : null;
			if (combo.getItemCount() > 0 && editorValue != null && !String.valueOf(editorValue).equals(current)) {
				current = String.valueOf(editorValue);
			}
			String sqlText = sqlField != null ? sqlField.getText() : chart.getSql();
			Set<String> items = new LinkedHashSet<String>();
			items.add("");
			if (sqlText != null && !sqlText.trim().isEmpty()) {
				Globals.ConnectToDB();
				for (projektant.types.DBField dbf : Globals.getSelectDescription(sqlText)) {
					if (dbf.Name != null && !dbf.Name.isEmpty()) {
						items.add(dbf.Name);
					}
				}
			}
			if (current != null && !current.isEmpty()) {
				boolean present = false;
				for (String item : items) {
					if (item.equalsIgnoreCase(current)) {
						present = true;
						break;
					}
				}
				if (!present) {
					items.add(current);
				}
			}
			combo.removeAllItems();
			for (String item : items) {
				combo.addItem(item);
			}
			combo.setSelectedItem(current == null ? "" : current);
		};
		rebuild.run();
		FocusListener rebuildOnFocus = new FocusListener() {
			@Override
			public void focusGained(FocusEvent e) {
				rebuild.run();
			}

			@Override
			public void focusLost(FocusEvent e) {
			}
		};
		combo.addFocusListener(rebuildOnFocus);
		// an editable combo box gives focus to its editor component, not to the combo itself
		if (combo.getEditor() != null && combo.getEditor().getEditorComponent() != null) {
			combo.getEditor().getEditorComponent().addFocusListener(rebuildOnFocus);
		}
		combo.addActionListener(_ -> {
			Object selected = combo.getSelectedItem();
			String val = selected == null ? "" : selected.toString();
			String current = category ? chart.getCategoryColumn() : chart.getValueColumn();
			if (val.equals(current)) {
				return;
			}
			UndoService.execute(() -> {
				for (ComponentsInterface l : Globals.selectionList) {
					try {
						fieldMethod.invoke(l, val);
					} catch (IllegalAccessException | IllegalArgumentException | InvocationTargetException e1) {
						e1.printStackTrace();
					}
				}
				Globals.content.repaint();
			});
		});
		PMainWindow.propertiesPanel.add(combo);
	}

	static void addControlPanelFileChooser(final String text, final int labLength, final int labHeigth,
			JButton field,final int fieldLength, final int fieldHeight, Method fieldMethod) {
		field.setText(text);
		field.setSize(labLength, labHeigth);
		field.setPreferredSize(field.getSize());
		PMainWindow.propertiesPanel.add(field);
		field.addActionListener(new ActionListener() {
			@Override
			public void actionPerformed(ActionEvent e) {
				File file = FilesService.OpenGraphicFile();
				if (file != null) {
					UndoService.execute(() -> {
						for (ComponentsInterface l : Globals.selectionList) {
							try {
								fieldMethod.invoke(l, file.toPath());
								Globals.content.repaint(1000);
							} catch (IllegalAccessException | IllegalArgumentException | InvocationTargetException e1) {
								e1.printStackTrace();
							}
						}
					});
				}
			}
		});
	}
	static void addControlPanelTextField(final String text, final int labLength, final int labHeigth, JTextPane field,
			final int fieldLength, final int fieldHeight, String fieldValue, Method fieldMethod, boolean is_band, boolean calcUnit, boolean bandCorrection) {
		addControlPanelTextField(text, labLength, labHeigth, field, fieldLength, fieldHeight, fieldValue, fieldMethod,
				SwingConstants.LEFT, is_band, calcUnit, bandCorrection);
	}
	static void addControlPanelTextField(final String text, final int labLength, final int labHeigth, JTextPane field,
			final int fieldLength, final int fieldHeight, String fieldValue, Method fieldMethod, int alighment, boolean is_band, boolean calcUnit, boolean bandCorrection) {
		JLabel lab = new JLabel(text);
		lab.setSize(labLength, labHeigth);
		lab.setPreferredSize(lab.getSize());
		lab.setHorizontalAlignment(alighment);
		PMainWindow.propertiesPanel.add(lab);
		field.setSize(fieldLength, fieldHeight);
		field.setPreferredSize(field.getSize());
		field.setText(fieldValue);
		@SuppressWarnings("rawtypes")
		Class[] parameterTypes = fieldMethod.getParameterTypes();
		if (parameterTypes[0] == String.class && fieldHeight > Globals.TEXT_FIELD_HEIGHT) {
			JScrollPane scroll = new JScrollPane(field, ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED, ScrollPaneConstants.HORIZONTAL_SCROLLBAR_AS_NEEDED);
			scroll.setViewportView(field);
			scroll.setSize(fieldLength, fieldHeight);
			scroll.setPreferredSize(scroll.getSize());
			PMainWindow.propertiesPanel.add(scroll);
		}else{
			PMainWindow.propertiesPanel.add(field);
		}
		final TextEdit edit = new TextEdit(field);
		if(is_band) {
			final Band targetBand = edit.band;
			edit.focusLostCommit = () -> UndoService.execute(() -> {
				if(targetBand != null)
				{
					String val;
					val = field.getText();
					try {
						if (parameterTypes[0] == int.class) {
							try {
								double px = Double.parseDouble(val);
								if(calcUnit) {
									px = calcUnitToPx(px, edit.unit);
								}
								fieldMethod.invoke(targetBand, (int)px);
								Method get = Band.class.getMethod(fieldMethod.getName().replace("set", "get"));
								px = calcPxToUnit((int) get.invoke(targetBand), edit.unit);
								if("px".equals(edit.unit)) {
									val = Integer.toString((int)px);
								} else {
									val = Double.toString(px);
								}
								field.setText(val);
							} catch (NoSuchMethodException | SecurityException e1) {
								e1.printStackTrace();
							}
						} else if(parameterTypes[0] == float.class) {
							fieldMethod.invoke(targetBand, Float.parseFloat(val));
						} else {
							fieldMethod.invoke(targetBand, val);
						}
						if("setHeight".equals(fieldMethod.getName()) || "setY".equals(fieldMethod.getName())) {
							Globals.setPages(true);
						}
					} catch (IllegalAccessException | IllegalArgumentException | InvocationTargetException e1) {
						e1.printStackTrace();
					}
				}
			});
			field.addFocusListener(new FocusListener() {
				@Override
				public void focusGained(FocusEvent e) { activateEdit(edit); }
				@Override
				public void focusLost(FocusEvent e) { edit.commit(edit.focusLostCommit); }
			});
			field.addKeyListener(new KeyListener() {
				@Override
				public void keyPressed(KeyEvent e) {}
				@Override
				public void keyReleased(KeyEvent e) {
					if (e.getKeyCode() == 10) {
						edit.commit(() -> UndoService.execute(() -> {
							String val;
							val = field.getText();
							try {
								if (parameterTypes[0] == int.class) {
									val = val.replace(""+(char)10, "");
									try {
										double px = Double.parseDouble(val);
										if(calcUnit) {
											px = calcUnitToPx(px, edit.unit);
										}
										fieldMethod.invoke(targetBand, (int)px);
										Method get = Band.class.getMethod(fieldMethod.getName().replace("set", "get"));
										px = calcPxToUnit((int) get.invoke(targetBand), edit.unit);
										if("px".equals(edit.unit)) {
											val = Integer.toString((int)px);
										}else {
											val = Double.toString(px);
										}
										field.setText(val);
									} catch (NoSuchMethodException | SecurityException e1) {
										e1.printStackTrace();
									}
								} else if(parameterTypes[0] == float.class) {
									fieldMethod.invoke(targetBand, Float.parseFloat(val));
								}
								if("setHeight".equals(fieldMethod.getName()) || "setY".equals(fieldMethod.getName())) {
									Globals.setPages(true);
								}
							} catch (IllegalAccessException | IllegalArgumentException | InvocationTargetException e1) {
								e1.printStackTrace();
							}
							field.setText(val);
						}));
					}
				}
				@Override
				public void keyTyped(KeyEvent e) {}
			});
		} else {
			final List<ComponentsInterface> selection = edit.selection;
			final String[] lastValidValue = { fieldValue == null ? "" : fieldValue };
			edit.focusLostCommit = () -> UndoService.execute(() -> {
				String val;
				val = field.getText();
				if (!validateFormatValue(fieldMethod, val)) {
					field.setText(lastValidValue[0]);
					return;
				}
				if (isFormatMethod(fieldMethod)) {
					lastValidValue[0] = val;
				}
				for (ComponentsInterface l : selection) {
					try {
						if (parameterTypes[0] == int.class) {
							val = val.replace(""+(char)10, "");
							Band band = null;
							int correction = 0;
							if (bandCorrection) {
								band = l.getBand();
								if(band != null) {
									correction = band.getY();
								}
							}
							double px = Double.parseDouble(val)+correction;
							if(calcUnit) {
								px = calcUnitToPx(px, edit.unit);
							}
							fieldMethod.invoke(l, (int)px);
							if(band != null) {
								try {
									Method get = ComponentsInterface.class.getMethod(fieldMethod.getName().replace("set", "get"));
									band = l.getBand();
									if(band != null) {
										correction = band.getY();
									} else {
										correction = 0;
									}
									px = calcPxToUnit((int) get.invoke(l)-correction, edit.unit);
									if("px".equals(edit.unit)) {
										val = Integer.toString((int)px);
									} else {
										val = Double.toString(px);
									}
									field.setText(val);
								} catch (NoSuchMethodException e1) {
									e1.printStackTrace();
								}
							}
						} else if(parameterTypes[0] == float.class) {
							fieldMethod.invoke(l, Float.parseFloat(val));
						}
						else {
							fieldMethod.invoke(l, val);
						}
					} catch (IllegalAccessException | IllegalArgumentException | InvocationTargetException e1) {
						e1.printStackTrace();
					}
				}
				Globals.content.repaint();
			});
			field.addFocusListener(new FocusListener() {
				@Override
				public void focusGained(FocusEvent e) { activateEdit(edit); }
				@Override
				public void focusLost(FocusEvent e) { edit.commit(edit.focusLostCommit); }
			});
			field.addKeyListener(new KeyListener() {
				@Override
				public void keyPressed(KeyEvent e) {}
				@Override
				public void keyReleased(KeyEvent e) {
					if (e.getKeyCode() == 10) {
						edit.commit(() -> UndoService.execute(() -> {
							String val;
							val = field.getText();
							val = val.replace(""+(char)10, "");
							if (!validateFormatValue(fieldMethod, val)) {
								field.setText(lastValidValue[0]);
								return;
							}
							if (isFormatMethod(fieldMethod)) {
								lastValidValue[0] = val;
							}
							for (ComponentsInterface l : selection) {
								try {
									if (parameterTypes[0] == int.class) {
										int correction = 0;
										Band band = null;
										if (bandCorrection) {
											band = l.getBand();
											if(band != null) {
												correction = band.getY();
											}
											double px = Double.parseDouble(val)+correction;
											if(calcUnit) {
												px = calcUnitToPx(px, edit.unit);
											}
											fieldMethod.invoke(l, (int)px);
											try {
												Method get = ComponentsInterface.class.getMethod(fieldMethod.getName().replace("set", "get"));
												band = l.getBand();
												if(band != null && bandCorrection) {
													correction = band.getY();
												} else {
													correction = 0;
												}
												px = calcPxToUnit((int) get.invoke(l)-correction, edit.unit);
												if("px".equals(edit.unit)) {
													val = Integer.toString((int)px);
												} else {
													val = Double.toString(px);
												}
												field.setText(val);
											} catch (NoSuchMethodException e1) {
												e1.printStackTrace();
											}
										} else {
											double px = Double.parseDouble(val);
											if(calcUnit) {
												px = calcUnitToPx(px, edit.unit);
											}
											fieldMethod.invoke(l, (int)px);
											field.setText(val);
										}
									} else if(parameterTypes[0] == float.class) {
										fieldMethod.invoke(l, Float.parseFloat(val));
									} else if (parameterTypes[0] == String.class && isFormatMethod(fieldMethod)) {
										fieldMethod.invoke(l, val);
									}
								} catch (IllegalAccessException | IllegalArgumentException | InvocationTargetException | SecurityException e1) {
									e1.printStackTrace();
								}
							}
							Globals.content.repaint();
						}));
					}
				}
				@Override
				public void keyTyped(KeyEvent e) {}
			});
		}
	}
	private static boolean isFormatMethod(Method method) {
		return "setDateFormat".equals(method.getName()) || "setNumberFormat".equals(method.getName());
	}
	private static boolean validateFormatValue(Method method, String value) {
		boolean valid;
		if ("setDateFormat".equals(method.getName())) {
			valid = FieldFormatter.isValidDateFormat(value);
		} else if ("setNumberFormat".equals(method.getName())) {
			valid = FieldFormatter.isValidNumberFormat(value);
		} else {
			return true;
		}
		if (!valid) {
			JOptionPane.showMessageDialog(PMainWindow.propertiesPanel,
					Globals.trans.getString("INVALID_FORMAT"),
					Globals.trans.getString("COMPONENT_PROPERTIES"), JOptionPane.WARNING_MESSAGE);
		}
		return valid;
	}
	static void addControlPanelZField(JTextPane field) {
		JLabel lab = new JLabel(Globals.trans.getString("Z_ORDER"));
		lab.setSize(140, Globals.TEXT_FIELD_HEIGHT);
		lab.setPreferredSize(lab.getSize());
		lab.setHorizontalAlignment(SwingConstants.LEFT);
		PMainWindow.propertiesPanel.add(lab);
		field.setSize(Globals.SMALL_TEXT_FIELD_WIDTH, Globals.TEXT_FIELD_HEIGHT);
		field.setPreferredSize(field.getSize());
		field.setText(Integer.toString(Globals.content.getComponentZOrder((Component) Globals.activeComponent)));
		PMainWindow.propertiesPanel.add(field);
		field.addKeyListener(new KeyListener() {
			@Override
			public void keyPressed(KeyEvent e) {}
			@SuppressWarnings("unchecked")
			@Override
			public void keyReleased(KeyEvent e) {
				if (e.getKeyCode() == 10) {
					UndoService.execute(() -> {
						String val = field.getText();
						val = val.substring(0, val.length() - 1);
						int zOrder = Integer.parseInt(val);
						int cCount = Globals.content.getComponentCount() - 3;
						if (zOrder > cCount) {
							zOrder = cCount;
							val = Integer.toString(zOrder);
						} else {
							if (zOrder < 0) {
								zOrder = 0;
								val = "0";
							}
						}
						Globals.content.setComponentZOrder((Component) Globals.activeComponent, zOrder);
						Band b = Globals.activeComponent.getBand();
						b.componentsList.sort(new ZIndexComparator());
						field.setText(val);
						Globals.content.repaint();
					});
				}
			}
			@Override
			public void keyTyped(KeyEvent e) {}
		});
	}
	private static double calcPxToUnit(int px) {
		return calcPxToUnit(px, AppProperties.properties.getProperty("UNIT"));
	}
	private static double calcPxToUnit(int px, String type) {
		double unit;
		switch(type) {
		case "mm":
			unit =  Math.round(px)/ 5.0;
			break;
		case "cm":
			unit =  Math.round(px)/ 50.0;
			break;
		case "px":
		default:
			unit = (double)px;
			break;
		}
		return unit;
	}
	private static int calcUnitToPx(double unit, String type) {
		int px;
		switch(type) {
		case "mm":
			px = (int)(unit*5);
			break;
		case "cm":
			px = (int)(unit*50);
			break;
		case "px":
		default:
			px = (int)unit;
			break;
		}
		return px;
	}
	public static void setPropertiesPanel()
			throws IllegalAccessException, IllegalArgumentException, InvocationTargetException {
		commitPendingEdit();
		boolean text = true, rotation = true, verticalAlignment = true, horizontalAlignment = true, font = true,
				border = true, background = true, foreground = true, valueFormat = true;
		PMainWindow.propertiesPanel.removeAll();
		List<ComponentFunction> componentFunctions = new ArrayList<ComponentFunction>();
		ComponentFunction[] funcList;
		boolean firstComponent = true;
		Band band;
		int correction;
		for (ComponentsInterface l : Globals.selectionList) {
			funcList = l.GetComponentFunctions();
			if (text)
				text = l.gotText();
			if (valueFormat)
				valueFormat = l.gotValueFormat();
			if (rotation)
				rotation = l.gotRotation();
			if (verticalAlignment)
				verticalAlignment = l.gotVerticalAlignment();
			if (horizontalAlignment)
				horizontalAlignment = l.gotHorizontalAlignment();
			if (font)
				font = l.gotFont();
			if (border)
				border = l.gotBorder();
			if (background)
				background = l.gotBackground();
			if (foreground)
				foreground = l.gotForeground();
			if (firstComponent) {
				firstComponent = false;
				for (ComponentFunction cf : funcList) {
					componentFunctions.add(cf);
				}
			} else {
				for (Iterator<ComponentFunction> it = componentFunctions.iterator(); it.hasNext();) {
					ComponentFunction next = it.next();
					boolean gotIt = false;
					for (int i = 0; i < funcList.length; i++) {
						if (next.equals(funcList[i])) {
							gotIt = true;
							break;
						}
					}
					if (!gotIt) {
						it.remove();
					}
				}
			}
		}
		if (Globals.activeComponent != null) {
			@SuppressWarnings("rawtypes")
			Class[] parameterTypes = new Class[1];
			Method method = null;
			parameterTypes[0] = String.class;
			if (Globals.selectionList.size() == 1) {
				try {
					method = ComponentsInterface.class.getMethod("setName", parameterTypes);
				} catch (NoSuchMethodException | SecurityException e) {
					e.printStackTrace();
				}
				addControlPanelTextField(Globals.trans.getString("NAME"), 60, Globals.TEXT_FIELD_HEIGHT, new JTextPane(), 225,
						Globals.TEXT_FIELD_HEIGHT, Globals.activeComponent.getName(), method, false, false, false);
			}
			if (text) {
				parameterTypes[0] = String.class;
				try {
					method = ComponentsInterface.class.getMethod("setText", parameterTypes);
				} catch (NoSuchMethodException | SecurityException e) {
					e.printStackTrace();
				}
				addControlPanelTextField(Globals.trans.getString("TEXT"), 290, Globals.TEXT_FIELD_HEIGHT, new JTextPane(), 290,
						Globals.TEXT_FIELD_HEIGHT * 4, Globals.activeComponent.getText(), method, SwingConstants.CENTER, false, false, false);
			}
			if (valueFormat) {
				parameterTypes[0] = String.class;
				try {
					method = ComponentsInterface.class.getMethod("setDateFormat", parameterTypes);
				} catch (NoSuchMethodException | SecurityException e) {
					e.printStackTrace();
				}
				addControlPanelTextField(Globals.trans.getString("DATE_FORMAT"), 110, Globals.TEXT_FIELD_HEIGHT,
						new JTextPane(), 160, Globals.TEXT_FIELD_HEIGHT, Globals.activeComponent.getDateFormat(), method,
						false, false, false);
				try {
					method = ComponentsInterface.class.getMethod("setNumberFormat", parameterTypes);
				} catch (NoSuchMethodException | SecurityException e) {
					e.printStackTrace();
				}
				addControlPanelTextField(Globals.trans.getString("NUMBER_FORMAT"), 110, Globals.TEXT_FIELD_HEIGHT,
						new JTextPane(), 160, Globals.TEXT_FIELD_HEIGHT, Globals.activeComponent.getNumberFormat(), method,
						false, false, false);
			}
			parameterTypes[0] = int.class;
			try {
				method = ComponentsInterface.class.getMethod("setWidth", parameterTypes);
			} catch (NoSuchMethodException | SecurityException e) {
				e.printStackTrace();
			}
			String val = "";
			double px = calcPxToUnit((int) Globals.activeComponent.getWidth());
			if("px".equals(AppProperties.properties.getProperty("UNIT"))) {
				val = Integer.toString((int)px);
			} else {
				val = Double.toString(px);
			}
			addControlPanelTextField(Globals.trans.getString("WIDTH"), 50, Globals.TEXT_FIELD_HEIGHT, new JTextPane(),
					Globals.SMALL_TEXT_FIELD_WIDTH, Globals.TEXT_FIELD_HEIGHT, val, method, false, true, false);
			try {
				method = ComponentsInterface.class.getMethod("setHeight", parameterTypes);
			} catch (NoSuchMethodException | SecurityException e) {
				e.printStackTrace();
			}
			val = "";
			px = calcPxToUnit((int) Globals.activeComponent.getHeight());
			if("px".equals(AppProperties.properties.getProperty("UNIT"))) {
				val = Integer.toString((int)px);
			} else {
				val = Double.toString(px);
			}
			addControlPanelTextField(Globals.trans.getString("HEIGHT"), 50, Globals.TEXT_FIELD_HEIGHT, new JTextPane(),
					Globals.SMALL_TEXT_FIELD_WIDTH, Globals.TEXT_FIELD_HEIGHT, val, method, false, true, false);
			band = Globals.activeComponent.getBand();
			if(band != null) {
				correction = band.getY();
			} else {
				correction = 0;
			}
			parameterTypes[0] = int.class;
			try {
				method = ComponentsInterface.class.getMethod("setY", parameterTypes);
			} catch (NoSuchMethodException | SecurityException e) {
				e.printStackTrace();
			}
			val = "";
			px = calcPxToUnit((int) Globals.activeComponent.getY()-correction);
			if("px".equals(AppProperties.properties.getProperty("UNIT"))) {
				val = Integer.toString((int)px);
			} else {
				val = Double.toString(px);
			}
			addControlPanelTextField(Globals.trans.getString("TOP"), 50, Globals.TEXT_FIELD_HEIGHT, new JTextPane(),
					Globals.SMALL_TEXT_FIELD_WIDTH, Globals.TEXT_FIELD_HEIGHT, val, method, false, true, true);
			try {
				method = ComponentsInterface.class.getMethod("setX", parameterTypes);
			} catch (NoSuchMethodException | SecurityException e) {
				e.printStackTrace();
			}
			val = "";
			px = calcPxToUnit((int) Globals.activeComponent.getX());
			if("px".equals(AppProperties.properties.getProperty("UNIT"))) {
				val = Integer.toString((int)px);
			}else {
				val = Double.toString(px);
			}
			addControlPanelTextField(Globals.trans.getString("LEFT"), 50, Globals.TEXT_FIELD_HEIGHT, new JTextPane(),
					Globals.SMALL_TEXT_FIELD_WIDTH, Globals.TEXT_FIELD_HEIGHT, val, method, false, true, false);
			if (rotation) {
				parameterTypes[0] = int.class;
				try {
					method = ComponentsInterface.class.getMethod("setRotation", parameterTypes);
				} catch (NoSuchMethodException | SecurityException e) {
					e.printStackTrace();
				}
				addControlPanelTextField(Globals.trans.getString("ROTATION_ANGLE"), 140, Globals.TEXT_FIELD_HEIGHT,
						new JTextPane(),  Globals.SMALL_TEXT_FIELD_WIDTH, Globals.TEXT_FIELD_HEIGHT,
						Integer.toString(Globals.activeComponent.getRotation()), method, false, false, false);
			}
			if (font) {
				parameterTypes[0] = String.class;
				try {
					method = ComponentsInterface.class.getMethod("setFontName", parameterTypes);
				} catch (NoSuchMethodException | SecurityException e) {
					e.printStackTrace();
				}
				String fonts[] = GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames();
				addControlPanelComboBoxField(Globals.trans.getString("FONT_NAME"), 80, Globals.TEXT_FIELD_HEIGHT,
						new JComboBox<String>(), fonts, 200, Globals.TEXT_FIELD_HEIGHT, Globals.activeComponent.getFontName(), method, false, true);
				parameterTypes[0] = float.class;
				try {
					method = ComponentsInterface.class.getMethod("setFontSize", parameterTypes);
				} catch (NoSuchMethodException | SecurityException e) {
					e.printStackTrace();
				}
				addControlPanelTextField(Globals.trans.getString("FONT_SIZE"), 50, Globals.TEXT_FIELD_HEIGHT, new JTextPane(),
						Globals.SMALL_TEXT_FIELD_WIDTH, Globals.TEXT_FIELD_HEIGHT, Float.toString(Globals.activeComponent.getFontSize()),
						method, false, false, false);
				parameterTypes[0] = boolean.class;
				try {
					method = ComponentsInterface.class.getMethod("setFontBold", parameterTypes);
				} catch (NoSuchMethodException | SecurityException e) {
					e.printStackTrace();
				}
				addControlPanelCheckBox(Globals.trans.getString("BOLD"), 50, Globals.TEXT_FIELD_HEIGHT, new JCheckBox(),
						Globals.TEXT_FIELD_HEIGHT, Globals.TEXT_FIELD_HEIGHT, Globals.activeComponent.isFontBold(), method);
				try {
					method = ComponentsInterface.class.getMethod("setFontItalic", parameterTypes);
				} catch (NoSuchMethodException | SecurityException e) {
					e.printStackTrace();
				}
				addControlPanelCheckBox(Globals.trans.getString("ITALIC"), 50, Globals.TEXT_FIELD_HEIGHT, new JCheckBox(),
						Globals.TEXT_FIELD_HEIGHT, Globals.TEXT_FIELD_HEIGHT, Globals.activeComponent.isFontItalic(), method);
			}
			if (horizontalAlignment) {
				parameterTypes[0] = String.class;
				try {
					method = ComponentsInterface.class.getMethod("setHorizontalAlignment", parameterTypes);
				} catch (NoSuchMethodException | SecurityException e) {
					e.printStackTrace();
				}
				String alignments[] = { "A_LEFT", "A_CENTER", "A_RIGHT" };
				addControlPanelComboBoxField(Globals.trans.getString("ALIGN"), 80, Globals.TEXT_FIELD_HEIGHT,
						new JComboBox<String>(), alignments, 200, Globals.TEXT_FIELD_HEIGHT,
						Globals.activeComponent.getHorizontalAlignment(), method);
			}
			if (verticalAlignment) {
				parameterTypes[0] = String.class;
				try {
					method = ComponentsInterface.class.getMethod("setVerticalAlignment", parameterTypes);
				} catch (NoSuchMethodException | SecurityException e) {
					e.printStackTrace();
				}
				String alignments[] = { "A_TOP", "A_CENTER", "A_BOTTOM" };
				addControlPanelComboBoxField(Globals.trans.getString("VERTICAL_ALIGN"), 80, Globals.TEXT_FIELD_HEIGHT,
						new JComboBox<String>(), alignments, 200, Globals.TEXT_FIELD_HEIGHT,
						Globals.activeComponent.getVerticalAlignment(), method);
			}
			if (background) {
				parameterTypes[0] = Color.class;
				int size = 140;
				if (!foreground) {
					size = 280;
				}
				try {
					method = ComponentsInterface.class.getMethod("setBackground", parameterTypes);
				} catch (NoSuchMethodException | SecurityException e) {
					e.printStackTrace();
				}
				Color cbg = Globals.activeComponent.getBackground();
				Color c = new Color(cbg.getRed(), cbg.getGreen(), cbg.getBlue(), cbg.getAlpha());
				if (Objects.isNull(c.getRGB()))
					c = Color.WHITE;
				addControlPanelColorChooser(Globals.trans.getString("BACKGROUND"), size, Globals.TEXT_FIELD_HEIGHT,
						new JButton(), c, method);
			}
			if (foreground) {
				parameterTypes[0] = Color.class;
				int size = 140;
				if (!background) {
					size = 280;
				}
				try {
					method = ComponentsInterface.class.getMethod("setForeground", parameterTypes);
				} catch (NoSuchMethodException | SecurityException e) {
					e.printStackTrace();
				}
				Color cfg = Globals.activeComponent.getForeground();
				Color c = new Color(cfg.getRed(), cfg.getGreen(), cfg.getBlue(), cfg.getAlpha());
				addControlPanelColorChooser(Globals.trans.getString("FOREGROUND"), size, Globals.TEXT_FIELD_HEIGHT,
						new JButton(), c, method);
			}
			if (border) {
				addControlPanelBorderSelector(Globals.activeComponent.getUpBorder(), Globals.activeComponent.getDownBorder(),
						Globals.activeComponent.getLeftBorder(), Globals.activeComponent.getRightBorder());
			}
			if (Globals.selectionList.size() == 1)
				addControlPanelZField(new JTextPane());
			JTextPane chartSqlField = null;
			for (ComponentFunction cf : componentFunctions) {
				parameterTypes[0] = cf.parameterType;
				String sVal = null;
				boolean bVal = false;
				Color cVal = null;
				try {
					Method method2 = Globals.activeComponent.getClass().getMethod("get" + cf.name);
					method = Globals.activeComponent.getClass().getMethod("set" + cf.name, parameterTypes);
					try {
						if (parameterTypes[0] == float.class) {
							sVal = Float.toString((float) method2.invoke(Globals.activeComponent));
						} else {
						if (parameterTypes[0] == int.class) {
							sVal = Integer.toString((int) method2.invoke(Globals.activeComponent));
						} else {
							if (parameterTypes[0] == boolean.class) {
								bVal = (boolean) method2.invoke(Globals.activeComponent);
							} else {
								if (parameterTypes[0] == Color.class) {
									cVal = (Color) method2.invoke(Globals.activeComponent);
								} else {
									sVal = (String) method2.invoke(Globals.activeComponent);
								}
							}
						}
						}
					} catch (IllegalAccessException | IllegalArgumentException | InvocationTargetException e1) {
						e1.printStackTrace();
					}
				} catch (NoSuchMethodException | SecurityException e) {
					e.printStackTrace();
				}
				if (Globals.activeComponent instanceof ChartComponent chart) {
					if ("Sql".equals(cf.name)) {
						chartSqlField = addChartSqlControls(chart, method);
						continue;
					}
					if ("CategoryColumn".equals(cf.name) || "ValueColumn".equals(cf.name)) {
						addChartColumnCombo(chart, cf, chartSqlField, method);
						continue;
					}
				}
				switch (cf.fieldType) {
				case TEXT:
					addControlPanelTextField(Globals.trans.getString(cf.FieldCaption), cf.LabelLength, cf.LabelHeight,
							new JTextPane(), cf.FieldLength, cf.FieldHeight, sVal, method, false, false, false);
					break;
				case COMBO:
					addControlPanelComboBoxField(Globals.trans.getString(cf.FieldCaption), cf.LabelLength,
							cf.LabelHeight, new JComboBox<String>(), cf.comboList, cf.FieldLength, cf.FieldHeight, sVal,
							method);
					break;
				case CHECKBOX:
					addControlPanelCheckBox(Globals.trans.getString(cf.FieldCaption), cf.LabelLength, cf.LabelHeight,
							new JCheckBox(), cf.FieldLength, cf.FieldHeight, bVal, method);
					break;
				case COLORCHOOSER:
					addControlPanelColorChooser(Globals.trans.getString(cf.FieldCaption), cf.LabelLength,
							cf.LabelHeight, new JButton(), cVal, method);
					break;
				case GRAPHICFILE:
					parameterTypes[0] = java.nio.file.Path.class;
					try {
						method = Globals.activeComponent.getClass().getMethod("set" + cf.name, parameterTypes);
						addControlPanelFileChooser(Globals.trans.getString(cf.FieldCaption), cf.LabelLength, cf.LabelHeight,
								new JButton(), cf.FieldLength, cf.FieldHeight, method);
					} catch (NoSuchMethodException | SecurityException e) {
						e.printStackTrace();
					}
					break;
				default:
					break;
				}
			}
		} else {
			setPropertiesPanelBand();
		}
		PMainWindow.propertiesPanel.validate();
		PMainWindow.propertiesPanel.repaint();
	}
	@SuppressWarnings("unused")
	protected static void setPropertiesPanelBand() {
		commitPendingEdit();
		PMainWindow.propertiesPanel.removeAll();
		@SuppressWarnings("rawtypes")
		Class[] parameterTypes = new Class[1];
		Method method = null;
		parameterTypes[0] = String.class;
		if (Globals.activeBand != null) {
			try {
				method = Band.class.getMethod("setName", parameterTypes);
			} catch (NoSuchMethodException | SecurityException e) {
				e.printStackTrace();
			}
			addControlPanelTextField(Globals.trans.getString("NAME"), 60, Globals.TEXT_FIELD_HEIGHT, new JTextPane(), 225,
					Globals.TEXT_FIELD_HEIGHT, Globals.activeBand.getName(), method, true, false, false);
			parameterTypes[0] = String.class;
			try {
				method = Band.class.getMethod("setBandType", parameterTypes);
			} catch (NoSuchMethodException | SecurityException e) {
				e.printStackTrace();
			}
			String bandTypes [] = {Globals.trans.getString("NORMAL"), Globals.trans.getString("CHILD"), Globals.trans.getString("HEADER"), Globals.trans.getString("FOOTER"), Globals.trans.getString("PAGEH"), Globals.trans.getString("PAGEF"), Globals.trans.getString("GROUPH"), Globals.trans.getString("GROUPF")};
			addControlPanelComboBoxField(Globals.trans.getString("BAND_TYPE"), 80, Globals.TEXT_FIELD_HEIGHT,
					new JComboBox<String>(), bandTypes, 200, Globals.TEXT_FIELD_HEIGHT, Globals.activeBand.getBandType(), method, true, true);
			if (Globals.activeBand.getBandTypeEnum() == BandType.CHILD || Globals.activeBand.isGroupBand()) {
				List<String> fatherValues = new ArrayList<String>();
				fatherValues.add(Globals.trans.getString("NONE"));
				for (Band band : Globals.bandList) {
					if (band != Globals.activeBand && !band.isDescendantOf(Globals.activeBand)) {
						if (!Globals.activeBand.isGroupBand() || band.getBandTypeEnum() == BandType.NORMAL) {
							fatherValues.add(band.getName());
						}
					}
				}
				parameterTypes[0] = String.class;
				try {
					method = Band.class.getMethod("setFatherBandByName", parameterTypes);
				} catch (NoSuchMethodException | SecurityException e) {
					e.printStackTrace();
				}
				String selected = Globals.activeBand.getFatherBand() != null
						? Globals.activeBand.getFatherBand().getName() : Globals.trans.getString("NONE");
				addControlPanelComboBoxField(Globals.trans.getString("FATHER_BAND"), 120, Globals.TEXT_FIELD_HEIGHT,
						new JComboBox<String>(), fatherValues.toArray(new String[fatherValues.size()]), 165,
						Globals.TEXT_FIELD_HEIGHT, selected, method, true, true);
			}
			if (!Globals.activeBand.isGroupBand()) {
				List<String> childValues = new ArrayList<String>();
				childValues.add(Globals.trans.getString("NONE"));
				for (Band band : Globals.bandList) {
					if (band.getBandTypeEnum() == BandType.CHILD
							&& (band.getFatherBand() == null || band.getFatherBand() == Globals.activeBand)) {
						childValues.add(band.getName());
					}
				}
				parameterTypes[0] = String.class;
				try {
					method = Band.class.getMethod("setChildBandByName", parameterTypes);
				} catch (NoSuchMethodException | SecurityException e) {
					e.printStackTrace();
				}
				String selectedChild = Globals.activeBand.getChildBand() != null
						? Globals.activeBand.getChildBand().getName() : Globals.trans.getString("NONE");
				addControlPanelComboBoxField(Globals.trans.getString("CHILD_BAND"), 120, Globals.TEXT_FIELD_HEIGHT,
						new JComboBox<String>(), childValues.toArray(new String[childValues.size()]), 165,
						Globals.TEXT_FIELD_HEIGHT, selectedChild, method, true, true);
			}
			parameterTypes[0] = int.class;
			try {
				method = Band.class.getMethod("setHeight", parameterTypes);
			} catch (NoSuchMethodException | SecurityException e) {
				e.printStackTrace();
			}
			String val = "";
			double px = calcPxToUnit((int) Globals.activeBand.getHeight());
			if("px".equals(AppProperties.properties.getProperty("UNIT"))) {
				val = Integer.toString((int)px);
			} else {
				val = Double.toString(px);
			}
			addControlPanelTextField(Globals.trans.getString("HEIGHT"), 60, Globals.TEXT_FIELD_HEIGHT, new JTextPane(), 135,
					Globals.TEXT_FIELD_HEIGHT, val, method, true, true, false);
			parameterTypes[0] = boolean.class;
			try {
				method = Band.class.getMethod("setHidden", parameterTypes);
			} catch (NoSuchMethodException | SecurityException e) {
				e.printStackTrace();
			}
			addControlPanelCheckBox(Globals.trans.getString("HIDDEN"), 60, Globals.TEXT_FIELD_HEIGHT, new JCheckBox(),
					Globals.TEXT_FIELD_HEIGHT, Globals.TEXT_FIELD_HEIGHT, Globals.activeBand.isHidden(), method, true);
			if (Globals.activeBand.isGroupBand()) {
				projektant.types.DBField column = Globals.activeBand.getGroupColumn();
				String columnName = column != null && column.Name != null && !column.Name.isEmpty()
						? column.Name : Globals.trans.getString("NONE");
				JLabel info = new JLabel(Globals.trans.getString("GROUP_BY_COLUMN") + ": " + columnName);
				info.setSize(290, Globals.TEXT_FIELD_HEIGHT);
				info.setPreferredSize(info.getSize());
				PMainWindow.propertiesPanel.add(info);
			} else if (Globals.activeBand.getBandTypeEnum() == BandType.CHILD) {
				JLabel info = new JLabel(Globals.trans.getString("CHILD_DATA_INFO"));
				info.setSize(290, Globals.TEXT_FIELD_HEIGHT);
				info.setPreferredSize(info.getSize());
				PMainWindow.propertiesPanel.add(info);
			} else {
				parameterTypes[0] = String.class;
				try {
					method = Band.class.getMethod("setSql", parameterTypes);
				} catch (NoSuchMethodException | SecurityException e) {
					e.printStackTrace();
				}
				JTextPane sql = new JTextPane();
				addControlPanelTextField(Globals.trans.getString("SELECT"), 60, Globals.TEXT_FIELD_HEIGHT, sql, 225,
						Globals.TEXT_FIELD_HEIGHT*5, Globals.activeBand.getSql(), method, true, false, false);
				JButton field = new JButton();
				field.setSize(120, Globals.TEXT_FIELD_HEIGHT);
				field.setPreferredSize(field.getSize());
				field.setText(Globals.trans.getString("RESULT_FIELDS"));
				field.addActionListener(e -> {
					Globals.ConnectToDB();
					new SqlFieldDescriptionWindow(sql.getText());
				});
				PMainWindow.propertiesPanel.add(field);
				field = new JButton();
				field.setSize(120, Globals.TEXT_FIELD_HEIGHT);
				field.setPreferredSize(field.getSize());
				field.setText(Globals.trans.getString("TEST_SELECT"));
				field.addActionListener(e -> {
					Globals.ConnectToDB();
					new SqlSelectResultWindow(sql.getText());
				});
				PMainWindow.propertiesPanel.add(field);
				if (Globals.activeBand.getBandTypeEnum() == BandType.NORMAL) {
					Globals.ConnectToDB();
					List<projektant.types.DBField> available = Globals.getSelectDescription(sql.getText());
					List<String> colNames = new ArrayList<String>();
					String none = Globals.trans.getString("NONE");
					colNames.add(none);
					for (projektant.types.DBField dbf : available) {
						colNames.add(dbf.Name);
					}
					JLabel gl = new JLabel(Globals.trans.getString("GROUP_BY_COLUMN"));
					gl.setSize(290, Globals.TEXT_FIELD_HEIGHT);
					gl.setPreferredSize(gl.getSize());
					gl.setHorizontalAlignment(SwingConstants.LEFT);
					PMainWindow.propertiesPanel.add(gl);
					List<projektant.types.DBField> selectedCols = new ArrayList<projektant.types.DBField>(Globals.activeBand.getColumns());
					JLayeredPane colsPane = new JLayeredPane();
					colsPane.setLayout(new java.awt.GridLayout(0, 1, 0, 2));
					Runnable rebuild = () -> {
						colsPane.removeAll();
						for (int i = 0; i <= selectedCols.size(); i++) {
							final int idx = i;
							String current = idx < selectedCols.size() ? selectedCols.get(idx).Name : none;
							JComboBox<String> cb = new JComboBox<String>(colNames.toArray(new String[colNames.size()]));
							cb.setSelectedItem(current);
							cb.addActionListener(ev -> {
								UndoService.execute(() -> {
									String sel = (String) cb.getSelectedItem();
									if (sel == null || sel.equals(current)) {
										return;
									}
									if (sel.equals(none)) {
										if (idx < selectedCols.size()) {
											selectedCols.remove(idx);
										}
									} else {
										for (int j = 0; j < selectedCols.size(); j++) {
											if (j != idx && sel.equalsIgnoreCase(selectedCols.get(j).Name)) {
												cb.setSelectedItem(current);
												return;
											}
										}
										projektant.types.DBField f = new projektant.types.DBField();
										f.Name = sel;
										for (projektant.types.DBField a : available) {
											if (a.Name != null && a.Name.equals(sel)) {
												f.Type = a.Type;
												break;
											}
										}
										if (idx < selectedCols.size()) {
											selectedCols.set(idx, f);
										} else {
											selectedCols.add(f);
										}
									}
									Globals.activeBand.setColumns(selectedCols);
									SwingUtilities.invokeLater(PMainWindow::refreshPropertiesPanel);
								});
							});
							cb.setSize(280, Globals.TEXT_FIELD_HEIGHT);
							cb.setPreferredSize(cb.getSize());
							colsPane.add(cb);
						}
						colsPane.setPreferredSize(new java.awt.Dimension(290, Math.max(Globals.TEXT_FIELD_HEIGHT,
								(selectedCols.size() + 1) * (Globals.TEXT_FIELD_HEIGHT + 2))));
						colsPane.revalidate();
						colsPane.repaint();
						PMainWindow.propertiesPanel.revalidate();
						PMainWindow.propertiesPanel.repaint();
					};
					rebuild.run();
					PMainWindow.propertiesPanel.add(colsPane);
				}
			}
		}
	}
}
