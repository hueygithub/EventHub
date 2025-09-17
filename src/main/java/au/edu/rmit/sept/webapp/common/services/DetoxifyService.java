// src/main/java/au/edu/rmit/sept/webapp/common/services/DetoxifyService.java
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

    public DetoxifyService(RestTemplate restTemplate) {
        this.restTemplate = restTemplate;
    }

    /** Return the full Hugging Face JSON as-is. */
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

    /** Keep old contract: return the first label >= threshold, or null if none. */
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
