package projektant.services;

import java.awt.event.ActionEvent;
import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;
import java.awt.geom.Rectangle2D;
import java.sql.DatabaseMetaData;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.Supplier;

import javax.swing.AbstractAction;
import javax.swing.JComponent;
import javax.swing.JMenuItem;
import javax.swing.JPopupMenu;
import javax.swing.JTextPane;
import javax.swing.KeyStroke;
import javax.swing.text.BadLocationException;

import projektant.Band;
import projektant.Globals;
import projektant.types.DBField;

/**
 * Ctrl+Space completion of database column names in the code and text editors.
 * Columns are taken from the SQL of the band being edited (or its parent chain);
 * when no query is available, columns are read from the connected database itself.
 */
public final class ColumnSuggestionService {
	private static final String ACTION_KEY = "columnSuggestions";
	private static final int MAX_COLUMNS = 200;

	private ColumnSuggestionService() {
	}

	/** Installs the Ctrl+Space completion action on the shared editor field. */
	public static void install(JTextPane field, Supplier<Band> bandSupplier) {
		field.getInputMap(JComponent.WHEN_FOCUSED).put(
				KeyStroke.getKeyStroke(KeyEvent.VK_SPACE, InputEvent.CTRL_DOWN_MASK), ACTION_KEY);
		field.getActionMap().put(ACTION_KEY, new AbstractAction() {
			private static final long serialVersionUID = 1L;

			@Override
			public void actionPerformed(ActionEvent e) {
				showSuggestions(field, bandSupplier.get());
			}
		});
	}

	/**
	 * Returns column names available for the given band: first the result columns
	 * of the nearest ancestor (or own) SQL query, otherwise all columns of the
	 * connected database.
	 */
	public static List<String> getColumnNames(Band band) {
		Globals.ConnectToDB();
		Set<String> names = new LinkedHashSet<String>();
		Band current = band;
		Set<Band> visited = new HashSet<Band>();
		while (current != null && visited.add(current)) {
			for (DBField column : Globals.getSelectDescription(current.getSql())) {
				if (column.Name != null && !column.Name.isEmpty()) {
					names.add(column.Name);
				}
			}
			if (!names.isEmpty()) {
				return new ArrayList<String>(names);
			}
			current = current.getFatherBand();
		}
		return getDatabaseColumnNames();
	}

	private static List<String> getDatabaseColumnNames() {
		Set<String> names = new TreeSet<String>(String.CASE_INSENSITIVE_ORDER);
		if (Globals.connection == null) {
			return new ArrayList<String>(names);
		}
		try {
			DatabaseMetaData meta = Globals.connection.getMetaData();
			String catalog = null;
			String schema = null;
			try {
				catalog = Globals.connection.getCatalog();
				schema = Globals.connection.getSchema();
			} catch (SQLException | AbstractMethodError ignored) {
				// some drivers do not expose catalog/schema
			}
			try (ResultSet rs = meta.getColumns(catalog, schema, "%", "%")) {
				while (rs.next() && names.size() < MAX_COLUMNS) {
					String name = rs.getString("COLUMN_NAME");
					String table = rs.getString("TABLE_NAME");
					if (name != null && !name.isEmpty()
							&& (table == null || !table.toLowerCase(Locale.ROOT).startsWith("sqlite_"))) {
						names.add(name.trim());
					}
				}
			}
		} catch (SQLException | AbstractMethodError e) {
			e.printStackTrace();
		}
		return new ArrayList<String>(names);
	}

	private static void showSuggestions(JTextPane field, Band band) {
		int caret = field.getCaretPosition();
		String before;
		try {
			before = field.getDocument().getText(0, caret);
		} catch (BadLocationException e) {
			e.printStackTrace();
			return;
		}
		if (isParameterNamespace(before)) {
			return;
		}
		String typed = wordBeforeCaret(before);
		String typedLower = typed.toLowerCase(Locale.ROOT);
		List<Completion> completions = new ArrayList<Completion>();
		for (String column : getColumnNames(band)) {
			if (typedLower.isEmpty() || column.toLowerCase(Locale.ROOT).startsWith(typedLower)) {
				completions.add(completionFor(before, caret, column));
			}
		}
		JPopupMenu popup = new JPopupMenu();
		if (completions.isEmpty()) {
			JMenuItem none = new JMenuItem(Globals.trans.getString("NO_COLUMNS"));
			none.setEnabled(false);
			popup.add(none);
		} else {
			for (Completion completion : completions) {
				JMenuItem item = new JMenuItem(completion.display);
				item.addActionListener(_ -> applyCompletion(field, completion));
				popup.add(item);
			}
		}
		try {
			Rectangle2D caretRect = field.modelToView2D(caret);
			if (caretRect != null) {
				popup.show(field, (int) caretRect.getX(), (int) (caretRect.getY() + caretRect.getHeight()));
				field.requestFocusInWindow();
			}
		} catch (BadLocationException e) {
			e.printStackTrace();
		}
	}

	private static void applyCompletion(JTextPane field, Completion completion) {
		try {
			int end = Math.min(completion.wordEnd, field.getDocument().getLength());
			int start = Math.min(completion.wordStart, end);
			if (end > start) {
				field.getDocument().remove(start, end - start);
			}
			field.getDocument().insertString(start, completion.insert, null);
			field.setCaretPosition(start + completion.insert.length());
		} catch (BadLocationException e) {
			e.printStackTrace();
		}
		field.requestFocusInWindow();
	}

	/** Builds the completion for a column at the current caret position. */
	static Completion completionFor(String before, int caret, String column) {
		int start = caret;
		while (start > 0 && isWordChar(before.charAt(start - 1))) {
			start--;
		}
		String upper = column.toUpperCase(Locale.ROOT);
		if (start > 0 && before.charAt(start - 1) == ':') {
			return new Completion(start, caret, upper, ":" + upper);
		}
		if (start > 0 && before.charAt(start - 1) == '.' && isDataFieldNamespace(before, start)) {
			return new Completion(start, caret, column, column);
		}
		return new Completion(start, caret, ":" + upper, ":" + upper);
	}

	private static boolean isParameterNamespace(String before) {
		int end = wordStart(before, before.length());
		if (end == 0 || before.charAt(end - 1) != '.') {
			return false;
		}
		String ns = before.substring(wordStart(before, end - 1), end - 1).toLowerCase(Locale.ROOT);
		return ns.equals("param") || ns.equals("params") || ns.equals("parameters");
	}

	private static boolean isDataFieldNamespace(String before, int wordStart) {
		int end = wordStart - 1; // position of '.'
		String ns = before.substring(wordStart(before, end), end).toLowerCase(Locale.ROOT);
		return ns.equals("field") || ns.equals("fields") || ns.equals("fieldlist");
	}

	private static String wordBeforeCaret(String before) {
		return before.substring(wordStart(before, before.length()));
	}

	private static int wordStart(String text, int end) {
		int start = end;
		while (start > 0 && isWordChar(text.charAt(start - 1))) {
			start--;
		}
		return start;
	}

	private static boolean isWordChar(char c) {
		return Character.isLetterOrDigit(c) || c == '_';
	}

	static final class Completion {
		final int wordStart;
		final int wordEnd;
		final String insert;
		final String display;

		Completion(int wordStart, int wordEnd, String insert, String display) {
			this.wordStart = wordStart;
			this.wordEnd = wordEnd;
			this.insert = insert;
			this.display = display;
		}
	}
}
