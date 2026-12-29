package projektant.component.helpers;

import javax.swing.text.AbstractDocument;
import javax.swing.text.ComponentView;
import javax.swing.text.Element;
import javax.swing.text.IconView;
import javax.swing.text.LabelView;
import javax.swing.text.ParagraphView;
import javax.swing.text.StyleConstants;
import javax.swing.text.StyledEditorKit;
import javax.swing.text.View;
import javax.swing.text.ViewFactory;

import projektant.enums.VerticalAlignment;

public class VerticalAlignmentEditorKit extends StyledEditorKit {
	class StyledViewFactory implements ViewFactory {
    	private VerticalAlignment V_ALIGMENT;
    	public StyledViewFactory(VerticalAlignment valigment){
    		V_ALIGMENT = valigment;
    	}
        public View create(Element elem) {
            String kind = elem.getName();
            if (kind != null) {
                if (kind.equals(AbstractDocument.ContentElementName)) {
                    return new LabelView(elem);
                } else if (kind.equals(AbstractDocument.ParagraphElementName)) {
                    return new ParagraphView(elem);
                } else if (kind.equals(AbstractDocument.SectionElementName)) {
                    return new CenteredBoxView(elem, View.Y_AXIS, V_ALIGMENT);
                } else if (kind.equals(StyleConstants.ComponentElementName)) {
                    return new ComponentView(elem);
                } else if (kind.equals(StyleConstants.IconElementName)) {
                    return new IconView(elem);
                }
            }
            return new LabelView(elem);
        }
    }
	private static final long serialVersionUID = 1L;
	private VerticalAlignment V_ALIGMENT;
	public VerticalAlignmentEditorKit(){
		super();
		V_ALIGMENT = VerticalAlignment.TOP;
	}	
	public VerticalAlignmentEditorKit(VerticalAlignment valigment){
		super();
		V_ALIGMENT = valigment;
	}
    public ViewFactory getViewFactory() {
        return new StyledViewFactory(V_ALIGMENT);
    }
}