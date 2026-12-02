package aima.core.probability;

import aima.core.agent.impl.SimpleAgent;
import aima.core.probability.proposition.AssignmentProposition;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

/**
 * Artificial Intelligence A Modern Approach (4th Edition): Figure 16.9 (3rd
 * Edition: Figure 16.9, page 632).<br>
 * <br>
 * <pre>
 *
 * function INFORMATION-GATHERING-AGENT(percept) returns an action
 *  persistent: D, a decision network
 *
 * integrate percept into D
 *  j ← the value that maximizes VPI(Ej) / Cost(Ej)
 *  if VPI(Ej) > Cost(Ej)
 *    return REQUEST(Ej)
 *  else return the best action from D
 *
 *     </pre>
 * <p>
 * Figure 16.9 Design of a simple information-gathering agent.
 * The agent works by repeatedly selecting the observation with
 * the highest information value, until the cost of the next
 * observation is greater than its expected benefit.
 *
 * The observable variables E<sub>j</sub> are given to the constructor; the
 * percepts become evidence through {@link #integratePercept}.
 *
 * @param <P> Type which is used to represent percepts
 * @param <A> Type which is used to represent actions
 * @author Samagra Sharma
 * @author Donato Meoli
 */
public abstract class InformationGatheringAgent<P, A> extends SimpleAgent<P, A> {

    // persistent: D, a decision network
    private final DecisionNetwork decisionNetwork;
    // the evidence collected till now
    private List<AssignmentProposition> observedEvidence;
    // the variables E_j whose value can be requested
    private final List<RandomVariable> observableVars;

    public InformationGatheringAgent(DecisionNetwork decisionNetwork, List<RandomVariable> observableVars,
                                     List<AssignmentProposition> initialEvidence) {
        this.decisionNetwork = decisionNetwork;
        this.observableVars = new ArrayList<>(observableVars);
        this.observedEvidence = new ArrayList<>(initialEvidence);
    }

    public InformationGatheringAgent(DecisionNetwork decisionNetwork, List<RandomVariable> observableVars) {
        this(decisionNetwork, observableVars, new ArrayList<>());
    }

    @Override
    public Optional<A> act(P percept) {
        // integrate percept into D
        observedEvidence = integratePercept(observedEvidence, percept);

        // j <- the value that maximizes VPI(Ej) / Cost(Ej)
        RandomVariable best = null;
        double bestRatio = Double.NEGATIVE_INFINITY;
        for (RandomVariable var : observableVars) {
            double ratio = getVpi(var) / getCost(var);
            if (ratio > bestRatio) {
                best = var;
                bestRatio = ratio;
            }
        }
        // if VPI(Ej) > Cost(Ej) then return REQUEST(Ej)
        if (best != null && getVpi(best) > getCost(best))
            return Optional.ofNullable(request(best));
        // else return the best action from D
        return Optional.ofNullable(toAction(decisionNetwork.getBestAction(observedEvidence)));
    }

    /** VPI(E_j) given the evidence collected till now. */
    public double getVpi(RandomVariable var) {
        return decisionNetwork.getValueOfPerfectInformation(var, observedEvidence);
    }

    /** The evidence collected till now. */
    public List<AssignmentProposition> getObservedEvidence() {
        return Collections.unmodifiableList(observedEvidence);
    }

    /** REQUEST(E_j): the action that asks for the value of the variable. */
    protected abstract A request(RandomVariable var);

    /** The cost of obtaining the value of the variable. */
    protected abstract double getCost(RandomVariable var);

    /** Returns the evidence extended with what the percept says. */
    protected abstract List<AssignmentProposition> integratePercept(List<AssignmentProposition> observedEvidence,
                                                                    P percept);

    /** Maps a value of the decision node to an action of the agent. */
    protected abstract A toAction(Object decision);
}
