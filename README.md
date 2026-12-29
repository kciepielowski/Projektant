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
- PDF export via [OpenPDF](https://github.com/librepdf/openpdf)
- UI language: English and Polish.
- Units: px / mm / cm.

## Requirements

- Java 25 (project targets Java 25).
- [okapibarcode-0.5.2.jar](https://github.com/woo-j/OkapiBarcode) (included in `library/`).
- A JDBC driver for your database, placed in the `drivers/` directory (SQLite and PostgreSQL drivers are included).

## Project layout

- `src/` - application sources (entry point: `projektant.PMainWindow`).
- `resources/` - icons and locale files (`resources/locale/`).
- `library/` - third-party libraries.
- `drivers/` - JDBC driver jars loaded at runtime.
- `projektant.config` - application settings (JDBC URL, user, language, unit).

## Command-line printing

A saved report can be printed without opening the GUI:

```text
java --jar projektant.jar <report.zrpt> <printer name> [param=value ...]
```

Additional `name=value` arguments are passed to the report as parameters.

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

## Notes

- The app loads JDBC drivers dynamically from the `drivers/` folder. Add the driver jar for your database there.
