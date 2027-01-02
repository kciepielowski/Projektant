package projektant.services;

import java.awt.Component;
import java.awt.Cursor;
import java.awt.GraphicsEnvironment;
import java.io.BufferedInputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import java.util.zip.ZipOutputStream;

import javax.swing.JFileChooser;
import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import javax.swing.filechooser.FileFilter;
import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.parsers.ParserConfigurationException;
import javax.xml.transform.Transformer;
import javax.xml.transform.TransformerException;
import javax.xml.transform.TransformerFactory;
import javax.xml.transform.dom.DOMSource;
import javax.xml.transform.stream.StreamResult;

import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.xml.sax.SAXException;

import projektant.Band;
import projektant.Globals;
import projektant.PMainWindow;
import projektant.component.helpers.ComponentsInterface;

public class FilesService {
	/** Report file associated with the current editor content; null for an unsaved report. */
	private static File currentReportFile;

	public static File getCurrentReportFile() {
		return currentReportFile;
	}

	private static void LocalizeFileDialog(javax.swing.JComponent komponent) {
		UIManager.put("FileChooser.openDialogTitleText", Globals.trans.getString("openDialogTitleText"));
		UIManager.put("FileChooser.saveDialogTitleText", Globals.trans.getString("saveDialogTitleText"));
		UIManager.put("FileChooser.lookInLabelText", Globals.trans.getString("lookInLabelText"));
		UIManager.put("FileChooser.saveInLabelText", Globals.trans.getString("saveInLabelText"));
		UIManager.put("FileChooser.openButtonText", Globals.trans.getString("openButtonText"));
		UIManager.put("FileChooser.saveButtonText", Globals.trans.getString("saveButtonText"));
		UIManager.put("FileChooser.cancelButtonText", Globals.trans.getString("cancelButtonText"));
		UIManager.put("FileChooser.fileNameLabelText", Globals.trans.getString("fileNameLabelText"));
		UIManager.put("FileChooser.filesOfTypeLabelText", Globals.trans.getString("filesOfTypeLabelText"));
		UIManager.put("FileChooser.openButtonToolTipText", Globals.trans.getString("openButtonToolTipText"));
		UIManager.put("FileChooser.saveButtonToolTipText", Globals.trans.getString("saveButtonToolTipText"));
		UIManager.put("FileChooser.cancelButtonToolTipText", Globals.trans.getString("cancelButtonToolTipText"));
		UIManager.put("FileChooser.fileNameHeaderText", Globals.trans.getString("fileNameHeaderText"));
		UIManager.put("FileChooser.upFolderToolTipText", Globals.trans.getString("upFolderToolTipText"));
		UIManager.put("FileChooser.homeFolderToolTipText", Globals.trans.getString("homeFolderToolTipText"));
		UIManager.put("FileChooser.newFolderToolTipText", Globals.trans.getString("newFolderToolTipText"));
		UIManager.put("FileChooser.listViewButtonToolTipText", Globals.trans.getString("listViewButtonToolTipText"));
		UIManager.put("FileChooser.newFolderButtonText", Globals.trans.getString("newFolderButtonText"));
		UIManager.put("FileChooser.renameFileButtonText", Globals.trans.getString("renameFileButtonText"));
		UIManager.put("FileChooser.deleteFileButtonText", Globals.trans.getString("deleteFileButtonText"));
		UIManager.put("FileChooser.filterLabelText", Globals.trans.getString("filterLabelText"));
		UIManager.put("FileChooser.detailsViewButtonToolTipText",
				Globals.trans.getString("detailsViewButtonToolTipText"));
		UIManager.put("FileChooser.fileSizeHeaderText", Globals.trans.getString("fileSizeHeaderText"));
		UIManager.put("FileChooser.fileDateHeaderText", Globals.trans.getString("fileDateHeaderText"));
		SwingUtilities.updateComponentTreeUI(komponent);
	}
	public static File OpenGraphicFile() {
		File file;
		JFileChooser fd = new JFileChooser();
		LocalizeFileDialog(fd);
		FileFilter ff = new FileFilter() {
			@Override
			public boolean accept(File f) {
				return (f.getName().toLowerCase().endsWith(".jpg") ||
						f.getName().toLowerCase().endsWith(".jpeg") ||
						f.getName().toLowerCase().endsWith(".bmp") ||
						f.getName().toLowerCase().endsWith(".png") ||f.isDirectory());
			}
			@Override
			public String getDescription() {
				return Globals.trans.getString("IMAGES");
			}
		};
		fd.removeChoosableFileFilter(fd.getChoosableFileFilters()[0]);
		fd.addChoosableFileFilter(ff);
		int returnVal = fd.showOpenDialog(Globals.mainWindow);
		if (returnVal == JFileChooser.APPROVE_OPTION) {
			file = fd.getSelectedFile();
		} else {
			return null;
		}
		return file;
		}
	public static void OpenReport() {
		JFileChooser fd = createReportFileChooser();
		if (currentReportFile != null) {
			fd.setSelectedFile(currentReportFile);
		}
		int returnVal = fd.showOpenDialog(Globals.mainWindow);
		if (returnVal != JFileChooser.APPROVE_OPTION) {
			return;
		}
		File file = normalizeReportFile(fd.getSelectedFile());
		OpenReport(file);
	}

	private static JFileChooser createReportFileChooser() {
		return createFileChooser(".zrpt", "ZRPT file");
	}

	private static JFileChooser createPdfFileChooser() {
		return createFileChooser(".pdf", Globals.trans.getString("PDF_FILE"));
	}

	private static JFileChooser createFileChooser(String extension, String description) {
		JFileChooser fd = new JFileChooser();
		LocalizeFileDialog(fd);
		FileFilter ff = new FileFilter() {
			@Override
			public boolean accept(File f) {
				return (f.isDirectory() || f.getName().toLowerCase().endsWith(extension));
			}

			@Override
			public String getDescription() {
				return description;
			}
		};
		fd.addChoosableFileFilter(ff);
		fd.removeChoosableFileFilter(fd.getChoosableFileFilters()[0]);
		return fd;
	}

	private static File normalizeReportFile(File file) {
		return normalizeFileExtension(file, ".zrpt");
	}

	private static File normalizePdfFile(File file) {
		return normalizeFileExtension(file, ".pdf");
	}

	private static File normalizeFileExtension(File file, String extension) {
		if (file == null) {
			return null;
		}
		File normalized = file.isAbsolute() ? file : file.getAbsoluteFile();
		if (!normalized.getName().toLowerCase().endsWith(extension)) {
			File parent = normalized.getParentFile();
			String fileName = normalized.getName() + extension;
			normalized = parent == null ? new File(fileName) : new File(parent, fileName);
		}
		return normalized;
	}

	private static boolean confirmReplace(File file) {
		if (!file.exists()) {
			return true;
		}
		String message = Globals.trans.getString("CONFIRM_REPLACE_MESSAGE")
				+ System.lineSeparator() + file.getAbsolutePath();
		int answer = JOptionPane.showConfirmDialog(Globals.mainWindow, message,
				Globals.trans.getString("CONFIRM_REPLACE_TITLE"),
				JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
		return answer == JOptionPane.YES_OPTION;
	}

	private static void setCurrentReportFile(File file) {
		currentReportFile = file;
		if (Globals.mainWindow != null) {
			Globals.mainWindow.setTitle(file == null ? "Projektant" : file.getName() + " - Projektant");
		}
	}

	private static void clearReport() {
		projektant.PropertiesPanel.commitPendingEdit();
		UndoService.reset();
		Globals.activeComponent = null;
		Globals.activeBand = null;
		Globals.bandPointer = null;
		Globals.headerBand = null;
		Globals.footerBand = null;
		Globals.pageHeaderBand = null;
		Globals.pageFooterBand = null;
		for (Component l : Globals.content.getComponents()) {
			if (l instanceof ComponentsInterface) {
				Globals.content.remove((Component) l);
				Globals.componentList.remove((ComponentsInterface) l);
				((ComponentsInterface) l).disposeComponent();
			} else if (l instanceof Band) {
				Band band = (Band) l;
				band.setFatherBand(null);
				band.setChildBand(null);
				Globals.content.remove((Component) l);
				Globals.bandList.remove(band);
				band.disposeComponent();
			}
		}
		Globals.selectionList.clear();
		PMainWindow.refreshPropertiesPanel();
	}

	public static void NewReport() {
		clearReport();
		setCurrentReportFile(null);
		PMainWindow.addBand(100, projektant.enums.BandType.HEADER.name());
		PMainWindow.addBand(100, projektant.enums.BandType.PAGEH.name());
		PMainWindow.addBand(100, projektant.enums.BandType.NORMAL.name());
		PMainWindow.addBand(100, projektant.enums.BandType.PAGEF.name());
		PMainWindow.addBand(100, projektant.enums.BandType.FOOTER.name());
		Globals.setPages(true);
		Globals.content.repaint();
	}

	public static void OpenReport(File file) {
		if (file == null) {
			return;
		}
		// OpenReport(File) receives the exact path to open; extension completion is
		// only applied to paths chosen in the file dialog.
		File reportFile = file.isAbsolute() ? file : file.getAbsoluteFile();
		clearReport();
		boolean reportLoaded = false;
		try (ZipFile zipFile = new ZipFile(reportFile)) {
			ZipEntry zipEntry = zipFile.getEntry("bands.xml");
			try (InputStream inputStream = new BufferedInputStream(zipFile.getInputStream(zipEntry))) {
				DocumentBuilderFactory docFactory = DocumentBuilderFactory.newInstance();
				DocumentBuilder docBuilder = docFactory.newDocumentBuilder();
				Document doc = docBuilder.parse(inputStream);
				Globals.parseDocToBands(doc);
			} catch (ParserConfigurationException | SAXException e) {
				e.printStackTrace();
			}
			zipEntry = zipFile.getEntry("components.xml");
			try (InputStream inputStream = new BufferedInputStream(zipFile.getInputStream(zipEntry))) {
				DocumentBuilderFactory docFactory = DocumentBuilderFactory.newInstance();
				DocumentBuilder docBuilder = docFactory.newDocumentBuilder();
				Document doc = docBuilder.parse(inputStream);
				Globals.parseDocToComponents(doc, true, false);
			} catch (ParserConfigurationException | SAXException e) {
				e.printStackTrace();
			}
			reportLoaded = true;
		} catch (IOException e) {
			e.printStackTrace();
			setCurrentReportFile(null);
		}
		if (reportLoaded) {
			setCurrentReportFile(reportFile);
		}
		Globals.content.repaint();
		Globals.setPages(true);
	}

	public static void SaveReport() {
		if (currentReportFile == null) {
			SaveReportAs();
			return;
		}
		writeReportFile(currentReportFile);
	}

	public static void SaveReportAs() {
		JFileChooser fd = createReportFileChooser();
		fd.setDialogTitle(Globals.trans.getString("SAVE_AS"));
		if (currentReportFile != null) {
			fd.setSelectedFile(currentReportFile);
		}
		int returnVal = fd.showSaveDialog(Globals.mainWindow);
		if (returnVal != JFileChooser.APPROVE_OPTION) {
			return;
		}
		File file = normalizeReportFile(fd.getSelectedFile());
		if (file == null) {
			return;
		}
		if (!file.equals(currentReportFile) && !confirmReplace(file)) {
			return;
		}
		if (writeReportFile(file)) {
			setCurrentReportFile(file);
		}
	}

	public static void ExportReportToPdf() {
		projektant.PropertiesPanel.commitPendingEdit();
		JFileChooser fd = createPdfFileChooser();
		fd.setDialogTitle(Globals.trans.getString("EXPORT_PDF"));
		if (currentReportFile != null) {
			String pdfName = currentReportFile.getName();
			if (pdfName.toLowerCase().endsWith(".zrpt")) {
				pdfName = pdfName.substring(0, pdfName.length() - ".zrpt".length()) + ".pdf";
			} else {
				pdfName = pdfName + ".pdf";
			}
			File parent = currentReportFile.getParentFile();
			fd.setSelectedFile(parent == null ? new File(pdfName) : new File(parent, pdfName));
		}
		int returnVal = fd.showSaveDialog(Globals.mainWindow);
		if (returnVal != JFileChooser.APPROVE_OPTION) {
			return;
		}
		File file = normalizePdfFile(fd.getSelectedFile());
		if (file == null || !confirmReplace(file)) {
			return;
		}
		Cursor previousCursor = Globals.mainWindow.getCursor();
		Globals.mainWindow.setCursor(Cursor.getPredefinedCursor(Cursor.WAIT_CURSOR));
		try {
			ReportPdfService.exportCurrentReportToPdf(file);
			String message = Globals.trans.getString("PDF_EXPORT_SUCCESS_MESSAGE")
					+ System.lineSeparator() + file.getAbsolutePath();
			JOptionPane.showMessageDialog(Globals.mainWindow, message,
					Globals.trans.getString("PDF_EXPORT_SUCCESS_TITLE"), JOptionPane.INFORMATION_MESSAGE);
		} catch (Exception e) {
			e.printStackTrace();
			showExportError(e);
		} finally {
			Globals.mainWindow.setCursor(previousCursor);
		}
	}

	private static boolean writeReportFile(File file) {
		File tmpFileC = new File("ReportsComponents.tmp");
		File tmpFileB = new File("ReportsBands.tmp");
		try {
			DocumentBuilderFactory docFactory = DocumentBuilderFactory.newInstance();
			DocumentBuilder docBuilder = docFactory.newDocumentBuilder();
			Document doc = docBuilder.newDocument();
			Element root = doc.createElement("REPORT");
			Globals.setReportPageAttributes(root);
			doc.appendChild(root);
			for (ComponentsInterface c : Globals.componentList) {
				Element childElement = c.getAsXMLElement(doc);
				childElement.setAttribute("ZOrder",
						Integer.toString(Globals.content.getComponentZOrder((Component) c)));
				root.appendChild(childElement);
			}
			TransformerFactory transformerFactory = TransformerFactory.newInstance();
			Transformer transformer = transformerFactory.newTransformer();
			DOMSource source = new DOMSource(doc);
			StreamResult result = new StreamResult(tmpFileC);
			transformer.transform(source, result);
			try (ZipOutputStream outputStream = new ZipOutputStream(new FileOutputStream(file))) {
				outputStream.putNextEntry(new ZipEntry("components.xml"));
				byte[] bytesC = Files.readAllBytes(tmpFileC.toPath());
				outputStream.write(bytesC, 0, bytesC.length);
				outputStream.closeEntry();
				// Bands
				doc = docBuilder.newDocument();
				root = doc.createElement("BANDS");
				doc.appendChild(root);
				for (Band b : Globals.bandList) {
					Element childElement = b.getAsXMLElement(doc);
					root.appendChild(childElement);
				}
				source = new DOMSource(doc);
				result = new StreamResult(tmpFileB);
				transformer.transform(source, result);
				outputStream.putNextEntry(new ZipEntry("bands.xml"));
				byte[] bytesB = Files.readAllBytes(tmpFileB.toPath());
				outputStream.write(bytesB, 0, bytesB.length);
				outputStream.closeEntry();
			}
		} catch (ParserConfigurationException | TransformerException | IOException e) {
			e.printStackTrace();
			showSaveError(e);
			return false;
		} finally {
			try {
				tmpFileC.delete();
			} catch (SecurityException e) {
				e.printStackTrace();
			}
			try {
				tmpFileB.delete();
			} catch (SecurityException e) {
				e.printStackTrace();
			}
		}
		return true;
	}

	private static void showSaveError(Exception e) {
		if (GraphicsEnvironment.isHeadless()) {
			return;
		}
		String message = Globals.trans.getString("SAVE_ERROR_MESSAGE")
				+ System.lineSeparator() + e.getLocalizedMessage();
		JOptionPane.showMessageDialog(Globals.mainWindow, message,
				Globals.trans.getString("SAVE_ERROR_TITLE"), JOptionPane.ERROR_MESSAGE);
	}

	private static void showExportError(Exception e) {
		if (GraphicsEnvironment.isHeadless()) {
			return;
		}
		String message = Globals.trans.getString("PDF_EXPORT_ERROR_MESSAGE")
				+ System.lineSeparator() + e.getLocalizedMessage();
		JOptionPane.showMessageDialog(Globals.mainWindow, message,
				Globals.trans.getString("PDF_EXPORT_ERROR_TITLE"), JOptionPane.ERROR_MESSAGE);
	}
}
