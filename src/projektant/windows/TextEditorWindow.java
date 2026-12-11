package projektant.windows;

import java.awt.BorderLayout;

import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JScrollPane;
import javax.swing.JTextPane;
import javax.swing.ScrollPaneConstants;

import projektant.Globals;
import projektant.listeners.CodeEditorKeyCheck;
import projektant.services.CodeInterpreterService;

public class TextEditorWindow extends JDialog {
	private static final long serialVersionUID = 1L;
	public enum EditorWindowType{BAND_SQL, COMPONENT_TEXT, BAND_CODE}
	public static JTextPane field = new JTextPane();
	public TextEditorWindow(EditorWindowType windowType) {
		setBounds(100, 100, 800, 600);
		setLayout(new BorderLayout());
		JScrollPane scroll = new JScrollPane(field, ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED, ScrollPaneConstants.HORIZONTAL_SCROLLBAR_AS_NEEDED);
		scroll.setViewportView(field);
		this.add(scroll, BorderLayout.CENTER);
		field.setPreferredSize(field.getSize());
		scroll.setPreferredSize(scroll.getSize());
		JButton btn = new JButton();
		btn.setSize(50, 30);
		btn.setPreferredSize(btn.getSize());
		btn.setBorder(Globals.borderDefault);
		btn.setText(Globals.trans.getString("SAVE"));
		this.add(btn, BorderLayout.SOUTH);
		switch (windowType){
		case BAND_CODE:
			this.setTitle(Globals.trans.getString("CODE_EDITOR"));
			field.setText(Globals.activeBand.getCode());
			btn.addActionListener(e -> {
				Globals.activeBand.setCode(field.getText());
				this.dispose();
			});
			 btn = new JButton();
			btn.setSize(50, 30);
			btn.setPreferredSize(btn.getSize());
			btn.setBorder(Globals.borderDefault);
			btn.setText("Test");
			this.add(btn, BorderLayout.NORTH);
			btn.addActionListener(e -> {
				CodeInterpreterService.validate(field.getText());
			});
			field.addKeyListener(new CodeEditorKeyCheck());
			break;
		case BAND_SQL:
			this.setTitle(Globals.trans.getString("SQL_EDITOR"));
			field.setText(Globals.activeBand.getSql());
			btn.addActionListener(e -> {
				Globals.activeBand.setSql(field.getText());
				this.dispose();
			});
			break;
		case COMPONENT_TEXT:
			this.setTitle(Globals.trans.getString("TEXT_EDITOR"));
			field.setText(Globals.activeComponent.getText());
			btn.addActionListener(e -> {
				Globals.activeComponent.setText(field.getText());
				this.dispose();
			});
			break;
		default:
			break;
		}
		setVisible(true);
	}
}