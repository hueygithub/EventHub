package au.edu.rmit.sept.webapp;

import io.github.cdimascio.dotenv.Dotenv;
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
    Dotenv dotenv = Dotenv.configure().load();
    dotenv.entries().forEach(entry -> System.setProperty(entry.getKey(), entry.getValue()));
    SpringApplication.run(Application.class, args);
  }
}