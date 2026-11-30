package aima.core.probability.bayes;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import aima.core.probability.RandomVariable;
import aima.core.probability.bayes.impl.BayesNet;
import aima.core.probability.bayes.impl.FullCPTNode;
import aima.core.probability.domain.ArbitraryTokenDomain;
import aima.core.probability.domain.FiniteDomain;
import aima.core.probability.util.ProbUtil;
import aima.core.probability.util.RandVar;

/**
 * Artificial Intelligence A Modern Approach (4th Edition): Section 13.2.<br>
 * Artificial Intelligence A Modern Approach (3rd Edition): Section 14.2.<br>
 * <br>
 * Reads a Bayesian network with discrete, possibly multi-valued, variables
 * from the Bayesian Interchange Format (BIF) of the Bayesian Network
 * Repository, the format of the car insurance network of Section 16.1 in
 * aima-data. Each variable becomes a random variable over an arbitrary token
 * domain (its name must then start with an upper case letter) and each
 * probability block a full conditional probability table.
 *
 * @author Donato Meoli
 */
public class BIFReader {

	private static final Pattern VARIABLE = Pattern.compile("variable\\s+(\\w+)\\s*\\{[^}]*?\\{([^}]*)\\}");
	private static final Pattern PROBABILITY = Pattern
			.compile("probability\\s*\\(\\s*([^)]*?)\\s*\\)\\s*\\{(.*?)\\}", Pattern.DOTALL);
	private static final Pattern TABLE = Pattern.compile("table\\s+([^;]+);");
	private static final Pattern ROW = Pattern.compile("\\(([^)]*)\\)\\s*([^;]+);");

	private final Map<String, RandVar> variables = new HashMap<>();
	private final Map<String, List<String>> parentsOf = new HashMap<>();
	private final Map<String, String> bodyOf = new HashMap<>();
	private final Map<String, FiniteNode> nodes = new HashMap<>();
	// the variables in the order of the file
	private final List<String> names = new ArrayList<>();

	/**
	 * @param text
	 *            the network in BIF.
	 * @return the Bayesian network.
	 */
	public static BayesianNetwork read(String text) {
		return new BIFReader().parse(text);
	}

	private BayesianNetwork parse(String text) {
		Matcher m = VARIABLE.matcher(text);
		while (m.find()) {
			String name = m.group(1);
			variables.put(name, new RandVar(name, new ArbitraryTokenDomain(split(m.group(2)).toArray())));
			names.add(name);
		}
		m = PROBABILITY.matcher(text);
		while (m.find()) {
			String header = m.group(1);
			String child = header;
			List<String> parents = new ArrayList<>();
			int bar = header.indexOf('|');
			if (bar >= 0) {
				child = header.substring(0, bar);
				parents = split(header.substring(bar + 1));
			}
			child = child.trim();
			parentsOf.put(child, parents);
			bodyOf.put(child, m.group(2));
		}
		List<Node> roots = new ArrayList<>();
		for (String name : names) {
			FiniteNode node = nodeFor(name);
			if (node.isRoot()) {
				roots.add(node);
			}
		}
		return new BayesNet(roots.toArray(new Node[0]));
	}

	// builds the node of a variable after those of its parents, as the order
	// of the file need not be topological
	private FiniteNode nodeFor(String name) {
		FiniteNode built = nodes.get(name);
		if (built != null) {
			return built;
		}
		RandVar rv = variables.get(name);
		List<String> parents = parentsOf.get(name);
		if (rv == null || parents == null) {
			throw new IllegalArgumentException("No variable or no probability block for " + name);
		}
		Node[] parentNodes = new Node[parents.size()];
		RandomVariable[] tableVars = new RandomVariable[parents.size() + 1];
		for (int i = 0; i < parents.size(); i++) {
			parentNodes[i] = nodeFor(parents.get(i));
			tableVars[i] = variables.get(parents.get(i));
		}
		tableVars[parents.size()] = rv;
		int rowSize = ((FiniteDomain) rv.getDomain()).size();
		double[] values = new double[ProbUtil.expectedSizeOfProbabilityTable(tableVars)];
		String body = bodyOf.get(name);
		Matcher table = TABLE.matcher(body);
		if (table.find()) {
			// the whole table, row by row (a single row for a root)
			double[] probs = parseNumbers(table.group(1));
			System.arraycopy(probs, 0, values, 0, probs.length);
		} else {
			Matcher row = ROW.matcher(body);
			while (row.find()) {
				List<String> key = split(row.group(1));
				int index = 0;
				for (int i = 0; i < parents.size(); i++) {
					FiniteDomain parentDomain = (FiniteDomain) variables.get(parents.get(i)).getDomain();
					index = index * parentDomain.size() + parentDomain.getOffset(key.get(i));
				}
				double[] probs = parseNumbers(row.group(2));
				System.arraycopy(probs, 0, values, index * rowSize, rowSize);
			}
		}
		FiniteNode node = new FullCPTNode(rv, values, parentNodes);
		nodes.put(name, node);
		return node;
	}

	private static List<String> split(String s) {
		List<String> parts = new ArrayList<>();
		for (String part : s.split(",")) {
			if (!part.trim().isEmpty()) {
				parts.add(part.trim());
			}
		}
		return parts;
	}

	private static double[] parseNumbers(String s) {
		return split(s).stream().mapToDouble(Double::parseDouble).toArray();
	}
}
