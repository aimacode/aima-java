package aima.test.core.unit.agent.impl;

import aima.core.agent.AgentProgram;
import aima.core.agent.impl.SimpleAgent;

/**
 * @author Ciaran O'Reilly
 * @author Ruediger Lunde
 * @author Ravi Mohan
 * 
 */
public class MockAgent<P, A> extends SimpleAgent<P, A> {
	public MockAgent() { }

	public MockAgent(AgentProgram<P, A> agent) {
		super(agent);
	}
}