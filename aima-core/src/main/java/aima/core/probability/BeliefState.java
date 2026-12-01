package aima.core.probability;

/**
 * @author Ritwik Sharma
 */
public interface BeliefState<Action,Percept> {
    void update(Action action,Percept percept);

}
