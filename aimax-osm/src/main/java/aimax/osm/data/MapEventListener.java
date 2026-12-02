package aimax.osm.data;

/**
 * Allows to listen to map changes.
 * @author Ciaran O'Reilly
 * @author Ruediger Lunde
 */
public interface MapEventListener {
	void eventHappened(MapEvent event);
}
