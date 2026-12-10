
package exceptions;

// Custom exception for invalid complaint details
public class InvalidComplaintException extends Exception {

    public InvalidComplaintException(String message) {
        super(message);
    }
}
