package projektant.windows;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Point;
import java.awt.event.ActionEvent;
import java.awt.event.KeyEvent;
import java.util.ArrayList;
import java.util.List;

import javax.swing.AbstractAction;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JScrollPane;
import javax.swing.JTextPane;
import javax.swing.KeyStroke;
import javax.swing.Popup;
import javax.swing.PopupFactory;
import javax.swing.ScrollPaneConstants;
import javax.swing.SwingUtilities;
import javax.swing.Timer;

import projektant.Globals;
import projektant.PMainWindow;
import projektant.component.ChartComponent;
import projektant.listeners.CodeEditorKeyCheck;
import projektant.services.CodeInterpreterService;
import projektant.services.ColumnSuggestionService;
import projektant.services.UndoService;

public class TextEditorWindow extends JDialog {
	private static final long serialVersionUID = 1L;
	public enum EditorWindowType{BAND_SQL, COMPONENT_TEXT, BAND_CODE, CHART_SQL}
	public static JTextPane field = new JTextPane();
	public TextEditorWindow(EditorWindowType windowType) {
		super(Globals.mainWindow);
		setBounds(100, 100, 800, 600);
		setLocationRelativeTo(Globals.mainWindow);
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
			btn.addActionListener(_ -> {
				UndoService.execute(() -> Globals.activeBand.setCode(field.getText()));
				this.dispose();
			});
			JButton testBtn = new JButton();
			testBtn.setSize(50, 30);
			testBtn.setPreferredSize(testBtn.getSize());
			testBtn.setBorder(Globals.borderDefault);
			testBtn.setText("Test");
			this.add(testBtn, BorderLayout.NORTH);
			final Popup[] validationPopup = { null };
			testBtn.addActionListener(_ -> {
				if (validationPopup[0] != null) {
					validationPopup[0].hide();
					validationPopup[0] = null;
				}
				List<String> errors = new ArrayList<String>();
				CodeInterpreterService.validate(field.getText(), errors);
				String message;
				Color bg;
				if (errors.isEmpty()) {
					message = Globals.trans.getString("CODE_OK");
					bg = new Color(220, 255, 220);
				} else {
					StringBuilder sb = new StringBuilder();
					for (String err : errors) {
						if (sb.length() > 0) {
							sb.append('\n');
						}
						sb.append("- ").append(err);
					}
					message = sb.toString();
					bg = new Color(255, 230, 230);
				}
				JLabel label = new JLabel("<html><body style='padding:6px;white-space:pre'>"
						+ escapeHtml(message).replace("\n", "<br>") + "</body></html>");
				label.setOpaque(true);
				label.setBackground(bg);
				label.setBorder(BorderFactory.createCompoundBorder(
						BorderFactory.createLineBorder(errors.isEmpty() ? new Color(80, 160, 80) : new Color(200, 80, 80)),
						BorderFactory.createEmptyBorder(4, 6, 4, 6)));
				try {
					Point p = testBtn.getLocationOnScreen();
					final Popup popup = PopupFactory.getSharedInstance().getPopup(testBtn, label, p.x, p.y + testBtn.getHeight() + 4);
					validationPopup[0] = popup;
					popup.show();
					Timer timer = new Timer(5000, _ -> {
						if (validationPopup[0] == popup) {
							popup.hide();
							validationPopup[0] = null;
						}
					});
					timer.setRepeats(false);
					timer.start();
				} catch (Exception ex) {
					// component not on screen; ignore
				}
			});
			field.addKeyListener(new CodeEditorKeyCheck());
			ColumnSuggestionService.install(field, () -> Globals.activeBand);
			break;
		case BAND_SQL:
			this.setTitle(Globals.trans.getString("SQL_EDITOR"));
			field.setText(Globals.activeBand.getSql());
			btn.addActionListener(_ -> {
				UndoService.execute(() -> Globals.activeBand.setSql(field.getText()));
				this.dispose();
			});
			break;
		case CHART_SQL:
			this.setTitle(Globals.trans.getString("SQL_EDITOR"));
			final ChartComponent chart = Globals.activeComponent instanceof ChartComponent c ? c : null;
			field.setText(chart != null ? chart.getSql() : "");
			btn.addActionListener(_ -> {
				if (chart != null) {
					UndoService.execute(() -> chart.setSql(field.getText()));
					SwingUtilities.invokeLater(PMainWindow::refreshPropertiesPanel);
				}
				this.dispose();
			});
			break;
		case COMPONENT_TEXT:
			this.setTitle(Globals.trans.getString("TEXT_EDITOR"));
			field.setText(Globals.activeComponent.getText());
			btn.addActionListener(_ -> {
				UndoService.execute(() -> Globals.activeComponent.setText(field.getText()));
				this.dispose();
			});
			ColumnSuggestionService.install(field, () -> Globals.activeComponent != null
					? Globals.activeComponent.getBand() : Globals.activeBand);
			break;
		default:
			break;
		}
		installF1Help(windowType);
		setVisible(true);
	}

	private static void installF1Help(EditorWindowType windowType) {
		final boolean codeHelp = windowType == EditorWindowType.BAND_CODE;
		field.getInputMap(JComponent.WHEN_FOCUSED)
				.put(KeyStroke.getKeyStroke(KeyEvent.VK_F1, 0), "editorF1Help");
		field.getActionMap().put("editorF1Help", new AbstractAction() {
			private static final long serialVersionUID = 1L;

			@Override
			public void actionPerformed(ActionEvent e) {
				if (codeHelp) {
					new CodeHelpWindow();
				} else {
					new FormatHelpWindow();
				}
			}
		});
	}

	private static String escapeHtml(String text) {
		if (text == null) {
			return "";
		}
		StringBuilder sb = new StringBuilder(text.length());
		for (int i = 0; i < text.length(); i++) {
			char c = text.charAt(i);
			switch (c) {
			case '&': sb.append("&amp;"); break;
			case '<': sb.append("&lt;"); break;
			case '>': sb.append("&gt;"); break;
			case '"': sb.append("&quot;"); break;
			default: sb.append(c); break;
			}
		}
		return sb.toString();
	}
}