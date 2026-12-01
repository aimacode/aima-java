package aima.core.agent;

/**
 * @author Ruediger Lunde
 * @author Ciaran O'Reilly
 * 
 */
public interface Notifier {
	/**
	 * A simple notification message, to be forwarded to someone.
	 * 
	 * @param msg
	 *            the message to be forwarded.
	 */
	void notify(String msg);
}
