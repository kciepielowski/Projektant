package projektant.services;

import java.awt.Component;
import java.awt.Container;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.print.PageFormat;
import java.awt.print.Printable;
import java.awt.print.PrinterException;
import java.awt.print.PrinterJob;
import java.io.File;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

import javax.print.DocFlavor;
import javax.print.PrintService;
import javax.print.PrintServiceLookup;
import javax.swing.JComponent;

import projektant.ExtPanel;
import projektant.Globals;
import projektant.PMainWindow;

/**
 * Prints a saved .zrpt report to a named printer in headless mode.
 */
public class ReportPrintService {
	private static final double PX_PER_MM = 5.0;
	private static final double MM_TO_PT = 72.0 / 25.4;

	public static void printReport(String reportPath, String printerName) throws PrinterException {
		File file = new File(reportPath);
		if (!file.isFile()) {
			throw new IllegalArgumentException("Report file not found: " + reportPath);
		}
		if (printerName == null || printerName.trim().isEmpty()) {
			throw new IllegalArgumentException("Printer name is empty");
		}

		Globals.content = new ExtPanel();
		Globals.page = new ExtPanel();
		AppProperties.readProperties();
		PMainWindow.applyLocale();
		FilesService.OpenReport(file);

		try {
			ReportRenderer renderer = new ReportRenderer();
			disableDoubleBuffering(renderer.getContent());
			PrintService target = findPrinter(printerName.trim());
			PrinterJob job = PrinterJob.getPrinterJob();
			job.setPrintService(target);

			int pageWidth = renderer.getPageWidth();
			int onePageHeight = renderer.getOnePageHeight();
			int totalPages = renderer.getPageCount();
			PageFormat format = job.getPageFormat(null);
			boolean reportLandscape = pageWidth > onePageHeight;
			if ((format.getWidth() > format.getHeight()) != reportLandscape) {
				format.setOrientation(reportLandscape ? PageFormat.LANDSCAPE : PageFormat.PORTRAIT);
			}
			job.setPrintable(new ReportPrintable(
					renderer.getContent(), pageWidth, onePageHeight, totalPages), format);
			job.print();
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

	private static PrintService findPrinter(String printerName) {
		PrintService[] services = PrintServiceLookup.lookupPrintServices(
				DocFlavor.SERVICE_FORMATTED.PRINTABLE, null);
		List<String> names = new ArrayList<String>();
		PrintService found = null;
		for (PrintService service : services) {
			names.add(service.getName());
			if (service.getName().equalsIgnoreCase(printerName) && found == null) {
				found = service;
			}
		}
		if (found == null) {
			throw new IllegalArgumentException(
					"Printer not found: " + printerName + ". Available printers: " + names);
		}
		return found;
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

	private static class ReportPrintable implements Printable {
		private final ExtPanel content;
		private final int pageWidth;
		private final int onePageHeight;
		private final int totalPages;

		ReportPrintable(ExtPanel content, int pageWidth, int onePageHeight, int totalPages) {
			this.content = content;
			this.pageWidth = pageWidth;
			this.onePageHeight = onePageHeight;
			this.totalPages = totalPages;
		}

		@Override
		public int print(Graphics graphics, PageFormat format, int pageIndex) throws PrinterException {
			if (pageIndex < 0 || pageIndex >= totalPages) {
				return NO_SUCH_PAGE;
			}
			Graphics2D g2 = (Graphics2D) graphics.create();
			try {
				double naturalWidth = pageWidth * MM_TO_PT / PX_PER_MM;
				double naturalHeight = onePageHeight * MM_TO_PT / PX_PER_MM;
				double fit = Math.min(format.getImageableWidth() / naturalWidth,
						format.getImageableHeight() / naturalHeight);
				double scale = Math.min(1.0, fit);
				double tx = format.getImageableX()
						+ (format.getImageableWidth() - naturalWidth * scale) / 2.0;
				double ty = format.getImageableY();
				g2.translate(tx, ty);
				g2.scale(scale, scale);
				g2.clipRect(0, 0, pageWidth, onePageHeight);
				g2.translate(0, -pageIndex * onePageHeight);
				content.print(g2);
			} finally {
				g2.dispose();
			}
			return PAGE_EXISTS;
		}
	}
}
