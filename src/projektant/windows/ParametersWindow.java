
package projektant.windows;

import java.awt.BorderLayout;

import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.event.TableModelEvent;
import javax.swing.event.TableModelListener;
import javax.swing.table.DefaultTableModel;

import projektant.Globals;
import projektant.services.DataService;
import projektant.types.DBField;

public class ParametersWindow extends JDialog {
	private static final long serialVersionUID = 1L;
	public ParametersWindow() {
		super(Globals.mainWindow);
		setBounds(100, 100, 800, 600);
		setLocationRelativeTo(Globals.mainWindow);
		this.setTitle(Globals.trans.getString("PARAMETERS"));
		setLayout(new BorderLayout());
		DefaultTableModel model = new DefaultTableModel();
		model.addColumn(Globals.trans.getString("NAME"));
		model.addColumn(Globals.trans.getString("VALUE"));
		JTable j = new JTable(model);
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
		for (DBField param : DataService.Parameters) {
			model.addRow(new Object[] {param.Name, param.Value});
		}
		model.addRow(new Object[]{"", ""});
		j.getModel().addTableModelListener(
				new TableModelListener()
				{
					public void tableChanged(TableModelEvent evt)
					{
						int c = evt.getColumn();
						int r = evt.getFirstRow();
						DBField field = new DBField();
						field.Type = "String";
						field.Name = (String) model.getValueAt(r, 0);
						field.Value = (String) model.getValueAt(r, 1);
						if (field.Value == null) {
							field.Value = "";
						}
						if (c==0) {
							if( r+1 > DataService.Parameters.size()) {
								DataService.Parameters.add(field);
						        model.addRow(new Object[]{"", ""});
							} else{
								DataService.Parameters.set(r, field);
							}
						} else if (!field.Name.isEmpty() && r < DataService.Parameters.size()) {
							DataService.Parameters.set(r, field);
						}
					}
				});
	}
}