package projektant.listeners;

import java.awt.event.KeyEvent;
import java.awt.event.KeyListener;

import javax.swing.text.BadLocationException;

import projektant.Globals;
import projektant.component.helpers.ComponentsInterface;
import projektant.windows.TextEditorWindow;

public class CodeEditorKeyCheck implements KeyListener {
	private int carretPos;
	public CodeEditorKeyCheck() {}
	@Override
	public void keyPressed(KeyEvent e) {}
	@Override
	public void keyReleased(KeyEvent e) {
		switch (e.getKeyChar()) {
		case '.':
			carretPos = TextEditorWindow.field.getCaretPosition();
			String word = "";
			ComponentsInterface component = null;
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
				component = getComponent(word);
			} catch (BadLocationException e1) {
				e1.printStackTrace();
			}
			if (component != null) {
				try {
					TextEditorWindow.field.getDocument().insertString(carretPos, "visible", null);
				} catch (BadLocationException e1) {
					e1.printStackTrace();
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

	private static boolean wordAllowedChar(char c) {
		return ((c >= '0' && c <= '9') || (c >= 'A' && c <= 'Z') || (c >= 'a' && c <= 'z') || c == '_');
	}

	private static ComponentsInterface getComponent(String name) {
		for(ComponentsInterface c: Globals.componentList){
			if (name.equals(c.getName())){
				return c;
			}
		}
		return null;
	}
}