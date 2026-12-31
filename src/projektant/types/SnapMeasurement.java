package projektant.types;

/** A dimension line shown while dragging/resizing: from ({@code x1}, {@code y1}) to ({@code x2}, {@code y2}) with a text label. */
public class SnapMeasurement {
	public final int x1;
	public final int y1;
	public final int x2;
	public final int y2;
	public final String label;

	public SnapMeasurement(int x1, int y1, int x2, int y2, String label) {
		this.x1 = x1;
		this.y1 = y1;
		this.x2 = x2;
		this.y2 = y2;
		this.label = label;
	}
}
