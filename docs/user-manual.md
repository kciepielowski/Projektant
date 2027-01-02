# Projektant — User Manual

Projektant is a graphical report designer (Java/Swing) for building visual,
printable, data-driven reports. Reports are saved as `.zrpt` files and data is
fetched with SQL queries executed over JDBC.

> Wersja polska: [Instrukcja użytkownika](instrukcja-uzytkownika.md)

---

## 1. Requirements and starting the application

- A Java runtime matching the built application (the project targets Java 25) —
  needed to run `Projektant.jar` or the classes from `bin/`.
- Libraries from `library/` (`okapibarcode-0.5.2.jar`, `openpdf-1.3.45.jar`) —
  barcodes/QR codes and PDF export.
- A JDBC driver for your database in the `drivers/` folder. Place database JAR there.

Start **from the application working directory** (the folder containing
`projektant.config`), e.g. from the exported JAR:

```text
java -jar Projektant.jar
```

Or from compiled classes (PowerShell, repository root):

```powershell
java -cp "bin;resources;library/okapibarcode-0.5.2.jar;library/openpdf-1.3.45.jar" projektant.PMainWindow
```

Always launch from the folder containing `projektant.config`, because the
settings file is read and written relative to the current working directory.

## 2. Configuration

Settings are stored in `projektant.config` in the application working directory:

```properties
JDBC.URL=jdbc:sqlite:test.db
LANG=EN
UNIT=px
USERNAME=
PASSWORD=
```

| Key | Meaning |
|---|---|
| `JDBC.URL` | JDBC connection string, e.g. `jdbc:sqlite:test.db`, `jdbc:postgresql://localhost:5432/mydb` |
| `USERNAME`, `PASSWORD` | Database login (empty for SQLite; the password is stored encrypted) |
| `LANG` | UI language: `EN`, `PL`, `DE`, `FR` (also changeable from the **Language** menu) |
| `UNIT` | Editor display unit: `px`, `mm`, `cm` |
| `SNAP` | Whether snap-to-grid/snap-to-components is enabled |
| `MOVE_STEP` | Step for moving (`Ctrl+arrows`) and resizing (`Shift+arrows`) in the current unit |
| `DEFAULT_FONT_BOLD`, `DEFAULT_FONT_SIZE` | Default font for new components (set in the top toolbar) |

Change the JDBC URL, user and password in **Settings → Connection settings**.
> Treat `projektant.config` as a file containing credentials — do not share it
> with unauthorized people.

## 3. Your first report — step by step

1. Start the application. A new, empty report contains: a report header, a page
   header, a normal band, a page footer and a report footer.
2. (Optional) **Settings → Report settings**: page size (incl. A4, Letter,
   business cards, custom size in mm), landscape/portrait orientation, margins.
3. (Optional) **Settings → Connection settings**: JDBC URL, user, password.
   For PostgreSQL etc., make sure the JDBC driver is in `drivers/`.
4. Click the normal band to work with it. Open its SQL: right-click the band →
   **SQL** (or double-click the band). Enter a query, e.g.
   `SELECT * FROM Table1`, and click **Save**.
5. Add components from the left toolbar (label, shape, line, barcode, image,
   chart) — click a tool, then click a place on the page.
6. Place components in the right band and set their properties in the right-hand
   panel (position, size, font, color, text…). Double-clicking a text component
   opens the text editor.
7. Bind data: in a label's text enter `:COLUMN` (a column name from the band's
   query), e.g. `:NAME`. The same works in the text of a barcode.
8. **View → Preview** (`F5`) — the application runs the queries and shows the
   report with real data.
9. **File → Save** (`Ctrl+S`) — the report is saved as `.zrpt`.
   **File → Export to PDF** (`Ctrl+E`) — exports to a PDF file.

## 4. Editor interface

- **Left toolbar** — mode and component tools: Move, Resize, Label, Shape,
  Line, Barcode, Graphics, Chart.
- **Center** — the report page with bands and a grid. Scroll with the mouse
  wheel; zoom: **View** menu or `Ctrl+PageUp`/`Ctrl+PageDown`.
- **Right panel** — properties of the selected components or the active band
  (refreshes automatically when the selection changes).
- **Top bar** — move step, default font for new components, snapping (SNAP).

### Working with components

- Selection: click a component; drag over an empty area to select several
  components (rubber-band selection).
- Moving: drag in Move mode, precisely with `Ctrl+arrows` (step from settings).
  Resize: Resize mode or `Shift+arrows`.
- Deleting: `Delete` key or the context menu (right mouse button).
- Copy/paste: `Ctrl+C` / `Ctrl+V` (also from the context menu).
- Alignment and distribution: **Edit → Align components** or the selection's
  context menu — align left/right/top/bottom, center horizontally/vertically,
  distribute evenly horizontally/vertically. Snapping (SNAP) helps align things.
- Undo/redo: **Edit → Undo/Redo** (`Ctrl+Z` / `Ctrl+Y`), also for moves,
  resizes, deletions and SQL/code edits.
- Double-clicking a label/barcode opens the text editor; double-clicking a
  band opens its SQL editor. Database column suggestions: `Ctrl+Space` in the
  text/code editors.
- **View → Component list** — browse and select report components.
- Fullscreen: **View → Toggle fullscreen** (`F11`, also `F12`).

### Common properties

With a component selected, the right-hand panel lets you set: name, position
and size, Z-order (which element is on top), background and text color, font
(name, size, bold, italic), text alignment horizontal/vertical, border,
rotation angle, and visibility (`hidden`/`visible`).

## 5. Bands

A band is a horizontal strip of the report. A component placed in a band is
linked to it; the band's data (the result of its SQL) is available to its
components.

| Band type | Meaning |
|---|---|
| `NORMAL` | Repeated for every row of its SQL query result |
| `CHILD` | Like normal, but uses the parent band's data (parent/child relation); the parent is chosen in the band's properties |
| `HEADER` | Report header — once at the start of the report |
| `FOOTER` | Report footer — once at the end; aggregates over the whole report work here |
| `PAGEH` | Page header — on every page |
| `PAGEF` | Page footer — on every page |
| `GROUPH` / `GROUPF` | Group header/footer — for groups defined by the normal band's "Group by" column |

Adding/removing: the band's context menu (right mouse button) — **Add band**,
**Add band before/after**, **Delete band**; change a band's height by dragging
its bottom edge.

In the active band's properties (right panel after clicking a band) you set:
name, height, band type, whether the band is hidden, the parent band (for
child/group bands) and the grouping column. The **SQL** and **Code** buttons
open the query and band-code editors.

### Band SQL and parameters

- Edit the band's SQL in the **SQL editor** (band context menu or double-click
  the band). The query result provides the columns for the band's components.
- Write query parameters as `:PARAM` in SQL, e.g.
  `SELECT * FROM Table2 WHERE ID = :ID`. Set parameter values in
  **Settings → Parameters** (name–value table) — they are substituted when the
  query runs. Parameters can also be passed on the command line
  (`name=value`, see section 9).
- For a child band, parameters may come from the parent band's row (parent
  columns are visible to the child's query).
- Testing a query: after opening the SQL editor you can run a test select
  (windows showing the result fields and the query result).

## 6. Components

| Component | Description |
|---|---|
| **Label** | Text (plain, HTML or RTF), font formatting, line spacing, auto-expand height, rotation. Text may contain `:COLUMN` substitutions (section 7). |
| **Shape** | Rectangle, circle, rounded rectangle; fill and border color. |
| **Line** | Horizontal or vertical line with adjustable thickness. |
| **Barcode** | Code type: QR, Code 128, EAN-8, EAN-13, UPC, Data Matrix, Aztec, PDF417. The code content is the component text (may be `:COLUMN`). |
| **Graphics** | Image from a file; the image file is embedded in the saved report. |
| **Chart** | Bar, line or pie chart fed by its own SQL query: title, category column, value column, number format, series color, legend, values, grid. In the designer the chart shows sample data / a no-data message. |

## 7. Text and data substitutions

In a component's text (label, barcode) you can use:

- `:COLUMN` — a value of a column from the band's SQL result; without a format
  the raw value is substituted. A column/parameter with the same name wins over
  built-in placeholders (e.g. do not shadow `:DATE` if you have a `DATE` column).
- Inline value formatting:
  - `:COLUMN{dd.MM.yyyy}` — date with a `DateTimeFormatter` pattern
  - `:COLUMN{#,##0.00}` — number with a `DecimalFormat` pattern
  - `:COLUMN{date:yyyy-MM-dd}` / `:COLUMN{number:#,##0.00}` — forced format kind
- Label defaults (properties panel): **Date format** and **Number format**
  used when a column has no inline format.
- Built-in values: `:DATE{...}`, `:TIME{...}`, `:NOW`, `:PAGE`, `:PAGES`
  (current date/time, page number, total pages). Without a pattern the
  component's date/number format is used (defaults: `:DATE` = `dd.MM.yyyy`,
  `:TIME` = `HH:mm:ss`). The long forms `:CURRENT_DATE`, `:CURRENT_TIME`,
  `:CURRENT_DATETIME`, `:PAGE_NUMBER`, `:TOTAL_PAGES` always mean the built-in
  values.
- Ordinal numbers: `:ROWNUM` (aliases `:NR`, `:LP`) — row number from the
  current query (reset per band); `:GROUPROW` — row number within the current
  group (on a group footer: the group's row count).
- Aggregates (only on a group footer `GROUPF` and the report footer `FOOTER`):
  `:SUM(COLUMN)`, `:AVG(...)`, `:MAX(...)`, `:MIN(...)`, `:COUNT(COLUMN)`,
  `:COUNT(*)` — scoped to the rows of the closing group or all report rows.
  Formatting works too, e.g. `:SUM(COLUMN){#,##0.00}`.
- Help: the formatting help window opens with `F1` in the main window and in
  text editors (in the band-code editor `F1` opens the code help instead).
- An invalid format pattern or a mismatched value type leaves the raw value.

## 8. Band code

Band code (**Edit code** in the band's context menu; the **Test** button in the
editor validates syntax without executing) runs for every data row and can
conditionally change properties of components or of the band itself.

Syntax:

```text
Label1.visible = false;
Label1.text = "Total";
Label1.bg = #FFCC00;
if (fields.AMOUNT > 100 && comp.width >= 200) { Label1.bg = #FF0000; }
else if (IsEmpty(:NAME)) { Label1.text = Iif(IsEmpty(:NAME), "-", Upper(:NAME)); }
else { Result1.hidden = true; }
```

- Assignments: `ComponentName.property = value;` (any component property, e.g.
  `text`, `visible`, `width`, `height`, `x`, `y`, `rotation`) and
  `name.setProperty(value);`. For a band: `name.hidden = true;`.
- Property shortcuts: `bg`, `fg`, `bold`, `italic`, `fontName`, `fontSize`,
  `halign`, `valign`, `x`, `y`, `rotation`, `dateFormat`, `numberFormat`.
- Data: `fields.NAME` (current row), `params.NAME` (parameters),
  `DataService.FieldList.NAME`, `DataService.Parameters.NAME` or `:NAME`
  (FieldList first, then parameters; case-insensitive). Assigning to a
  field/parameter creates the entry if missing, e.g. `params.YEAR = 2026;`.
  `fields.ROWNUM`/`fields.GROUPROW` work as in component text.
- Conditions: `if (...) { ... } else if (...) { ... } else { ... }`; operators
  `== != < <= > >= && || !` and arithmetic `+ - * /`.
- Local variables of a single execution: `total = 0; total += fields.AMOUNT;`,
  `var x = ...;`, read via `vars.name`. Variable names are case-insensitive.
- Colors: `#RRGGBB`, `#RRGGBBAA`, `R,G,B[,A]` or a color name.
- Boolean literals `true`/`false`; helper functions (incl. `Iif`, `Coalesce`,
  `Nvl`, `IsEmpty`, `IsBlank`, `IsNumber`, `Len/Trim/Upper/Lower`, `Substring`,
  `Replace`, `StartsWith/EndsWith/IndexOf`, `Contains/ContainsIgnoreCase`,
  `Round`, `Floor/Ceil/Abs`, `Min/Max`, `ToNumber/ToInt`, `ToString`,
  `FormatNumber`, `FormatDate`, `Now()`, `Today()`).
- Database column suggestions in the code editor: `Ctrl+Space`.
- Code help opens with `F1` in the band-code editor.

Note: sizes in component properties and code are given in internal pixels
(1 mm = 5 px), regardless of the display unit.

## 9. Preview, PDF and printing

- **Preview** (**View → Preview** or `F5`): renders the report from the current
  data (band queries, band code) and shows it in the preview window. The
  preview is for checking the resulting layout — it is not an editor; close it
  with the **Close** button.
- **Export to PDF** (**File → Export to PDF**, `Ctrl+E`): renders the report
  and writes the result to a chosen PDF file (no printer needed).
- **Command line (headless)** — a saved `.zrpt` report can be printed or
  exported to PDF without opening the editor:

```text
java -jar Projektant.jar --print <report.zrpt> <printer name> [param=value ...]
java -jar Projektant.jar --pdf <report.zrpt> <output.pdf> [param=value ...]
```

  The `--print` prefix is optional
  (`java -jar Projektant.jar <report.zrpt> <printer>`). Extra `name=value`
  arguments are passed to the report as parameters (matching `:PARAM`
  placeholders in SQL). From compiled classes instead of the JAR:
  `java -cp "bin;resources;library/okapibarcode-0.5.2.jar;library/openpdf-1.3.45.jar" projektant.PMainWindow --pdf <report.zrpt> <output.pdf>`.
  A single `<report.zrpt>` argument opens the report in the GUI.

## 10. Files and the report format

- Reports are saved as `.zrpt` files (ZIP archives) containing `components.xml`
  (page/report settings and component definitions) and `bands.xml` (band
  definitions: name, height, type and their SQL queries).
- **File** menu: New (`Ctrl+N`), Open (`Ctrl+O`), Save (`Ctrl+S`),
  Save As (`Ctrl+Shift+S`), Export to PDF (`Ctrl+E`), Exit (`Alt+F4`).
  When saving over an existing file, the application asks for confirmation.
- Images placed in a report are embedded in the report file (encoded); a chart
  component stores its own SQL query.

## 11. Keyboard shortcuts

| Shortcut | Action |
|---|---|
| `Ctrl+N` / `Ctrl+O` / `Ctrl+S` / `Ctrl+Shift+S` | New / Open / Save / Save As |
| `Ctrl+E` | Export to PDF |
| `Ctrl+Z` / `Ctrl+Y` | Undo / Redo |
| `Ctrl+C` / `Ctrl+V` | Copy / Paste selected components |
| `Delete` | Delete selected components |
| `F5` | Preview |
| `F11` (also `F12`) | Fullscreen |
| `Ctrl++` / `Ctrl+-` | Zoom in / Zoom out |
| `Ctrl+PageUp` / `Ctrl+PageDown` | Zoom in / Zoom out (step 0.25) |
| `Ctrl+arrows` | Move selection by the step (`MOVE_STEP`) |
| `Shift+arrows` | Resize selection by the step |
| `F1` | Formatting help (in the band-code editor: code help) |
| `Ctrl+Space` | Database column suggestions (in text and code editors) |

## 12. Troubleshooting

- **Empty preview / no data**: check the band SQL (does it return rows), the
  connection settings and the JDBC driver in `drivers/`, and the parameter
  values (**Settings → Parameters**). Test the query with the test select in
  the SQL editor.
- **`:COLUMN` is not substituted**: make sure the column exists in the band's
  SQL result (case-insensitive) and the component is in that band. On a page
  header/footer and in a normal band, aggregates (`:SUM(...)` etc.) are
  intentionally left unchanged — they only work on a group footer and the
  report footer.
- **A column named like a built-in placeholder** (e.g. a `DATE` column) wins
  for the short forms (`:DATE`) — use the long form or rename the column.
- **Wrong date/number formatting**: check the pattern (date:
  `DateTimeFormatter`, number: `DecimalFormat`) and the value type; otherwise
  the raw value is left. Help: `F1` in the text editor.
- **Band code does not work**: use the **Test** button in the code editor (it
  validates syntax and property names without executing) and the `F1` help.
- **Database driver not found**: put the JDBC driver JAR in `drivers/` and
  check `JDBC.URL` in `projektant.config` (launch the application from the
  folder containing that file).
- **CLI PDF export/printing fails**: check the report/PDF file paths, the
  printer name, and whether the running JAR was exported from current sources
  (it contains the libraries from `library/`).
- **Wrong decimal separator / number format**: set the report's decimal
  separator in **Report settings**, and individual components' number formats
  with a format pattern (section 7).
