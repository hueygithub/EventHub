package au.edu.rmit.sept.webapp.common.services;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.web.client.RestTemplateBuilder;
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
    private final boolean enabled;
    private final boolean failClosed;

    public record Result(boolean flagged, double score, String model, String rawText, String reason) {}

    public ModerationService(
            RestTemplateBuilder builder,
            @Value("${moderation.url:http://localhost:8011/moderate/decision}") String endpointUrl,
            @Value("${moderation.enabled:true}") boolean enabled,
            @Value("${moderation.timeout-ms:2500}") long timeoutMs,
            @Value("${moderation.fail-closed:false}") boolean failClosed
    ) {
        this.endpointUrl = endpointUrl;
        this.enabled = enabled;
        this.failClosed = failClosed;
        this.http = builder
                .setConnectTimeout(Duration.ofMillis(timeoutMs))
                .setReadTimeout(Duration.ofMillis(timeoutMs))
                .build();
    }

    public Result check(String text) {
        if (!enabled) return new Result(false, 0.0, "disabled", text, "disabled");
        try {
            Map<String, Object> payload = new HashMap<>();
            payload.put("text", text);

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            HttpEntity<Map<String, Object>> req = new HttpEntity<>(payload, headers);

            ResponseEntity<Map> resp = http.exchange(endpointUrl, HttpMethod.POST, req, Map.class);

            if (!resp.getStatusCode().is2xxSuccessful() || resp.getBody() == null) {
                // Fail-closed? Block if configured
                if (failClosed) return new Result(true, 0.0, "error", text, "non-2xx/no-body");
                return new Result(false, 0.0, "error", text, "non-2xx/no-body");
            }

            Map body = resp.getBody();
            boolean flagged = body.get("flagged") instanceof Boolean b && b;
            double score = body.get("score") instanceof Number n ? n.doubleValue() : 0.0;
            String model = body.get("model") instanceof String s ? s : "unknown";

            return new Result(flagged, score, model, text, "ok");

        } catch (RestClientException e) {
            // Fail-closed? Block if configured
            if (failClosed) return new Result(true, 0.0, "error", text, "exception:" + e.getClass().getSimpleName());
            return new Result(false, 0.0, "error", text, "exception:" + e.getClass().getSimpleName());
        }
    }
}