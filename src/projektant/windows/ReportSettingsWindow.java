package projektant.windows;

import java.awt.Dimension;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.FocusEvent;
import java.awt.event.FocusListener;

import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JTextField;

import projektant.Band;
import projektant.Globals;
import projektant.component.helpers.ComponentsInterface;
import projektant.services.UndoService;

public class ReportSettingsWindow extends JDialog {
	private static final long serialVersionUID = 1L;

	public ReportSettingsWindow() {
		super(Globals.mainWindow);
		setBounds(100, 100, 380, 330);
		setLocationRelativeTo(Globals.mainWindow);
		JLabel lab;
		JButton button;
		JComboBox<String> size;
		JComboBox<String> decimalSeparator;
		JTextField x, y;
		JTextField marginLeft, marginRight, marginTop, marginBottom;
		JCheckBox landscape;
		int sizex = Globals.page.getWidth() / Globals.PX_PER_MM;
		int sizey = Globals.getOnePageHeightPx() / Globals.PX_PER_MM;
		boolean isLandscape = (sizex > sizey);
		if (isLandscape) {
			int tmp = sizex;
			sizex = sizey;
			sizey = tmp;
		}
		int idx = 0;
		boolean found = false;
		for (int[] s : Globals.pageSizeParams) {
			if ((s[0] == sizex && s[1] == sizey) ||
					(s[1] == sizex && s[0] == sizey)) {
				found = true;
				break;
			}
			idx++;
		}
		if (!found) {
			idx = 0;
		}
		GridBagConstraints c = new GridBagConstraints();
		this.setTitle(Globals.trans.getString("REPORT_SETTINGS"));
		this.setLayout(new GridBagLayout());
		c.fill = GridBagConstraints.HORIZONTAL;
		c.insets = new Insets(4, 4, 4, 4);

		// Page size row
		c.gridy = 0;
		c.ipady = 5;
		lab = new JLabel(Globals.trans.getString("PAGE_SIZE"));
		lab.setHorizontalAlignment(JLabel.LEFT);
		c.weightx = 0.30;
		c.gridx = 0;
		c.gridwidth = 2;
		this.add(lab, c);
		size = new JComboBox<String>(Globals.pageSizeList);
		size.setSelectedIndex(idx);
		c.weightx = 0.70;
		c.gridx = 2;
		c.gridwidth = 6;
		this.add(size, c);

		// Page dimensions row
		c.gridy = 1;
		x = new JTextField();
		c.weightx = 0.35;
		c.gridx = 0;
		c.gridwidth = 2;
		x.setText(Integer.toString(sizex));
		this.add(x, c);
		lab = new JLabel("x");
		lab.setHorizontalAlignment(JLabel.CENTER);
		c.weightx = 0.10;
		c.gridx = 2;
		c.gridwidth = 1;
		this.add(lab, c);
		y = new JTextField();
		c.weightx = 0.35;
		c.gridx = 3;
		c.gridwidth = 2;
		y.setText(Integer.toString(sizey));
		this.add(y, c);
		lab = new JLabel("mm");
		c.weightx = 0.20;
		c.gridwidth = 3;
		c.gridx = 5;
		this.add(lab, c);

		// Landscape row
		c.gridy = 2;
		landscape = new JCheckBox();
		landscape.setText(Globals.trans.getString("LANDSCAPE"));
		c.gridx = 0;
		c.gridwidth = 8;
		landscape.setSelected(isLandscape);
		this.add(landscape, c);

		// Margins section
		c.gridy = 3;
		lab = new JLabel(Globals.trans.getString("MARGINS"));
		c.gridx = 0;
		c.gridwidth = 8;
		this.add(lab, c);

		marginLeft = new JTextField(Integer.toString(Globals.marginLeft / Globals.PX_PER_MM));
		marginRight = new JTextField(Integer.toString(Globals.marginRight / Globals.PX_PER_MM));
		marginTop = new JTextField(Integer.toString(Globals.marginTop / Globals.PX_PER_MM));
		marginBottom = new JTextField(Integer.toString(Globals.marginBottom / Globals.PX_PER_MM));

		// Left / top margins row
		c.gridy = 4;
		lab = new JLabel(Globals.trans.getString("MARGIN_LEFT"));
		c.weightx = 0.30;
		c.gridx = 0;
		c.gridwidth = 2;
		this.add(lab, c);
		c.weightx = 0.20;
		c.gridx = 2;
		c.gridwidth = 2;
		this.add(marginLeft, c);
		lab = new JLabel(Globals.trans.getString("MARGIN_TOP"));
		c.weightx = 0.30;
		c.gridx = 4;
		c.gridwidth = 2;
		this.add(lab, c);
		c.weightx = 0.20;
		c.gridx = 6;
		c.gridwidth = 2;
		this.add(marginTop, c);

		// Right / bottom margins row
		c.gridy = 5;
		lab = new JLabel(Globals.trans.getString("MARGIN_RIGHT"));
		c.weightx = 0.30;
		c.gridx = 0;
		c.gridwidth = 2;
		this.add(lab, c);
		c.weightx = 0.20;
		c.gridx = 2;
		c.gridwidth = 2;
		this.add(marginRight, c);
		lab = new JLabel(Globals.trans.getString("MARGIN_BOTTOM"));
		c.weightx = 0.30;
		c.gridx = 4;
		c.gridwidth = 2;
		this.add(lab, c);
		c.weightx = 0.20;
		c.gridx = 6;
		c.gridwidth = 2;
		this.add(marginBottom, c);

		// Decimal separator row
		c.gridy = 6;
		c.ipady = 5;
		lab = new JLabel(Globals.trans.getString("DECIMAL_SEPARATOR"));
		lab.setHorizontalAlignment(JLabel.LEFT);
		c.weightx = 0.30;
		c.gridx = 0;
		c.gridwidth = 2;
		this.add(lab, c);
		decimalSeparator = new JComboBox<String>(new String[] { ".", "," });
		decimalSeparator.setSelectedIndex(Globals.getDecimalSeparator() == ',' ? 1 : 0);
		c.weightx = 0.70;
		c.gridx = 2;
		c.gridwidth = 6;
		this.add(decimalSeparator, c);

		// Buttons row
		c.gridy = 7;
		c.ipady = 0;
		c.weighty = 1.0;
		c.anchor = GridBagConstraints.SOUTH;
		button = new JButton(Globals.trans.getString("SAVE"));
		c.gridx = 0;
		c.gridwidth = 4;
		this.add(button, c);
		button.addActionListener(_ -> {
			int valueX, valueY, valueLeft, valueRight, valueTop, valueBottom;
			try {
				valueX = Integer.parseInt(x.getText().trim());
				valueY = Integer.parseInt(y.getText().trim());
				valueLeft = Integer.parseInt(marginLeft.getText().trim());
				valueRight = Integer.parseInt(marginRight.getText().trim());
				valueTop = Integer.parseInt(marginTop.getText().trim());
				valueBottom = Integer.parseInt(marginBottom.getText().trim());
			} catch (NumberFormatException ex) {
				showValidationError();
				return;
			}
			if (valueX <= 0 || valueY <= 0) {
				showValidationError();
				return;
			}
			int pageWidthPx = (landscape.isSelected() ? valueY : valueX) * Globals.PX_PER_MM;
			int pageHeightPx = (landscape.isSelected() ? valueX : valueY) * Globals.PX_PER_MM;
			if (valueLeft < 0 || valueRight < 0 || valueTop < 0 || valueBottom < 0) {
				showValidationError();
				return;
			}
			int leftPx = valueLeft * Globals.PX_PER_MM;
			int rightPx = valueRight * Globals.PX_PER_MM;
			int topPx = valueTop * Globals.PX_PER_MM;
			int bottomPx = valueBottom * Globals.PX_PER_MM;
			if (leftPx + rightPx >= pageWidthPx || topPx + bottomPx >= pageHeightPx) {
				showValidationError();
				return;
			}
			UndoService.execute(() -> {
				int deltaLeft = leftPx - Globals.marginLeft;
				int deltaTop = topPx - Globals.marginTop;
				if (deltaLeft != 0 || deltaTop != 0) {
					for (Band b : Globals.bandList) {
						b.setY(b.getY() + deltaTop);
					}
					for (ComponentsInterface component : Globals.componentList) {
						component.setLocation(component.getX() + deltaLeft, component.getY() + deltaTop);
					}
				}
				Globals.marginLeft = leftPx;
				Globals.marginRight = rightPx;
				Globals.marginTop = topPx;
				Globals.marginBottom = bottomPx;
				Globals.setDecimalSeparator(",".equals(decimalSeparator.getSelectedItem()) ? ',' : '.');
				Globals.page.setBounds(0, 0, pageWidthPx, pageHeightPx * Math.max(1, Globals.page.pageCount));
				Globals.page.setPreferredSize(new Dimension(pageWidthPx, Globals.page.getHeight()));
				Globals.orderBands();
				Globals.updateBandGeometry();
				Globals.setPages(true);
				Globals.content.repaint();
				if (projektant.PMainWindow.scrollPanel != null) {
					projektant.PMainWindow.scrollPanel.repaint();
				}
			});
			this.dispose();
		});
		button = new JButton(Globals.trans.getString("CANCEL"));
		c.anchor = GridBagConstraints.SOUTH;
		c.gridx = 4;
		c.gridwidth = 4;
		this.add(button, c);
		button.addActionListener(_ -> {
			this.dispose();
		});
		size.addActionListener(new ActionListener() {
			@Override
			public void actionPerformed(ActionEvent e) {
				int idx = size.getSelectedIndex();
				if (idx > 0) {
					int s1 = Globals.pageSizeParams[idx][0];
					int s2 = Globals.pageSizeParams[idx][1];
					if (s1 > s2) {
						int tmp = s1;
						s1 = s2;
						s2 = tmp;
						landscape.setSelected(true);
					} else {
						landscape.setSelected(false);
					}
					x.setText(Integer.toString(s1));
					y.setText(Integer.toString(s2));
				}
			}
		});
		x.addFocusListener(new FocusListener() {
			@Override
			public void focusGained(FocusEvent e) {}
			@Override
			public void focusLost(FocusEvent e) {
				int idx = size.getSelectedIndex();
				if (idx > 0) {
					try {
						int valx = Integer.parseInt(x.getText().trim());
						int valy = Integer.parseInt(y.getText().trim());
						if (valx > valy) {
							landscape.setSelected(true);
						}
						if (valx != Globals.pageSizeParams[idx][0] && valx != Globals.pageSizeParams[idx][1]) {
							size.setSelectedIndex(0);
						}
					} catch (NumberFormatException ex) {
						// Validation happens when saving.
					}
				}
			}
		});
		y.addFocusListener(new FocusListener() {
			@Override
			public void focusGained(FocusEvent e) {}
			@Override
			public void focusLost(FocusEvent e) {
				int idx = size.getSelectedIndex();
				if (idx > 0) {
					try {
						int valx = Integer.parseInt(x.getText().trim());
						int valy = Integer.parseInt(y.getText().trim());
						if (valx > valy) {
							landscape.setSelected(true);
						}
						if (valy != Globals.pageSizeParams[idx][1] && valy != Globals.pageSizeParams[idx][0]) {
							size.setSelectedIndex(0);
						}
					} catch (NumberFormatException ex) {
						// Validation happens when saving.
					}
				}
			}
		});
		setVisible(true);
	}

	private void showValidationError() {
		JOptionPane.showMessageDialog(this,
				Globals.trans.getString("INVALID_REPORT_SETTINGS"),
				Globals.trans.getString("REPORT_SETTINGS"),
				JOptionPane.ERROR_MESSAGE);
	}
}
