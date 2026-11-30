package aima.core.environment.pour;

import java.util.Objects;

/**
 * An action of the {@link PourProblem}: fill or dump a jug, or pour a jug into
 * another.
 *
 * @author Donato Meoli
 */
public class PourAction {
	public enum Kind {
		FILL, DUMP, POUR
	}

	private final Kind kind;
	private final int from;
	private final int to;

	/** A fill or dump action on a jug. */
	public PourAction(Kind kind, int jug) {
		this(kind, jug, jug);
	}

	/** For FILL and DUMP the two jugs are the same. */
	public PourAction(Kind kind, int from, int to) {
		this.kind = kind;
		this.from = from;
		this.to = to;
	}

	public Kind getKind() {
		return kind;
	}

	public int getFrom() {
		return from;
	}

	public int getTo() {
		return to;
	}

	@Override
	public boolean equals(Object obj) {
		if (!(obj instanceof PourAction))
			return false;
		PourAction other = (PourAction) obj;
		return kind == other.kind && from == other.from && to == other.to;
	}

	@Override
	public int hashCode() {
		return Objects.hash(kind, from, to);
	}

	@Override
	public String toString() {
		return kind == Kind.POUR ? "(" + kind + ", " + from + ", " + to + ")" : "(" + kind + ", " + from + ")";
	}
}
