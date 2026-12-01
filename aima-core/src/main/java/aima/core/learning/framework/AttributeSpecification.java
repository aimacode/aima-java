package aima.core.learning.framework;

/**
 * @author Ciaran O'Reilly
 * @author Ravi Mohan
 * 
 */
public interface AttributeSpecification {

	boolean isValid(String string);

	String getAttributeName();

	Attribute createAttribute(String rawValue);
}
