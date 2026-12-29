package projektant.services;

import java.awt.Component;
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
		File file;
		JFileChooser fd = new JFileChooser();
		LocalizeFileDialog(fd);
		FileFilter ff = new FileFilter() {
			@Override
			public boolean accept(File f) {
				return (f.getName().toLowerCase().endsWith(".zrpt") || f.isDirectory());
			}

			@Override
			public String getDescription() {
				return "ZRPT file";
			}
		};
		fd.addChoosableFileFilter(ff);
		fd.removeChoosableFileFilter(fd.getChoosableFileFilters()[0]);
		int returnVal = fd.showOpenDialog(Globals.mainWindow);
		if (returnVal == JFileChooser.APPROVE_OPTION) {
			file = fd.getSelectedFile();
			if (!file.getName().toLowerCase().endsWith(".zrpt"))
				file = new File(file.getAbsolutePath() + ".zrpt");
		} else {
			return;
		}
		OpenReport(file);
	}
	public static void OpenReport(File file) {
		if (file == null) {
			return;
		}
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
		try (ZipFile zipFile = new ZipFile(file)) {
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
		} catch (IOException e) {
			e.printStackTrace();
		}
		Globals.content.repaint();
		Globals.setPages(true);
	}

	public static void SaveReport() {
		File file;
		File tmpFileC = new File("ReportsComponents.tmp");
		File tmpFileB = new File("ReportsBands.tmp");
		JFileChooser fd = new JFileChooser();
		LocalizeFileDialog(fd);
		FileFilter ff = new FileFilter() {
			@Override
			public boolean accept(File f) {
				return (f.getName().toLowerCase().endsWith(".zrpt") || f.isDirectory());
			}
			@Override
			public String getDescription() {
				return "ZRPT file";
			}
		};
		fd.addChoosableFileFilter(ff);
		fd.removeChoosableFileFilter(fd.getChoosableFileFilters()[0]);
		int returnVal = fd.showSaveDialog(Globals.mainWindow);
		if (returnVal == JFileChooser.APPROVE_OPTION) {
			file = fd.getSelectedFile();
			if (!file.getName().toLowerCase().endsWith(".zrpt"))
				file = new File(file.getAbsolutePath() + ".zrpt");
		} else
			return;
		try {
			DocumentBuilderFactory docFactory = DocumentBuilderFactory.newInstance();
			DocumentBuilder docBuilder = docFactory.newDocumentBuilder();
			Document doc = docBuilder.newDocument();
			Element root = doc.createElement("REPORT");
			root.setAttribute("X", Integer.toString(Globals.page.getWidth()/5));
			root.setAttribute("Y", Integer.toString(Globals.page.getHeight()/5));
			root.setAttribute("pageCount", Integer.toString(Globals.page.pageCount));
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
			ZipOutputStream outputStream = new ZipOutputStream(new FileOutputStream(file));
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
			outputStream.close();
		} catch (ParserConfigurationException | TransformerException | IOException e) {
			e.printStackTrace();
		}
		try {
			tmpFileC.delete();
			tmpFileB.delete();
		} catch (SecurityException e) {
			e.printStackTrace();
		}
	}
}
