package aima.test.core.unit.exercises;

import static aima.test.core.unit.exercises.BayesNets.close;
import static aima.test.core.unit.exercises.BayesNets.dag;
import static aima.test.core.unit.exercises.BayesNets.event;
import static aima.test.core.unit.exercises.BayesNets.events;
import static aima.test.core.unit.exercises.BayesNets.letters;
import static aima.test.core.unit.exercises.BayesNets.names;
import static aima.test.core.unit.exercises.BayesNets.union;

import aima.core.logic.propositional.kb.data.Model;
import aima.core.logic.propositional.parsing.PLParser;
import aima.core.logic.propositional.parsing.ast.PropositionSymbol;
import aima.core.logic.propositional.parsing.ast.Sentence;
import aima.core.logic.propositional.transformations.SymbolCollector;
import aima.core.probability.DecisionNetwork;
import aima.core.probability.RandomVariable;
import aima.core.probability.bayes.FiniteNode;
import aima.core.probability.bayes.approx.GibbsAsk;
import aima.core.probability.bayes.approx.LikelihoodWeighting;
import aima.core.probability.bayes.approx.PriorSample;
import aima.core.probability.bayes.approx.RejectionSampling;
import aima.core.probability.bayes.exact.EliminationAsk;
import aima.core.probability.bayes.exact.EnumerationAsk;
import aima.core.probability.bayes.impl.BayesNet;
import aima.core.probability.bayes.impl.FullCPTNode;
import aima.core.probability.domain.ArbitraryTokenDomain;
import aima.core.probability.domain.FiniteIntegerDomain;
import aima.core.probability.proposition.AssignmentProposition;
import aima.core.probability.util.ProbabilityTable;
import aima.core.probability.util.RandVar;
import aima.core.search.framework.problem.GeneralProblem;
import aima.core.search.framework.qsearch.GraphSearch;
import aima.core.search.framework.qsearch.QueueSearch;
import aima.core.search.uninformed.UniformCostSearch;
import aima.core.util.JavaRandomizer;
import aima.core.util.datastructure.Pair;
import aima.test.core.unit.exercises.BayesNets.Joint;
import aima.test.core.unit.exercises.BayesNets.Net;
import org.junit.Assert;
import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.Predicate;

/**
 * Tests for the exercises new in the 4th edition, chapter 13 (Probabilistic Reasoning).
 */
public class Exercises4e13Test {

	private static final boolean T = true, F = false;

	// helpers _________________________________________________________________

	/** The subsets of the list with k elements, in the order of itertools.combinations. */
	private static <E> List<List<E>> combinations(List<E> items, int k) {
		List<List<E>> result = new ArrayList<>();
		combine(items, k, 0, new ArrayList<>(), result);
		return result;
	}

	private static <E> void combine(List<E> items, int k, int start, List<E> current, List<List<E>> result) {
		if (current.size() == k) {
			result.add(new ArrayList<>(current));
			return;
		}
		for (int i = start; i < items.size(); i++) {
			current.add(items.get(i));
			combine(items, k, i + 1, current, result);
			current.remove(current.size() - 1);
		}
	}

	/**
	 * Every (X, Y, Z) with X before Y in variables and Z a subset of the others, each Z
	 * extended with the variables of given.
	 */
	private static List<List<Object>> statements(List<String> variables, List<String> given) {
		List<List<Object>> result = new ArrayList<>();
		for (List<String> xy : combinations(variables, 2)) {
			List<String> rest = new ArrayList<>(variables);
			rest.removeAll(xy);
			for (int k = 0; k <= rest.size(); k++)
				for (List<String> Z : combinations(rest, k)) {
					List<String> z = new ArrayList<>(Z);
					z.addAll(given);
					result.add(Arrays.asList(xy.get(0), xy.get(1), z));
				}
		}
		return result;
	}

	/**
	 * The (X, Y, Z) over variables (all of the net's by default) that the structure of
	 * the net asserts by d-separation; the variables of given are added to every Z.
	 */
	@SuppressWarnings("unchecked")
	private static Set<List<Object>> independences(Net bn, List<String> variables, List<String> given) {
		List<String> vars = new ArrayList<>(variables == null ? bn.variables : variables);
		Collections.sort(vars);
		Set<List<Object>> result = new HashSet<>();
		for (List<Object> s : statements(vars, given)) {
			List<String> Z = (List<String>) s.get(2);
			if (bn.dSeparated((String) s.get(0), (String) s.get(1), Z))
				result.add(Arrays.asList(s.get(0), s.get(1), Z.subList(0, Z.size() - given.size())));
		}
		return result;
	}

	private static Set<List<Object>> independences(Net bn) {
		return independences(bn, null, Collections.emptyList());
	}

	/**
	 * Whether G can represent every distribution of H: G asserts no independence that
	 * H does not.
	 */
	private static boolean canRepresent(Net G, Net H, List<String> variables, List<String> given) {
		return independences(H, variables, given).containsAll(independences(G, variables, Collections.emptyList()));
	}

	private static boolean canRepresent(Net G, Net H) {
		return canRepresent(G, H, null, Collections.emptyList());
	}

	/** Whether P factorizes as the product of its conditionals P(X | parents in G). */
	private static boolean fits(Net G, Joint P) {
		for (Map<String, Boolean> e : events(P.variables)) {
			double q = 1;
			for (String X : G.variables) {
				Map<String, Boolean> family = new LinkedHashMap<>(), parents = new LinkedHashMap<>();
				family.put(X, e.get(X));
				for (String p : G.parents.get(X)) {
					family.put(p, e.get(p));
					parents.put(p, e.get(p));
				}
				q *= P.prob(family) / P.prob(parents);
			}
			if (!close(P.get(e), q))
				return false;
		}
		return true;
	}

	private static String join(Iterable<List<String>> edges) {
		List<String> parts = new ArrayList<>();
		for (List<String> e : edges)
			parts.add(e.get(0) + "->" + e.get(1));
		return String.join(" ", parts);
	}

	/** Whether G satisfies ok and loses it when any one of its edges is removed. */
	private static boolean minimal(Net G, Predicate<Net> ok) {
		if (!ok.test(G))
			return false;
		for (List<String> edge : G.edges()) {
			Set<List<String>> rest = new LinkedHashSet<>(G.edges());
			rest.remove(edge);
			if (ok.test(dag(join(rest), String.join(" ", G.variables))))
				return false;
		}
		return true;
	}

	private static String without(String edges, Set<String> cut) {
		List<String> kept = new ArrayList<>();
		for (String e : names(edges))
			if (!cut.contains(e))
				kept.add(e);
		return String.join(" ", kept);
	}

	private static String nodesOf(String edges) {
		Set<String> nodes = new TreeSet<>();
		for (String[] p : BayesNets.pairs(edges))
			nodes.addAll(Arrays.asList(p));
		return String.join(" ", nodes);
	}

	private static boolean acyclic(String edges) {
		List<String[]> pairs = BayesNets.pairs(edges);
		Set<String> nodes = new HashSet<>();
		for (String[] p : pairs)
			nodes.addAll(Arrays.asList(p));
		Set<String> done = new HashSet<>();
		while (done.size() < nodes.size()) {
			Set<String> ready = new HashSet<>();
			for (String v : nodes)
				if (!done.contains(v)) {
					boolean all = true;
					for (String[] p : pairs)
						if (p[1].equals(v) && !done.contains(p[0]))
							all = false;
					if (all)
						ready.add(v);
				}
			if (ready.isEmpty())
				return false;
			done.addAll(ready);
		}
		return true;
	}

	/** Relations (X, Y, Z) with the names of Z as the letters of a string. */
	private static List<String[]> relations(String... xyz) {
		List<String[]> result = new ArrayList<>();
		for (int i = 0; i < xyz.length; i += 3)
			result.add(new String[] { xyz[i], xyz[i + 1], xyz[i + 2] });
		return result;
	}

	private static boolean satisfies(Net G, List<String[]> holds, List<String[]> fails) {
		for (String[] r : holds)
			if (!G.dSeparated(r[0], r[1], r[2]))
				return false;
		for (String[] r : fails)
			if (G.dSeparated(r[0], r[1], r[2]))
				return false;
		return true;
	}

	private static boolean allIndependent(Joint P, List<String[]> relations) {
		for (String[] r : relations)
			if (!P.independent(r[0], r[1], r[2]))
				return false;
		return true;
	}

	private static boolean anyIndependent(Joint P, List<String[]> relations) {
		for (String[] r : relations)
			if (P.independent(r[0], r[1], r[2]))
				return true;
		return false;
	}

	private static int largest(List<Pair<String, Set<String>>> trace) {
		int m = 0;
		for (Pair<String, Set<String>> s : trace)
			m = Math.max(m, s.getSecond().size());
		return m;
	}

	private static <E> List<List<E>> permutations(List<E> items) {
		List<List<E>> result = new ArrayList<>();
		if (items.isEmpty()) {
			result.add(new ArrayList<>());
			return result;
		}
		for (int i = 0; i < items.size(); i++) {
			List<E> rest = new ArrayList<>(items);
			E first = rest.remove(i);
			for (List<E> p : permutations(rest)) {
				p.add(0, first);
				result.add(p);
			}
		}
		return result;
	}

	// 4e13-Probabilistic-Reasoning/ex_2
	@Test
	public void testCh4e13Ex02() {
		// 4e/13/DAGS
		String[] dags = { "", "A->C", "B->A B->C", "A->B A->C B->C", "A->B B->C", "A->B C->B" };
		Random rng = new Random(2);
		for (String given : new String[] { "C->B C->A B->A", "A->B B->C" }) {
			Net H = dag(given, rng);
			Joint P = H.joint();
			// d-separation and fitting the CPTs of the graph to a generic P agree
			for (String s : dags)
				Assert.assertEquals(fits(dag(s, "A B C"), P), canRepresent(dag(s, "A B C"), H));
		}
	}

	// 4e13-Probabilistic-Reasoning/ex_3
	@Test
	public void testCh4e13Ex03() {
		// 4e/13/ABDE
		Random rng = new Random(3);
		Net N = dag("A->C B->C C->D C->E", rng);
		Joint P = N.joint();
		// (a) P(A, B, D, E), (b) given A = a, (c) given D = d, E = e: the nets of the authors'
		// answer represent it and no edge can be removed
		Net marginal = dag("A->D A->E B->D B->E D->E");
		Assert.assertTrue(minimal(marginal, G -> canRepresent(G, N, letters("ABDE"), Collections.emptyList())));
		Assert.assertTrue(fits(marginal, P.marginal(letters("ABDE"))));
		Net givenA = dag("B->C C->D C->E");
		Assert.assertTrue(minimal(givenA, G -> canRepresent(G, N, letters("BCDE"), letters("A"))));
		Net givenDE = dag("A->B A->C B->C");
		Assert.assertTrue(minimal(givenDE, G -> canRepresent(G, N, letters("ABC"), letters("DE"))));
	}

	/** The smallest sets of edges whose removal makes every relation (X, Y, Z) hold. */
	private static List<Set<String>> removals(String edges, List<String[]> relations) {
		List<String> all = names(edges);
		String nodes = nodesOf(edges);
		for (int k = 0; k <= all.size(); k++) {
			List<Set<String>> found = new ArrayList<>();
			for (List<String> cut : combinations(all, k)) {
				Net G = dag(without(edges, new HashSet<>(cut)), nodes);
				if (satisfies(G, relations, Collections.emptyList()))
					found.add(new LinkedHashSet<>(cut));
			}
			if (!found.isEmpty())
				return found;
		}
		return null;
	}

	// 4e13-Probabilistic-Reasoning/ex_4
	@Test
	public void testCh4e13Ex04() {
		// 4e/13/RMVE
		Random rng = new Random(4);
		Object[][] rmve = { { "A->D B->D B->F C->F D->E E->F", relations("A", "B", "F", "A", "F", "D", "B", "C", "") },
				{ "A->B A->D B->C B->D B->E C->E C->F D->E E->F",
						relations("A", "D", "B", "A", "F", "C", "C", "D", "B") } };
		for (Object[] item : rmve) {
			String edges = (String) item[0];
			@SuppressWarnings("unchecked")
			List<String[]> rels = (List<String[]>) item[1];
			String nodes = nodesOf(edges);
			for (Set<String> cut : removals(edges, rels)) {
				Joint P = dag(without(edges, cut), nodes, rng).joint();
				// the relations hold in the numbers too
				Assert.assertTrue(allIndependent(P, rels));
				// and no smaller cut would do
				for (String c : cut) {
					Set<String> smaller = new HashSet<>(cut);
					smaller.remove(c);
					Assert.assertFalse(satisfies(dag(without(edges, smaller), nodes), rels, Collections.emptyList()));
				}
			}
		}
	}

	private static String reverse(String edges) {
		List<String> result = new ArrayList<>();
		for (String[] p : BayesNets.pairs(edges))
			result.add(p[1] + "->" + p[0]);
		return String.join(" ", result);
	}

	/**
	 * The fewest arrows to add to the reversed net so that it can represent every
	 * distribution of the original one.
	 */
	private static int fewestArrows(String original, String nodes) {
		Set<List<Object>> target = independences(dag(original, nodes));
		String reversed = reverse(original);
		List<String> reversedEdges = names(reversed);
		List<String> candidates = new ArrayList<>();
		for (String a : names(nodes))
			for (String b : names(nodes))
				if (!a.equals(b) && !reversedEdges.contains(a + "->" + b) && !reversedEdges.contains(b + "->" + a))
					candidates.add(a + "->" + b);
		for (int k = 0; k <= candidates.size(); k++)
			for (List<String> extra : combinations(candidates, k)) {
				String edges = (reversed + " " + String.join(" ", extra)).trim();
				if (acyclic(edges) && target.containsAll(independences(dag(edges, nodes))))
					return k;
			}
		return -1;
	}

	// 4e13-Probabilistic-Reasoning/ex_5
	@Test
	public void testCh4e13Ex05() {
		// 4e/13/REVB
		String[][] pairs = { { "A->B", "A B C", "B->A" }, { "A->B C->B", "A B C", "B->A B->C A->C" },
				{ "D->A B->D B->E B->C", "A B C D E", "A->D D->B E->B C->B D->C D->E E->C" } };
		for (String[] p : pairs) {
			Net G0 = dag(p[0], p[1]);
			// the nets of the authors' answer can represent the original, with the fewest arrows
			Assert.assertTrue(canRepresent(dag(p[2], p[1]), G0));
			Assert.assertEquals(names(p[2]).size() - names(p[0]).size(), fewestArrows(p[0], p[1]));
		}
	}

	/** Every DAG over the nodes, as a string of edges, fewest edges first. */
	private static List<String> allDags(String nodes) {
		List<List<String>> pairs = combinations(names(nodes), 2);
		List<String> found = new ArrayList<>();
		int n = pairs.size();
		int[] choice = new int[n];
		for (int code = 0; code < Math.pow(3, n); code++) {
			int c = code;
			for (int i = n - 1; i >= 0; i--) {
				choice[i] = c % 3;
				c /= 3;
			}
			List<String> edges = new ArrayList<>();
			for (int i = 0; i < n; i++)
				if (choice[i] == 1)
					edges.add(pairs.get(i).get(0) + "->" + pairs.get(i).get(1));
				else if (choice[i] == 2)
					edges.add(pairs.get(i).get(1) + "->" + pairs.get(i).get(0));
			String e = String.join(" ", edges);
			if (acyclic(e))
				found.add(e);
		}
		found.sort((a, b) -> Integer.compare(names(a).size(), names(b).size()));
		return found;
	}

	// 4e13-Probabilistic-Reasoning/ex_6
	@Test
	public void testCh4e13Ex06() {
		// 4e/13/MINB
		Random rng = new Random(6);
		Object[][] parts = { { "A B C", relations("A", "B", ""), relations("A", "B", "C") },
				{ "A B C D", relations("A", "D", "C", "A", "B", "", "B", "C", ""), relations("A", "B", "D") },
				{ "A B C D", relations("A", "B", "", "C", "D", "AB"), relations("C", "D", "A", "C", "D", "B") } };
		for (Object[] part : parts) {
			String nodes = (String) part[0];
			@SuppressWarnings("unchecked")
			List<String[]> holds = (List<String[]>) part[1], fails = (List<String[]>) part[2];
			List<String> good = new ArrayList<>();
			for (String e : allDags(nodes))
				if (satisfies(dag(e, nodes), holds, fails))
					good.add(e);
			// each structure with the fewest arrows meets the constraints in the numbers too
			for (String edges : good)
				if (names(edges).size() == names(good.get(0)).size()) {
					Joint P = dag(edges, nodes, rng).joint();
					Assert.assertTrue(allIndependent(P, holds));
					Assert.assertFalse(anyIndependent(P, fails));
				}
		}
	}

	/**
	 * P(cls | e) under the naive Bayes model with the class prior and the P(feature |
	 * cls) of P, the features in flat given the same conditional for both classes.
	 */
	private static double naiveBayesPosterior(Joint P, String cls, List<String> features, Map<String, Boolean> e,
			List<String> flat) {
		double[] scores = new double[2];
		for (int i = 0; i < 2; i++) {
			boolean c = i == 0;
			double score = P.prob(event(cls, c));
			for (String f : features)
				score *= flat.contains(f) ? 0.5 : P.prob(event(f, e.get(f), cls, c)) / P.prob(event(cls, c));
			scores[i] = score;
		}
		return scores[0] / (scores[0] + scores[1]);
	}

	// 4e13-Probabilistic-Reasoning/ex_7
	@Test
	public void testCh4e13Ex07() {
		// 4e/13/BFSH
		Random rng = new Random(7);
		Net first = dag("F->W F->C W->R", rng);
		Net second = dag("F->A F->B A->W B->R B->C", rng);
		// (a) the naive Bayes assumption fails, but P(F | W, C, R) = P(F | W, C), so naive Bayes
		// with a flat P(R | F) gives the true posterior, as in the authors' answer
		Assert.assertFalse(first.dSeparated("W", "R", "F"));
		Assert.assertTrue(first.dSeparated("F", "R", "WC"));
		Joint P = first.joint();
		for (Map<String, Boolean> e : events(letters("WCR")))
			Assert.assertTrue(close(first.enumeration("F", e), naiveBayesPosterior(P, "F", letters("WCR"), e,
					letters("R"))));
		// (b) R and C are dependent given F, and naive Bayes cannot represent the posterior
		Assert.assertFalse(second.dSeparated("R", "C", "F"));
		Joint Q = second.joint().marginal(letters("FWCR"));
		boolean differs = false;
		for (Map<String, Boolean> e : events(letters("WCR")))
			for (String flat : new String[] { "", "W", "C", "R" })
				differs |= !close(second.enumeration("F", e),
						naiveBayesPosterior(Q, "F", letters("WCR"), e, letters(flat)));
		Assert.assertTrue(differs);
	}

	// 4e13-Probabilistic-Reasoning/ex_8
	@Test
	public void testCh4e13Ex08() {
		// 4e/13/MRBL
		Random rng = new Random(8);
		String edges = "A->B A->Y Y->C B->C Y->D E->D D->F C->G";
		Net net = dag(edges, rng);
		List<String> blanket = new ArrayList<>(net.markovBlanket("Y"));
		List<String> others = new ArrayList<>(net.variables);
		others.removeAll(blanket);
		others.remove("Y");
		// without Y, its children's CPTs (now given fewer parents) reset at random
		Map<String, double[]> cpts = new HashMap<>();
		for (String v : net.variables)
			if (!v.equals("Y") && !net.parents.get(v).contains("Y"))
				cpts.put(v, net.cpt.get(v));
		List<String> kept = new ArrayList<>();
		for (String e : names(edges))
			if (!e.contains("Y"))
				kept.add(e);
		Net reduced = dag(String.join(" ", kept), "Y", rng, cpts);
		for (Map<String, Boolean> mb : events(blanket))
			for (String X : others)
				Assert.assertTrue(close(net.enumeration(X, mb), reduced.enumeration(X, mb)));
	}

	// 4e13-Probabilistic-Reasoning/ex_10
	@Test
	public void testCh4e13Ex10() {
		// 4e/13/BNCI
		Net net = dag("A->B A->C B->D B->F C->D D->E", new Random(10));
		Joint P = net.joint();
		for (String[] r : relations("A", "E", "", "B", "C", "A", "F", "C", "A", "B", "C", "AE"))
			// d-separation and the numbers of a generic net agree
			Assert.assertEquals(net.dSeparated(r[0], r[1], r[2]), P.independent(r[0], r[1], r[2]));
	}

	// 4e13-Probabilistic-Reasoning/ex_11
	@Test
	public void testCh4e13Ex11() {
		// 4e/13/CIBN
		Net net = dag("A->B A->C B->D C->D C->F D->F D->E E->G F->H", new Random(11));
		List<Boolean> found = new ArrayList<>();
		for (String[] r : relations("B", "C", "", "B", "C", "G", "B", "C", "H", "A", "D", "G", "A", "D", "H", "B",
				"C", "AF", "F", "B", "DA", "F", "B", "DC"))
			found.add(net.dSeparated(r[0], r[1], r[2]));
		// only (viii) is guaranteed, the rest undetermined, as in the authors' answer
		Assert.assertEquals(Arrays.asList(F, F, F, F, F, F, F, T), found);
	}

	// 4e13-Probabilistic-Reasoning/ex_12
	@Test
	public void testCh4e13Ex12() {
		// 4e/13/TFBN
		Net net = dag("A->D A->E B->D B->E B->F C->E C->F D->G D->H E->G E->H E->K F->H F->K", new Random(12));
		for (String[] r : relations("A", "C", "", "A", "C", "E", "A", "C", "G", "A", "K", "", "A", "G", "DEF", "A", "B",
				"DEF", "A", "C", "DFK", "A", "G", "D")) {
			String X = r[0], Y = r[1];
			// d-separation agrees with variable elimination on a generic net
			boolean differs = false;
			for (Map<String, Boolean> e : events(letters(r[2]))) {
				boolean same = close(net.elimination(X, union(e, event(Y, T))), net.elimination(X, union(e, event(Y, F))));
				if (net.dSeparated(X, Y, r[2]))
					Assert.assertTrue(same);
				differs |= !same;
			}
			if (!net.dSeparated(X, Y, r[2]))
				Assert.assertTrue(differs);
		}
	}

	// 4e13-Probabilistic-Reasoning/ex_13
	@Test
	public void testCh4e13Ex13() {
		// 4e/13/BNNT
		Joint P = dag("X->Y Y->Z", new Random(13)).joint();
		// the factorizations as lists of (variable, given)
		String[][][] factorizations = { { { "X", "" }, { "Y", "X" }, { "Z", "XY" } },
				{ { "X", "" }, { "Y", "X" }, { "Z", "Y" } }, { { "X", "" }, { "Y", "Z" }, { "Z", "X" } },
				{ { "Z", "" }, { "Y", "Z" }, { "X", "YZ" } }, { { "Z", "" }, { "Y", "Z" }, { "X", "Y" } } };
		List<Boolean> found = new ArrayList<>();
		for (String[][] f : factorizations) {
			boolean all = true;
			for (Map<String, Boolean> e : events(letters("XYZ"))) {
				double q = 1;
				for (String[] term : f) {
					Map<String, Boolean> given = new LinkedHashMap<>();
					for (String g : letters(term[1]))
						given.put(g, e.get(g));
					q *= P.cond(event(term[0], e.get(term[0])), given);
				}
				all &= close(q, P.get(e));
			}
			found.add(all);
		}
		// (i), (ii), (iv), (v) true and (iii) false, as in the authors' answer
		Assert.assertEquals(Arrays.asList(T, T, F, T, T), found);
	}

	private static Net makeQ(Joint P) {
		return new Net().add("A", "", P.prob(event("A", T)))
				.add("B", "A", P.cond(event("B", T), event("A", T)), P.cond(event("B", T), event("A", F)))
				.add("C", "A", P.cond(event("C", T), event("A", T)), P.cond(event("C", T), event("A", F)));
	}

	// 4e13-Probabilistic-Reasoning/ex_14
	@Test
	public void testCh4e13Ex14() {
		// 4e/13/PRRV
		Random rng = new Random(14);
		Joint P = dag("A->B A->C B->C", rng).joint();
		// Q is the net B <- A -> C with the conditionals of P, and it gives them back
		Net Q = makeQ(P);
		for (boolean a : new boolean[] { T, F }) {
			Assert.assertTrue(close(Q.enumeration("B", event("A", a)), P.cond(event("B", T), event("A", a))));
			Assert.assertTrue(close(Q.enumeration("C", event("A", a)), P.cond(event("C", T), event("A", a))));
		}
		Assert.assertTrue(Q.joint().independent("B", "C", "A"));
		// when B and C are independent given A in P as well, Q is P
		Joint P2 = dag("A->B A->C", rng).joint();
		Joint Q2 = makeQ(P2).joint();
		for (Map<String, Boolean> e : events(P2.variables))
			Assert.assertTrue(close(Q2.get(e), P2.get(e)));
	}

	// 4e13-Probabilistic-Reasoning/ex_15
	@Test
	public void testCh4e13Ex15() {
		// 4e/13/CDBV
		// a joint consistent with the tables (1 is True): P(W) = .6 whatever X, and P(W | Z)
		// fixes P(Z = 0) = 2/3
		Net net = new Net().add("X", "", 0.25).add("Y", "X", 0.9, 0.7).add("Z", "", 1 / 3.0).add("W", "Z", 0.2, 0.8);
		for (boolean x : new boolean[] { T, F })
			Assert.assertTrue(close(net.enumeration("W", event("X", x)), 0.6));
		Assert.assertTrue(close(net.enumeration("W", event("Z", F)), 0.8));
		Assert.assertTrue(close(net.enumeration("W", event("Z", T)), 0.2));
		Joint P = net.joint();
		// W is independent of X, and the dependences X-Y and W-Z are what a net must keep
		Assert.assertTrue(P.independent("W", "X", ""));
		Assert.assertFalse(P.independent("X", "Y", ""));
		Assert.assertFalse(P.independent("W", "Z", ""));
		Predicate<Net> ok = G -> !G.dSeparated("X", "Y", "") && !G.dSeparated("W", "Z", "");
		String[] cdbv = { "X->Y Y->Z", "X->Z W->Y", "X->Y W->Y Z->Y", "Y->X W->X Z->W", "X->Y Z->W", "X->Y W->Z" };
		List<Integer> represent = new ArrayList<>(), minimal = new ArrayList<>();
		for (int g = 0; g < cdbv.length; g++) {
			if (ok.test(dag(cdbv[g], "W X Y Z")))
				represent.add(g + 1);
			if (minimal(dag(cdbv[g], "W X Y Z"), ok))
				minimal.add(g + 1);
		}
		// 4, 5, 6 can represent it, and 5, 6 are minimal, as in the authors' answer
		Assert.assertEquals(Arrays.asList(4, 5, 6), represent);
		Assert.assertEquals(Arrays.asList(5, 6), minimal);
	}

	// 4e13-Probabilistic-Reasoning/ex_16
	@Test
	public void testCh4e13Ex16() {
		// 4e/13/ABCE
		// the figure: centre -> top right, centre -> bottom left, top right -> top left,
		// top right -> D, D -> bottom left, bottom left -> top left
		Random rng = new Random(16);
		List<String[]> assertions = relations("A", "B", "DE", "E", "D", "B", "E", "C", "AB", "C", "D", "AB");
		List<String> labelings = new ArrayList<>();
		for (List<String> p : permutations(letters("ABCE"))) {
			String centre = p.get(0), tr = p.get(1), tl = p.get(2), bl = p.get(3);
			String edges = centre + "->" + tr + " " + centre + "->" + bl + " " + tr + "->" + tl + " " + tr + "->D D->"
					+ bl + " " + bl + "->" + tl;
			if (satisfies(dag(edges), assertions, Collections.emptyList()))
				labelings.add(edges);
		}
		Assert.assertFalse(labelings.isEmpty());
		for (String edges : labelings)
			Assert.assertTrue(allIndependent(dag(edges, rng).joint(), assertions));
	}

	/**
	 * The search problem of the authors' answer: a state is a node and the direction,
	 * up (entered from a child) or down (entered from a parent), of an active trail from
	 * X; the goal is any state at Y.
	 */
	private static GeneralProblem<List<String>, List<String>> dSeparationProblem(Net bn, String X, String Y,
			Set<String> Z) {
		Map<String, List<String>> children = new HashMap<>();
		for (String v : bn.variables) {
			List<String> cs = new ArrayList<>();
			for (String w : bn.variables)
				if (bn.parents.get(w).contains(v))
					cs.add(w);
			children.put(v, cs);
		}
		Set<String> ancestors = new HashSet<>();
		List<String> frontier = new ArrayList<>(Z);
		while (!frontier.isEmpty()) {
			String v = frontier.remove(frontier.size() - 1);
			if (ancestors.add(v))
				frontier.addAll(bn.parents.get(v));
		}
		return new GeneralProblem<>(Arrays.asList(X, "up"), state -> {
			String v = state.get(0), direction = state.get(1);
			List<List<String>> moves = new ArrayList<>();
			if (!Z.contains(v)) {
				if (direction.equals("up"))
					for (String p : bn.parents.get(v))
						moves.add(Arrays.asList(p, "up"));
				for (String c : children.get(v))
					moves.add(Arrays.asList(c, "down"));
			} else if (direction.equals("down"))
				for (String p : bn.parents.get(v))
					moves.add(Arrays.asList(p, "up"));
			if (direction.equals("down") && !Z.contains(v) && ancestors.contains(v))
				for (String p : bn.parents.get(v))
					moves.add(Arrays.asList(p, "up"));
			return moves;
		}, (state, action) -> action, state -> state.get(0).equals(Y) && !Z.contains(state.get(0)));
	}

	// 4e13-Probabilistic-Reasoning/ex_17
	@Test
	public void testCh4e13Ex17() {
		// 4e/13/DSEP
		Net net = dag("A->B B->C B->D C->E C->F D->F D->G");
		// (a) as in the authors' answer
		List<String> separated = new ArrayList<>();
		for (String v : letters("ACDFG"))
			if (net.dSeparated("E", v, "B"))
				separated.add(v);
		Assert.assertEquals(letters("ADG"), separated);
		separated.clear();
		for (String v : letters("ACDE"))
			if (net.dSeparated("G", v, "BF"))
				separated.add(v);
		Assert.assertEquals(letters("A"), separated);
		// (b) the search problem finds Y exactly when X and Y are not d-separated
		for (String X : net.variables)
			for (String Y : net.variables) {
				if (X.equals(Y))
					continue;
				List<String> rest = new ArrayList<>(net.variables);
				rest.remove(X);
				rest.remove(Y);
				for (int k = 0; k < 3; k++)
					for (List<String> Z : combinations(rest, k)) {
						boolean found = new UniformCostSearch<List<String>, List<String>>(new GraphSearch<>())
								.findActions(dSeparationProblem(net, X, Y, new HashSet<>(Z))).isPresent();
						Assert.assertEquals(net.dSeparated(X, Y, Z), !found);
					}
			}
	}

	// 4e13-Probabilistic-Reasoning/ex_18
	@Test
	public void testCh4e13Ex18() {
		// 4e/13/MUMP
		// the CPTs of the figure: P(+i) = .8, P(+r) = .4, P(+m | I, R)
		Net net = new Net().add("I", "", 0.8).add("R", "", 0.4).add("M", "I R", 0.0, 0.0, 0.7, 0.2);
		Joint P = net.joint();
		// (a) the rows given in the question, and the completed table sums to 1
		Assert.assertTrue(close(P.get(event("I", F, "R", T, "M", T)), 0.056));
		Assert.assertTrue(close(P.get(event("I", F, "R", T, "M", F)), 0.024));
		Assert.assertTrue(close(P.get(event("I", F, "R", F, "M", T)), 0.024));
		Assert.assertTrue(close(P.get(event("I", F, "R", F, "M", F)), 0.096));
		Assert.assertTrue(close(P.sum(), 1));
		// (b), (c) enumeration agrees with the sums over the table and with elimination
		Assert.assertTrue(close(net.enumeration("M", event()), P.prob(event("M", T))));
		Assert.assertTrue(close(net.enumeration("R", event("M", T)), P.cond(event("R", T), event("M", T))));
		Assert.assertTrue(close(net.enumeration("R", event("M", T)), net.elimination("R", event("M", T))));
		// (d) on the net of the second figure, d-separation agrees with a generic net
		Net big = dag("V->I V->R F->R I->M R->M", new Random(18));
		Joint Q = big.joint();
		for (String[] r : relations("V", "M", "IR", "V", "M", "R", "M", "F", "R", "V", "F", "", "V", "F", "M", "V",
				"F", "I"))
			Assert.assertEquals(big.dSeparated(r[0], r[1], r[2]), Q.independent(r[0], r[1], r[2]));
	}

	// 4e13-Probabilistic-Reasoning/ex_19
	@Test
	public void testCh4e13Ex19() {
		// 4e/13/NINE
		List<String> edges = new ArrayList<>();
		for (int i = 1; i <= 3; i++)
			for (int j = 1; j <= 2; j++)
				edges.add("X" + i + j + "->X" + i + (j + 1));
		for (int i = 1; i <= 2; i++)
			for (int j = 1; j <= 3; j++)
				edges.add("X" + i + j + "->X" + (i + 1) + j);
		Net net = dag(String.join(" ", edges));
		java.util.function.Function<List<String>, List<String>> separated = Z -> {
			List<String> result = new ArrayList<>();
			for (String v : net.variables)
				if (!v.equals("X31") && !Z.contains(v) && net.dSeparated("X31", v, Z))
					result.add(v);
			Collections.sort(result);
			return result;
		};
		// as in the authors' answer (which marks (c) to be checked: it is right)
		Assert.assertEquals(Collections.emptyList(), separated.apply(Collections.emptyList()));
		Assert.assertEquals(Arrays.asList("X12", "X13"), separated.apply(Arrays.asList("X11")));
		Assert.assertEquals(Collections.emptyList(), separated.apply(Arrays.asList("X11", "X33")));
	}

	/** Every acyclic orientation of the undirected edges "A-B B-C ...". */
	private static List<String> orientations(String skeleton) {
		List<String[]> pairs = new ArrayList<>();
		for (String e : names(skeleton))
			pairs.add(e.split("-"));
		List<String> result = new ArrayList<>();
		for (int flips = 0; flips < 1 << pairs.size(); flips++) {
			List<String> edges = new ArrayList<>();
			for (int i = 0; i < pairs.size(); i++) {
				boolean flip = (flips >> (pairs.size() - 1 - i) & 1) == 1;
				String[] p = pairs.get(i);
				edges.add(flip ? p[1] + "->" + p[0] : p[0] + "->" + p[1]);
			}
			String e = String.join(" ", edges);
			if (acyclic(e))
				result.add(e);
		}
		return result;
	}

	// 4e13-Probabilistic-Reasoning/ex_20
	@Test
	public void testCh4e13Ex20() {
		// 4e/13/EDGD
		Random rng = new Random(20);
		Object[][] parts = {
				{ "A-B B-C C-D C-E B-F F-G G-H", relations("D", "G", "", "D", "E", "", "H", "F", ""),
						relations("D", "A", "") },
				{ "B-C C-D C-E B-F F-G G-C", relations("D", "F", "", "D", "E", ""), relations("D", "G", "") } };
		for (Object[] part : parts) {
			@SuppressWarnings("unchecked")
			List<String[]> holds = (List<String[]>) part[1], fails = (List<String[]>) part[2];
			List<String> found = new ArrayList<>();
			for (String e : orientations((String) part[0]))
				if (satisfies(dag(e), holds, fails))
					found.add(e);
			Assert.assertFalse(found.isEmpty());
			for (String edges : found) {
				Joint P = dag(edges, rng).joint();
				Assert.assertTrue(allIndependent(P, holds));
				Assert.assertFalse(anyIndependent(P, fails));
			}
		}
	}

	// 4e13-Probabilistic-Reasoning/ex_21
	@Test
	public void testCh4e13Ex21() {
		// 4e/13/PABC
		Random rng = new Random(21);
		String[] pabc = { "", "A->B", "A->C", "C->A", "A->B A->C C->B", "A->B A->C", "A->C C->B", "B->C C->A" };
		List<Integer> holds = new ArrayList<>();
		for (int g = 0; g < pabc.length; g++) {
			Joint P = dag(pabc[g], "A B C", rng).joint();
			boolean numbers = true;
			for (Map<String, Boolean> e : events(letters("ABC")))
				numbers &= close(P.prob(event("A", e.get("A"), "B", e.get("B"))) * P.prob(event("C", e.get("C"))),
						P.prob(event("A", e.get("A"))) * P.prob(event("B", e.get("B"), "C", e.get("C"))));
			// the equation holds exactly when B is independent of A and C
			Assert.assertEquals(dag(pabc[g], "A B C").dSeparated(letters("B"), letters("AC"), Collections.emptyList()),
					numbers);
			if (numbers)
				holds.add(g + 1);
		}
		Assert.assertEquals(Arrays.asList(1, 3, 4), holds); // as in the authors' answer
	}

	// 4e13-Probabilistic-Reasoning/ex_22
	@Test
	public void testCh4e13Ex22() {
		// 4e/13/GTEN
		Random rng = new Random(22);
		String[] gten = { "", "A->B", "B->C", "A->C B->C", "C->A C->B", "B->A B->C", "C->A A->B", "C->B B->A",
				"A->B A->C B->C", "B->A C->A B->C" };
		for (String edges : new String[] { "C->A", "A->B B->C", "A->B C->B" }) {
			// d-separation and fitting each G to a generic distribution of B agree
			Joint P = dag(edges, "A B C", rng).joint();
			for (String s : gten)
				Assert.assertEquals(fits(dag(s, "A B C"), P), canRepresent(dag(s, "A B C"), dag(edges, "A B C")));
		}
	}

	private static double round(double x, int digits) {
		double scale = Math.pow(10, digits);
		return Math.round(x * scale) / scale;
	}

	// 4e13-Probabilistic-Reasoning/ex_23
	@Test
	public void testCh4e13Ex23() {
		// 4e/13/DOOM
		Net net = new Net().add("E", "", 0.4).add("M", "", 0.1).add("S", "E M", 1.0, 0.8, 0.3, 0.1).add("B", "M", 1.0,
				0.1);
		Joint P = net.joint();
		// as in the authors' answer
		Assert.assertEquals(0.4374, round(P.get(event("E", F, "S", F, "M", F, "B", F)), 4), 0);
		Assert.assertEquals(0.19, round(net.enumeration("B", event()), 4), 0);
		Assert.assertEquals(0.5263, round(net.enumeration("M", event("B", T)), 4), 0);
		Assert.assertEquals(0.5814, round(net.enumeration("M", event("S", T, "B", T, "E", T)), 4), 0);
		Assert.assertEquals(0.4, round(net.enumeration("E", event("M", T)), 4), 0);
		Assert.assertTrue(close(net.elimination("M", event("S", T, "B", T, "E", T)),
				net.enumeration("M", event("S", T, "B", T, "E", T))));
	}

	// 4e13-Probabilistic-Reasoning/ex_24
	@Test
	public void testCh4e13Ex24() {
		// 4e/13/BGEN
		double[] S = { 1.0, 0.9, 0.8, 0.1 };
		Net net = new Net().add("G", "", 0.1).add("A", "G", 1.0, 0.1).add("B", "", 0.4).add("S", "A B", S);
		List<Object[]> queries = Arrays.asList(new Object[] { "A", event() }, new Object[] { "A", event("B", T) },
				new Object[] { "A", event("S", T, "B", T) }, new Object[] { "G", event("A", T) },
				new Object[] { "G", event("B", T) });
		// enumeration and elimination agree, and (a) is the product of the CPT entries
		for (Object[] q : queries) {
			@SuppressWarnings("unchecked")
			Map<String, Boolean> e = (Map<String, Boolean>) q[1];
			Assert.assertTrue(close(net.enumeration((String) q[0], e), net.elimination((String) q[0], e)));
		}
		Assert.assertTrue(close(net.joint().get(event("G", T, "A", T, "B", T, "S", T)), 0.1 * 1.0 * 0.4 * S[0]));
		// G and B are d-separated, and the numbers agree
		Assert.assertTrue(net.dSeparated("G", "B", "") && net.dSeparated("A", "B", ""));
		Assert.assertTrue(close(net.enumeration("G", event("B", T)), net.enumeration("G", event())));
	}

	// 4e13-Probabilistic-Reasoning/ex_25
	@Test
	public void testCh4e13Ex25() {
		// 4e/13/BTST
		Net net = new Net().add("A", "", 0.1).add("B", "", 0.5).add("T", "A", 1.0, 0.2).add("S", "A B", 1.0, 0.8, 1.0,
				0.0);
		// as in the authors' answer
		Assert.assertTrue(close(net.joint().get(event("A", F, "B", T, "T", F, "S", T)), 0.36));
		Assert.assertTrue(close(net.enumeration("A", event("B", T)), 0.1));
		Assert.assertTrue(close(net.enumeration("A", event("T", T, "S", T, "B", T)), 5 / 14.0));
		Assert.assertTrue(close(net.enumeration("A", event("T", T, "S", T)), 0.5));
		// (e) a common cause G of A and B removes A independent of B, and B of T
		Net aged = dag("G->A G->B A->T A->S B->S");
		Assert.assertFalse(aged.dSeparated("A", "B", ""));
		Assert.assertFalse(aged.dSeparated("B", "T", ""));
		// (f) on the net of the second figure: only (ii) guaranteed, as in the authors' answer
		Net second = dag("U->V U->W V->X W->X X->Y X->Z W->Z");
		List<Boolean> found = new ArrayList<>();
		for (String[] r : relations("V", "W", "", "V", "W", "U", "V", "W", "UY", "V", "Z", "UX", "X", "Z", "W"))
			found.add(second.dSeparated(r[0], r[1], r[2]));
		Assert.assertEquals(Arrays.asList(F, T, F, F, F), found);
	}

	// 4e13-Probabilistic-Reasoning/ex_26
	@Test
	public void testCh4e13Ex26() {
		// 4e/13/BJNT
		double pa = 0.25, pb = 0.75;
		double[] pc = { 1.0, 0.0, 0.5, 0.0 };
		Net net = new Net().add("A", "", pa).add("B", "", pb).add("C", "A B", pc);
		Joint P = net.joint();
		// (a) the joint is P(A) P(B) P(C | A, B)
		for (Map<String, Boolean> e : events(letters("ABC"))) {
			double c = pc[(e.get("A") ? 0 : 2) + (e.get("B") ? 0 : 1)];
			Assert.assertTrue(close(P.get(e),
					(e.get("A") ? pa : 1 - pa) * (e.get("B") ? pb : 1 - pb) * (e.get("C") ? c : 1 - c)));
		}
		// (b)-(d) enumeration agrees with the sums over the joint and with elimination
		Assert.assertTrue(close(net.enumeration("C", event()), P.prob(event("C", T))));
		Assert.assertTrue(close(net.enumeration("A", event("B", T)) * net.enumeration("B", event()),
				P.prob(event("A", T, "B", T))));
		Assert.assertTrue(close(net.enumeration("A", event("B", T, "C", T)) * net.elimination("B", event("C", T)),
				P.prob(event("A", T, "B", T, "C", T)) / P.prob(event("C", T))));
	}

	// 4e13-Probabilistic-Reasoning/ex_27
	@Test
	public void testCh4e13Ex27() {
		// 4e/13/BJTW
		Net net = new Net().add("A", "", 0.8).add("B", "A", 0.8, 0.5).add("C", "B", 0.8, 0.5).add("D", "B", 0.7, 0.1);
		// as in the authors' answer
		Assert.assertTrue(close(net.enumeration("A", event()), 0.8));
		Assert.assertTrue(close(net.joint().get(event("A", T, "B", F, "C", F, "D", T)), 0.008));
		Assert.assertEquals(0.615, round(net.enumeration("A", event("B", F, "C", F, "D", T)), 3), 0);
	}

	private static List<AssignmentProposition> evidenceList(Net net, Map<String, Boolean> e) {
		return Arrays.asList(net.evidence(e));
	}

	// 4e13-Probabilistic-Reasoning/ex_28
	@Test
	public void testCh4e13Ex28() {
		// 4e/13/PACL
		// (a), (b) P -> W with 5 pellets out of 20
		Net small = new Net().add("P", "", 5 / 20.0).add("W", "P", 0.7, 0.2);
		Assert.assertTrue(close(small.enumeration("W", event()), small.elimination("W", event())));
		Assert.assertTrue(close(small.enumeration("P", event("W", T)), small.elimination("P", event("W", T))));
		// (c), (d) the net of the figure
		Net net = new Net().add("M", "", 0.5).add("P", "", 0.25).add("W", "M P", 0.6, 0.1, 0.8, 0.3).add("B", "P",
				0.8, 0.4);
		Joint P = net.joint();
		Assert.assertTrue(close(P.get(event("M", F, "P", T, "W", T, "B", F)),
				(1 - net.enumeration("M", event())) * net.enumeration("P", event("M", F))
						* net.enumeration("W", event("M", F, "P", T))
						* (1 - net.enumeration("B", event("M", F, "P", T, "W", T)))));
		for (String[] r : relations("W", "B", "", "W", "B", "P", "M", "P", "", "M", "P", "W", "M", "B", "", "M", "B",
				"P", "M", "B", "W"))
			Assert.assertEquals(net.dSeparated(r[0], r[1], r[2]), P.independent(r[0], r[1], r[2]));
		// (e)-(g) the half table of the question is the joint of the net but for its first
		// entry, .08, where the CPTs of the figure give .5 * .25 * .6 * .8 = .06
		double[] half = { 0.08, 0.015, 0.04, 0.01, 0.015, 0.0225, 0.135, 0.2025 };
		List<Map<String, Boolean>> rows = events(letters("PWB"));
		for (int i = 0; i < 8; i++) {
			Map<String, Boolean> e = union(event("M", T), rows.get(i));
			Assert.assertEquals(i != 0, close(P.get(e), half[i]));
		}
		Assert.assertTrue(close(P.get(event("M", T, "P", T, "W", T, "B", T)), 0.06));
		// and fighting or running is decided by a decision network on it
		RandVar fight = new RandVar("Fight", new ArbitraryTokenDomain("fight", "run"));
		DecisionNetwork decision = new DecisionNetwork(net.bn(), fight, Arrays.asList(net.var("W")),
				w -> w.get(fight).equals("run") ? -1 : ((Boolean) w.get(net.var("W")) ? 10 : -5),
				new EnumerationAsk());
		List<AssignmentProposition> e = evidenceList(net, event("M", T, "B", T));
		double win = net.enumeration("W", event("M", T, "B", T));
		Assert.assertTrue(close(decision.getExpectedUtility("fight", e), 10 * win - 5 * (1 - win)));
		Object best = decision.getExpectedUtility("fight", e) >= decision.getExpectedUtility("run", e) ? "fight"
				: "run";
		Assert.assertEquals(best, decision.getBestAction(e));
	}

	private static Set<String> ancestors(Net bn, List<String> variables) {
		Set<String> found = new HashSet<>();
		List<String> frontier = new ArrayList<>(variables);
		while (!frontier.isEmpty()) {
			String v = frontier.remove(frontier.size() - 1);
			if (found.add(v))
				frontier.addAll(bn.parents.get(v));
		}
		return found;
	}

	// 4e13-Probabilistic-Reasoning/ex_30
	@Test
	public void testCh4e13Ex30() {
		// 4e/13/ELIM
		Net net = dag("A->G B->G G->M C->H M->H M->I I->D I->E M->L L->F L->K M->N N->J N->O J->O "
				+ "M->P M->Q P->R Q->R", new Random(30));
		Set<String> keep = ancestors(net, Arrays.asList("Q", "E"));
		Net pruned = new Net();
		for (String v : net.variables)
			if (keep.contains(v))
				pruned.add(v, net.parents.get(v), net.cpt.get(v));
		// the variables that are not ancestors of the query or of the evidence can be dropped
		Assert.assertTrue(close(net.elimination("Q", event("E", T)), pruned.enumeration("Q", event("E", T))));
		Assert.assertTrue(keep.size() < net.variables.size());
	}

	private static Net elmu() {
		return dag("U->W V->W V->X V->T W->Y X->Y T->Z", new Random(31));
	}

	private static List<Object> step(String v, String scope) {
		return Arrays.asList(v, letters(scope));
	}

	// 4e13-Probabilistic-Reasoning/ex_31
	@Test
	public void testCh4e13Ex31() {
		// 4e/13/ELMU
		Net net = elmu();
		List<Pair<String, Set<String>>> trace = new ArrayList<>();
		double posterior = net.elimination("Z", event("Y", T), letters("UVWTX"), trace);
		// the factors of the authors' answer, +y left out
		List<List<Object>> found = new ArrayList<>();
		for (Pair<String, Set<String>> s : trace)
			found.add(Arrays.asList(s.getFirst(), new ArrayList<>(new TreeSet<>(s.getSecond()))));
		Assert.assertEquals(Arrays.asList(step("U", "VW"), step("V", "TWX"), step("W", "TX"), step("T", "XZ"),
				step("X", "Z")), found);
		Assert.assertTrue(close(posterior, net.enumeration("Z", event("Y", T))));
		// (d) T, X, W, U, V keeps every factor at 2 variables, the fewest of any order
		trace.clear();
		net.elimination("Z", event("Y", T), letters("TXWUV"), trace);
		Assert.assertEquals(2, largest(trace));
		int best = Integer.MAX_VALUE;
		for (List<String> order : permutations(letters("UVWTX"))) {
			List<Pair<String, Set<String>>> steps = new ArrayList<>();
			net.elimination("Z", event("Y", T), order, steps);
			best = Math.min(best, largest(steps));
		}
		Assert.assertEquals(2, best);
	}

	/**
	 * The search of the authors' answer: a state is the list of the variables eliminated
	 * so far, an action eliminates one more, and its cost is the size of the table that
	 * the join step creates, i.e., of the product of the factors that mention the
	 * variable, before it is summed out.
	 */
	private static GeneralProblem<List<String>, String> eliminationOrder(Net bn, String X, Map<String, Boolean> e) {
		List<String> hidden = new ArrayList<>();
		for (String v : bn.variables)
			if (!v.equals(X) && !e.containsKey(v))
				hidden.add(v);
		return new GeneralProblem<>(new ArrayList<>(), state -> {
			List<String> actions = new ArrayList<>(hidden);
			actions.removeAll(state);
			return actions;
		}, (state, action) -> {
			List<String> next = new ArrayList<>(state);
			next.add(action);
			return next;
		}, state -> state.size() == hidden.size(), (state1, action, state2) -> {
			List<String> order = new ArrayList<>(state2);
			for (String v : hidden)
				if (!state2.contains(v))
					order.add(v);
			List<Pair<String, Set<String>>> trace = new ArrayList<>();
			bn.elimination(X, e, order, trace);
			Pair<String, Set<String>> step = trace.get(state1.size());
			Set<String> joined = new HashSet<>(step.getSecond());
			joined.add(step.getFirst());
			return Math.pow(2, joined.size());
		});
	}

	// 4e13-Probabilistic-Reasoning/ex_33
	@Test
	public void testCh4e13Ex33() {
		// 4e/13/ELMO
		Net net = dag("A->B B->C B->D C->E D->E", new Random(33));
		UniformCostSearch<List<String>, String> search = new UniformCostSearch<>(new GraphSearch<>());
		GeneralProblem<List<String>, String> problem = eliminationOrder(net, "D", event("E", T, "C", T));
		List<String> state = search.findState(problem).get();
		// first A and then B, with cost 4 + 4 = 8, as in the authors' answer
		Assert.assertEquals(letters("AB"), state);
		Assert.assertEquals(8, search.getMetrics().getDouble(QueueSearch.METRIC_PATH_COST), 1e-12);
		// first B and then A costs 8 + 4 = 12
		double cost = problem.getStepCosts(letters(""), "B", letters("B"))
				+ problem.getStepCosts(letters("B"), "A", letters("BA"));
		Assert.assertEquals(12, cost, 1e-12);
	}

	// 4e13-Probabilistic-Reasoning/ex_34
	@Test
	public void testCh4e13Ex34() {
		// 4e/13/TANB
		Net net = dag("Y->X1 Y->X2 Y->X3 Y->X4 Y->X5 Y->X6 X1->X2 X2->X3 X2->X4 X4->X5 X4->X6", new Random(34));
		List<String> features = Arrays.asList("X1", "X2", "X3", "X4", "X5", "X6");
		// (a), (b) the class of largest posterior, with no evidence and with all the features
		Assert.assertTrue(close(net.enumeration("Y", event()), net.elimination("Y", event())));
		for (Map<String, Boolean> e : events(features))
			Assert.assertTrue(close(net.enumeration("Y", e), net.elimination("Y", e)));
		// (c), (d) every order gives the same posterior; the best ones keep the factors smallest
		for (String X : new String[] { "Y", "X3" }) {
			Map<String, Boolean> e = event("X5", T);
			double exact = net.enumeration(X, e);
			List<String> hidden = new ArrayList<>(net.variables);
			hidden.remove(X);
			hidden.remove("X5");
			int min = Integer.MAX_VALUE, max = 0;
			for (List<String> order : permutations(hidden)) {
				List<Pair<String, Set<String>>> trace = new ArrayList<>();
				Assert.assertTrue(close(net.elimination(X, e, order, trace), exact));
				min = Math.min(min, largest(trace));
				max = Math.max(max, largest(trace));
			}
			Assert.assertTrue(min < max);
		}
	}

	// 4e13-Probabilistic-Reasoning/ex_35
	@Test
	public void testCh4e13Ex35() {
		// 4e/13/CHEA
		RandVar H = BayesNets.bool("H"), C = BayesNets.bool("C");
		RandVar D = new RandVar("D", new FiniteIntegerDomain(5, 10, 11));
		FiniteNode h = new FullCPTNode(H, new double[] { 0.8, 0.2 });
		new FullCPTNode(D, new double[] { 1 / 3.0, 1 / 3.0, 1 / 3.0, 0.25, 0.5, 0.25 }, h);
		new FullCPTNode(C, new double[] { 0.25, 0.75, 0.8, 0.2 }, h);
		BayesNet net = new BayesNet(h);
		EnumerationAsk enumeration = new EnumerationAsk();
		EliminationAsk elimination = new EliminationAsk();
		RandomVariable[] query = { H };
		// (a), (d) enumeration agrees with elimination
		AssignmentProposition[] eleven = { new AssignmentProposition(D, 11) };
		Assert.assertTrue(close(enumeration.ask(query, eleven, net).getValues()[1],
				elimination.ask(query, eleven, net).getValues()[1]));
		AssignmentProposition[] e = { new AssignmentProposition(D, 10), new AssignmentProposition(C, true) };
		double honest = enumeration.ask(query, e, net).getValues()[0];
		Assert.assertTrue(close(honest, elimination.ask(query, e, net).getValues()[0]));
		// (c) the net asserts D independent of C given H, and nothing else
		for (boolean hv : new boolean[] { T, F })
			for (boolean cv : new boolean[] { T, F }) {
				double[] both = enumeration.ask(new RandomVariable[] { D }, new AssignmentProposition[] {
						new AssignmentProposition(H, hv), new AssignmentProposition(C, cv) }, net).getValues();
				double[] one = enumeration.ask(new RandomVariable[] { D },
						new AssignmentProposition[] { new AssignmentProposition(H, hv) }, net).getValues();
				for (int d = 0; d < 3; d++)
					Assert.assertTrue(close(both[d], one[d]));
			}
		// (e), (f) the decision network and the value of perfect information on H
		Map<String, Double> payoff = new HashMap<>();
		payoff.put("arrest" + F, 4.0);
		payoff.put("arrest" + T, -10.0);
		payoff.put("continue" + F, -2.0);
		payoff.put("continue" + T, 1.0);
		RandVar act = new RandVar("Act", new ArbitraryTokenDomain("arrest", "continue"));
		DecisionNetwork decision = new DecisionNetwork(net, act, Arrays.asList(H),
				w -> payoff.get(w.get(act).toString() + w.get(H)), enumeration);
		for (String a : new String[] { "arrest", "continue" })
			Assert.assertTrue(close(decision.getExpectedUtility(a, Arrays.asList(e)),
					honest * payoff.get(a + T) + (1 - honest) * payoff.get(a + F)));
		double withInfo = 0;
		for (boolean hv : new boolean[] { T, F }) {
			List<AssignmentProposition> known = new ArrayList<>(Arrays.asList(e));
			known.add(new AssignmentProposition(H, hv));
			withInfo += (hv ? honest : 1 - honest) * decision.getMaximumExpectedUtility(known);
		}
		Assert.assertTrue(withInfo - decision.getMaximumExpectedUtility(Arrays.asList(e)) >= 0);
	}

	// 4e13-Probabilistic-Reasoning/ex_36
	@Test
	public void testCh4e13Ex36() {
		// 4e/13/VELT
		RandVar A = BayesNets.bool("A"), B = BayesNets.bool("B"), D = BayesNets.bool("D");
		ProbabilityTable f1 = new ProbabilityTable(new double[] { 0.1, 0.5, 0.2, 0.5 }, A, B);
		ProbabilityTable f3 = new ProbabilityTable(new double[] { 0.2, 0.2, 0.5, 0.1 }, B, D);
		ProbabilityTable joined = f1.pointwiseProduct(f3);
		// as in the authors' answer
		double[] table = { 0.02, 0.02, 0.25, 0.05, 0.04, 0.04, 0.25, 0.05 };
		List<Map<String, Boolean>> rows = events(letters("ABD"));
		for (int i = 0; i < 8; i++) {
			Map<String, Boolean> r = rows.get(i);
			Assert.assertEquals(table[i], round(joined.getValue(new AssignmentProposition(A, r.get("A")),
					new AssignmentProposition(B, r.get("B")), new AssignmentProposition(D, r.get("D"))), 4), 0);
		}
		ProbabilityTable f4 = joined.sumOut(B);
		double[] summed = { 0.27, 0.07, 0.29, 0.09 };
		rows = events(letters("AD"));
		for (int i = 0; i < 4; i++) {
			Map<String, Boolean> r = rows.get(i);
			Assert.assertEquals(summed[i], round(f4.getValue(new AssignmentProposition(A, r.get("A")),
					new AssignmentProposition(D, r.get("D"))), 4), 0);
		}
	}

	// 4e13-Probabilistic-Reasoning/ex_37
	@Test
	public void testCh4e13Ex37() {
		// 4e/13/BPAH
		Net net = dag("A->D B->E C->F D->H E->H F->H", new Random(37));
		List<Pair<String, Set<String>>> trace = new ArrayList<>();
		double posterior = net.elimination("A", event("H", T), letters("BECFD"), trace);
		List<String> eliminated = new ArrayList<>();
		for (Pair<String, Set<String>> s : trace)
			eliminated.add(s.getFirst());
		Assert.assertEquals(letters("BECFD"), eliminated);
		Assert.assertTrue(close(posterior, net.enumeration("A", event("H", T))));
		// each factor is over variables still to be eliminated, or the query
		for (int i = 0; i < trace.size(); i++) {
			Set<String> allowed = new HashSet<>(letters("BECFD".substring(i + 1)));
			allowed.add("A");
			Assert.assertTrue(allowed.containsAll(trace.get(i).getSecond()));
		}
	}

	// 4e13-Probabilistic-Reasoning/ex_38
	@Test
	public void testCh4e13Ex38() {
		// 4e/13/LATT
		int m = 4, n = 5;
		List<String> edges = new ArrayList<>();
		for (int i = 1; i <= m; i++)
			for (int j = 1; j < n; j++)
				edges.add("V" + i + j + "->V" + i + (j + 1));
		for (int i = 1; i < m; i++)
			for (int j = 1; j <= n; j++)
				edges.add("V" + i + j + "->V" + (i + 1) + j);
		Net net = dag(String.join(" ", edges), new Random(38));
		Map<String, Boolean> e = event("V" + m + n, T);
		List<String> hidden = new ArrayList<>(net.variables);
		hidden.remove("V11");
		hidden.remove("V" + m + n);
		// eliminating row by row from the corner of the evidence keeps the factors small, and
		// gives the posterior of the default order of elimination
		List<String> order = new ArrayList<>(hidden);
		order.sort((a, b) -> a.charAt(1) != b.charAt(1) ? b.charAt(1) - a.charAt(1) : b.charAt(2) - a.charAt(2));
		List<Pair<String, Set<String>>> trace = new ArrayList<>(), defaults = new ArrayList<>();
		double posterior = net.elimination("V11", e, order, trace);
		Assert.assertTrue(close(posterior, net.elimination("V11", e, null, defaults)));
		Assert.assertTrue(largest(trace) <= largest(defaults));
	}

	private static Set<String> widest(List<Pair<String, Set<String>>> trace) {
		Set<String> best = new TreeSet<>();
		for (Pair<String, Set<String>> s : trace)
			if (s.getSecond().size() > best.size())
				best = new TreeSet<>(s.getSecond());
		return best;
	}

	// 4e13-Probabilistic-Reasoning/ex_39
	@Test
	public void testCh4e13Ex39() {
		// 4e/13/CUTS
		Random rng = new Random(39);
		Net N = dag("A->B A->C A->D A->E A->G B->E C->F D->G E->H F->H G->H", rng);
		Net N1 = dag("B->E C->F D->G E->H F->H G->H", rng);
		// (a) alphabetical elimination, as in the authors' answer
		List<Pair<String, Set<String>>> trace = new ArrayList<>();
		N.elimination("H", event("F", T), letters("ABCDEG"), trace);
		Assert.assertEquals(new TreeSet<>(letters("BCDEG")), widest(trace));
		trace.clear();
		N1.elimination("H", event("F", T), letters("BCDEG"), trace);
		Assert.assertEquals(new TreeSet<>(letters("GH")), widest(trace));
		// (b) with A instantiated the factors are those of N'
		for (boolean a : new boolean[] { T, F }) {
			trace.clear();
			N.elimination("H", event("F", T, "A", a), letters("BCDEG"), trace);
			Assert.assertEquals(2, largest(trace));
		}
		// (c) the two instantiated results, weighted by P(a | +f), give P(H | +f)
		double pa = N.enumeration("A", event("F", T));
		double combined = N.elimination("H", event("F", T, "A", T)) * pa
				+ N.elimination("H", event("F", T, "A", F)) * (1 - pa);
		Assert.assertTrue(close(combined, N.enumeration("H", event("F", T))));
	}

	/**
	 * Weighted model count: the sum over the models of the sentence of the product of the
	 * weights of their literals (the weight of each symbol when true and when false).
	 */
	private static double wmc(String sentence, Map<String, double[]> weight) {
		Sentence s = new PLParser().parse(sentence);
		List<PropositionSymbol> symbols = new ArrayList<>(SymbolCollector.getSymbolsFrom(s));
		double total = 0;
		for (int mask = 0; mask < 1 << symbols.size(); mask++) {
			Map<PropositionSymbol, Boolean> values = new HashMap<>();
			double w = 1;
			for (int i = 0; i < symbols.size(); i++) {
				boolean v = (mask >> i & 1) == 1;
				values.put(symbols.get(i), v);
				w *= weight.get(symbols.get(i).getSymbol())[v ? 0 : 1];
			}
			if (new Model(values).isTrue(s))
				total += w;
		}
		return total;
	}

	// 4e13-Probabilistic-Reasoning/ex_40
	@Test
	public void testCh4e13Ex40() {
		// 4e/13/WMCX
		// (a) the value given in the question
		Map<String, double[]> w = new HashMap<>();
		for (String s : letters("ABC"))
			w.put(s, new double[] { 0.7, 0.3 });
		Assert.assertTrue(close(wmc("(A | B) & (~B | ~C) & (~B | C)", w), 0.21));
		// (b) a translation of the chain A -> B -> C: a parameter symbol R for each row of
		// each CPT, true exactly in the worlds that use that row, weighted by its entry
		Net net = dag("A->B B->C", new Random(40));
		List<String> clauses = new ArrayList<>();
		Map<String, double[]> weight = new HashMap<>();
		for (String node : net.variables) {
			weight.put(node, new double[] { 1, 1 });
			List<String> parents = net.parents.get(node);
			for (Map<String, Boolean> row : events(parents))
				for (boolean value : new boolean[] { T, F }) {
					StringBuilder R = new StringBuilder("R" + node + (value ? "T" : "F"));
					List<String> world = new ArrayList<>();
					world.add((value ? "" : "~") + node);
					for (String p : parents) {
						R.append(row.get(p) ? "T" : "F");
						world.add((row.get(p) ? "" : "~") + p);
					}
					clauses.add("(" + R + " <=> (" + String.join(" & ", world) + "))");
					double p = net.cpt.get(node)[net.row(node, row)];
					weight.put(R.toString(), new double[] { value ? p : 1 - p, 1 });
				}
		}
		String S = String.join(" & ", clauses);
		for (Map<String, Boolean> evidence : Arrays.asList(event(), event("C", T), event("A", F, "C", T))) {
			StringBuilder e = new StringBuilder();
			evidence.forEach((k, v) -> e.append(" & ").append(v ? "" : "~").append(k));
			double pTrue = wmc(S + " & B" + e, weight), pFalse = wmc(S + " & ~B" + e, weight);
			Assert.assertTrue(close(pTrue / (pTrue + pFalse), net.enumeration("B", evidence)));
		}
	}

	// 4e13-Probabilistic-Reasoning/ex_41
	@Test
	public void testCh4e13Ex41() {
		// 4e/13/BLNK
		Net net = dag("A->E A->B B->C B->E B->F B->I C->D C->F C->G D->G D->K E->H E->I F->G F->I "
				+ "F->J G->J G->K");
		Map<String, String> blankets = new java.util.TreeMap<>();
		for (String v : net.variables)
			blankets.put(v, String.join("", net.markovBlanket(v)));
		// as in the authors' answer for A, C, G, H, I, J, K; for B, D, E, F the authors' answer
		// leaves out the other parents of a child (B: I, via E -> I and F -> I; D: F, via
		// F -> G; E: F, via F -> I; F: D and E, via D -> G and E -> I)
		Map<String, String> expected = new java.util.TreeMap<>();
		String[] answer = { "A", "BE", "B", "ACEFI", "C", "BDFG", "D", "CFGK", "E", "ABFHI", "F", "BCDEGIJ", "G",
				"CDFJK", "H", "E", "I", "BEF", "J", "FG", "K", "DG" };
		for (int i = 0; i < answer.length; i += 2)
			expected.put(answer[i], answer[i + 1]);
		Assert.assertEquals(expected, blankets);
		// given its blanket, each variable is d-separated from the rest
		blankets.forEach((v, mb) -> {
			List<String> rest = new ArrayList<>(net.variables);
			rest.remove(v);
			rest.removeAll(letters(mb));
			Assert.assertTrue(rest.isEmpty() || net.dSeparated(Arrays.asList(v), rest, letters(mb)));
		});
	}

	private static Map<RandomVariable, Object> sample(Net net, Map<String, Boolean> values) {
		Map<RandomVariable, Object> s = new HashMap<>();
		values.forEach((k, v) -> s.put(net.var(k), v));
		return s;
	}

	// 4e13-Probabilistic-Reasoning/ex_42
	@Test
	public void testCh4e13Ex42() {
		// 4e/13/XYZS
		Net net = new Net().add("X", "", 2 / 5.0).add("Y", "X", 2 / 3.0, 3 / 4.0).add("Z", "Y", 1 / 3.0, 1 / 5.0);
		Map<String, Boolean> e = event("X", T, "Z", T);
		double exact = net.enumeration("Y", e);
		// rejection keeps exactly the samples consistent with the evidence
		for (Map<String, Boolean> s : Arrays.asList(event("X", T, "Y", T, "Z", T), event("X", F, "Y", T, "Z", T),
				event("X", F, "Y", F, "Z", T), event("X", T, "Y", F, "Z", F), event("X", T, "Y", F, "Z", T)))
			Assert.assertEquals(s.get("X") && s.get("Z"), RejectionSampling.isConsistent(sample(net, s), net.evidence(e)));
		// both samplers converge to the exact posterior
		Random random = new Random(42);
		RandomVariable[] Y = { net.var("Y") };
		double rejection = new RejectionSampling(new PriorSample(new JavaRandomizer(random)))
				.rejectionSampling(Y, net.evidence(e), net.bn(), 20000).getValues()[0];
		double weighting = new LikelihoodWeighting(new JavaRandomizer(random))
				.likelihoodWeighting(Y, net.evidence(e), net.bn(), 20000).getValues()[0];
		Assert.assertEquals(exact, rejection, 0.03);
		Assert.assertEquals(exact, weighting, 0.02);
		Assert.assertTrue(close(exact, net.elimination("Y", e)));
	}

	// 4e13-Probabilistic-Reasoning/ex_43
	@Test
	public void testCh4e13Ex43() {
		// 4e/13/HIJK
		Net net = dag("A->E B->E B->F C->F C->G D->G E->H E->I F->I F->J G->J G->K", new Random(43));
		// as in the authors' answer
		Assert.assertEquals(new TreeSet<>(letters("BE")), net.markovBlanket("A"));
		Assert.assertEquals(new TreeSet<>(letters("BCEGIJ")), net.markovBlanket("F"));
		Assert.assertEquals(new TreeSet<>(letters("G")), net.markovBlanket("K"));
		// and the Gibbs distribution of each, P(X | all the others), is the product of the
		// answer: P(A | +b, +e) ~ P(A) P(+e | A, +b), P(F | ...) ~ P(F | +b, +c) P(+i | +e, F)
		// P(+j | F, +g), P(K | +g)
		Map<String, Boolean> state = new HashMap<>();
		for (String v : net.variables)
			state.put(v, T);
		Map<String, double[]> scores = new HashMap<>();
		for (String X : letters("AFK")) {
			double[] s = new double[2];
			for (int i = 0; i < 2; i++) {
				boolean x = i == 0;
				Map<String, Boolean> world = union(state, event(X, x));
				double p = net.p(X, x, world);
				if (X.equals("A"))
					p *= net.p("E", T, world);
				if (X.equals("F"))
					p *= net.p("I", T, world) * net.p("J", T, world);
				s[i] = p;
			}
			scores.put(X, s);
		}
		scores.forEach((X, s) -> {
			Map<String, Boolean> rest = new HashMap<>(state);
			rest.remove(X);
			Assert.assertTrue(close(net.enumeration(X, rest), s[0] / (s[0] + s[1])));
		});
	}

	// 4e13-Probabilistic-Reasoning/ex_44
	@Test
	public void testCh4e13Ex44() {
		// 4e/13/DANC
		Net net = new Net().add("S", "", 0.9).add("C", "", 0.5).add("M", "S", 0.8, 0.1).add("N", "S", 0.7, 0.9)
				.add("D", "C M N", 0.9, 0.8, 0.8, 0.2, 0.8, 0.5, 0.6, 0.1);
		// the likelihood weight of a sample is the product of the CPT entries of the evidence
		Map<String, Boolean> e = event("S", F, "D", F);
		for (Map<String, Boolean> s : Arrays.asList(event("S", F, "C", T, "M", T, "N", T, "D", F),
				event("S", F, "C", T, "M", F, "N", F, "D", F))) {
			double weight = net.p("S", F, s) * net.p("D", F, s);
			Assert.assertTrue(0 < weight && weight < 1);
		}
		// the samplers converge to the exact posteriors
		Random random = new Random(44);
		RandomVariable[] M = { net.var("M") };
		double exact = net.enumeration("M", e);
		Assert.assertEquals(exact, new LikelihoodWeighting(new JavaRandomizer(random))
				.likelihoodWeighting(M, net.evidence(e), net.bn(), 20000).getValues()[0], 0.02);
		Map<String, Boolean> e2 = event("D", T, "S", T);
		exact = net.enumeration("M", e2);
		Assert.assertEquals(exact, new RejectionSampling(new PriorSample(new JavaRandomizer(random)))
				.rejectionSampling(M, net.evidence(e2), net.bn(), 20000).getValues()[0], 0.02);
		Assert.assertTrue(close(exact, net.elimination("M", e2)));
	}

	// 4e13-Probabilistic-Reasoning/ex_45
	@Test
	public void testCh4e13Ex45() {
		// 4e/13/MONY
		Integer[] values = new Integer[100];
		for (int v = 1; v <= 100; v++)
			values[v - 1] = v;
		RandVar[] vars = new RandVar[4];
		FiniteNode[] nodes = new FiniteNode[4];
		for (int i = 0; i < 4; i++) {
			vars[i] = new RandVar(String.valueOf("ABCD".charAt(i)), new FiniteIntegerDomain(values));
			if (i == 0) {
				double[] prior = new double[100];
				Arrays.fill(prior, 1 / 100.0);
				nodes[i] = new FullCPTNode(vars[i], prior);
			} else {
				// uniform below the parent's value
				double[] cpt = new double[100 * 100];
				for (int k = 1; k <= 100; k++)
					for (int v = 1; v <= k; v++)
						cpt[100 * (k - 1) + v - 1] = 1.0 / k;
				nodes[i] = new FullCPTNode(vars[i], cpt, nodes[i - 1]);
			}
		}
		BayesNet net = new BayesNet(nodes[0]);
		EliminationAsk elimination = new EliminationAsk();
		double[] PB = elimination.ask(new RandomVariable[] { vars[1] }, new AssignmentProposition[0], net).getValues();
		// (b), (c) as in the authors' answer
		for (int b : new int[] { 1, 7, 50, 100 }) {
			double s = 0;
			for (int a = b; a <= 100; a++)
				s += 1.0 / a;
			Assert.assertTrue(close(PB[b - 1], s / 100));
		}
		double[] PA = elimination.ask(new RandomVariable[] { vars[0] },
				new AssignmentProposition[] { new AssignmentProposition(vars[1], 30) }, net).getValues();
		for (int a = 30; a <= 100; a++)
			Assert.assertTrue(close(PA[a - 1] * a, PA[29] * 30));
		// (d) rejection keeps only the first sample, with A > 50: estimate 1
		int[][] samples = { { 52, 21, 10, 5 }, { 34, 21, 6, 3 }, { 96, 48, 12, 2 }, { 13, 12, 10, 1 },
				{ 54, 12, 11, 6 }, { 91, 32, 31, 29 } };
		AssignmentProposition[] d5 = { new AssignmentProposition(vars[3], 5) };
		List<int[]> kept = new ArrayList<>();
		for (int[] s : samples) {
			Map<RandomVariable, Object> x = new HashMap<>();
			for (int i = 0; i < 4; i++)
				x.put(vars[i], s[i]);
			if (RejectionSampling.isConsistent(x, d5))
				kept.add(s);
		}
		Assert.assertEquals(1, kept.size());
		Assert.assertSame(samples[0], kept.get(0));
		// (e) the weights P(D = 5 | c) and the estimate, as in the authors' answer (whose
		// question renames A, B, C, D to S, J, B, X)
		int[][] weighted = { { 52, 21, 10, 5 }, { 34, 21, 4, 5 }, { 87, 12, 10, 5 }, { 41, 12, 5, 5 },
				{ 91, 32, 4, 5 } };
		double[] weights = new double[weighted.length];
		double sum = 0, above = 0;
		for (int i = 0; i < weighted.length; i++) {
			weights[i] = round(nodes[3].getCPT().getValue(new AssignmentProposition(vars[2], weighted[i][2]),
					new AssignmentProposition(vars[3], 5)), 4);
			sum += weights[i];
			if (weighted[i][0] > 50)
				above += weights[i];
		}
		Assert.assertArrayEquals(new double[] { 0.1, 0.0, 0.1, 0.2, 0.0 }, weights, 0);
		Assert.assertTrue(close(above / sum, 0.5));
		// and the exact value, for comparison
		PA = elimination.ask(new RandomVariable[] { vars[0] }, d5, net).getValues();
		double above50 = 0;
		for (int a = 51; a <= 100; a++)
			above50 += PA[a - 1];
		Assert.assertEquals(0.511, round(above50, 3), 0);
	}

	// 4e13-Probabilistic-Reasoning/ex_46
	@Test
	public void testCh4e13Ex46() {
		// 4e/13/SMPL
		Net net = new Net().add("R", "", 0.4).add("E", "R", 0.3, 0.6).add("W", "R", 0.9, 0.2)
				.add("M", "E W", 0.1, 0.45, 0.35, 0.9).add("F", "W", 0.15, 0.75);
		Joint P = net.joint();
		// the hint of the question, P(f, m) = .181, is not what the CPTs of the figure give
		Assert.assertEquals(0.2682, round(P.prob(event("F", T, "M", T)), 4), 0);
		Assert.assertTrue(close(P.prob(event("F", T, "M", T)),
				net.enumeration("M", event("F", T)) * net.enumeration("F", event())));
		// the prior probability of a sample is the product of the CPT entries along it
		for (Map<String, Boolean> s : Arrays.asList(event("R", T, "E", T, "W", F, "M", T, "F", T),
				event("R", T, "E", F, "W", T, "M", F, "F", T))) {
			double product = 1;
			for (String v : net.variables)
				product *= net.p(v, s.get(v), s);
			Assert.assertTrue(close(P.get(s), product));
		}
		// and prior sampling draws them with that frequency
		PriorSample sampler = new PriorSample(new JavaRandomizer(new Random(46)));
		Map<String, Boolean> s = event("R", T, "E", F, "W", T, "M", F, "F", T);
		Map<RandomVariable, Object> target = sample(net, s);
		int hits = 0;
		for (int i = 0; i < 20000; i++)
			if (sampler.priorSample(net.bn()).equals(target))
				hits++;
		Assert.assertEquals(P.get(s), hits / 20000.0, 0.005);
	}

	// 4e13-Probabilistic-Reasoning/ex_48
	@Test
	public void testCh4e13Ex48() {
		// 4e/13/SMP2
		Net net = new Net().add("A", "", 0.1).add("B", "", 0.7).add("C", "A B", 0.25, 0.5, 0.6, 0.2).add("D", "C", 0.5,
				0.8);
		// (a) the fraction of rejected samples is 1 - P(+a)
		Random random = new Random(48);
		PriorSample sampler = new PriorSample(new JavaRandomizer(random));
		int kept = 0;
		for (int i = 0; i < 20000; i++)
			if ((Boolean) sampler.priorSample(net.bn()).get(net.var("A")))
				kept++;
		Assert.assertEquals(1 - net.enumeration("A", event()), 1 - kept / 20000.0, 0.01);
		// (b), (c) likelihood weighting converges to the exact posterior
		Map<String, Boolean> e = event("A", T, "D", T);
		double exact = 1 - net.enumeration("B", e);
		Assert.assertEquals(exact, new LikelihoodWeighting(new JavaRandomizer(random))
				.likelihoodWeighting(new RandomVariable[] { net.var("B") }, net.evidence(e), net.bn(), 20000)
				.getValues()[1], 0.02);
		// (d) Gibbs sampling handles the downstream evidence of P(C | +d)
		exact = net.enumeration("C", event("D", T));
		Assert.assertEquals(exact, new GibbsAsk(new JavaRandomizer(random))
				.gibbsAsk(new RandomVariable[] { net.var("C") }, net.evidence(event("D", T)), net.bn(), 5000)
				.getValues()[0], 0.03);
	}

	// 4e13-Probabilistic-Reasoning/ex_49
	@Test
	public void testCh4e13Ex49() {
		// 4e/13/ZGZG
		int k = 3;
		List<String> edges = new ArrayList<>();
		for (int i = 1; i <= k; i++)
			edges.add("D" + i + "->S" + i + " D" + i + "->S" + (i + 1));
		Net net = dag(String.join(" ", edges), new Random(49));
		List<String> symptoms = new ArrayList<>();
		for (int j = 1; j <= k + 1; j++)
			symptoms.add("S" + j);
		// (a) D1 is independent of S4, as in the authors' answer, also in the numbers
		Assert.assertTrue(net.dSeparated("D1", "S4", Collections.emptyList()));
		Assert.assertTrue(close(net.enumeration("D1", event("S4", T)), net.enumeration("D1", event())));
		// (b) P(s1, -s2 | D1) = P(s1 | D1) sum_d2 P(d2) P(-s2 | D1, d2), as in the authors' answer
		Joint P = net.joint();
		for (boolean d1 : new boolean[] { T, F }) {
			double lhs = P.cond(event("S1", T, "S2", F), event("D1", d1));
			double rhs = 0;
			for (boolean d2 : new boolean[] { T, F })
				rhs += net.p("D2", d2, event()) * net.p("S2", F, event("D1", d1, "D2", d2));
			Assert.assertTrue(close(lhs, net.p("S1", T, event("D1", d1)) * rhs));
		}
		// (d) with the symptoms observed, the blanket of a disease has at most two diseases
		for (int i = 1; i <= k; i++) {
			Set<String> diseases = new HashSet<>(net.markovBlanket("D" + i));
			diseases.removeAll(symptoms);
			Assert.assertTrue(diseases.size() <= 2);
		}
		// (g) D1 is not independent of S3 given S1, S2: the expert is wrong
		Assert.assertFalse(net.dSeparated("D1", "S3", Arrays.asList("S1", "S2")));
	}

	// 4e13-Probabilistic-Reasoning/ex_52
	@Test
	public void testCh4e13Ex52() {
		// 4e/13/DOOR
		Random rng = new Random(52);
		String[] door = { "Z->X Z->Y X->Y", "Z->X X->Y U->Z U->Y", "Z->Y X->Y U->Z U->X", "Z->X Z->A X->A A->Y",
				"Z->X X->A A->Y U->Z U->A", "Z->A X->A A->Y U->Z U->X", "X->Y U->Z V->Z U->X V->Y", "Z->Y X->Y",
				"Z->X X->Y", "Z->X X->Y U->X U->Y", "Z->Y X->Z", "A->Z X->A A->Y", "Z->A X->A A->Y", "X->Z X->Y",
				"X->Z Z->A X->Y U->A U->Y", "X->Z X->Y U->Z U->Y", "X->Z Y->Z X->Y", "Y->Z X->Y" };
		for (String edges : door) {
			// the back-door graph: the arrows out of X removed
			List<String> back = new ArrayList<>();
			for (String e : names(edges))
				if (!e.startsWith("X->"))
					back.add(e);
			Net net = dag(String.join(" ", back), "X Y Z", rng);
			Joint P = net.joint();
			// d-separation of X and Y, with and without Z, agrees with the numbers
			for (String Z : new String[] { "", "Z" })
				Assert.assertEquals(net.dSeparated("X", "Y", Z), P.independent("X", "Y", Z));
		}
	}
}
