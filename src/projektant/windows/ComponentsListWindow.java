package projektant.windows;

import java.awt.BorderLayout;
import java.awt.event.MouseEvent;
import java.awt.event.MouseListener;
import java.lang.reflect.InvocationTargetException;

import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.event.ListSelectionEvent;
import javax.swing.event.ListSelectionListener;
import javax.swing.table.DefaultTableModel;

import projektant.Band;
import projektant.Globals;
import projektant.PropertiesPanel;
import projektant.component.helpers.ComponentsInterface;
import projektant.windows.TextEditorWindow.EditorWindowType;

public class ComponentsListWindow extends JDialog {
	private static final long serialVersionUID = 1L;
	public ComponentsListWindow() {
		super(Globals.mainWindow);
		setBounds(100, 100, 800, 600);
		setLocationRelativeTo(Globals.mainWindow);
		setLayout(new BorderLayout());
		this.setTitle(Globals.trans.getString("COMPONENT_LIST"));
		int componentsCount = Globals.componentList.size();
		int bandsCount = Globals.bandList.size();
		String[][] fields= new String[componentsCount+bandsCount][4];
		String[] title= {Globals.trans.getString("FIELD"), Globals.trans.getString("TYPE"), Globals.trans.getString("BAND"), Globals.trans.getString("TEXT")};
		int pointer = 0;
		for(ComponentsInterface c: Globals.componentList){
			fields[pointer][0] = c.getName();
			fields[pointer][1] = c.getClass().getSimpleName();
			Band b = c.getBand();
			if(b != null) {
				fields[pointer][2] = b.getName()+'('+b.getBandType()+')';
			}
			if(c.gotText()) {
			    fields[pointer++][3] = c.getText();
			} else {
				fields[pointer++][3] = "";
			}
		}
		for(Band b: Globals.bandList){
			fields[pointer][0] = b.getName();
			fields[pointer][1] = b.getClass().getSimpleName();
			fields[pointer][2] = b.getBandType();
			fields[pointer++][3] = b.getSql();
		}
		JTable j = new JTable(fields, title);
		DefaultTableModel tableModel = new DefaultTableModel(fields, title) {
			@Override
			public boolean isCellEditable(int row, int column) {
				return false;
			}
		};
		j.setModel(tableModel);
		j.getSelectionModel().addListSelectionListener(new ListSelectionListener(){
			@Override
			public void valueChanged(ListSelectionEvent event) {
				int index = j.getSelectedRow();
				if (index < componentsCount) {
					Globals.selectComponent(Globals.componentList.get(index));
				} else {
					Globals.activeBand = Globals.bandList.get(index-componentsCount);
					Globals.deselectAllComponents();
				}
				try {
					PropertiesPanel.setPropertiesPanel();
				} catch (IllegalAccessException | IllegalArgumentException | InvocationTargetException e) {
					e.printStackTrace();
				}
			}
		});
		j.addMouseListener(new MouseListener() {
			@Override
			public void mouseClicked(MouseEvent e) {
				if (e.getClickCount() == 2) {
					int index = j.getSelectedRow();
					if (index > -1) {
						if (index < componentsCount) {
							ComponentsInterface c = Globals.componentList.get(index);
							if(c.gotText()) {
								new TextEditorWindow(EditorWindowType.COMPONENT_TEXT);
							}
						}else {
							new TextEditorWindow(EditorWindowType.BAND_SQL);
						}
					}
				}
			}
			@Override
			public void mouseEntered(MouseEvent e) {}
			@Override
			public void mouseExited(MouseEvent e) {}
			@Override
			public void mousePressed(MouseEvent e) {}
			@Override
			public void mouseReleased(MouseEvent e) {}
		});
		JScrollPane sp = new JScrollPane(j);
		this.add(sp, BorderLayout.CENTER);
		JButton btn = new JButton();
		btn.setSize(50, 30);
		btn.setPreferredSize(btn.getSize());
		btn.setBorder(Globals.borderDefault);
		btn.setText(Globals.trans.getString("CLOSE"));
		this.add(btn, BorderLayout.SOUTH);
		btn.addActionListener(_ -> {
			this.dispose();
		});
		setVisible(true);
	}
}