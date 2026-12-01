package aima.test.core.unit.agent.impl.aprog;

import aima.core.agent.Action;
import aima.core.agent.Model;
import aima.core.agent.impl.DynamicAction;
import aima.core.agent.impl.DynamicPercept;
import aima.core.agent.impl.DynamicState;
import aima.core.agent.impl.aprog.ModelBasedReflexAgentProgram;
import aima.core.agent.impl.aprog.RandomAgentProgram;
import aima.core.agent.impl.aprog.SimpleReflexAgentProgram;
import aima.core.agent.impl.aprog.simplerule.ANDCondition;
import aima.core.agent.impl.aprog.simplerule.EQUALCondition;
import aima.core.agent.impl.aprog.simplerule.Rule;
import org.junit.Assert;
import org.junit.Test;

import java.util.*;

/**
 * Tests SIMPLE-REFLEX-AGENT (Figure 2.10), MODEL-BASED-REFLEX-AGENT (Figure
 * 2.12) and the random agent program of section 2.4, on the two-square vacuum
 * world.
 *
 * @author Donato Meoli
 */
public class AgentProgramsTest {

	private static final Action SUCK = new DynamicAction("Suck");
	private static final Action LEFT = new DynamicAction("Left");
	private static final Action RIGHT = new DynamicAction("Right");
	private static final Action NO_OP = new DynamicAction("NoOp");

	private static DynamicPercept percept(String location, String status) {
		return new DynamicPercept("location", location, "status", status);
	}

	/** The rules of REFLEX-VACUUM-AGENT, in the order they are tried. */
	private static Set<Rule<Action>> reflexRules() {
		Set<Rule<Action>> rules = new LinkedHashSet<>();
		rules.add(new Rule<>(new EQUALCondition("status", "Dirty"), SUCK));
		rules.add(new Rule<>(new EQUALCondition("location", "A"), RIGHT));
		rules.add(new Rule<>(new EQUALCondition("location", "B"), LEFT));
		return rules;
	}

	@Test
	public void testSimpleReflexAgentProgram() {
		SimpleReflexAgentProgram<DynamicPercept, Action> program = new SimpleReflexAgentProgram<>(reflexRules()) {
			@Override
			protected DynamicState interpretInput(DynamicPercept p) {
				DynamicState state = new DynamicState();
				state.setAttribute("location", p.getAttribute("location"));
				state.setAttribute("status", p.getAttribute("status"));
				return state;
			}
		};
		Assert.assertEquals(Optional.of(SUCK), program.apply(percept("A", "Dirty")));
		Assert.assertEquals(Optional.of(RIGHT), program.apply(percept("A", "Clean")));
		Assert.assertEquals(Optional.of(SUCK), program.apply(percept("B", "Dirty")));
		Assert.assertEquals(Optional.of(LEFT), program.apply(percept("B", "Clean")));
		// no memory: the answer depends on the current percept only
		Assert.assertEquals(Optional.of(LEFT), program.apply(percept("B", "Clean")));
		// a percept that matches no rule gives no action
		Assert.assertEquals(Optional.empty(), program.apply(percept("C", "Clean")));
	}

	@Test
	public void testModelBasedReflexAgentProgram() {
		ModelBasedReflexAgentProgram<DynamicPercept, Action> program = new ModelBasedReflexAgentProgram<>() {
			@Override
			protected void init() {
				setState(new DynamicState());
				setModel(new Model() {
				});
				Set<Rule<Action>> rules = new LinkedHashSet<>();
				rules.add(new Rule<>(new ANDCondition(new EQUALCondition("A", "Clean"),
						new EQUALCondition("B", "Clean")), NO_OP));
				rules.addAll(reflexRules());
				setRules(rules);
			}

			@Override
			protected DynamicState updateState(DynamicState state, Action action, DynamicPercept percept,
					Model model) {
				// the model: sucking cleans the square where the agent is
				Object location = percept.getAttribute("location");
				if (SUCK.equals(action) && location.equals(state.getAttribute("location")))
					state.setAttribute(location, "Clean");
				state.setAttribute("location", location);
				state.setAttribute("status", percept.getAttribute("status"));
				state.setAttribute(location, percept.getAttribute("status"));
				return state;
			}
		};
		Assert.assertEquals(Optional.of(SUCK), program.apply(percept("A", "Dirty")));
		Assert.assertEquals(Optional.of(RIGHT), program.apply(percept("A", "Clean")));
		// the state remembers that A is clean, so once B is clean too the agent
		// stops, where a simple reflex agent would go back to A
		Assert.assertEquals(Optional.of(NO_OP), program.apply(percept("B", "Clean")));
	}

	@Test
	public void testRandomAgentProgram() {
		List<Action> actions = Arrays.asList(SUCK, LEFT, RIGHT);
		RandomAgentProgram<DynamicPercept, Action> program = new RandomAgentProgram<>(actions, new Random(0));
		Map<Action, Integer> counts = new HashMap<>();
		for (int i = 0; i < 300; i++) {
			Optional<Action> action = program.apply(percept("A", "Dirty"));
			Assert.assertTrue(action.isPresent());
			Assert.assertTrue(actions.contains(action.get()));
			counts.merge(action.get(), 1, Integer::sum);
		}
		// every action is chosen, about a third of the times each
		for (Action a : actions)
			Assert.assertTrue(counts.getOrDefault(a, 0) > 60);
	}

	// edge cases

	@Test
	public void testSimpleReflexAgentProgramWithoutRules() {
		SimpleReflexAgentProgram<DynamicPercept, Action> program = new SimpleReflexAgentProgram<>(
				new LinkedHashSet<Rule<Action>>()) {
			@Override
			protected DynamicState interpretInput(DynamicPercept p) {
				return new DynamicState();
			}
		};
		Assert.assertEquals(Optional.empty(), program.apply(percept("A", "Dirty")));
	}

	@Test
	public void testModelBasedReflexAgentProgramWithoutAMatchingRule() {
		ModelBasedReflexAgentProgram<DynamicPercept, Action> program = new ModelBasedReflexAgentProgram<>() {
			@Override
			protected void init() {
				setState(new DynamicState());
				setModel(new Model() {
				});
				setRules(reflexRules());
			}

			@Override
			protected DynamicState updateState(DynamicState state, Action action, DynamicPercept percept,
					Model model) {
				state.setAttribute("location", percept.getAttribute("location"));
				state.setAttribute("status", percept.getAttribute("status"));
				return state;
			}
		};
		// a clean square C, unknown to the rules, matches none of them: no action
		Assert.assertEquals(Optional.empty(), program.apply(percept("C", "Clean")));
		// and the next percept is matched as usual
		Assert.assertEquals(Optional.of(SUCK), program.apply(percept("C", "Dirty")));
	}

	@Test
	public void testRandomAgentProgramWithASingleAction() {
		RandomAgentProgram<DynamicPercept, Action> program = new RandomAgentProgram<>(
				Collections.singletonList(NO_OP), new Random(1));
		for (int i = 0; i < 10; i++)
			Assert.assertEquals(Optional.of(NO_OP), program.apply(percept("A", "Clean")));
	}
	@Test(expected = IllegalArgumentException.class)
	public void testRandomAgentProgramWithoutActions() {
		new RandomAgentProgram<DynamicPercept, Action>(Collections.emptyList(), new Random(1));
	}

	@Test
	public void testAgentWithoutAProgramDoesNothing() {
		Assert.assertEquals(Optional.empty(), new aima.core.agent.impl.SimpleAgent<DynamicPercept, Action>()
				.act(percept("A", "Dirty")));
	}
}
