package aima.core.agent.impl;

import aima.core.agent.EnvironmentState;

/**
 * @author Ciaran O'Reilly
 * @author Ravi Mohan
 */
public class DynamicEnvironmentState extends ObjectWithDynamicAttributes
		implements EnvironmentState {
	public DynamicEnvironmentState() { }

	@Override
	public String describeType() {
		return EnvironmentState.class.getSimpleName();
	}
}