package projektant.services;

import java.awt.Component;
import java.awt.Container;
import java.awt.Font;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.sql.SQLException;

import javax.swing.JComponent;

import com.lowagie.text.Document;
import com.lowagie.text.DocumentException;
import com.lowagie.text.Rectangle;
import com.lowagie.text.pdf.BaseFont;
import com.lowagie.text.pdf.DefaultFontMapper;
import com.lowagie.text.pdf.FontMapper;
import com.lowagie.text.pdf.PdfContentByte;
import com.lowagie.text.pdf.PdfGraphics2D;
import com.lowagie.text.pdf.PdfWriter;

import projektant.ExtPanel;
import projektant.Globals;
import projektant.PMainWindow;

/**
 * Exports a report to a PDF file using OpenPDF: a saved .zrpt report in
 * headless mode, or the report currently loaded in the editor.
 * Shares report rendering (data substitution, band repeats, pagination) with
 * the preview window and command-line printing.
 */
public class ReportPdfService {
	private static final double PX_PER_MM = 5.0;
	private static final double MM_TO_PT = 72.0 / 25.4;

	// Style order: plain, bold, italic, bold+italic. Identity-H keeps Unicode
	// characters (including Polish diacritics) intact, unlike the CP1252 Base14
	// fonts used by DefaultFontMapper.
	private static final String[][] SANS_FONTS = {
			{ "C:/Windows/Fonts/arial.ttf", "/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf",
					"/usr/share/fonts/truetype/liberation2/LiberationSans-Regular.ttf",
					"/System/Library/Fonts/Supplemental/Arial.ttf" },
			{ "C:/Windows/Fonts/arialbd.ttf", "/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf",
					"/usr/share/fonts/truetype/liberation2/LiberationSans-Bold.ttf",
					"/System/Library/Fonts/Supplemental/Arial Bold.ttf" },
			{ "C:/Windows/Fonts/ariali.ttf", "/usr/share/fonts/truetype/dejavu/DejaVuSans-Oblique.ttf",
					"/usr/share/fonts/truetype/liberation2/LiberationSans-Italic.ttf",
					"/System/Library/Fonts/Supplemental/Arial Italic.ttf" },
			{ "C:/Windows/Fonts/arialbi.ttf", "/usr/share/fonts/truetype/dejavu/DejaVuSans-BoldOblique.ttf",
					"/usr/share/fonts/truetype/liberation2/LiberationSans-BoldItalic.ttf",
					"/System/Library/Fonts/Supplemental/Arial Bold Italic.ttf" }
	};
	private static final String[][] SERIF_FONTS = {
			{ "C:/Windows/Fonts/times.ttf", "/usr/share/fonts/truetype/dejavu/DejaVuSerif.ttf",
					"/usr/share/fonts/truetype/liberation2/LiberationSerif-Regular.ttf",
					"/System/Library/Fonts/Supplemental/Times New Roman.ttf" },
			{ "C:/Windows/Fonts/timesbd.ttf", "/usr/share/fonts/truetype/dejavu/DejaVuSerif-Bold.ttf",
					"/usr/share/fonts/truetype/liberation2/LiberationSerif-Bold.ttf",
					"/System/Library/Fonts/Supplemental/Times New Roman Bold.ttf" },
			{ "C:/Windows/Fonts/timesi.ttf", "/usr/share/fonts/truetype/dejavu/DejaVuSerif-Italic.ttf",
					"/usr/share/fonts/truetype/liberation2/LiberationSerif-Italic.ttf",
					"/System/Library/Fonts/Supplemental/Times New Roman Italic.ttf" },
			{ "C:/Windows/Fonts/timesbi.ttf", "/usr/share/fonts/truetype/dejavu/DejaVuSerif-BoldItalic.ttf",
					"/usr/share/fonts/truetype/liberation2/LiberationSerif-BoldItalic.ttf",
					"/System/Library/Fonts/Supplemental/Times New Roman Bold Italic.ttf" }
	};
	private static final String[][] MONO_FONTS = {
			{ "C:/Windows/Fonts/cour.ttf", "/usr/share/fonts/truetype/dejavu/DejaVuSansMono.ttf",
					"/usr/share/fonts/truetype/liberation2/LiberationMono-Regular.ttf",
					"/System/Library/Fonts/Supplemental/Courier New.ttf" },
			{ "C:/Windows/Fonts/courbd.ttf", "/usr/share/fonts/truetype/dejavu/DejaVuSansMono-Bold.ttf",
					"/usr/share/fonts/truetype/liberation2/LiberationMono-Bold.ttf",
					"/System/Library/Fonts/Supplemental/Courier New Bold.ttf" },
			{ "C:/Windows/Fonts/couri.ttf", "/usr/share/fonts/truetype/dejavu/DejaVuSansMono-Oblique.ttf",
					"/usr/share/fonts/truetype/liberation2/LiberationMono-Italic.ttf",
					"/System/Library/Fonts/Supplemental/Courier New Italic.ttf" },
			{ "C:/Windows/Fonts/courbi.ttf", "/usr/share/fonts/truetype/dejavu/DejaVuSansMono-BoldOblique.ttf",
					"/usr/share/fonts/truetype/liberation2/LiberationMono-BoldItalic.ttf",
					"/System/Library/Fonts/Supplemental/Courier New Bold Italic.ttf" }
	};

	public static void exportPdf(String reportPath, String pdfPath) throws IOException, DocumentException {
		File report = new File(reportPath);
		if (!report.isFile()) {
			throw new IllegalArgumentException("Report file not found: " + reportPath);
		}
		if (pdfPath == null || pdfPath.trim().isEmpty()) {
			throw new IllegalArgumentException("PDF output path is empty");
		}
		File output = new File(pdfPath.trim());
		ensureParentDirectory(output);

		Globals.content = new ExtPanel();
		Globals.page = new ExtPanel();
		Globals.componentList.clear();
		Globals.bandList.clear();
		AppProperties.readProperties();
		PMainWindow.applyLocale();
		FilesService.OpenReport(report);

		try {
			ReportRenderer renderer = new ReportRenderer();
			writePdf(renderer, output);
		} finally {
			if (Globals.connection != null) {
				try {
					Globals.connection.close();
				} catch (SQLException e) {
					// ignore
				}
				Globals.connection = null;
			}
		}
	}

	/**
	 * Exports the report currently loaded in the editor to a PDF file.
	 * Unlike {@link #exportPdf(String, String)} this renders the in-memory
	 * {@link Globals} state (including unsaved changes), leaving the editor
	 * content and the database connection untouched.
	 */
	public static void exportCurrentReportToPdf(File output) throws IOException, DocumentException {
		if (output == null) {
			throw new IllegalArgumentException("PDF output path is empty");
		}
		ensureParentDirectory(output);
		ReportRenderer renderer = new ReportRenderer();
		writePdf(renderer, output);
	}

	private static void ensureParentDirectory(File output) throws IOException {
		File parent = output.getAbsoluteFile().getParentFile();
		if (parent != null && !parent.exists() && !parent.mkdirs()) {
			throw new IOException("Cannot create output directory: " + parent);
		}
	}

	private static void writePdf(ReportRenderer renderer, File output) throws IOException, DocumentException {
		disableDoubleBuffering(renderer.getContent());

		int pageWidth = renderer.getPageWidth();
		int onePageHeight = renderer.getOnePageHeight();
		int totalPages = renderer.getPageCount();
		double scale = MM_TO_PT / PX_PER_MM;
		float pdfWidth = (float) (pageWidth * scale);
		float pdfHeight = (float) (onePageHeight * scale);

		Document document = new Document(new Rectangle(pdfWidth, pdfHeight), 0, 0, 0, 0);
		try (FileOutputStream out = new FileOutputStream(output)) {
			PdfWriter writer = PdfWriter.getInstance(document, out);
			document.open();
			FontMapper fontMapper = new UnicodeFontMapper();
			for (int pageIndex = 0; pageIndex < totalPages; pageIndex++) {
				document.newPage();
				PdfContentByte cb = writer.getDirectContent();
				PdfGraphics2D g2 = new PdfGraphics2D(cb, pdfWidth, pdfHeight, fontMapper, false, false, 0f);
				try {
					g2.scale(scale, scale);
					g2.clipRect(0, 0, pageWidth, onePageHeight);
					g2.translate(0, -pageIndex * onePageHeight);
					renderer.getContent().print(g2);
				} finally {
					g2.dispose();
				}
			}
			document.close();
		}
	}

	private static void disableDoubleBuffering(Container container) {
		if (container instanceof JComponent) {
			((JComponent) container).setDoubleBuffered(false);
		}
		for (Component child : container.getComponents()) {
			if (child instanceof Container) {
				disableDoubleBuffering((Container) child);
			}
		}
	}

	private static BaseFont createFont(String[] candidates) {
		for (String candidate : candidates) {
			if (new File(candidate).isFile()) {
				try {
					return BaseFont.createFont(candidate, BaseFont.IDENTITY_H, BaseFont.EMBEDDED, true, null, null);
				} catch (Exception e) {
					// try the next installed font
				}
			}
		}
		return null;
	}

	private static BaseFont[] loadFontFamily(String[][] styleCandidates) {
		BaseFont regular = createFont(styleCandidates[0]);
		if (regular == null) {
			return null;
		}
		BaseFont[] family = new BaseFont[4];
		family[0] = regular;
		for (int i = 1; i < family.length; i++) {
			BaseFont styled = createFont(styleCandidates[i]);
			family[i] = styled != null ? styled : regular;
		}
		return family;
	}

	private static class UnicodeFontMapper implements FontMapper {
		private final DefaultFontMapper fallback = new DefaultFontMapper();
		private final BaseFont[] sans = loadFontFamily(SANS_FONTS);
		private final BaseFont[] serif = loadFontFamily(SERIF_FONTS);
		private final BaseFont[] mono = loadFontFamily(MONO_FONTS);

		@Override
		public BaseFont awtToPdf(Font font) {
			if (font == null) {
				return fallback.awtToPdf(null);
			}
			String name = font.getName().toLowerCase();
			BaseFont[] family;
			if (name.contains("mono") || name.equals("dialoginput") || name.contains("courier")
					|| name.contains("consolas")) {
				family = mono;
			} else if (name.contains("serif") || name.contains("times")) {
				family = serif;
			} else {
				family = sans;
			}
			if (family == null) {
				return fallback.awtToPdf(font);
			}
			int style = (font.isBold() ? 1 : 0) + (font.isItalic() ? 2 : 0);
			return family[style];
		}

		@Override
		public Font pdfToAwt(BaseFont font, int size) {
			return fallback.pdfToAwt(font, size);
		}
	}
}
