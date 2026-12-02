package aima.core.probability;

/**
 * @author Ritwik Sharma
 * @author Donato Meoli
 */
public interface BeliefState<Action,Percept> {
    void update(Action action,Percept percept);

}
