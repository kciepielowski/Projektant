package projektant.windows;

import java.awt.GridLayout;
import java.io.IOException;
import java.io.UnsupportedEncodingException;
import java.security.GeneralSecurityException;

import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;

import projektant.Globals;
import projektant.services.AppProperties;

public class PropertiesEditorWindow extends JDialog {
	private static final long serialVersionUID = 1L;
	public PropertiesEditorWindow() {
		super(Globals.mainWindow);
		setBounds(100, 100, 600, 200);
		setLocationRelativeTo(Globals.mainWindow);
		setLayout(new GridLayout(4,2));
		this.setTitle(Globals.trans.getString("SETTINGS"));
		JLabel lab = new JLabel(Globals.trans.getString("JDBC_URL"));
		this.add(lab);
		JTextField connectString = new JTextField();
		this.add(connectString);
		lab = new JLabel(Globals.trans.getString("USERNAME"));
		this.add(lab);
		JTextField username = new JTextField();
		this.add(username);
		lab = new JLabel(Globals.trans.getString("PASSWORD"));
		this.add(lab);
		JPasswordField password =  new JPasswordField();
		this.add(password);
		JButton btn = new JButton();
		btn.setText(Globals.trans.getString("SAVE"));
		this.add(btn);
		btn.addActionListener(_ -> {
			AppProperties.properties.setProperty("JDBC.URL", connectString.getText());
			AppProperties.properties.setProperty("USERNAME", username.getText());
			try {
				String pass = "";
				if (password.getPassword().length > 0) {
					pass = new String (password.getPassword());
				}
				if(!pass.equals("")) {
					AppProperties.properties.setProperty("PASSWORD", Globals.passwordEncryption.encrypt(pass));
				} else {
					AppProperties.properties.setProperty("PASSWORD","");
				}
			} catch (UnsupportedEncodingException | GeneralSecurityException e1) {
				e1.printStackTrace();
			}
			AppProperties.saveProperties();
			Globals.resetDbConnection();
			this.dispose();
		});
		btn = new JButton();
		btn.setText(Globals.trans.getString("CANCEL"));
		this.add(btn);
		btn.addActionListener(_ -> {
			this.dispose();
		});
		AppProperties.readProperties();
		String prop = AppProperties.properties.getProperty("JDBC.URL");
		connectString.setText(prop);
		prop = AppProperties.properties.getProperty("USERNAME");
		username.setText(prop);
		prop = AppProperties.properties.getProperty("PASSWORD");
//		AppProperties.properties.keySet()
		if(prop != null && !"".equals(prop))
		{
			try {
				password.setText(Globals.passwordEncryption.decrypt(prop));
			} catch (GeneralSecurityException | IOException e1) {
				e1.printStackTrace();
			}
		}
		setVisible(true);
	}
}