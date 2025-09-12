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

    private static final String DETOXIFY_URL = "https://api-inference.huggingface.co/models/unitary/toxic-bert";

    private final RestTemplate restTemplate;
    private final ObjectMapper mapper = new ObjectMapper();

    public DetoxifyService(RestTemplate restTemplate) {
        this.restTemplate = restTemplate;
    }

    public JsonNode getToxicCategory(String text) {
    HttpHeaders headers = new HttpHeaders();
    headers.setContentType(MediaType.APPLICATION_JSON);
    headers.setAccept(Collections.singletonList(MediaType.APPLICATION_JSON));
    headers.setBearerAuth(huggingfaceApiKey);

    Map<String, Object> body = Map.of("inputs", text);
    HttpEntity<Map<String, Object>> entity = new HttpEntity<>(body, headers);

    ResponseEntity<String> response = restTemplate.postForEntity(DETOXIFY_URL, entity, String.class);

    if (!response.getStatusCode().is2xxSuccessful() || response.getBody() == null) {
        return null;
    }

    try {
        return mapper.readTree(response.getBody()); // full Hugging Face response
    } catch (Exception e) {
        return null;
    }
}

    // public String getToxicCategory(String text) {
    //     HttpHeaders headers = new HttpHeaders();
    //     headers.setContentType(MediaType.APPLICATION_JSON);
    //     headers.setAccept(Collections.singletonList(MediaType.APPLICATION_JSON));
    //     headers.setBearerAuth(huggingfaceApiKey);

    //     Map<String, Object> body = Map.of("inputs", text);
    //     HttpEntity<Map<String, Object>> entity = new HttpEntity<>(body, headers);

    //     ResponseEntity<String> response =
    //             restTemplate.postForEntity(DETOXIFY_URL, entity, String.class);

    //     if (!response.getStatusCode().is2xxSuccessful() || response.getBody() == null) {
    //         return null;
    //     }

    //     try {
    //         JsonNode root = mapper.readTree(response.getBody()); // [[ {"label": "...", "score": 0.83}, ... ]]
    //         if (!root.isArray() || root.isEmpty()) return null;

    //         JsonNode results = root.get(0); // inner array
    //         double threshold = 0.8;

    //         return results;
    //         // for (JsonNode n : results) {
    //         //     double score = n.path("score").asDouble(0.0);
    //         //     String label = n.path("label").asText(null);
    //         //     if (label != null && score >= threshold) {
    //         //         return label;
    //         //     }
    //         // }
    //     } catch (Exception e) {
    //         return null;
    //     }
    //     return null;
    // }
}
