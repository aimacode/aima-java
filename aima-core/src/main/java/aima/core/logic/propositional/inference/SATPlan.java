package aima.core.logic.propositional.inference;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;

import aima.core.agent.Action;
import aima.core.agent.impl.DynamicAction;
import aima.core.logic.propositional.kb.data.Clause;
import aima.core.logic.propositional.kb.data.Model;
import aima.core.logic.propositional.parsing.ast.ComplexSentence;
import aima.core.logic.propositional.parsing.ast.Connective;
import aima.core.logic.propositional.parsing.ast.PropositionSymbol;
import aima.core.logic.propositional.parsing.ast.Sentence;
import aima.core.logic.propositional.transformations.ConvertToConjunctionOfClauses;

/**
 * Artificial Intelligence A Modern Approach (3rd Edition): page 261.<br>
 * <br>
 * 
 * <pre>
 * <code>
 * function SATPlan(init, transition, goal, T<sub>max</sub>) returns solution or failure
 *   inputs: init, transition, goal, constitute a description of the problem
 *           T<sub>max</sub>, an upper limit for plan length
 *   
 *   for t = 0 to T<sub>max</sub> do
 *       cnf &larr;  TRANSLATE-TO-SAT(init, transition, goal, t)
 *       model &larr; SAT-SOLVER(cnf)
 *       if model is not null then
 *           return EXTRACT-SOLUTION(model)
 *   return failure
 * </code>
 * </pre>
 * 
 * Figure 7.22 The SATPlan algorithm. The planning problem is translated into a CNF
 * sentence in which the goal is asserted to hold at a fixed time step t and axioms are included
 * for each time step up to t. If the satisfiability algorithm finds a model, then a plan is
 * extracted by looking at those proposition symbols that refer to actions and are assigned true
 * in the model. If no model exists, then the process is repeated with the goal moved one step later. 
 * <br>
 * The SAT solver is a parameter: any {@link SATSolver}, such as {@link DPLL},
 * {@link OptimizedDPLL} or {@link CDCL} (the default, as in aima-python).
 * {@link #satPlan(Object, Map, Object, int, SATSolver)} is SAT_plan of
 * aima-python, for a problem given as a transition system.
 * 
 * @author Ciaran O'Reilly
 * @author Donato Meoli
 */
public class SATPlan {	
	
	/**
	 * function SATPlan(init, transition, goal, T<sub>max</sub>) returns
	 * solution or failure<br>
	 * 
	 * @param init
	 *            provides a collection of assertions about the initial state.
	 * @param transition
	 *            provides the successor-state axioms for all possible actions
	 *            at each time step up to some maximum t.
	 * @param goal
	 *            provides the assertion that the goal is achieved at time t.
	 * @param tMax
	 *            the maximum number of time steps in which the goal is to be
	 *            achieved in.
	 * @return a list of actions describing a solution for the given problem or
	 *         null if no solution is found (i.e failure)
	 */
	public List<Action> satPlan(Describe init, Describe transition, Describe goal, int tMax) {
		
		// for t = 0 to T<sub>max</sub> do
		for (int t = 0; t <= tMax; t++) {
			// cnf &larr;  TRANSLATE-TO-SAT(init, transition, goal, t)
			Set<Clause> cnf = translateToSAT(init, transition, goal, t);
			// model &larr; SAT-SOLVER(cnf)
			Model model = satSolver.solve(cnf);
			// if model is not null then
			if (model != null) {
				// return EXTRACT-SOLUTION(model)
				return solutionExtractor.extractSolution(model);
			}
		}
		
		// return failure
		return null;
	}
	
	//
	// SUPPORTING CODE
	/**
	 * Interface to be implemented to describe different aspects of a given problem.
	 *
	 */
	public interface Describe {
		Sentence assertions(int t);
	}
	
	/**
	 * Interface to be implemented to extract a solution from a satisfiable model.
	 *
	 */
	public interface SolutionExtractor {
		List<Action> extractSolution(Model model);
	}
	
	private SATSolver         satSolver         = null;
	private SolutionExtractor solutionExtractor = null;
	
	public SATPlan(SATSolver satSolver, SolutionExtractor solutionExtractor) {
		this.satSolver         = satSolver;
		this.solutionExtractor = solutionExtractor;
	}

	/** SATPlan with the {@link CDCL} solver. */
	public SATPlan(SolutionExtractor solutionExtractor) {
		this(new CDCL(), solutionExtractor);
	}

	/**
	 * SAT_plan of aima-python: SATPlan on a transition system, where a symbol
	 * S_i_t says that the state i holds at time t and a symbol T_j_t that the
	 * transition j is taken at time t; there is exactly one state and (before
	 * the last step) exactly one transition at every time, and a transition
	 * implies its source state at t and its target state at t + 1.
	 * 
	 * @param init
	 *            the initial state.
	 * @param transition
	 *            for each state, the state reached by each action.
	 * @param goal
	 *            the goal state.
	 * @param tMax
	 *            the maximum length of the plan.
	 * @param satSolver
	 *            the SAT solver.
	 * @return the names of the actions of a shortest plan, or null if there is
	 *         none within tMax steps.
	 */
	public static <S> List<String> satPlan(S init, Map<S, Map<String, S>> transition, S goal, int tMax,
			SATSolver satSolver) {
		List<S> states = new ArrayList<>(transition.keySet());
		List<S> sources = new ArrayList<>();
		List<String> actions = new ArrayList<>();
		List<S> targets = new ArrayList<>();
		for (S s : states)
			for (Map.Entry<String, S> e : transition.get(s).entrySet()) {
				sources.add(s);
				actions.add(e.getKey());
				targets.add(e.getValue());
			}
		Describe initDescription = t -> state(states.indexOf(init), 0);
		Describe goalDescription = t -> state(states.indexOf(goal), t);
		Describe transitionDescription = t -> {
			List<Sentence> clauses = new ArrayList<>();
			for (int j = 0; j < actions.size(); j++)
				for (int k = 0; k < t; k++) {
					// the transition j from s to s' at time k
					clauses.add(new ComplexSentence(transition(j, k), Connective.IMPLICATION,
							state(states.indexOf(sources.get(j)), k)));
					clauses.add(new ComplexSentence(transition(j, k), Connective.IMPLICATION,
							state(states.indexOf(targets.get(j)), k + 1)));
				}
			for (int k = 0; k <= t; k++) {
				// exactly one state at any time
				List<Sentence> some = new ArrayList<>();
				for (int i = 0; i < states.size(); i++) {
					some.add(state(i, k));
					for (int i2 = i + 1; i2 < states.size(); i2++)
						clauses.add(Sentence.newDisjunction(new ComplexSentence(Connective.NOT, state(i, k)),
								new ComplexSentence(Connective.NOT, state(i2, k))));
				}
				clauses.add(Sentence.newDisjunction(some));
			}
			for (int k = 0; k < t; k++) {
				// exactly one transition at any time step
				List<Sentence> some = new ArrayList<>();
				for (int j = 0; j < actions.size(); j++) {
					some.add(transition(j, k));
					for (int j2 = j + 1; j2 < actions.size(); j2++)
						clauses.add(Sentence.newDisjunction(new ComplexSentence(Connective.NOT, transition(j, k)),
								new ComplexSentence(Connective.NOT, transition(j2, k))));
				}
				clauses.add(Sentence.newDisjunction(some));
			}
			return clauses.isEmpty() ? PropositionSymbol.TRUE : Sentence.newConjunction(clauses);
		};
		SolutionExtractor extractor = model -> {
			// the transitions true in the model, sorted by time
			List<int[]> taken = new ArrayList<>();
			for (PropositionSymbol p : model.getAssignedSymbols()) {
				String[] parts = p.getSymbol().split("_");
				if (parts[0].equals("T") && model.isTrue(p))
					taken.add(new int[] { Integer.parseInt(parts[1]), Integer.parseInt(parts[2]) });
			}
			taken.sort(Comparator.comparingInt(a -> a[1]));
			List<Action> plan = new ArrayList<>();
			for (int[] a : taken)
				plan.add(new DynamicAction(actions.get(a[0])));
			return plan;
		};
		List<Action> plan = new SATPlan(satSolver, extractor).satPlan(initDescription, transitionDescription,
				goalDescription, tMax);
		if (plan == null)
			return null;
		List<String> names = new ArrayList<>();
		for (Action a : plan)
			names.add(((DynamicAction) a).getName());
		return names;
	}
	
	//
	// PROTECTED
	//
	// The symbol S_i_t: the state i holds at time t.
	private static PropositionSymbol state(int i, int t) {
		return new PropositionSymbol("S_" + i + "_" + t);
	}

	// The symbol T_j_t: the transition j is taken at time t.
	private static PropositionSymbol transition(int j, int t) {
		return new PropositionSymbol("T_" + j + "_" + t);
	}

	protected Set<Clause> translateToSAT(Describe init, Describe transition, Describe goal, int t) {
		Sentence s = ComplexSentence.newConjunction(init.assertions(t), transition.assertions(t), goal.assertions(t));		
		return ConvertToConjunctionOfClauses.apply(s).getClauses();
	}
}