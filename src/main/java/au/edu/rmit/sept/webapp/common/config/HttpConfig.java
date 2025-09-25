
/**
 * Spring configuration class for HTTP-related beans.
 * Provides a RestTemplate bean for making HTTP requests.
 */
package au.edu.rmit.sept.webapp.common.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestTemplate;

@Configuration
public class HttpConfig {
    /**
     * Creates and provides a RestTemplate bean for HTTP requests.
     * @return a new RestTemplate instance
     */
    @Bean
    public RestTemplate restTemplate() {
        return new RestTemplate();
    }
}
