package au.edu.rmit.sept.webapp.common.services;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.web.client.RestTemplateBuilder;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;

import java.time.Duration;
import java.util.HashMap;
import java.util.Map;

@Service
public class ModerationService {

    private final RestTemplate http;
    private final String endpointUrl;

    public record Result(boolean flagged, double score, String model, String rawText, String reason) {}

    public ModerationService(
            RestTemplateBuilder builder,
            @Value("${moderation.url:http://localhost:8011/moderate/decision}") String endpointUrl
    ) {
        this.endpointUrl = endpointUrl;
        this.http = builder
                .setConnectTimeout(Duration.ofMillis(2500))
                .setReadTimeout(Duration.ofMillis(2500))
                .build();
    }

    public Result check(String text) {
        try {
            Map<String, Object> payload = new HashMap<>();
            payload.put("text", text);

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            HttpEntity<Map<String, Object>> req = new HttpEntity<>(payload, headers);

            ResponseEntity<Map<String, Object>> resp = http.exchange(
                endpointUrl,
                HttpMethod.POST,
                req,
                new ParameterizedTypeReference<>() {}
            );

            if (resp.getStatusCode() == HttpStatus.NOT_FOUND) {
                return new Result(false, 0.0, "error", text, "Moderation endpoint not found (404)");
            }

            if (!resp.getStatusCode().is2xxSuccessful() || resp.getBody() == null) {
                return new Result(false, 0.0, "error", text, "Moderation service unavailable");
            }

            Map<String, Object> body = resp.getBody();
            if (body == null) {
                return new Result(false, 0.0, "error", text, "Empty response body");
            }

            boolean flagged = body.get("flagged") instanceof Boolean b && b;
            double score = body.get("score") instanceof Number n ? n.doubleValue() : 0.0;
            String model = body.get("model") instanceof String s ? s : "unknown";

            return new Result(flagged, score, model, text, "ok");

        } catch (RestClientException e) {
            return new Result(false, 0.0, "error", text, "Moderation service unavailable");
        }
    }
}