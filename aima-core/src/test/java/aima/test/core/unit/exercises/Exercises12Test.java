package aima.test.core.unit.exercises;

import aima.core.environment.map.Map;
import aima.core.environment.map.SimplifiedRoadMapOfRomania;
import aima.core.logic.fol.SubstVisitor;
import aima.core.logic.fol.domain.FOLDomain;
import aima.core.logic.fol.inference.FOLBCAsk;
import aima.core.logic.fol.kb.FOLKnowledgeBase;
import aima.core.logic.fol.kb.data.Literal;
import aima.core.logic.fol.parsing.FOLParser;
import aima.core.logic.fol.parsing.ast.AtomicSentence;
import aima.core.logic.fol.parsing.ast.Function;
import aima.core.logic.fol.parsing.ast.Term;
import aima.core.logic.fol.parsing.ast.Variable;
import org.junit.Assert;
import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Tests for the exercises of chapter 12 (Knowledge Representation).
 */
public class Exercises12Test {

	// 12-Knowledge-Representation/ex_16
	@Test
	public void testCh12Ex16() {
		Map romania = new SimplifiedRoadMapOfRomania();
		FOLDomain d = new FOLDomain();
		for (String city : romania.getLocations())
			d.addConstant(city);
		d.addConstant("Nil");
		d.addConstant("Zero");
		d.addFunction("Cons");
		d.addFunction("S");
		d.addPredicate("Road");
		d.addPredicate("Path");
		FOLKnowledgeBase kb = new FOLKnowledgeBase(d);
		for (String a : romania.getLocations())
			for (String b : romania.getPossibleNextLocations(a))
				kb.tell("Road(" + a + "," + b + ")");
		// Path(x, y, p, n): p is a path of at most n roads from x to y, n in successor notation
		kb.tell("Path(x,x,Cons(x,Nil),n)");
		kb.tell("((Road(x,y) AND Path(y,z,p,n)) => Path(x,z,Cons(x,p),S(n)))");
		List<HashMap<Variable, Term>> thetas = new FOLBCAsk().folBcAsk(kb, new Literal(
				(AtomicSentence) new FOLParser(d).parse("Path(Arad,Bucharest,p,S(S(S(Zero))))")));
		Assert.assertFalse(thetas.isEmpty());
		Term path = new Variable("p");
		SubstVisitor subst = new SubstVisitor();
		for (Term next = subst.subst(thetas.get(0), path); !next.equals(path); next = subst.subst(thetas.get(0), path))
			path = next;
		List<String> cities = new ArrayList<>();
		while (path instanceof Function) {
			cities.add(((Function) path).getArgs().get(0).toString());
			path = ((Function) path).getArgs().get(1);
		}
		Assert.assertEquals("Arad", cities.get(0));
		Assert.assertEquals("Bucharest", cities.get(cities.size() - 1));
		double miles = 0;
		for (int i = 0; i + 1 < cities.size(); i++) {
			Assert.assertTrue(romania.getPossibleNextLocations(cities.get(i)).contains(cities.get(i + 1)));
			miles += romania.getDistance(cities.get(i), cities.get(i + 1));
		}
		// 0.02 gallons per mile from a 20-gallon tank
		Assert.assertTrue(0.02 * miles <= 20);
		// as in the community answer: the roads out of Arad, a path the query returns, and a 1000-mile range
		java.util.Map<String, Double> fromArad = new java.util.TreeMap<>();
		for (String b : romania.getPossibleNextLocations("Arad"))
			fromArad.put(b, romania.getDistance("Arad", b));
		java.util.Map<String, Double> expected = new java.util.TreeMap<>();
		expected.put("Zerind", 75.0);
		expected.put("Sibiu", 140.0);
		expected.put("Timisoara", 118.0);
		Assert.assertEquals(expected, fromArad);
		Assert.assertFalse(new FOLBCAsk().folBcAsk(kb, new Literal((AtomicSentence) new FOLParser(d)
				.parse("Path(Arad,Bucharest,Cons(Arad,Cons(Sibiu,Cons(Fagaras,Cons(Bucharest,Nil)))),S(S(S(Zero))))")))
				.isEmpty());
		Assert.assertEquals(1000, 20 / 0.02, 1e-9);
		Assert.assertTrue(20 / 0.02 >= 140 + 80 + 97 + 101);
	}

	private static final String[] HANDS = { "AA", "AK", "KK" };

	private static List<List<String>> deals() {
		List<List<String>> out = new ArrayList<>();
		for (String a : HANDS)
			for (String b : HANDS)
				for (String c : HANDS) {
					String all = a + b + c;
					if (all.chars().filter(ch -> ch == 'A').count() <= 4 && all.chars().filter(ch -> ch == 'K').count() <= 4)
						out.add(Arrays.asList(a, b, c));
				}
		return out;
	}

	/** A player knows its hand when every world that looks the same to it agrees on it. */
	private static boolean knows(int player, List<String> deal, List<List<String>> worlds) {
		Set<String> hands = new HashSet<>();
		for (List<String> w : worlds) {
			boolean same = true;
			for (int i = 0; i < 3; i++)
				same &= i == player || w.get(i).equals(deal.get(i));
			if (same)
				hands.add(w.get(player));
		}
		return hands.size() == 1;
	}

	private static List<List<String>> dontKnow(int player, List<List<String>> worlds) {
		List<List<String>> out = new ArrayList<>();
		for (List<String> w : worlds)
			if (!knows(player, w, worlds))
				out.add(w);
		return out;
	}

	/** Whether every announcement "I don't know" is truthful, and then whether Carlos knows. */
	private static boolean[] game(int[] turns, List<String> deal) {
		List<List<String>> worlds = deals();
		boolean truthful = true;
		for (int player : turns) {
			truthful &= !knows(player, deal, worlds);
			worlds = dontKnow(player, worlds);
		}
		return new boolean[] { truthful, knows(2, deal, worlds) };
	}

	// 12-Knowledge-Representation/ex_22
	@Test
	public void testCh12Ex22() {
		int alice = 0, bob = 1, carlos = 2;
		// game 1: Alice and Bob do not know; Carlos sees A-A and K-K, and knows he has A-K
		boolean[] g1 = game(new int[] { alice, bob }, Arrays.asList("AA", "KK", "AK"));
		Assert.assertTrue(g1[0] && g1[1]);
		for (String wrong : new String[] { "AA", "KK" }) {
			List<String> deal = Arrays.asList("AA", "KK", wrong);
			Assert.assertTrue(knows(alice, deal, deals()) || knows(bob, deal, dontKnow(alice, deals())));
		}
		// game 2: Carlos, Alice and Bob do not know; Alice has K-K and Bob A-K
		// game 3: Alice, Carlos, Bob and Alice again do not know; Alice and Bob have A-K
		Object[][] games = { { new int[] { carlos, alice, bob }, "KK", "AK" },
				{ new int[] { alice, carlos, bob, alice }, "AK", "AK" } };
		for (Object[] g : games)
			for (String c : HANDS) {
				List<String> deal = Arrays.asList((String) g[1], (String) g[2], c);
				if (!deals().contains(deal))
					continue;
				boolean[] r = game((int[]) g[0], deal);
				// only A-K is consistent with the announcements, and then Carlos knows it
				Assert.assertEquals(c.equals("AK"), r[0]);
				if (r[0])
					Assert.assertTrue(r[1]);
			}
		// as in the community answer: 19 deals, and in every order of play someone knows his hand at the latest on
		// the 5th turn
		Assert.assertEquals(19, deals().size());
		int longest = 0;
		int[][] orders = { { 0, 1, 2 }, { 0, 2, 1 }, { 1, 0, 2 }, { 1, 2, 0 }, { 2, 0, 1 }, { 2, 1, 0 } };
		for (int[] order : orders)
			for (List<String> deal : deals()) {
				List<List<String>> worlds = deals();
				int turn = 0;
				while (!knows(order[turn % 3], deal, worlds)) {
					worlds = dontKnow(order[turn % 3], worlds);
					turn++;
				}
				longest = Math.max(longest, turn + 1);
			}
		Assert.assertEquals(5, longest);
	}

	private static final Pattern TOKEN = Pattern.compile("\\s*(with|and|,|=|>|<|\\$?[\\d.]+\\s*(?:GHz|GB)?|[A-Za-z]+)");

	/** Description -> Category [Connector Modifier]*, Modifier -> Attribute [Op Value]. */
	private static List<Object[]> parseDescription(String text, String[] category) {
		List<String> tokens = new ArrayList<>();
		Matcher m = TOKEN.matcher(text);
		while (m.find())
			tokens.add(m.group(1).trim());
		category[0] = tokens.get(0);
		List<Object[]> modifiers = new ArrayList<>();
		int i = 1;
		while (i < tokens.size()) {
			Assert.assertTrue(Arrays.asList("with", "and", ",").contains(tokens.get(i)));
			String attribute = tokens.get(i + 1);
			i += 2;
			if (i < tokens.size() && Arrays.asList("=", ">", "<").contains(tokens.get(i))) {
				modifiers.add(new Object[] { attribute, tokens.get(i),
						Double.parseDouble(tokens.get(i + 1).replaceAll("[^\\d.]", "")) });
				i += 2;
			} else
				modifiers.add(new Object[] { attribute, null, null });
		}
		return modifiers;
	}

	private static boolean matches(java.util.Map<String, Double> product, List<Object[]> modifiers) {
		for (Object[] mod : modifiers) {
			Double v = product.get((String) mod[0]);
			if (v == null)
				return false;
			if (mod[1] == null)
				continue;
			double value = (Double) mod[2];
			boolean ok = mod[1].equals("=") ? v == value : mod[1].equals(">") ? v > value : v < value;
			if (!ok)
				return false;
		}
		return true;
	}

	// 12-Knowledge-Representation/ex_29
	@Test
	public void testCh12Ex29() {
		String[] category = new String[1];
		List<Object[]> modifiers = parseDescription("computer with CPU > 2.5 GHz and price < $500", category);
		Assert.assertEquals("computer", category[0]);
		Assert.assertEquals(2, modifiers.size());
		Assert.assertArrayEquals(new Object[] { "CPU", ">", 2.5 }, modifiers.get(0));
		Assert.assertArrayEquals(new Object[] { "price", "<", 500.0 }, modifiers.get(1));
		List<java.util.Map<String, Double>> offers = new ArrayList<>();
		double[][] values = { { 3.0, 450 }, { 2.0, 300 }, { 3.2, 700 } };
		for (double[] v : values) {
			java.util.Map<String, Double> o = new HashMap<>();
			o.put("CPU", v[0]);
			o.put("price", v[1]);
			offers.add(o);
		}
		List<java.util.Map<String, Double>> chosen = new ArrayList<>();
		for (java.util.Map<String, Double> o : offers)
			if (matches(o, modifiers))
				chosen.add(o);
		Assert.assertEquals(Arrays.asList(offers.get(0)), chosen);
		// as in the community answer: only the first computer, and a modifier may be a bare attribute
		List<Object[]> bare = parseDescription("computer with CPU", category);
		Assert.assertEquals("computer", category[0]);
		Assert.assertEquals(1, bare.size());
		Assert.assertArrayEquals(new Object[] { "CPU", null, null }, bare.get(0));
	}

	// 12-Knowledge-Representation/ex_15
	@Test
	public void testCh12Ex15() {
		// as in the community answer: Allen's relations between the six intervals, from their dates
		java.util.Map<String, java.time.LocalDate[]> intervals = new HashMap<>();
		intervals.put("LK", new java.time.LocalDate[] { java.time.LocalDate.of(1917, 5, 29), java.time.LocalDate.of(1963, 11, 22) });
		intervals.put("IK", new java.time.LocalDate[] { java.time.LocalDate.of(1917, 5, 29), java.time.LocalDate.of(1919, 5, 29) });
		intervals.put("PK", new java.time.LocalDate[] { java.time.LocalDate.of(1961, 1, 20), java.time.LocalDate.of(1963, 11, 22) });
		intervals.put("LJ", new java.time.LocalDate[] { java.time.LocalDate.of(1908, 8, 27), java.time.LocalDate.of(1973, 1, 22) });
		intervals.put("PJ", new java.time.LocalDate[] { java.time.LocalDate.of(1963, 11, 22), java.time.LocalDate.of(1969, 1, 20) });
		intervals.put("LO", new java.time.LocalDate[] { java.time.LocalDate.of(1961, 8, 4), java.time.LocalDate.of(2026, 12, 1) });
		String[][] expected = { { "Starts", "IK", "LK" }, { "Finishes", "PK", "LK" }, { "During", "LK", "LJ" },
				{ "Meet", "LK", "PJ" }, { "Overlap", "LK", "LO" }, { "Before", "IK", "PK" }, { "During", "IK", "LJ" },
				{ "Before", "IK", "PJ" }, { "Before", "IK", "LO" }, { "During", "PK", "LJ" }, { "Meet", "PK", "PJ" },
				{ "Overlap", "PK", "LO" }, { "During", "PJ", "LJ" }, { "Overlap", "LJ", "LO" }, { "During", "PJ", "LO" } };
		Set<Set<String>> pairs = new HashSet<>();
		for (String[] e : expected) {
			pairs.add(new HashSet<>(Arrays.asList(e[1], e[2])));
			Assert.assertEquals(e[1] + " " + e[2], e[0], allen(intervals.get(e[1]), intervals.get(e[2])));
		}
		Assert.assertEquals(15, pairs.size());
	}

	/** The relation of Allen's interval algebra from interval i to interval j, or null for the inverse ones. */
	private static String allen(java.time.LocalDate[] i, java.time.LocalDate[] j) {
		java.time.LocalDate bi = i[0], ei = i[1], bj = j[0], ej = j[1];
		if (ei.isBefore(bj))
			return "Before";
		if (ei.equals(bj))
			return "Meet";
		if (bi.equals(bj) && ei.equals(ej))
			return "Equals";
		if (bi.equals(bj) && ei.isBefore(ej))
			return "Starts";
		if (ei.equals(ej) && bi.isAfter(bj))
			return "Finishes";
		if (bj.isBefore(bi) && ei.isBefore(ej))
			return "During";
		if (bi.isBefore(bj) && bj.isBefore(ei) && ei.isBefore(ej))
			return "Overlap";
		return null;
	}

	// 12-Knowledge-Representation/ex_28
	@Test
	public void testCh12Ex28() {
		// as in the community answer: compatibility through interfaces, conflicts and replacements
		FOLDomain d = new FOLDomain();
		for (String c : new String[] { "CamA", "CamB", "Bat1", "Bat2", "Card1", "Card2", "Battery", "Card", "BT40", "BT60",
				"SD", "CFexpress", "O1" })
			d.addConstant(c);
		for (String p : new String[] { "Accepts", "Provides", "Compatible", "InOrder", "Different", "Conflict",
				"Replacement" })
			d.addPredicate(p);
		FOLKnowledgeBase kb = new FOLKnowledgeBase(d);
		kb.tell("((Accepts(x,k,i) AND Provides(y,k,i)) => Compatible(y,x))");
		kb.tell("(((((InOrder(o,x) AND InOrder(o,y)) AND Accepts(x,k,j)) AND Provides(y,k,i)) AND Different(i,j))"
				+ " => Conflict(o,y,x))");
		kb.tell("((((Conflict(o,y,x) AND Provides(y,k,i)) AND Accepts(x,k,j)) AND Provides(z,k,j)) => Replacement(o,y,z))");
		for (String fact : new String[] { "Accepts(CamA,Battery,BT40)", "Accepts(CamA,Card,SD)", "Accepts(CamB,Battery,BT60)",
				"Accepts(CamB,Card,CFexpress)", "Provides(Bat1,Battery,BT40)", "Provides(Bat2,Battery,BT60)",
				"Provides(Card1,Card,SD)", "Provides(Card2,Card,CFexpress)", "Different(BT40,BT60)", "Different(BT60,BT40)",
				"Different(SD,CFexpress)", "Different(CFexpress,SD)", "InOrder(O1,CamA)", "InOrder(O1,Bat2)" })
			kb.tell(fact);
		Assert.assertEquals(new HashSet<>(Arrays.asList("Bat1", "Card1")), bcAnswers(kb, "Compatible(y,CamA)", "y"));
		Assert.assertEquals(new HashSet<>(Arrays.asList("Bat2")), bcAnswers(kb, "Conflict(O1,y,x)", "y"));
		Assert.assertEquals(new HashSet<>(Arrays.asList("Bat1")), bcAnswers(kb, "Replacement(O1,Bat2,z)", "z"));
	}

	/** The values of the variable in the answers of the query by backward chaining. */
	private static Set<String> bcAnswers(FOLKnowledgeBase kb, String query, String var) {
		Set<String> result = new HashSet<>();
		SubstVisitor subst = new SubstVisitor();
		for (HashMap<Variable, Term> theta : new FOLBCAsk().folBcAsk(kb,
				new Literal((AtomicSentence) new FOLParser(kb.domain).parse(query)))) {
			Term t = new Variable(var);
			for (Term next = subst.subst(theta, t); !next.equals(t); next = subst.subst(theta, t))
				t = next;
			result.add(t.toString());
		}
		return result;
	}
}
