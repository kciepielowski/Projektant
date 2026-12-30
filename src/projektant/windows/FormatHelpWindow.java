package projektant.windows;

import java.awt.BorderLayout;
import java.awt.Font;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;

import projektant.Globals;

public class FormatHelpWindow extends JDialog {
	private static final long serialVersionUID = 1L;

	public FormatHelpWindow() {
		super(Globals.mainWindow, true);
		setBounds(100, 100, 660, 400);
		setLocationRelativeTo(Globals.mainWindow);
		setLayout(new BorderLayout());
		setTitle(Globals.trans.getString("FORMAT_HELP_TITLE"));
		JTextArea help = new JTextArea(Globals.trans.getString("FORMAT_HELP_TEXT"));
		help.setEditable(false);
		help.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));
		help.setCaretPosition(0);
		JScrollPane scroll = new JScrollPane(help);
		scroll.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
		add(scroll, BorderLayout.CENTER);
		JButton close = new JButton(Globals.trans.getString("CLOSE"));
		close.addActionListener(_ -> dispose());
		add(close, BorderLayout.SOUTH);
		setVisible(true);
	}
}
