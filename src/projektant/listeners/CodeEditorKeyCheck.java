package projektant.listeners;

import java.awt.event.KeyEvent;
import java.awt.event.KeyListener;
import java.awt.geom.Rectangle2D;
import java.util.List;

import javax.swing.JMenuItem;
import javax.swing.JPopupMenu;
import javax.swing.text.BadLocationException;

import projektant.services.CodeInterpreterService;
import projektant.windows.TextEditorWindow;

public class CodeEditorKeyCheck implements KeyListener {
	private int carretPos;
	public CodeEditorKeyCheck() {}
	@Override
	public void keyPressed(KeyEvent e) {
	}
	@Override
	public void keyReleased(KeyEvent e) {
		switch (e.getKeyChar()) {
		case '.':
			carretPos = TextEditorWindow.field.getCaretPosition();
			String word = "";
			try {
				String text = TextEditorWindow.field.getDocument().getText(0, carretPos);
				for (int i = carretPos-2; i >= 0; i--) {
					char c = text.charAt(i);
					if(wordAllowedChar(c)) {
						word = c + word;
					} else{
						break;
					}
				}
			} catch (BadLocationException e1) {
				e1.printStackTrace();
			}
			if (!word.isEmpty()) {
				List<String> suggestions = CodeInterpreterService.getSuggestions(word);
				if (!suggestions.isEmpty()) {
					showSuggestions(suggestions);
				}
			}
			break;

		case '(':
			carretPos = TextEditorWindow.field.getCaretPosition();
			try {
				TextEditorWindow.field.getDocument().insertString(carretPos, ")", null);
				TextEditorWindow.field.setCaretPosition(carretPos);
			} catch (BadLocationException e1) {
				e1.printStackTrace();
			}
			break;
		case '{':
			carretPos = TextEditorWindow.field.getCaretPosition();
			try {
				TextEditorWindow.field.getDocument().insertString(carretPos, "\n\n}", null);
				TextEditorWindow.field.setCaretPosition(carretPos+1);
			} catch (BadLocationException e1) {
				e1.printStackTrace();
			}
			break;
		default:
			break;
		}
	}
	@Override
	public void keyTyped(KeyEvent e) {}

	@SuppressWarnings("unused")
	private void showSuggestions(List<String> suggestions) {
		JPopupMenu popup = new JPopupMenu();
		for (String suggestion : suggestions) {
			JMenuItem item = new JMenuItem(suggestion);
			item.addActionListener(e -> insertSuggestion(suggestion));
			popup.add(item);
		}
		try {
			Rectangle2D caret = TextEditorWindow.field.modelToView2D(TextEditorWindow.field.getCaretPosition());
			if (caret != null) {
				popup.show(TextEditorWindow.field, (int)caret.getX(), (int) (caret.getY() + caret.getY()));
				TextEditorWindow.field.requestFocusInWindow();
			}
		} catch (BadLocationException e) {
			e.printStackTrace();
		}
	}

	private void insertSuggestion(String suggestion) {
		try {
			TextEditorWindow.field.getDocument().insertString(TextEditorWindow.field.getCaretPosition(), suggestion, null);
		} catch (BadLocationException e) {
			e.printStackTrace();
		}
	}

	private static boolean wordAllowedChar(char c) {
		return ((c >= '0' && c <= '9') || (c >= 'A' && c <= 'Z') || (c >= 'a' && c <= 'z') || c == '_');
	}
}