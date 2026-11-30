package aima.core.perception;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Queue;
import java.util.Set;

import aima.core.util.datastructure.Pair;
import aima.core.util.datastructure.XYLocation;

/**
 * Artificial Intelligence A Modern Approach (4th Edition): Section 25.2.4 (3rd
 * Edition: Section 24.2.4).<br>
 * <br>
 * The graph of the pixels of an image (see
 * {@link Segmentation#imageToGraph(double[][])}), with the flow of each edge
 * initially its weight, and the minimum cut of aima-python between two pixels:
 * while a breadth-first search from the source reaches the sink over edges of
 * positive flow, the smallest flow of the edges it explored is subtracted from
 * every edge that ends above and to the left of the sink; the cut is the set
 * of edges left with no flow.
 *
 * @author Donato Meoli
 */
public class ImageGraph {

	private final double[][] image;
	private final Map<XYLocation, XYLocation[]> graph;
	// the edges in the order of the graph
	private final List<Pair<XYLocation, XYLocation>> edges = new ArrayList<>();
	private final Map<Pair<XYLocation, XYLocation>, Double> flow = new HashMap<>();

	public ImageGraph(double[][] image) {
		this.image = image;
		this.graph = Segmentation.imageToGraph(image);
		for (Map.Entry<XYLocation, XYLocation[]> e : graph.entrySet()) {
			for (XYLocation t : e.getValue()) {
				if (t != null) {
					Pair<XYLocation, XYLocation> edge = new Pair<>(e.getKey(), t);
					edges.add(edge);
					flow.put(edge, Segmentation.generateEdgeWeight(image, e.getKey(), t));
				}
			}
		}
	}

	/**
	 * Breadth-first search from s over the edges of positive flow.
	 *
	 * @param parent
	 *            on return, the edges explored are appended to it.
	 * @return true if t is reached.
	 */
	public boolean bfs(XYLocation s, XYLocation t, List<Pair<XYLocation, XYLocation>> parent) {
		Queue<XYLocation> queue = new LinkedList<>();
		queue.add(s);
		Set<XYLocation> visited = new HashSet<>();
		while (!queue.isEmpty()) {
			XYLocation u = queue.remove();
			for (XYLocation node : graph.get(u)) {
				if (node != null && !visited.contains(node) && flow.get(new Pair<>(u, node)) > 0) {
					queue.add(node);
					visited.add(node);
					parent.add(new Pair<>(u, node));
				}
			}
		}
		return visited.contains(t);
	}

	/**
	 * @return the edges of the cut between the source and the sink.
	 */
	public List<Pair<XYLocation, XYLocation>> minCut(XYLocation source, XYLocation sink) {
		List<Pair<XYLocation, XYLocation>> parent = new ArrayList<>();
		while (bfs(source, sink, parent)) {
			double pathFlow = Double.POSITIVE_INFINITY;
			for (Pair<XYLocation, XYLocation> e : parent) {
				pathFlow = Math.min(pathFlow, flow.get(e));
			}
			for (Pair<XYLocation, XYLocation> e : edges) {
				XYLocation t = e.getSecond();
				if (t.getX() <= sink.getX() && t.getY() <= sink.getY()) {
					flow.put(e, flow.get(e) - pathFlow);
				}
			}
			parent = new ArrayList<>();
		}
		List<Pair<XYLocation, XYLocation>> cut = new ArrayList<>();
		for (Pair<XYLocation, XYLocation> e : edges) {
			if (flow.get(e) == 0 && Segmentation.generateEdgeWeight(image, e.getFirst(), e.getSecond()) > 0) {
				cut.add(e);
			}
		}
		return cut;
	}

	@Override
	public String toString() {
		return "ImageGraph(" + graph.size() + " pixels)";
	}
}
