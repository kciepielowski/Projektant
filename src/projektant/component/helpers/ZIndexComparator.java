package projektant.component.helpers;

import java.awt.Component;
import java.util.Comparator;

import projektant.Globals;

@SuppressWarnings("rawtypes")
public class ZIndexComparator implements Comparator{
	@Override
	public int compare(Object arg0, Object arg1) {
		Component c0 = (Component)arg0;
		Component c1 = (Component)arg1;
		if (Globals.content.getComponentZOrder(c0)<Globals.content.getComponentZOrder(c1)) {
			return 1;
		}else {
			return -1;
		}
	}
}