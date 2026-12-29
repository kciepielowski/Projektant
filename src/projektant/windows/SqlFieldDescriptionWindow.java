package projektant.windows;

import java.awt.BorderLayout;
import java.util.List;

import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JScrollPane;
import javax.swing.JTable;

import projektant.Globals;
import projektant.types.DBField;

public class SqlFieldDescriptionWindow extends JDialog {
	private static final long serialVersionUID = 1L;
	public SqlFieldDescriptionWindow(String sql) {
		super(Globals.mainWindow);
		setBounds(100, 100, 800, 600);
		setLocationRelativeTo(Globals.mainWindow);
		setLayout(new BorderLayout());
		this.setTitle(Globals.trans.getString("RESULT_FIELDS"));
		List<DBField> fields = Globals.getSelectDescription(sql);
		String [][] data = new String[fields.size()][2];
		int i = 0;
		for(DBField f : fields){
			data[i][0] = f.Name;
			data[i++][1] = f.Type;
		}
		JTable j = new JTable(data, new String[]{Globals.trans.getString("FIELD"), Globals.trans.getString("DATA_TYPE")});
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