# Projektant

Projektant is a desktop report designer written in Java (Swing). It lets you visually build printable, data-driven reports and save them as `.zrpt` files.

## Features

- Visual WYSIWYG editor with zoom, grid, fullscreen mode, and multi-select/copy/paste.
- Report components: label (text), shape, barcode, and image.
- Barcode support via [Okapi Barcode](https://github.com/woo-j/OkapiBarcode) (QR, Code 128, EAN-8/13, UPC, Data Matrix, PDF417, Aztec).
- Band-based layout: report header/footer, page header/footer, normal bands, and child bands (with parent/child data relationship).
- Data binding over JDBC: SQL per band with `:PARAM` placeholders, column substitution (`:COLUMN`) in component text.
- Report parameters (including parameters passed from the command line).
- Component scripting (`code`) with a small expression/assignment language for conditional formatting and property changes.
- Preview and printing.
- Headless command-line printing of a saved report to a named printer.
- Headless command-line PDF export via [OpenPDF](https://github.com/LibrePDF/OpenPDF).
- UI language: English and Polish.
- Units: px / mm / cm.

## Requirements

- Java 25 (project targets Java 25).
- [okapibarcode-0.5.2.jar](https://github.com/woo-j/OkapiBarcode) (included in `library/`).
- [openpdf-1.3.45.jar](https://github.com/LibrePDF/OpenPDF) (included in `library/`, LGPL/MPL; used for PDF export).
- A JDBC driver for your database, placed in the `drivers/` directory (SQLite and PostgreSQL drivers are included).

## Project layout

- `src/` - application sources (entry point: `projektant.PMainWindow`).
- `resources/` - icons and locale files (`resources/locale/`).
- `library/` - third-party libraries.
- `drivers/` - JDBC driver jars loaded at runtime.
- `projektant.config` - application settings (JDBC URL, user, language, unit).

## Command-line printing and PDF export

A saved report can be printed without opening the GUI:

```text
java -jar Projektant.jar [--print] <report.zrpt> <printer name> [param=value ...]
```

or exported directly to a PDF file (no printer required):

```text
java -jar Projektant.jar --pdf <report.zrpt> <output.pdf> [param=value ...]
```

When running from compiled classes instead of a re-exported `Projektant.jar`:

```text
java -cp "bin;resources;library/okapibarcode-0.5.2.jar;library/openpdf-1.3.45.jar" projektant.PMainWindow --pdf <report.zrpt> <output.pdf> [param=value ...]
```

Additional `name=value` arguments are passed to the report as parameters. Re-export `Projektant.jar` from Eclipse after adding `library/openpdf-1.3.45.jar` so the runnable JAR contains OpenPDF, or run from compiled classes as shown above.

## Report format

Reports are saved as `.zrpt` files (ZIP archives) containing:

- `components.xml` - report/page settings and component definitions.
- `bands.xml` - band definitions (name, height, type) and their SQL queries.

## Configuration

`projektant.config` stores application settings, for example:

```properties
JDBC.URL=jdbc:sqlite:test.db
LANG=EN
UNIT=px
USERNAME=
PASSWORD=
```

- `LANG` - `EN` or `PL`.
- `UNIT` - `px`, `mm`, or `cm`.
- `JDBC.URL` - JDBC connection string. For `jdbc:sqlite`, no username/password is required.

## Driver connection strings:
		 
- org.sqlite.JDBC: jdbc:sqlite:filename.db
- com.mysql.jdbc.Driver: jdbc:mysql://localhost:3306/myDBName
- oracle.jdbc.driver.OracleDriver: jdbc:oracle:thin:@localhost:1521:xe
- com.microsoft.sqlserver.jdbc.SQLServerDriver: jdbc:sqlserver://localhost:1433;databaseName=myDBName
- org.postgresql.Driver: jdbc:postgresql://localhost:5432/myDBName
- sun.jdbc.odbc.JdbcOdbcDrive: jdbc:odbc:Driver={Driver Name}; DBQ=name

## Notes

- The app loads JDBC drivers dynamically from the `drivers/` folder. Add the driver jar for your database there.
