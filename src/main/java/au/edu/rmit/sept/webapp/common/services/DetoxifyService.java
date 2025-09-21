
/**
 * Service for interacting with the Hugging Face Detoxify API for toxicity detection.
 * Provides methods to get raw toxicity JSON and to extract a toxicity category label.
 */
package au.edu.rmit.sept.webapp.common.services;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.Collections;
import java.util.Map;

@Service
public class DetoxifyService {

    @Value("${huggingface.api.key}")
    private String huggingfaceApiKey;

    // make threshold configurable if you like: @Value("${tox.threshold:0.8}") private double threshold;
    private static final double THRESHOLD = 0.8;
    private static final String DETOXIFY_URL = "https://api-inference.huggingface.co/models/unitary/toxic-bert";

    private final RestTemplate restTemplate;
    private final ObjectMapper mapper = new ObjectMapper();


    /**
     * Constructs a DetoxifyService with the required RestTemplate.
     * @param restTemplate RestTemplate for HTTP requests
     */
    public DetoxifyService(RestTemplate restTemplate) {
        this.restTemplate = restTemplate;
    }


    /**
     * Returns the full Hugging Face JSON toxicity result for the given text.
     * @param text The input text to analyze
     * @return JSON node with toxicity scores, or null on error
     */
    public JsonNode getToxicJson(String text) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.setAccept(Collections.singletonList(MediaType.APPLICATION_JSON));
        headers.setBearerAuth(huggingfaceApiKey);

        HttpEntity<Map<String, Object>> entity = new HttpEntity<>(Map.of("inputs", text), headers);

        ResponseEntity<String> response = restTemplate.postForEntity(DETOXIFY_URL, entity, String.class);
        if (!response.getStatusCode().is2xxSuccessful() || response.getBody() == null) return null;

        try {
            return mapper.readTree(response.getBody());
        } catch (Exception e) {
            return null;
        }
    }


    /**
     * Returns the first toxicity label with a score above the threshold, or null if none.
     * @param text The input text to analyze
     * @return Toxicity label string, or null if not toxic
     */
    public String getToxicCategory(String text) {
        JsonNode root = getToxicJson(text);
        if (root == null || !root.isArray() || root.isEmpty()) return null;

        JsonNode results = root.get(0); // inner array
        if (results == null || !results.isArray()) return null;

        for (JsonNode n : results) {
            double score = n.path("score").asDouble(0.0);
            String label = n.path("label").asText(null);
            if (label != null && score >= THRESHOLD) {
                return label;
            }
        }
        return null;
    }
}
