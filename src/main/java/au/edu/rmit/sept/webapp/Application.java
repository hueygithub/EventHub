package au.edu.rmit.sept.webapp;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

// Main application
/**
 * Main entry point for the EventHub Spring Boot application.
 */
@SpringBootApplication
public class Application {
  /**
   * Starts the Spring Boot application.
   * @param args command-line arguments
   */
  public static void main(String[] args) {
    SpringApplication.run(Application.class, args);
  }
}
