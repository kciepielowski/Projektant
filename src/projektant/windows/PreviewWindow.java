package projektant.windows;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JScrollPane;
import javax.swing.JViewport;
import javax.swing.ScrollPaneConstants;
import javax.swing.ScrollPaneLayout;
import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;

import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;

import projektant.Band;
import projektant.ExtPanel;
import projektant.Globals;
import projektant.component.helpers.ComponentsInterface;
import projektant.services.CodeInterpreterService;
import projektant.services.DataService;
import projektant.types.DBField;

public class PreviewWindow extends JDialog {
	private static final long serialVersionUID = 1L;
	private static ComponentsInterface componentPointer;
	private ExtPanel content;
	private ExtPanel page;
	private static int onePageHeight;
	private PreparedStatement pstmt;
	private ResultSetMetaData resultmd;
	private static List<String> bindVariables = new ArrayList<String>();
	private int YCorrection;
	private int lastHeight;
	private int reqHeight;
	private int pageCount;
	private int pageFooterSize;
	private int footerSize;
	boolean lastGotHeader;
	public PreviewWindow() {
		setWindow();
		YCorrection = 0;
		lastHeight = 0;
		pageCount = 1;
		pageFooterSize = 0;
		footerSize = 0;
		lastGotHeader = false;
		reqHeight = pageCount * onePageHeight;
		if (Globals.pageFooterBand != null) {
			pageFooterSize = Globals.pageFooterBand.getHeight();
		}
		if (Globals.footerBand != null) {
			footerSize = Globals.footerBand.getHeight();
		}
		DataService.FieldList.clear();
		if (Globals.headerBand != null) {
			processBand(Globals.headerBand, 1);
		}
		if (Globals.pageHeaderBand != null) {
			processBand(Globals.pageHeaderBand, 1);
		}
		for(Band b: Globals.bandList) {
			if (BandToSkip(b)) continue;
			processBand(b, 0);
		}
		reqHeight = pageCount * onePageHeight;
		if (Globals.pageFooterBand != null) {
			YCorrection = (reqHeight - Globals.pageFooterBand.getY()- pageFooterSize - footerSize);
			processBand(Globals.pageFooterBand,2);
		}
		if (Globals.footerBand != null) {
			YCorrection = (reqHeight - Globals.footerBand.getY()- footerSize);
			processBand(Globals.footerBand, 2);
			if (Globals.pageHeaderBand != null) {
				YCorrection = (((pageCount-1) * onePageHeight) - Globals.pageHeaderBand.getY());
				processBand(Globals.pageHeaderBand,2);
			}
		}
		if (page.getHeight() <  reqHeight) {
			page.pageCount = ((int)Math.ceil((double)reqHeight/(double)onePageHeight));
			int newHeight = page.pageCount*onePageHeight;
			page.setBounds(0, 0,  Globals.page.getWidth(), newHeight);
			page.setPreferredSize(new Dimension(page.getWidth(), page.getHeight()));
			content.setSize(new Dimension((int)(page.getWidth()*Globals.previewZoomLevel), (int)(page.getHeight()*Globals.previewZoomLevel)));
			content.setPreferredSize(content.getSize());
		}
		content.repaint(2000);
	}
	private String setBindVariables(String sql) {
		bindVariables.clear();
		String newSql = sql;
		String word = "";
		boolean start = false;
		for(int i = 0; i < sql.length(); i++) {
			char c = sql.charAt(i);
			if(start) {
				if (!Character.isAlphabetic(c) || !Character.isDigit(c)) {
					word += c;
				} else {
					start = false;
					bindVariables.add(word);
					newSql = newSql.replaceFirst(":" + word, "?");
				}
			}
			if (c == ':') {
				word = "";
				start = true;
			}
		}
		if (start) {
			bindVariables.add(word);
			newSql = newSql.replaceFirst(":" + word, "?");
		}
		return newSql;
	}
	private void setWindow() {
		setBounds(100, 100, 800, 600);
		this.setTitle(Globals.trans.getString("PREVIEW"));
		setLayout(new BorderLayout());
		content = new ExtPanel();
		page = new ExtPanel();
		page.isPage = true;
		onePageHeight = Globals.page.getHeight()/Globals.page.pageCount;
		page.setBounds(0, 0,  Globals.page.getWidth(), onePageHeight);
		page.setPreferredSize(new Dimension(page.getWidth(), page.getHeight()));
		page.setBorder(Globals.borderDefault);
		page.setLayout(null);
		page.setOpaque(false);
		page.setFocusable(false);
		content.isPreviewZoom = true;
		content.add(page, 0);
		content.setSize(new Dimension((int)(page.getWidth()*Globals.previewZoomLevel), (int)(page.getHeight()*Globals.previewZoomLevel)));
		content.setPreferredSize(content.getSize());
		JScrollPane sp = new JScrollPane(content);
		sp.setLayout(new ScrollPaneLayout());
		sp.setViewportView(content);
		sp.getViewport().setScrollMode(JViewport.BLIT_SCROLL_MODE);
		sp.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_ALWAYS);
		sp.setVerticalScrollBarPolicy(ScrollPaneConstants.VERTICAL_SCROLLBAR_ALWAYS);
		sp.setBackground(Color.GRAY);
		this.add(sp, BorderLayout.CENTER);
		JButton btn = new JButton();
		btn.setSize(50, 30);
		btn.setPreferredSize(btn.getSize());
		btn.setBorder(Globals.borderDefault);
		btn.setText(Globals.trans.getString("CLOSE"));
		this.add(btn, BorderLayout.SOUTH);
		btn.addActionListener(e -> {
			this.dispose();
		});
		setVisible(true);
	}
	private void prepareStatmentWithBindVariables(String sqlTemplate) {
		Globals.ConnectToDB();
		String sql = setBindVariables(sqlTemplate);
		try {
			pstmt = Globals.connection.prepareStatement(sql);
			int idx = 1;
			for (String s : bindVariables)
			{
				boolean found = false;
				for (DBField dbf : DataService.Parameters) {
					if (dbf.Name.toUpperCase().equals(s.toUpperCase()))
					{
						found = true;
						switch(dbf.Type) {
						case "java.lang.String":
							pstmt.setString(idx, dbf.Value);
							break;
						default :
							pstmt.setLong(idx, Long.parseLong(dbf.Value));
							break;
						}
						break;
					}
				}
				for (DBField dbf : DataService.FieldList) {
					if (dbf.Name.toUpperCase().equals(s.toUpperCase())) {
						found = true;
						switch(dbf.Type) {
						case "java.lang.String":
							pstmt.setString(idx, dbf.Value);
							break;
						default :
							pstmt.setLong(idx, Long.parseLong(dbf.Value));
							break;
						}
						break;
					}
				}
				if(!found) {
					pstmt.setNull(idx, java.sql.Types.NULL);
				}
			}
			pstmt.execute();
		} catch (SQLException e) {
			e.printStackTrace();
		}
	}
	private void saveVariableToFieldList(ResultSet result) {
		try {
			DataService.FieldList.clear();
			for (int j = 1; j <= resultmd.getColumnCount(); j++) {
				DBField field = new DBField();
				field.Name = resultmd.getColumnName(j);
				field.Type = resultmd.getColumnClassName(j);
				field.Value = result.getString(j);
				if (field.Value == null) {
					field.Value = "";
				}
				DataService.FieldList.add(field);
			}
		} catch (SQLException e) {
			e.printStackTrace();
		}
	}
	private void drawComponents(Band b, Document doc, Element root, int YCorrection) {
		CodeInterpreterService.execute(b.getCode());
		for(ComponentsInterface c : b.componentsList){
			if (c.getVisible()) {
			    Element childElement = c.getAsXMLElement(doc);
			    root.appendChild(childElement);
			}
		}
		NodeList nodeList = doc.getElementsByTagName("COMPONENT");
		for (int i = 0; i < nodeList.getLength(); i++) {
			Node node = nodeList.item(i);
			String componentClass = node.getAttributes().getNamedItem("Class").getNodeValue();
			String x = node.getAttributes().getNamedItem("X").getNodeValue();
			String y = node.getAttributes().getNamedItem("Y").getNodeValue();
			String width = node.getAttributes().getNamedItem("Width").getNodeValue();
			String height = node.getAttributes().getNamedItem("Height").getNodeValue();
			try {
				@SuppressWarnings("rawtypes")
				Class[] parameterTypes = { int.class, int.class, int.class, int.class, int.class };
				try {
					componentPointer = (ComponentsInterface) Class.forName("projektant.component." + componentClass).getConstructor(parameterTypes).newInstance(0, Integer.parseInt(x), Integer.parseInt(y)+YCorrection, Integer.parseInt(width), Integer.parseInt(height));
				} catch (Exception e) {
					e.printStackTrace();
				}
				componentPointer.setFromNode(node);
				if(componentPointer.gotText()) {
					String text = componentPointer.getText();
					for (DBField dbf : DataService.FieldList) {
						text = text.replace(":"+dbf.Name.toUpperCase(), dbf.Value);
					}
					for (DBField dbf : DataService.Parameters) {
						text = text.replace(":"+dbf.Name.toUpperCase(), dbf.Value);
					}
					componentPointer.setText(text);
				}
				content.add((Component) componentPointer);
				content.setComponentZOrder((Component) componentPointer, 0);
				componentPointer.setBorder(null);
			} catch (NumberFormatException e) {
				e.printStackTrace();
			}
		}
	}
	private void processBand(Band b, int special) {
		DocumentBuilderFactory docFactory = DocumentBuilderFactory.newInstance();
		DocumentBuilder docBuilder;
		try {
			docBuilder = docFactory.newDocumentBuilder();
			Document doc = docBuilder.newDocument();
			Element root = doc.createElement("COPIED_COMPONENTS");
			doc.appendChild(root);
			if (b.getSql() != null && !b.getSql().isEmpty()) {
				prepareStatmentWithBindVariables(b.getSql());
				ResultSet result = pstmt.getResultSet();
				resultmd = result.getMetaData();
				boolean nextResult = false;
				lastHeight = 0;
				while(result.next()) {
					saveVariableToFieldList(result);
					if (nextResult) {
						YCorrection += lastHeight;
					}
					if ((reqHeight) < (b.getY() + YCorrection + b.getHeight() + pageFooterSize)  && special != 2) {
						lastGotHeader = false;
						if(pageFooterSize > 0) {
							YCorrection = ((pageCount * onePageHeight) - Globals.pageFooterBand.getY() - pageFooterSize);
							processBand(Globals.pageFooterBand,2);
						}
						if (Globals.pageHeaderBand != null  && special != 3) {
							YCorrection = (reqHeight - Globals.pageHeaderBand.getY());
							processBand(Globals.pageHeaderBand, 3);
							lastGotHeader = true;
						} else {
							YCorrection = (reqHeight - b.getY());
						}
						pageCount++;
						reqHeight = pageCount * onePageHeight;
					}
					drawComponents(b, doc, root, YCorrection);
					nextResult = true;
					lastHeight = b.getHeight();
				}
				pstmt.close();
			} else {
				if (special > 0) {
					if ((reqHeight) < (b.getY() + YCorrection + b.getHeight() + pageFooterSize) && special != 2 && special != 3) {
						lastGotHeader = false;
						if(pageFooterSize > 0) {
							YCorrection = ((pageCount * onePageHeight) - Globals.pageFooterBand.getY()- pageFooterSize);
							processBand(Globals.pageFooterBand,2);
						}
						if (Globals.pageHeaderBand != null && special != 3) {
							YCorrection = (reqHeight - Globals.pageHeaderBand.getY());
							processBand(Globals.pageHeaderBand, 3);
							lastGotHeader = true;
						} else {
							YCorrection = (reqHeight - b.getY());
						}
						pageCount++;
						reqHeight = pageCount * onePageHeight;
					}
					drawComponents(b, doc, root, YCorrection);
					if(special != 2) {
						lastHeight = b.getHeight();
					}
				}
			}
		} catch (Exception e) {
			e.printStackTrace();
		}
	}
	private boolean BandToSkip(Band b) {
		if (Globals.headerBand != null) {
			if(Globals.headerBand == b) return true;
		}
		if (Globals.pageHeaderBand != null) {
			if(Globals.pageHeaderBand == b) return true;
		}
		if (Globals.footerBand != null) {
			if(Globals.footerBand == b) return true;
		}
		if (Globals.pageFooterBand != null) {
			if(Globals.pageFooterBand == b) return true;
		}
		return false;
	}
}