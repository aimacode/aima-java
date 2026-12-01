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

	/** A player knows the own hand when every world that looks the same to them agrees on it. */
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
	}
}
