package projektant.component.helpers;

import java.io.Serializable;

import javax.swing.text.BoxView;
import javax.swing.text.Element;

import projektant.enums.VerticalAlignment;

class CenteredBoxView extends BoxView implements Serializable {
	private static final long serialVersionUID = 1L;
	private VerticalAlignment V_ALIGMENT = VerticalAlignment.TOP;
	public CenteredBoxView(Element elem, int axis, VerticalAlignment valigment) {
		super(elem, axis);
		V_ALIGMENT = valigment;
	}
	protected void layoutMajorAxis(int targetSpan, int axis, int[] offsets, int[] spans) {
		super.layoutMajorAxis(targetSpan, axis, offsets, spans);
		int textBlockHeight = 0;
		int offset = 0;
		for (int i = 0; i < spans.length; i++) {
			textBlockHeight += spans[i];
		}
		if(V_ALIGMENT == VerticalAlignment.TOP) {
			offset = 0;
		}else {
			if(V_ALIGMENT == VerticalAlignment.BOTTOM) {
				offset = targetSpan - textBlockHeight;
			}
			else if(V_ALIGMENT == VerticalAlignment.CENTER) {
				offset = (targetSpan - textBlockHeight)/2;
			}
			for (int i = 0; i < offsets.length; i++) {
				offsets[i] += offset;
			}
		}
	}
}