package aima.core.logic.planning.hierarchicalsearch;

import aima.core.logic.fol.kb.data.Literal;
import aima.core.logic.fol.parsing.ast.Term;
import aima.core.logic.planning.ActionSchema;
import aima.core.logic.planning.Utils;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Artificial Intelligence A Modern Approach (3rd Edition): section 11.2.2,
 * page 410 (4th Edition: section 11.4.2).<br>
 * <br>
 * A high-level action with angelic semantics: instead of a single precondition
 * and effect it has an optimistic description, whose reachable set
 * REACH<sup>+</sup> contains every state the HLA can reach, and a pessimistic
 * description, whose reachable set REACH<sup>-</sup> contains only states the
 * HLA can surely reach. Besides adding (A) and deleting (~A) a fluent, the
 * effect of a description can possibly add ($+A), possibly delete ($-A), and
 * possibly add or delete ($$A) it, the agent choosing which.<br>
 * <br>
 * For example, the description with effect $+A^$$B reaches from a state s the
 * six states obtained from s by the effects A^B, A^~B, A, B, ~B and nothing.
 *
 * @author Donato Meoli
 */
public class AngelicHighLevelAction extends HighLevelAction {

    /**
     * The kinds of the effect of an angelic description on a fluent.
     */
    public enum EffectKind {
        ADD, DELETE, POSSIBLY_ADD, POSSIBLY_DELETE, POSSIBLY_ADD_OR_DELETE
    }

    private static class Effect {
        final Literal fluent;
        final EffectKind kind;

        Effect(Literal fluent, EffectKind kind) {
            this.fluent = fluent;
            this.kind = kind;
        }
    }

    private final List<Literal> optimisticPrecondition;
    private final List<Effect> optimisticEffect;
    private final List<Literal> pessimisticPrecondition;
    private final List<Effect> pessimisticEffect;

    /**
     * Constructor.
     *
     * @param name                    the name of the HLA.
     * @param variables               the variables, or the constants, of the HLA.
     * @param optimisticPrecondition  the precondition of the optimistic
     *                                description, which is also the
     *                                precondition of the HLA.
     * @param optimisticEffect        the effect of the optimistic description,
     *                                e.g. "$+At(SFO)^$-At(Home)".
     * @param pessimisticPrecondition the precondition of the pessimistic
     *                                description.
     * @param pessimisticEffect       the effect of the pessimistic description,
     *                                e.g. "$+At(SFO)^~At(Home)".
     * @param refinements             the refinements of the HLA.
     */
    public AngelicHighLevelAction(String name, List<Term> variables, String optimisticPrecondition,
                                  String optimisticEffect, String pessimisticPrecondition,
                                  String pessimisticEffect, List<List<ActionSchema>> refinements) {
        super(name, variables, optimisticPrecondition, "", refinements);
        this.optimisticPrecondition = Utils.parse(optimisticPrecondition);
        this.optimisticEffect = parseEffect(optimisticEffect);
        this.pessimisticPrecondition = Utils.parse(pessimisticPrecondition);
        this.pessimisticEffect = parseEffect(pessimisticEffect);
    }

    /**
     * @return the actions with a definite effect into which the optimistic
     * description expands, one for each combination of the possible effects
     * on the fluents.
     */
    public List<ActionSchema> getOptimisticActions() {
        return expand(optimisticPrecondition, optimisticEffect);
    }

    /**
     * @return the actions with a definite effect into which the pessimistic
     * description expands, one for each combination of the possible effects
     * on the fluents.
     */
    public List<ActionSchema> getPessimisticActions() {
        return expand(pessimisticPrecondition, pessimisticEffect);
    }

    // PRIVATE

    private List<ActionSchema> expand(List<Literal> precondition, List<Effect> effect) {
        // the effects of the combinations made so far
        List<List<Literal>> effects = new ArrayList<>();
        effects.add(new ArrayList<>());
        for (Effect e : effect) {
            Literal add = e.fluent;
            Literal delete = e.fluent.getComplementaryLiteral();
            List<List<Literal>> options = new ArrayList<>();
            switch (e.kind) {
                case ADD:
                    options.add(Collections.singletonList(add));
                    break;
                case DELETE:
                    options.add(Collections.singletonList(delete));
                    break;
                case POSSIBLY_ADD:
                    options.add(Collections.singletonList(add));
                    options.add(Collections.emptyList());
                    break;
                case POSSIBLY_DELETE:
                    options.add(Collections.singletonList(delete));
                    options.add(Collections.emptyList());
                    break;
                case POSSIBLY_ADD_OR_DELETE:
                    options.add(Collections.singletonList(add));
                    options.add(Collections.singletonList(delete));
                    options.add(Collections.emptyList());
                    break;
            }
            List<List<Literal>> combined = new ArrayList<>();
            for (List<Literal> option : options) {
                for (List<Literal> sofar : effects) {
                    List<Literal> next = new ArrayList<>(sofar);
                    next.addAll(option);
                    combined.add(next);
                }
            }
            effects = combined;
        }
        return effects.stream().map(eff -> new ActionSchema(getName(), getVariables(), precondition, eff))
                .collect(Collectors.toList());
    }

    // Parses the effect of a description, a conjunction of fluents each
    // preceded by nothing (add), ~ (delete), $+ (possibly add), $- (possibly
    // delete) or $$ (possibly add or delete).
    private static List<Effect> parseEffect(String effect) {
        List<Effect> result = new ArrayList<>();
        String s = effect.replaceAll("\\s+", "");
        if (s.isEmpty())
            return result;
        for (String token : s.split("\\^")) {
            EffectKind kind;
            String fluent = token;
            if (token.startsWith("$+")) {
                kind = EffectKind.POSSIBLY_ADD;
                fluent = token.substring(2);
            } else if (token.startsWith("$-")) {
                kind = EffectKind.POSSIBLY_DELETE;
                fluent = token.substring(2);
            } else if (token.startsWith("$$")) {
                kind = EffectKind.POSSIBLY_ADD_OR_DELETE;
                fluent = token.substring(2);
            } else if (token.startsWith("~")) {
                kind = EffectKind.DELETE;
                fluent = token.substring(1);
            } else {
                kind = EffectKind.ADD;
            }
            result.add(new Effect(Utils.parse(fluent).get(0), kind));
        }
        return result;
    }
}
