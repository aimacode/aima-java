package aimax.osm.data;

import aimax.osm.data.entities.MapWay;

/**
 * Decides, whether a map way is accepted or not by checking its id.
 * @author Ruediger Lunde
 * @author Ciaran O'Reilly
 */
public interface MapWayFilter {
	boolean isAccepted(MapWay way);
}
