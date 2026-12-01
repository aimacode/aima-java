package aima.test.core.unit.exercises;

import aima.core.logic.planning.ActionSchema;
import aima.core.logic.planning.State;
import aima.core.logic.planning.hierarchicalsearch.AngelicHighLevelAction;
import aima.core.logic.planning.hierarchicalsearch.AngelicSearchAlgorithm;
import org.junit.Assert;
import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Set;

/**
 * Tests for the exercises of chapter 11 (Planning and Acting in the Real World).
 */
public class Exercises11Test {

	// 11-Planning-And-Acting-In-The-Real-World/ex_5
	@Test
	public void testCh11Ex05() {
		ActionSchema taxi = new ActionSchema("Taxi", null, "At(Home)", "At(SFO)^~At(Home)^~Have(Cash)");
		ActionSchema drive = new ActionSchema("Drive", null, "At(Home)^Have(Car)", "At(SFOLongTermParking)^~At(Home)");
		ActionSchema shuttle = new ActionSchema("Shuttle", null, "At(SFOLongTermParking)",
				"At(SFO)^~At(SFOLongTermParking)");
		AngelicHighLevelAction go = new AngelicHighLevelAction("Go", null, "At(Home)", "$+At(SFO)^$-At(Home)",
				"At(Home)", "$+At(SFO)^~At(Home)", new ArrayList<>(Arrays.asList(Arrays.asList(drive, shuttle),
						Collections.singletonList(taxi))));
		AngelicHighLevelAction h = new AngelicHighLevelAction("h", null, "", "$+A^$$B", "", "A^~B", null);
		AngelicSearchAlgorithm search = new AngelicSearchAlgorithm();
		List<State> starts = Arrays.asList(new State("At(Home)^Have(Cash)^Have(Car)"), new State("At(Home)"),
				new State("B"), new State("A^B"));
		List<List<ActionSchema>> plans = Arrays.asList(Collections.singletonList(go), Collections.singletonList(h),
				Arrays.asList(h, go), Arrays.asList(go, h), Arrays.asList(taxi, h));
		int nonEmpty = 0;
		for (State s : starts)
			for (List<ActionSchema> plan : plans) {
				Set<State> optimistic = search.reachOptimistic(s, plan);
				Set<State> pessimistic = search.reachPessimistic(s, plan);
				Assert.assertTrue(optimistic.containsAll(pessimistic));
				if (!pessimistic.isEmpty())
					nonEmpty++;
			}
		Assert.assertTrue(nonEmpty > 0);
	}
}
