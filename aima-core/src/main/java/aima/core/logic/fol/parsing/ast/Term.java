package aima.core.logic.fol.parsing.ast;

import java.util.List;

/**
 * @author Ciaran O'Reilly
 * @author Ravi Mohan
 */
public interface Term extends FOLNode {
	List<Term> getArgs();

	Term copy();
}
