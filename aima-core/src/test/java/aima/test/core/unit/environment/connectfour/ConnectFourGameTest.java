package aima.test.core.unit.environment.connectfour;

import org.junit.Assert;
import org.junit.Test;

import aima.core.environment.connectfour.ConnectFourGame;

/**
 * @author Donato Meoli
 */
public class ConnectFourGameTest {

	private final ConnectFourGame game = new ConnectFourGame();

	@Test
	public void testPlayerNumbers() {
		Assert.assertEquals("red", game.getPlayer(game.getInitialState()));
		Assert.assertEquals("red", game.getPlayer(1));
		Assert.assertEquals("yellow", game.getPlayer(2));
		Assert.assertEquals(2, game.getPlayerNum("yellow"));
	}

	@Test(expected = IllegalArgumentException.class)
	public void testUnknownPlayerNumberIsRejected() {
		game.getPlayer(3);
	}

	@Test(expected = IllegalArgumentException.class)
	public void testUnknownPlayerIsRejected() {
		game.getPlayerNum("blue");
	}
}
