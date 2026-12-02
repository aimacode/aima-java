package aima.core.learning.knowledge;

import aima.core.logic.fol.inference.InferenceResult;
import aima.core.logic.fol.inference.proof.Proof;
import aima.core.logic.fol.kb.FOLKnowledgeBase;
import aima.core.logic.fol.kb.FOLKnowledgeBaseFactory;
import aima.core.logic.fol.kb.data.Clause;
import aima.core.logic.fol.kb.data.Literal;
import aima.core.logic.fol.parsing.ast.Constant;
import aima.core.logic.fol.parsing.ast.Predicate;
import aima.core.logic.fol.parsing.ast.Term;
import aima.core.logic.fol.parsing.ast.Variable;

import java.util.*;

/**
 * Artificial Intelligence A Modern Approach (3rd Edition): Figure 19.12, page
 * 807.<br>
 * <br>
 * <pre>
 * function FOIL(examples, target) returns a set of Horn clauses
 * 	 inputs: examples, set of examples
 * 	 		 target, a literal for the goal predicate
 * 	 local variables: clauses, set of clauses, initially empty
 *
 *	 while examples contains positive examples do
 *	 	clause <- NEW-CLAUSE(examples, target)
 *	 	remove positive examples covered by clause from examples
 *      add clause to clauses
 *   return clauses
 *
 * function NEW-CLAUSE(examples, target) returns a Horn clause
 * 	 local variables: clause, a clause with target as head and an empty body
 * 	 				  l, a literal to be added to the clause
 * 	 				  extended_examples, a set of examples with the values for new variables
 *
 * 	 extended_examples <- examples
 * 	 while extended_examples contains negative examples do
 * 	 	l <- CHOOSE-LITERAL(NEW-LITERALS(clause), extended_examples)
 * 	 	append l to the body of clause
 * 	 	extended_examples <- set of examples created by applying EXTEND-EXAMPLE
 * 	 		to each example in extended_examples
 *	 return clause
 *
 * function EXTEND-EXAMPLE(example, literal) returns a set of examples
 * 	 if example satisfies literal
 * 	 	then return the set of examples created by extending set of examples with
 * 	 		each possible constant value for each new variable in literal
 * 	 else return the empty set
 * </pre>
 * <p>
 * Figure 19.12 Sketch of the FOIL algorithm for learning sets of first-order Horn clauses
 * from examples.
 *
 * @author Suyash Jain
 * @author Donato Meoli
 * @author Samagra Sharma
 * @author Ciaran O'Reilly
 */


public class FOIL {
	private FOLKnowledgeBase kb;
	
	private HashSet<Clause> foil(List<List<HashMap<Variable, Constant>>> examples, Literal target) {
		HashSet<Clause> clauses = new HashSet<>();
		while (!examples.get(0).isEmpty()) {
			Clause clause = newClause(examples, target);
			// remove positive examples covered by clause from examples, telling them to the knowledge
			// base, so that the next clauses can use the target predicate (as aima-python does)
			for (HashMap<Variable, Constant> example : new ArrayList<>(examples.get(0))) {
				boolean covered = check(clause, example, target);
				if (covered) {
					examples.get(0).remove(example);
					kb.tell(kb.subst(new HashMap<Variable, Term>(example), target).toString());
				}
			}
			// add clause to clauses
			clauses.add(clause);
		}
		return clauses;
	}
	
	private Clause newClause(List<List<HashMap<Variable, Constant>>> examples, Literal target) {
		Clause clause = new Clause(new ArrayList<>(Collections.singletonList(target)));
		Literal l;
		List<List<HashMap<Variable, Constant>>> extendedExamples = new ArrayList<>();
		extendedExamples.add(0, new ArrayList<>());
		extendedExamples.add(1, new ArrayList<>());
		for (HashMap<Variable, Constant> h : examples.get(0)) {
			HashMap<Variable, Constant> hashMap = new HashMap<>(h);
			extendedExamples.get(0).add(hashMap);
		}
		for (HashMap<Variable, Constant> h : examples.get(1)) {
			HashMap<Variable, Constant> hashMap = new HashMap<>(h);
			extendedExamples.get(1).add(hashMap);
		}
		while (!extendedExamples.get(1).isEmpty()) {
			l = chooseLiteral(newLiterals(clause), extendedExamples);
			clause.addLiteral(l);
			List<HashMap<Variable, Constant>> allPosExamples = new ArrayList<>(extendedExamples.get(0));
			extendedExamples.get(0).clear();
			for (HashMap<Variable, Constant> example : allPosExamples) {
				extendedExamples.get(0).addAll(extendExample(example, l));
			}
			List<HashMap<Variable, Constant>> allNegExamples = new ArrayList<>(extendedExamples.get(1));
			extendedExamples.get(1).clear();
			for (HashMap<Variable, Constant> example : allNegExamples) {
				extendedExamples.get(1).addAll(extendExample(example, l));
			}
		}
		return clause;
	}
	
	/**
	 * The bindings of the example extended with those of the variables of the
	 * literal that make it true in the knowledge base (none if it is false).
	 */
	public List<HashMap<Variable, Constant>> extendExample(HashMap<Variable, Constant> example, Literal literal) {
		List<HashMap<Variable, Constant>> extended_examples = new ArrayList<>();
		Map<Variable, Term> tempEg = new HashMap<>(example);
		InferenceResult result = kb.ask(kb.subst(tempEg, literal).toString());
		if (result.isTrue()) {
			for (Proof proof : result.getProofs()) {
				Map<Variable, Term> tempCondition = proof.getAnswerBindings();
				HashMap<Variable, Constant> h = new HashMap<>(example);
				for (Variable v : tempCondition.keySet()) {
					h.put(v, new Constant(tempCondition.get(v).toString()));
				}
				extended_examples.add(h);
			}
		}
		return extended_examples;
	}
	
	/**
	 * function CHOOSE-LITERAL(NEW-LITERALS(clause), extended_example) returns a literal
	 *
	 * @param literals : list of literals returned by NEW-LITERALS method
	 * @param examples : set of examples
	 *
	 * <p>
	 *  CHOOSE-LITERAL uses the information gain heuristic to decide which literal to add.
	 *
	 *   I(C) = -log2(|T+|/|T|)
	 *   	where, |T| : number of tuples in the binding set of current clause C
	 *             |T+| : number of positive tuples in the binding set of current clause C.
	 *
	 *   Gain = d * (I(C) - I(C'))
	 *      where, d : number of current positive tuples covered by literal l
	 *             I(C) : Information gain for current clause C
	 *             I(C') : Information gain for clause C' generated by adding the new candidate literal l
	 * </p>
	 * @return literal l for which "Gain" is maximum
	*/
	
	private Literal chooseLiteral(List<Literal> literals, List<List<HashMap<Variable, Constant>>> examples) {
		Literal literal = null;
		double gain = Double.NEGATIVE_INFINITY;
		
		// the first literal of maximum gain, in the order of NEW-LITERALS
		for(Literal l : literals){
			double g = gain(l, examples);
			if (g > gain) {
				gain = g;
				literal = l;
			}
		}
		return literal;
	}

	/**
	 * The information gain of adding the literal to the current clause, whose
	 * positive and negative bindings are the examples:
	 * d * (I(C) - I(C')), with d the number of positive bindings still
	 * covered with the literal and I = -log2(|T+| / |T|); -1 if the literal
	 * covers no binding.
	 */
	public double gain(Literal l, List<List<HashMap<Variable, Constant>>> examples) {
		double t = examples.get(0).size() + examples.get(1).size();
		double tplus = examples.get(0).size();
		if (t == 0)
			return -1;
		double icurr = -((Math.log(tplus / t)) / (Math.log(2)));
		List<List<HashMap<Variable, Constant>>> extendedExamples = new ArrayList<>();
		extendedExamples.add(0, new ArrayList<>());
		extendedExamples.add(1, new ArrayList<>());
		int d = 0;
		for (HashMap<Variable, Constant> example : examples.get(0)) {
			Map<Variable, Term> tempEg = new HashMap<>(example);
			InferenceResult result = kb.ask(kb.subst(tempEg, l).toString());
			if (result.isTrue())
				d++;
			extendedExamples.get(0).addAll(extendExample(example, l));
		}
		for (HashMap<Variable, Constant> example : examples.get(1))
			extendedExamples.get(1).addAll(extendExample(example, l));
		double tdash = extendedExamples.get(0).size() + extendedExamples.get(1).size();
		double tdashplus = extendedExamples.get(0).size();
		if (tdash == 0)
			return -1;
		// 1e-12 keeps the logarithm finite when no positive binding is left
		double inow = -((Math.log(tdashplus / tdash + 1e-12)) / (Math.log(2)));
		return d * (icurr - inow);
	}
	
	/**
	 * function NEW-LITERALS(clause) returns a set of new literals
	 *
	 * @param clause
	 * @return the literals of every predicate of the knowledge base whose
	 *         arguments are variables, of the clause or new, and include at
	 *         least one variable from an earlier literal or from the head of
	 *         the clause, one for each renaming of the new variables
	 */
	public List<Literal> newLiterals(Clause clause) {
		Set<Literal> setOfLiterals = new LinkedHashSet<>();
		List<Term> vars = new ArrayList<>();
		for (Literal l : clause.getLiterals())
			for (Term t : l.getAtomicSentence().getArgs())
				if (t instanceof Variable && !vars.contains(t))
					vars.add(t);
		// the predicates sorted by name and arity, so that the order does not depend on hashing
		List<Literal> predicates = new ArrayList<>();
		for (String s : kb.getIndexFacts().keySet())
			predicates.add(kb.getIndexFacts().get(s).get(0));
		predicates.sort(Comparator.comparing((Literal l) -> l.getAtomicSentence().getSymbolicName())
				.thenComparingInt(l -> l.getAtomicSentence().getArgs().size()));
		for (Literal l : predicates) {
			int r = l.getAtomicSentence().getArgs().size();
			// the variables of the clause and r - 1 new ones (with names not in the clause)
			List<Term> arg = new ArrayList<>(vars);
			for (int i = 0; arg.size() < vars.size() + r - 1; i++) {
				Variable v = new Variable("v" + i);
				if (!arg.contains(v))
					arg.add(v);
			}
			// every tuple of them (a variable may repeat, the first argument varying slowest) with at
			// least one variable of the clause, and the new variables in the order of their first
			// occurrence, one literal for each renaming; a literal of the clause is not a candidate
			for (long n = 0, total = (long) Math.pow(arg.size(), r); n < total; n++) {
				long k = n;
				int[] indices = new int[r];
				for (int i = r - 1; i >= 0; i--, k /= arg.size())
					indices[i] = (int) (k % arg.size());
				List<Term> variableList = new ArrayList<>();
				int nextNew = vars.size();
				boolean canonical = true;
				for (int index : indices) {
					if (index > nextNew)
						canonical = false;
					else if (index == nextNew)
						nextNew++;
					variableList.add(arg.get(index));
				}
				Literal candidate = new Literal(new Predicate(l.getAtomicSentence().getSymbolicName(), variableList),
						l.isNegativeLiteral());
				if (canonical && variableList.stream().anyMatch(vars::contains)
						&& !clause.getLiterals().contains(candidate))
					setOfLiterals.add(candidate);
			}
		}
		return new ArrayList<>(setOfLiterals);
	}
	
	private boolean check(Clause c, HashMap<Variable, Constant> testing, Literal target) {
		List<HashMap<Variable, Constant>> extended_examples = new ArrayList<>();
		extended_examples.add(testing);
		for (Literal l : c.getLiterals()) {
			if (l.equals(target)) continue;
			List<HashMap<Variable, Constant>> extended_examples_temp = new ArrayList<>();
			for (HashMap<Variable, Constant> map : extended_examples) {
				Map<Variable, Term> tempEg = new HashMap<>(map);
				InferenceResult result = kb.ask(kb.subst(tempEg, l).toString());
				if (result.isTrue()) {
					for (Proof proof : result.getProofs()) {
						Map<Variable, Term> tempCondition = proof.getAnswerBindings();
						HashMap<Variable, Constant> h = new HashMap<>(map);
						for (Variable v : tempCondition.keySet()) {
							h.put(v, new Constant(tempCondition.get(v).toString()));
						}
						extended_examples_temp.add(h);
					}
				}
			}
			extended_examples.clear();
			extended_examples.addAll(extended_examples_temp);
		}
		return extended_examples.size() > 0;
	}
	
	public HashSet<Clause> apply(List<List<HashMap<Variable, Constant>>> examples, Literal target){
		return foil(examples, target);
	}
	
	public FOLKnowledgeBase getKnowledgeBase(){
		return kb;
	}
	
	public FOIL(FOLKnowledgeBase kb) {
		this.kb = kb;
	}
}
