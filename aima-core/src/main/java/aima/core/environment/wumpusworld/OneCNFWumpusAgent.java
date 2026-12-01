package aima.core.environment.wumpusworld;

import aima.core.agent.impl.SimpleAgent;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * Artificial Intelligence A Modern Approach (3rd Edition): Exercise 7.35.<br>
 * <br>
 * A hybrid wumpus agent (Figure 7.20) whose belief state is in 1-CNF, a
 * conjunction of literals over the pits P[x,y] and the wumpus W[x,y]: after
 * each percept the agent keeps exactly the literals that the old belief state,
 * the percept and the (atemporal) wumpus physics entail. Such a belief state
 * cannot hold a disjunction like P[3,1] | P[2,2]; with extraSymbols the agent
 * also keeps the literals B[x,y] and S[x,y] of what it perceived, which stand
 * for the disjunctions of the physics, and then knows everything that the full
 * knowledge base entails.<br>
 * <br>
 * The agent knows where it is by dead reckoning, grabs the gold when it sees
 * it, explores the unvisited rooms it proves safe, otherwise takes a risk on an
 * unvisited room next to a visited one that it cannot prove unsafe, and
 * otherwise climbs out of the cave; it never shoots.
 *
 * @author Donato Meoli
 */
public class OneCNFWumpusAgent extends SimpleAgent<WumpusPercept, WumpusAction> {

	/** A conjunction of literals over P, W, B and S, as a truth value per room for each of them. */
	public static class Literals {
		public final Map<Room, Boolean> pits = new LinkedHashMap<>(), wumpus = new LinkedHashMap<>(),
				breezes = new LinkedHashMap<>(), stenches = new LinkedHashMap<>();

		public Literals copy() {
			Literals l = new Literals();
			l.pits.putAll(pits);
			l.wumpus.putAll(wumpus);
			l.breezes.putAll(breezes);
			l.stenches.putAll(stenches);
			return l;
		}
	}

	/** The rooms next to the room in a dim x dim cave. */
	public static List<Room> neighbours(Room r, int dim) {
		List<Room> result = new ArrayList<>();
		int[][] d = { { -1, 0 }, { 1, 0 }, { 0, -1 }, { 0, 1 } };
		for (int[] v : d) {
			int x = r.getX() + v[0], y = r.getY() + v[1];
			if (x >= 1 && x <= dim && y >= 1 && y <= dim)
				result.add(new Room(x, y));
		}
		return result;
	}

	/** The rooms of a dim x dim cave, column by column. */
	public static List<Room> rooms(int dim) {
		List<Room> result = new ArrayList<>();
		for (int x = 1; x <= dim; x++)
			for (int y = 1; y <= dim; y++)
				result.add(new Room(x, y));
		return result;
	}

	/**
	 * The models of a conjunction of literals over P, W, B and S together with
	 * the atemporal wumpus physics (B[x,y] iff a pit is next to [x,y], S[x,y] iff
	 * the wumpus is next to it, exactly one wumpus), by model checking on the
	 * symbols that the literals constrain: pitModels lists the consistent truth
	 * values of the pits in the rooms listed in pits (the unknown pits next to a
	 * breeze), every other pit being false if a literal says so and
	 * unconstrained otherwise; wumpusRooms are the rooms where the wumpus can be.
	 */
	public static class Models {
		public final List<Room> pits = new ArrayList<>();
		public final List<boolean[]> pitModels = new ArrayList<>();
		public final List<Room> wumpusRooms = new ArrayList<>();
	}

	/**
	 * @return the models of the literals and the physics.
	 * @throws IllegalStateException if the literals are inconsistent.
	 */
	public static Models models(int dim, Literals literals) {
		Models result = new Models();
		Map<Room, Boolean> known = new HashMap<>(literals.pits);
		for (Map.Entry<Room, Boolean> b : literals.breezes.entrySet())
			if (!b.getValue())
				for (Room n : neighbours(b.getKey(), dim)) {
					if (Boolean.TRUE.equals(known.get(n)))
						throw new IllegalStateException("inconsistent literals");
					known.put(n, false);
				}
		List<List<Room>> constraints = new ArrayList<>();
		Set<Room> unknown = new LinkedHashSet<>();
		for (Map.Entry<Room, Boolean> b : literals.breezes.entrySet())
			if (b.getValue()) {
				constraints.add(neighbours(b.getKey(), dim));
				for (Room n : neighbours(b.getKey(), dim))
					if (!known.containsKey(n))
						unknown.add(n);
			}
		result.pits.addAll(unknown);
		List<Room> pits = result.pits;
		for (long m = 0; m < 1L << pits.size(); m++) {
			Map<Room, Boolean> model = new HashMap<>(known);
			boolean[] values = new boolean[pits.size()];
			for (int i = 0; i < pits.size(); i++)
				model.put(pits.get(i), values[i] = (m >> i & 1) == 1);
			boolean ok = true;
			for (List<Room> c : constraints)
				ok &= c.stream().anyMatch(n -> Boolean.TRUE.equals(model.get(n)));
			if (ok)
				result.pitModels.add(values);
		}
		for (Room r : rooms(dim)) {
			boolean possible = !Boolean.FALSE.equals(literals.wumpus.get(r));
			for (Map.Entry<Room, Boolean> w : literals.wumpus.entrySet())
				possible &= w.getKey().equals(r) || !w.getValue();
			for (Map.Entry<Room, Boolean> s : literals.stenches.entrySet())
				possible &= neighbours(s.getKey(), dim).contains(r) == s.getValue();
			if (possible)
				result.wumpusRooms.add(r);
		}
		if (result.pitModels.isEmpty() || result.wumpusRooms.isEmpty())
			throw new IllegalStateException("inconsistent literals");
		return result;
	}

	/**
	 * Section 7.7.3: the literals over P and W that a conjunction of literals
	 * over P, W, B and S entails together with the wumpus physics: the 1-CNF
	 * belief state that follows from them.
	 *
	 * @throws IllegalStateException if the literals are inconsistent.
	 */
	public static Literals entailedLiterals(int dim, Literals literals) {
		Models models = models(dim, literals);
		List<Room> pits = models.pits, wumpusRooms = models.wumpusRooms;
		Literals result = new Literals();
		result.pits.putAll(literals.pits);
		for (Map.Entry<Room, Boolean> b : literals.breezes.entrySet())
			if (!b.getValue())
				for (Room n : neighbours(b.getKey(), dim))
					result.pits.put(n, false);
		for (int i = 0; i < pits.size(); i++) {
			Set<Boolean> values = new HashSet<>();
			for (boolean[] m : models.pitModels)
				values.add(m[i]);
			if (values.size() == 1)
				result.pits.put(pits.get(i), values.iterator().next());
		}
		for (Room r : rooms(dim))
			if (!wumpusRooms.contains(r))
				result.wumpus.put(r, false);
			else if (wumpusRooms.size() == 1)
				result.wumpus.put(r, true);
		return result;
	}

	// north, east, south, west: turning right goes to the next one
	private static final int[][] STEPS = { { 0, 1 }, { 1, 0 }, { 0, -1 }, { -1, 0 } };

	protected final int dim;
	private final boolean extraSymbols;
	protected Literals belief = new Literals();
	private Room location = new Room(1, 1);
	private int heading = 0;
	private final Set<Room> visited = new LinkedHashSet<>(Collections.singleton(location));
	private final Map<Room, boolean[]> observations = new LinkedHashMap<>();
	private final List<Room> risks = new ArrayList<>();
	private final List<List<Room>> riskCandidates = new ArrayList<>();
	private final Deque<WumpusAction> plan = new ArrayDeque<>();

	/** An agent that starts in [1,1] facing north, as in the WumpusEnvironment. */
	public OneCNFWumpusAgent(int dim, boolean extraSymbols) {
		this.dim = dim;
		this.extraSymbols = extraSymbols;
	}

	public Literals getBelief() {
		return belief;
	}

	public Room getLocation() {
		return location;
	}

	/** What the agent perceived in each room: {breeze, stench}. */
	public Map<Room, boolean[]> getObservations() {
		return observations;
	}

	/** The rooms the agent took a risk on. */
	public List<Room> getRisks() {
		return risks;
	}

	/** The candidates among which each of the risks was chosen. */
	public List<List<Room>> getRiskCandidates() {
		return riskCandidates;
	}

	public Set<Room> getVisited() {
		return visited;
	}

	/** The belief state entails that the room has no pit and no wumpus. */
	public boolean isSafe(Room r) {
		return Boolean.FALSE.equals(belief.pits.get(r)) && Boolean.FALSE.equals(belief.wumpus.get(r));
	}

	/** The belief state entails a pit or the wumpus in the room. */
	public boolean isUnsafe(Room r) {
		return Boolean.TRUE.equals(belief.pits.get(r)) || Boolean.TRUE.equals(belief.wumpus.get(r));
	}

	/** Updates the belief state with the percept of the current room. */
	private void tell(WumpusPercept percept) {
		Literals literals = belief.copy();
		literals.breezes.put(location, percept.isBreeze());
		literals.stenches.put(location, percept.isStench());
		literals.pits.put(location, false);
		literals.wumpus.put(location, false);
		try {
			belief = entailedLiterals(dim, literals);
		} catch (IllegalStateException e) {
			return;
		}
		observations.put(location, new boolean[] { percept.isBreeze(), percept.isStench() });
		if (extraSymbols) {
			belief.breezes.putAll(literals.breezes);
			belief.stenches.putAll(literals.stenches);
		}
	}

	/** Turn and Forward actions along a shortest path to one of the goals through the allowed rooms. */
	private List<WumpusAction> route(Set<Room> goals, Set<Room> allowed) {
		Map<Room, Room> parents = new HashMap<>();
		parents.put(location, null);
		Deque<Room> frontier = new ArrayDeque<>(Collections.singleton(location));
		while (!frontier.isEmpty()) {
			Room r = frontier.poll();
			if (goals.contains(r)) {
				List<Room> path = new ArrayList<>();
				for (; !r.equals(location); r = parents.get(r))
					path.add(0, r);
				return actionsAlong(path);
			}
			for (Room n : neighbours(r, dim))
				if (!parents.containsKey(n) && (allowed.contains(n) || goals.contains(n))) {
					parents.put(n, r);
					frontier.add(n);
				}
		}
		return new ArrayList<>();
	}

	private List<WumpusAction> actionsAlong(List<Room> path) {
		List<WumpusAction> actions = new ArrayList<>();
		Room r = location;
		int h = heading;
		for (Room next : path) {
			int target = 0;
			while (STEPS[target][0] != next.getX() - r.getX() || STEPS[target][1] != next.getY() - r.getY())
				target++;
			int turns = Math.floorMod(target - h, 4);
			if (turns < 3)
				actions.addAll(Collections.nCopies(turns, WumpusAction.TURN_RIGHT));
			else
				actions.add(WumpusAction.TURN_LEFT);
			actions.add(WumpusAction.FORWARD);
			r = next;
			h = target;
		}
		return actions;
	}

	/** The room to risk among the candidates (the first one, by default). */
	protected Room chooseRisk(List<Room> candidates) {
		return candidates.get(0);
	}

	@Override
	public Optional<WumpusAction> act(WumpusPercept percept) {
		tell(percept);
		Set<Room> safe = new LinkedHashSet<>(visited);
		for (Room r : rooms(dim))
			if (isSafe(r))
				safe.add(r);
		if (percept.isGlitter()) {
			plan.clear();
			plan.add(WumpusAction.GRAB);
			plan.addAll(route(Collections.singleton(new Room(1, 1)), safe));
			plan.add(WumpusAction.CLIMB);
		}
		if (plan.isEmpty()) {
			Set<Room> unvisited = new LinkedHashSet<>(safe);
			unvisited.removeAll(visited);
			plan.addAll(route(unvisited, safe));
		}
		if (plan.isEmpty()) {
			List<Room> candidates = new ArrayList<>();
			for (Room r : rooms(dim))
				if (!visited.contains(r) && !isUnsafe(r) && neighbours(r, dim).stream().anyMatch(visited::contains))
					candidates.add(r);
			if (!candidates.isEmpty()) {
				Room target = chooseRisk(candidates);
				risks.add(target);
				riskCandidates.add(candidates);
				plan.addAll(route(Collections.singleton(target), safe));
			}
		}
		if (plan.isEmpty()) {
			plan.addAll(route(Collections.singleton(new Room(1, 1)), safe));
			plan.add(WumpusAction.CLIMB);
		}
		WumpusAction action = plan.poll();
		if (action == WumpusAction.FORWARD) {
			int x = location.getX() + STEPS[heading][0], y = location.getY() + STEPS[heading][1];
			if (x >= 1 && x <= dim && y >= 1 && y <= dim) {
				location = new Room(x, y);
				visited.add(location);
			}
		} else if (action == WumpusAction.TURN_RIGHT)
			heading = (heading + 1) % 4;
		else if (action == WumpusAction.TURN_LEFT)
			heading = (heading + 3) % 4;
		return Optional.of(action);
	}
}
