package aima.core.logic.planning.scheduling;

import aima.core.logic.planning.ActionSchema;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Artificial Intelligence A Modern Approach (3rd Edition): section 11.1, page
 * 402 (4th Edition: section 11.6).<br>
 * <br>
 * An action of a scheduling problem: besides its precondition and effect, it
 * has a duration, and it uses or consumes some quantity of the resources. A
 * resource it uses (e.g. an engine hoist) is needed while the action is
 * executed and is then available again, a resource it consumes (e.g. lug nuts)
 * is gone.
 *
 * @author Donato Meoli
 */
public class ResourceAction extends ActionSchema {
    private final int duration;
    private final Map<String, Integer> uses;
    private final Map<String, Integer> consumes;

    /**
     * Constructor.
     *
     * @param name         the name of the action.
     * @param precondition the precondition, as a conjunction of literals.
     * @param effect       the effect, as a conjunction of literals.
     * @param duration     the time it takes to execute the action.
     * @param uses         the quantity of each resource it uses (null for none).
     * @param consumes     the quantity of each resource it consumes (null for
     *                     none).
     */
    public ResourceAction(String name, String precondition, String effect, int duration,
                          Map<String, Integer> uses, Map<String, Integer> consumes) {
        super(name, null, precondition, effect);
        this.duration = duration;
        this.uses = uses == null ? new LinkedHashMap<>() : new LinkedHashMap<>(uses);
        this.consumes = consumes == null ? new LinkedHashMap<>() : new LinkedHashMap<>(consumes);
    }

    public int getDuration() {
        return duration;
    }

    public Map<String, Integer> getUses() {
        return Collections.unmodifiableMap(uses);
    }

    public Map<String, Integer> getConsumes() {
        return Collections.unmodifiableMap(consumes);
    }

    /**
     * @param available the quantities of the resources available.
     * @return true if the available resources are enough for the quantities
     * the action uses and consumes.
     */
    public boolean hasResources(Map<String, Integer> available) {
        for (Map.Entry<String, Integer> use : uses.entrySet())
            if (available.getOrDefault(use.getKey(), 0) < use.getValue())
                return false;
        for (Map.Entry<String, Integer> consume : consumes.entrySet())
            if (available.getOrDefault(consume.getKey(), 0) < consume.getValue())
                return false;
        return true;
    }

    @Override
    public String toString() {
        StringBuilder result = new StringBuilder(getName());
        result.append(", DURATION:").append(duration);
        for (Map.Entry<String, Integer> consume : consumes.entrySet())
            result.append(", CONSUME:").append(consume.getKey()).append("(").append(consume.getValue()).append(")");
        for (Map.Entry<String, Integer> use : uses.entrySet())
            result.append(", USE:").append(use.getKey()).append("(").append(use.getValue()).append(")");
        return result.toString();
    }
}
