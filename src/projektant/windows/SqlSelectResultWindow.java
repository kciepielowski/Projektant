package projektant.windows;

import java.awt.BorderLayout;
import java.util.List;

import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JScrollPane;
import javax.swing.JTable;

import projektant.Globals;

public class SqlSelectResultWindow extends JDialog {
	private static final long serialVersionUID = 1L;
	public SqlSelectResultWindow(String sql) {
		super(Globals.mainWindow);
		setBounds(100, 100, 800, 600);
		setLocationRelativeTo(Globals.mainWindow);
		this.setTitle(Globals.trans.getString("SELECT_RESULT"));
		setLayout(new BorderLayout());
		List<Object> fields = Globals.getSelectTestResult(sql);
		JTable j = new JTable((String[][])fields.get(1), (String[])fields.get(0));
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