package projektant.windows;

import java.awt.BorderLayout;

import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JTextPane;

import projektant.Globals;

public class SqlTestWindow extends JDialog {
	private static final long serialVersionUID = 1L;
	public SqlTestWindow() {
		super(Globals.mainWindow);
		setBounds(100, 100, 800, 600);
		setLocationRelativeTo(Globals.mainWindow);
		setLayout(new BorderLayout());
		JTextPane field = new JTextPane();
		this.add(field, BorderLayout.CENTER);
		field.setPreferredSize(field.getSize());
		JButton btn = new JButton();
		btn.setSize(50, 30);
		btn.setPreferredSize(btn.getSize());
		btn.setBorder(Globals.borderDefault);
		btn.setText("TEST");
		this.add(btn, BorderLayout.SOUTH);
		btn.addActionListener(_ -> {
			new SqlFieldDescriptionWindow(field.getText());
			new SqlSelectResultWindow(field.getText());
		});
		setVisible(true);
	}
}