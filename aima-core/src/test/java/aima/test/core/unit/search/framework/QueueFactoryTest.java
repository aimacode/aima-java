package aima.test.core.unit.search.framework;

import aima.core.search.framework.QueueFactory;
import org.junit.Assert;
import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Queue;

/**
 * Tests the queues of section 3.3.1: FIFO, LIFO and priority queue.
 *
 * @author Donato Meoli
 */
public class QueueFactoryTest {

	private static List<Integer> drain(Queue<Integer> queue) {
		List<Integer> result = new ArrayList<>();
		while (!queue.isEmpty())
			result.add(queue.remove());
		return result;
	}

	@Test
	public void testFifoQueue() {
		Queue<Integer> queue = QueueFactory.createFifoQueue();
		queue.addAll(Arrays.asList(3, 1, 2, 1));
		Assert.assertEquals(Integer.valueOf(3), queue.peek());
		Assert.assertEquals(Arrays.asList(3, 1, 2, 1), drain(queue));
	}

	@Test
	public void testLifoQueue() {
		Queue<Integer> queue = QueueFactory.createLifoQueue();
		queue.addAll(Arrays.asList(3, 1, 2));
		Assert.assertEquals(Integer.valueOf(2), queue.peek());
		Assert.assertEquals(Arrays.asList(2, 1, 3), drain(queue));
	}

	@Test
	public void testPriorityQueue() {
		Queue<Integer> queue = QueueFactory.createPriorityQueue(Comparator.naturalOrder());
		queue.addAll(Arrays.asList(5, 1, 4, 2, 3));
		Assert.assertEquals(Arrays.asList(1, 2, 3, 4, 5), drain(queue));
		// the element with the highest priority comes first, as given by the
		// comparator
		queue = QueueFactory.createPriorityQueue(Comparator.reverseOrder());
		queue.addAll(Arrays.asList(5, 1, 4, 2, 3));
		Assert.assertEquals(Arrays.asList(5, 4, 3, 2, 1), drain(queue));
	}

	@Test
	public void testFifoQueueNoDuplicates() {
		Queue<Integer> queue = QueueFactory.createFifoQueueNoDuplicates();
		Assert.assertTrue(queue.add(3));
		Assert.assertTrue(queue.offer(1));
		Assert.assertFalse(queue.add(3));
		Assert.assertTrue(queue.contains(1));
		Assert.assertEquals(Integer.valueOf(3), queue.remove());
		// once removed, an element can be added again
		Assert.assertTrue(queue.add(3));
		Assert.assertEquals(Arrays.asList(1, 3), drain(queue));
		Assert.assertFalse(queue.contains(3));
	}

	// edge cases

	@Test
	public void testEmptyQueues() {
		Assert.assertNull(QueueFactory.<Integer>createFifoQueue().peek());
		Assert.assertNull(QueueFactory.<Integer>createLifoQueue().poll());
		Assert.assertTrue(drain(QueueFactory.createPriorityQueue(Comparator.<Integer>naturalOrder())).isEmpty());
	}

	@Test
	public void testPriorityQueueWithEqualKeys() {
		Queue<Integer> queue = QueueFactory.createPriorityQueue(Comparator.comparingInt(i -> i / 10));
		queue.addAll(Arrays.asList(11, 12, 3));
		Assert.assertEquals(Integer.valueOf(3), queue.remove());
		// the two keys of 1 come out in some order, both of them
		Assert.assertEquals(2, drain(queue).size());
	}
	@Test
	public void testASingleElementLeavesTheQueuesEmpty() {
		List<Queue<String>> queues = Arrays.asList(QueueFactory.createFifoQueue(), QueueFactory.createLifoQueue(),
				QueueFactory.createFifoQueueNoDuplicates(),
				QueueFactory.createPriorityQueue(Comparator.<String>naturalOrder()));
		for (Queue<String> queue : queues) {
			queue.add("only");
			Assert.assertEquals(1, queue.size());
			Assert.assertEquals("only", queue.peek());
			Assert.assertEquals("only", queue.remove());
			Assert.assertTrue(queue.isEmpty());
		}
	}
}
