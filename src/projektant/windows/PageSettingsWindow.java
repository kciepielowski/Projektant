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
import javax.swing.JTextField;

import projektant.Band;
import projektant.Globals;

public class PageSettingsWindow extends JDialog {
	private static final long serialVersionUID = 1L;
	public PageSettingsWindow() {
		super(Globals.mainWindow);
		setBounds(100, 100, 300, 200);
		setLocationRelativeTo(Globals.mainWindow);
		JLabel lab;
		JButton button;
		JComboBox<String> size;
		JTextField x, y;
		JCheckBox landscape;
		int sizex = Globals.page.getWidth()/5;
		int sizey = Globals.page.getHeight()/5/Globals.page.pageCount;
		boolean isLandscape = (sizex > sizey);
		if (isLandscape) {
			int tmp = sizex;
			sizex = sizey;
			sizey = tmp;
		}
		int idx = 0;
		boolean found = false;
		for (int[] s: Globals.pageSizeParams) {
			if((s[0] == sizex && s[1] == sizey)||
					(s[1] == sizex && s[0] == sizey)) {
				found = true;
				break;
			}
			idx++;
		}
		if(!found) {
			idx = 0;
		}
		GridBagConstraints c = new GridBagConstraints();
		this.setTitle(Globals.trans.getString("PAGE_SETTINGS"));
		this.setLayout(new GridBagLayout());
		c.fill = GridBagConstraints.HORIZONTAL;
		c.gridy = 0;
		c.ipady = 5;
		c.insets = new Insets(4, 4, 4, 4);
		lab = new JLabel(Globals.trans.getString("PAGE_SIZE"));
		c.weightx = 0.20;
		c.gridx = 0;
		c.gridy = 0;
		this.add(lab,c);
		size = new JComboBox<String>(Globals.pageSizeList);
		size.setSelectedIndex(idx);
		c.weightx = 0.80;
		c.gridx = 1;
		c.gridwidth = 7;
		this.add(size,c);
		c.gridy = 1;
		x = new JTextField();
		c.weightx = 0.40;
		c.gridx = 0;
		c.gridwidth = 3;
		x.setText(Integer.toString(sizex));
		this.add(x,c);
		lab = new JLabel("x");
		lab.setHorizontalAlignment(JLabel.CENTER);
		c.weightx = 0.1;
		c.gridx = 3;
		c.gridwidth = 1;
		this.add(lab, c);
		y = new JTextField();
		c.weightx = 0.50;
		c.gridx = 4;
		c.gridwidth = 3;
		y.setText(Integer.toString(sizey));
		this.add(y,c);
		lab = new JLabel("mm");
		c.weightx = 0;
		c.gridwidth = 1;
		c.gridx = 7;
		this.add(lab, c);
		c.gridy = 2;
		landscape = new JCheckBox();
		landscape.setText(Globals.trans.getString("LANDSCAPE"));
		c.gridx = 0;
		c.gridwidth = 8;
		landscape.setSelected(isLandscape);
		this.add(landscape, c);
		c.gridy = 3;
		button = new JButton(Globals.trans.getString("SAVE"));
		c.ipady = 0;       //reset to default
		c.weighty = 1.0;
		c.anchor = GridBagConstraints.SOUTH;
		c.gridx = 0;
		c.gridwidth = 4;
		this.add(button, c);
		button.addActionListener(_ -> {
			if (landscape.isSelected()) {
				Globals.page.setBounds(0, 0, Integer.parseInt(y.getText()) * 5, Integer.parseInt(x.getText()) * 5 * Globals.page.pageCount);
			}
			else {
				Globals.page.setBounds(0, 0, Integer.parseInt(x.getText()) * 5, Integer.parseInt(y.getText()) * 5 * Globals.page.pageCount);
			}
			int w = Globals.page.getWidth();
			Globals.page.setPreferredSize(new Dimension(w, Globals.page.getHeight()));
			for(Band b : Globals.bandList) {
				b.setWidth(w);
			}
			Globals.setPages(true);
			this.dispose();
		});
		button = new JButton(Globals.trans.getString("CANCEL"));
		c.anchor = GridBagConstraints.SOUTH;
		c.gridx = 5;
		c.gridwidth = 4;
		this.add(button, c);
		button.addActionListener(_ -> {
			this.dispose();
		});
		size.addActionListener(new ActionListener() {
			@Override
			public void actionPerformed(ActionEvent e) {
				int idx = size.getSelectedIndex();
				if(idx > 0) {
					int s1 = Globals.pageSizeParams[idx][0];
					int s2 = Globals.pageSizeParams[idx][1];
					if(s1>s2) {
						int tmp = s1;
						s1 = s2;
						s2 = tmp;
						landscape.setSelected(true);
					}else {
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
				int valx = Integer.parseInt(x.getText());
				int valy = Integer.parseInt(y.getText());
				if (valx > valy) {
					landscape.setSelected(true);
				}
				if(idx > 0) {
					if(valx != Globals.pageSizeParams[idx][0]) {
						size.setSelectedIndex(0);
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
				int valx = Integer.parseInt(x.getText());
				int valy = Integer.parseInt(y.getText());
				if (valx > valy) {
					landscape.setSelected(true);
				}
				if(idx > 0) {
					if(valy != Globals.pageSizeParams[idx][1]) {
						size.setSelectedIndex(0);
					}
				}
			}
		});
		setVisible(true);
	}
}