package aima.core.logic.propositional.inference;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import aima.core.logic.propositional.kb.data.Clause;
import aima.core.logic.propositional.kb.data.Literal;
import aima.core.logic.propositional.parsing.ast.PropositionSymbol;

/**
 * The map-coloring problem of section 6.1 (Figure 6.1) as a SAT problem, as
 * MapColoringSAT of aima-python: the symbol R_c says that the region R has the
 * color c, every region has at least one color and at most one, and two
 * adjacent regions never have the same color.
 *
 * @author Donato Meoli
 */
public final class MapColoringSAT {

	private MapColoringSAT() {
	}

	/** The map of Australia of Figure 6.1, with 3 colors. */
	public static Set<Clause> australia() {
		return create(Arrays.asList("R", "G", "B"), "SA: WA NT Q NSW V; NT: WA Q; NSW: Q V; T: ");
	}

	/** The regions of France, with 4 colors. */
	public static Set<Clause> france() {
		return create(Arrays.asList("R", "G", "B", "Y"),
				"AL: LO FC; AQ: MP LI PC; AU: LI CE BO RA LR MP; BO: CE IF CA FC RA AU; BR: NB PL; "
						+ "CA: IF PI LO FC BO; CE: PL NB NH IF BO AU LI PC; FC: BO CA LO AL RA; IF: NH PI CA BO CE; "
						+ "LI: PC CE AU MP AQ; LO: CA AL FC; LR: MP AU RA PA; MP: AQ LI AU LR; NB: NH CE PL BR; "
						+ "NH: PI IF CE NB; NO: PI; PA: LR RA; PC: PL CE LI AQ; PI: NH NO CA IF; PL: BR NB CE PC; "
						+ "RA: AU BO FC PA LR");
	}

	/**
	 * @param colors
	 *            the colors every region can take.
	 * @param neighbors
	 *            the adjacencies, in the form "X: Y Z; Y: Z" (the relation is
	 *            made symmetric).
	 * @return the clauses of the problem.
	 */
	public static Set<Clause> create(List<String> colors, String neighbors) {
		Map<String, List<String>> adjacent = parseNeighbors(neighbors);
		Set<Clause> clauses = new LinkedHashSet<>();
		for (String region : adjacent.keySet()) {
			List<PropositionSymbol> has = new ArrayList<>();
			for (String c : colors)
				has.add(new PropositionSymbol(region + "_" + c));
			// at least one color
			List<Literal> atLeastOne = new ArrayList<>();
			for (PropositionSymbol p : has)
				atLeastOne.add(new Literal(p, true));
			clauses.add(new Clause(atLeastOne));
			// at most one color
			for (int i = 0; i < has.size(); i++)
				for (int j = i + 1; j < has.size(); j++)
					clauses.add(new Clause(new Literal(has.get(i), false), new Literal(has.get(j), false)));
			// a color different from those of the neighbors
			for (String other : adjacent.get(region))
				for (String c : colors)
					clauses.add(new Clause(new Literal(new PropositionSymbol(region + "_" + c), false),
							new Literal(new PropositionSymbol(other + "_" + c), false)));
		}
		return clauses;
	}

	// The symmetric adjacency of the regions, listed in the order they appear.
	private static Map<String, List<String>> parseNeighbors(String neighbors) {
		Map<String, List<String>> adjacent = new LinkedHashMap<>();
		for (String spec : neighbors.split(";")) {
			String[] parts = spec.split(":");
			if (parts.length < 1 || parts[0].trim().isEmpty())
				continue;
			String a = parts[0].trim();
			adjacent.putIfAbsent(a, new ArrayList<>());
			if (parts.length < 2)
				continue;
			for (String b : parts[1].trim().split("\\s+")) {
				if (b.isEmpty())
					continue;
				adjacent.putIfAbsent(b, new ArrayList<>());
				if (!adjacent.get(a).contains(b))
					adjacent.get(a).add(b);
				if (!adjacent.get(b).contains(a))
					adjacent.get(b).add(a);
			}
		}
		return adjacent;
	}
}
