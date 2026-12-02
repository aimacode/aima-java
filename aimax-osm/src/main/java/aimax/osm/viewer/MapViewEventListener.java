package aimax.osm.viewer;

/**
 * Observer interface which should be implemented by clients interested in
 * map view events.
 * @author Ruediger Lunde
 * @author Ciaran O'Reilly
 */
public interface MapViewEventListener {
	void eventHappened(MapViewEvent event);
}
