package au.edu.rmit.sept.webapp.event.support;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

/**
 * Exception thrown when an event is not found in the system.
 */
@ResponseStatus(HttpStatus.NOT_FOUND)
public class EventNotFoundException extends RuntimeException {
     /**
      * Constructs a new EventNotFoundException with the specified event ID.
      * @param id the event ID that was not found
      */
    public EventNotFoundException(int id) {
        super("Event not found: " + id);
    }
}
