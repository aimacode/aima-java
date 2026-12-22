package aima.test.core.unit.exercises;

import aima.core.probability.RandomVariable;
import aima.core.probability.bayes.BayesianNetwork;
import aima.core.probability.bayes.DSeparation;
import aima.core.probability.bayes.Node;
import aima.core.probability.bayes.exact.EliminationAsk;
import aima.core.probability.bayes.exact.EnumerationAsk;
import aima.core.probability.bayes.impl.BayesNet;
import aima.core.probability.bayes.impl.FullCPTNode;
import aima.core.probability.domain.BooleanDomain;
import aima.core.probability.full.FullJointDistribution;
import aima.core.probability.proposition.AssignmentProposition;
import aima.core.probability.util.RandVar;
import aima.core.util.datastructure.Pair;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.function.ToDoubleFunction;

/**
 * Boolean Bayesian networks and joint distributions for the tests of the exercises new
 * in the 4th edition (chapters 12 to 20), as aima-python's tests build them: a net is
 * given by its nodes, parents first, each with its parents and P(true | row), the rows
 * of the parents ordered with the first parent slowest and true first.
 */
final class BayesNets {

	private BayesNets() {
	}

	static RandVar bool(String name) {
		return new RandVar(name, new BooleanDomain());
	}

	static boolean close(double a, double b) {
		return close(a, b, 1e-9);
	}

	static boolean close(double a, double b, double tol) {
		return Math.abs(a - b) <= Math.max(tol, tol * Math.max(Math.abs(a), Math.abs(b)));
	}

	/** A map from the names to the values, given as name1, value1, name2, value2, ... */
	static Map<String, Boolean> event(Object... pairs) {
		Map<String, Boolean> e = new LinkedHashMap<>();
		for (int i = 0; i < pairs.length; i += 2)
			e.put((String) pairs[i], (Boolean) pairs[i + 1]);
		return e;
	}

	static Map<String, Boolean> union(Map<String, Boolean> a, Map<String, Boolean> b) {
		Map<String, Boolean> u = new LinkedHashMap<>(a);
		u.putAll(b);
		return u;
	}

	/** Every assignment of the variables, first variable slowest, true first. */
	static List<Map<String, Boolean>> events(List<String> variables) {
		List<Map<String, Boolean>> result = new ArrayList<>();
		int n = variables.size();
		for (int row = 0; row < 1 << n; row++) {
			Map<String, Boolean> e = new LinkedHashMap<>();
			for (int i = 0; i < n; i++)
				e.put(variables.get(i), (row >> (n - 1 - i) & 1) == 0);
			result.add(e);
		}
		return result;
	}

	static List<String> names(String s) {
		List<String> result = new ArrayList<>();
		for (String v : s.trim().split("\\s+"))
			if (!v.isEmpty())
				result.add(v);
		return result;
	}

	/** The names as one-character strings, e.g., "DEF" for D, E, F. */
	static List<String> letters(String s) {
		List<String> result = new ArrayList<>();
		for (char c : s.toCharArray())
			result.add(String.valueOf(c));
		return result;
	}

	/** A Boolean Bayesian network with the CPTs of its nodes. */
	static class Net {
		final List<String> variables = new ArrayList<>();
		final Map<String, List<String>> parents = new HashMap<>();
		final Map<String, double[]> cpt = new HashMap<>();
		final Map<String, FullCPTNode> nodes = new HashMap<>();
		BayesianNetwork bn;

		/** Adds a node, after its parents; pTrue[row] is P(true | row of the parents). */
		Net add(String name, List<String> ps, double... pTrue) {
			if (pTrue.length != 1 << ps.size())
				throw new IllegalArgumentException("a CPT of " + name + " with " + pTrue.length + " rows");
			int k = ps.size();
			double[] values = new double[2 << k];
			for (int row = 0; row < 1 << k; row++) {
				values[2 * row] = pTrue[row];
				values[2 * row + 1] = 1 - pTrue[row];
			}
			Node[] parentNodes = new Node[k];
			for (int i = 0; i < k; i++)
				parentNodes[i] = nodes.get(ps.get(i));
			nodes.put(name, new FullCPTNode(bool(name), values, parentNodes));
			variables.add(name);
			parents.put(name, new ArrayList<>(ps));
			cpt.put(name, pTrue.clone());
			bn = null;
			return this;
		}

		Net add(String name, String ps, double... pTrue) {
			return add(name, names(ps), pTrue);
		}

		BayesianNetwork bn() {
			if (bn == null) {
				List<Node> roots = new ArrayList<>();
				for (String v : variables)
					if (parents.get(v).isEmpty())
						roots.add(nodes.get(v));
				bn = new BayesNet(roots.toArray(new Node[0]));
			}
			return bn;
		}

		RandomVariable var(String name) {
			return nodes.get(name).getRandomVariable();
		}

		/** The row of the CPT of v that the event selects. */
		int row(String v, Map<String, Boolean> e) {
			int row = 0;
			for (String p : parents.get(v))
				row = 2 * row + (e.get(p) ? 0 : 1);
			return row;
		}

		/** P(v = value | the parents of v as in e). */
		double p(String v, boolean value, Map<String, Boolean> e) {
			double t = cpt.get(v)[row(v, e)];
			return value ? t : 1 - t;
		}

		/** P(e) for a complete event, the product of the CPT entries. */
		double world(Map<String, Boolean> e) {
			double p = 1;
			for (String v : variables)
				p *= p(v, e.get(v), e);
			return p;
		}

		AssignmentProposition[] evidence(Map<String, Boolean> e) {
			List<AssignmentProposition> result = new ArrayList<>();
			e.forEach((k, v) -> result.add(new AssignmentProposition(var(k), v)));
			return result.toArray(new AssignmentProposition[0]);
		}

		/** P(X = true | e) by enumeration. */
		double enumeration(String X, Map<String, Boolean> e) {
			return new EnumerationAsk().ask(new RandomVariable[] { var(X) }, evidence(e), bn()).getValues()[0];
		}

		/** P(X = true | e) by variable elimination. */
		double elimination(String X, Map<String, Boolean> e) {
			return elimination(X, e, null, null);
		}

		/**
		 * P(X = true | e) by variable elimination in the given order (null for the
		 * default one), the eliminations appended to trace as (variable, scope).
		 */
		double elimination(String X, Map<String, Boolean> e, List<String> order, List<Pair<String, Set<String>>> trace) {
			List<RandomVariable> elimination = null;
			if (order != null) {
				elimination = new ArrayList<>();
				for (String v : order)
					elimination.add(var(v));
			}
			List<Pair<RandomVariable, Set<RandomVariable>>> steps = trace == null ? null : new ArrayList<>();
			double p = new EliminationAsk()
					.eliminationAsk(new RandomVariable[] { var(X) }, evidence(e), bn(), elimination, steps)
					.getValues()[0];
			if (trace != null)
				for (Pair<RandomVariable, Set<RandomVariable>> s : steps) {
					Set<String> scope = new LinkedHashSet<>();
					for (RandomVariable v : s.getSecond())
						scope.add(v.getName());
					trace.add(new Pair<>(s.getFirst().getName(), scope));
				}
			return p;
		}

		boolean dSeparated(Collection<String> X, Collection<String> Y, Collection<String> Z) {
			return DSeparation.isDSeparated(bn(), vars(X), vars(Y), vars(Z));
		}

		boolean dSeparated(String X, String Y, Collection<String> Z) {
			return dSeparated(Arrays.asList(X), Arrays.asList(Y), Z);
		}

		boolean dSeparated(String X, String Y, String Z) {
			return dSeparated(X, Y, letters(Z));
		}

		List<RandomVariable> vars(Collection<String> names) {
			List<RandomVariable> result = new ArrayList<>();
			for (String n : names)
				result.add(var(n));
			return result;
		}

		Set<String> markovBlanket(String v) {
			Set<String> result = new java.util.TreeSet<>();
			for (Node n : bn().getNode(var(v)).getMarkovBlanket())
				result.add(n.getRandomVariable().getName());
			return result;
		}

		Set<List<String>> edges() {
			Set<List<String>> result = new LinkedHashSet<>();
			for (String v : variables)
				for (String p : parents.get(v))
					result.add(Arrays.asList(p, v));
			return result;
		}

		/** The joint distribution of the net. */
		Joint joint() {
			return new Joint(variables, this::world);
		}
	}

	/** The pairs (a, b) of the edges "a->b c->d ...". */
	static List<String[]> pairs(String edges) {
		List<String[]> result = new ArrayList<>();
		for (String e : names(edges))
			result.add(e.split("->"));
		return result;
	}

	/**
	 * A net with the edges "A->B C->B ..." (and the isolated nodes), its CPTs taken from
	 * cpts or else drawn uniformly in [0.1, 0.9] from rng; the nodes are added parents
	 * first, in batches of the nodes whose parents are all in.
	 */
	static Net dag(String edges, String nodes, Random rng, Map<String, double[]> cpts) {
		List<String[]> pairs = pairs(edges);
		List<String> names = new ArrayList<>();
		for (String[] p : pairs)
			for (String v : p)
				if (!names.contains(v))
					names.add(v);
		for (String v : names(nodes))
			if (!names.contains(v))
				names.add(v);
		Map<String, List<String>> parents = new HashMap<>();
		for (String v : names) {
			List<String> ps = new ArrayList<>();
			for (String[] p : pairs)
				if (p[1].equals(v))
					ps.add(p[0]);
			parents.put(v, ps);
		}
		if (rng == null)
			rng = new Random(0);
		List<String> order = new ArrayList<>();
		while (order.size() < names.size()) {
			List<String> ready = new ArrayList<>();
			for (String v : names)
				if (!order.contains(v) && order.containsAll(parents.get(v)))
					ready.add(v);
			if (ready.isEmpty())
				throw new IllegalArgumentException("the edges make a cycle: " + edges);
			order.addAll(ready);
		}
		Net net = new Net();
		for (String v : order) {
			double[] cpt;
			if (cpts != null && cpts.containsKey(v))
				cpt = cpts.get(v);
			else {
				cpt = new double[1 << parents.get(v).size()];
				for (int i = 0; i < cpt.length; i++)
					cpt[i] = 0.1 + 0.8 * rng.nextDouble();
			}
			net.add(v, parents.get(v), cpt);
		}
		return net;
	}

	static Net dag(String edges, String nodes, Random rng) {
		return dag(edges, nodes, rng, null);
	}

	static Net dag(String edges, Random rng) {
		return dag(edges, "", rng, null);
	}

	static Net dag(String edges, String nodes) {
		return dag(edges, nodes, null, null);
	}

	static Net dag(String edges) {
		return dag(edges, "", null, null);
	}

	/** A joint distribution of Boolean variables. */
	static class Joint {
		final List<String> variables;
		final double[] table;

		Joint(List<String> variables, ToDoubleFunction<Map<String, Boolean>> p) {
			this.variables = new ArrayList<>(variables);
			List<Map<String, Boolean>> all = events(variables);
			table = new double[all.size()];
			for (int i = 0; i < table.length; i++)
				table[i] = p.applyAsDouble(all.get(i));
		}

		/** P of a complete event. */
		double get(Map<String, Boolean> e) {
			int row = 0;
			for (String v : variables)
				row = 2 * row + (e.get(v) ? 0 : 1);
			return table[row];
		}

		/** P of a partial event, summing out the other variables. */
		double prob(Map<String, Boolean> e) {
			double s = 0;
			List<Map<String, Boolean>> all = events(variables);
			for (int i = 0; i < table.length; i++) {
				boolean consistent = true;
				for (Map.Entry<String, Boolean> x : e.entrySet())
					consistent &= all.get(i).get(x.getKey()).equals(x.getValue());
				if (consistent)
					s += table[i];
			}
			return s;
		}

		double cond(Map<String, Boolean> event, Map<String, Boolean> given) {
			return prob(union(event, given)) / prob(given);
		}

		double sum() {
			double s = 0;
			for (double p : table)
				s += p;
			return s;
		}

		/** The marginal over the given variables. */
		Joint marginal(List<String> vars) {
			return new Joint(vars, this::prob);
		}

		FullJointDistribution distribution() {
			RandomVariable[] vars = new RandomVariable[variables.size()];
			for (int i = 0; i < vars.length; i++)
				vars[i] = bool(variables.get(i));
			return new FullJointDistribution(table, vars);
		}

		/**
		 * Whether X and Y are independent given every value of the variables in Z, by
		 * isIndependent of the library on the slices of the joint.
		 */
		boolean independent(String X, String Y, List<String> Z) {
			for (Map<String, Boolean> z : events(Z)) {
				Joint slice = new Joint(Arrays.asList(X, Y), e -> cond(e, z));
				if (!slice.distribution().isIndependent(bool(X), bool(Y)))
					return false;
			}
			return true;
		}

		boolean independent(String X, String Y, String Z) {
			return independent(X, Y, letters(Z));
		}

		/** Whether lhs(e) = rhs(e) for every complete event e. */
		boolean holds(ToDoubleFunction<Map<String, Boolean>> lhs, ToDoubleFunction<Map<String, Boolean>> rhs) {
			for (Map<String, Boolean> e : events(variables))
				if (!close(lhs.applyAsDouble(e), rhs.applyAsDouble(e)))
					return false;
			return true;
		}
	}

	/**
	 * A joint over the variables, the normalized product of a random positive factor
	 * (uniform in [0.1, 1]) for each scope; a single scope with all the variables, i.e.,
	 * a generic joint, if scopes is empty.
	 */
	static Joint randomJoint(List<String> variables, Random rng, List<List<String>> scopes) {
		if (scopes.isEmpty())
			scopes = Arrays.asList(variables);
		List<double[]> factors = new ArrayList<>();
		for (List<String> s : scopes) {
			double[] f = new double[1 << s.size()];
			for (int i = 0; i < f.length; i++)
				f[i] = 0.1 + 0.9 * rng.nextDouble();
			factors.add(f);
		}
		List<List<String>> fixed = scopes;
		Joint raw = new Joint(variables, e -> {
			double p = 1;
			for (int k = 0; k < fixed.size(); k++) {
				int row = 0;
				for (String v : fixed.get(k))
					row = 2 * row + (e.get(v) ? 0 : 1);
				p *= factors.get(k)[row];
			}
			return p;
		});
		double total = raw.sum();
		return new Joint(variables, e -> raw.get(e) / total);
	}

	@SafeVarargs
	static Joint randomJoint(List<String> variables, Random rng, List<String>... scopes) {
		return randomJoint(variables, rng, Arrays.asList(scopes));
	}
}
