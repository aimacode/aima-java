package aima.core.logic.propositional.inference;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import aima.core.logic.propositional.kb.data.Clause;
import aima.core.logic.propositional.kb.data.Literal;
import aima.core.logic.propositional.parsing.ast.PropositionSymbol;

/**
 * The DIMACS CNF format of the SAT competitions, as parse_clauses_from_dimacs
 * of aima-python: the comment lines start with c, the problem line with p, and
 * every clause is a list of nonzero integers ended by 0, i for the symbol Xi
 * and -i for its negation.
 *
 * @author Donato Meoli
 */
public final class DimacsParser {

	private DimacsParser() {
	}

	public static Set<Clause> parse(String dimacs) {
		Set<Clause> clauses = new LinkedHashSet<>();
		List<Literal> current = new ArrayList<>();
		for (String rawLine : dimacs.replace('\t', ' ').split("\n")) {
			String line = rawLine.trim();
			if (line.isEmpty() || line.charAt(0) == 'c' || line.charAt(0) == 'p' || line.charAt(0) == '%')
				continue;
			for (String token : line.split("\\s+")) {
				int l = Integer.parseInt(token);
				if (l == 0) {
					clauses.add(new Clause(current));
					current = new ArrayList<>();
				} else {
					current.add(new Literal(new PropositionSymbol("X" + Math.abs(l)), l > 0));
				}
			}
		}
		if (!current.isEmpty())
			clauses.add(new Clause(current));
		return clauses;
	}
}
