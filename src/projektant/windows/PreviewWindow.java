package projektant.windows;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;

import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JScrollPane;
import javax.swing.JViewport;
import javax.swing.ScrollPaneConstants;
import javax.swing.ScrollPaneLayout;

import projektant.ExtPanel;
import projektant.Globals;
import projektant.services.ReportRenderer;

public class PreviewWindow extends JDialog {
	private static final long serialVersionUID = 1L;
	private final ReportRenderer renderer;

	public PreviewWindow() {
		super(Globals.mainWindow);
		renderer = new ReportRenderer();
		setWindow();
	}

	private void setWindow() {
		setBounds(100, 100, 800, 600);
		setLocationRelativeTo(Globals.mainWindow);
		this.setTitle(Globals.trans.getString("PREVIEW"));
		setLayout(new BorderLayout());
		renderer.getPage().isPage = true;
		renderer.getPage().setBorder(Globals.borderDefault);
		ExtPanel content = renderer.getContent();
		content.isPreviewZoom = true;
		content.setSize(new Dimension(
				(int) (renderer.getPageWidth() * Globals.previewZoomLevel),
				(int) (renderer.getPageHeight() * Globals.previewZoomLevel)));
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
		btn.addActionListener(_ -> {
			this.dispose();
		});
		setVisible(true);
	}
}
