package au.edu.rmit.sept.webapp.common.services;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.util.UriComponentsBuilder;

import java.net.URI;

@Service
public class LocationValidationService {

    private static final Logger log = LoggerFactory.getLogger(LocationValidationService.class);

    private final RestTemplate restTemplate;

    @Value("${rapidapi.addressr.url:https://addressr.p.rapidapi.com/search}")
    private String baseUrl;

    @Value("${rapidapi.addressr.key:}")
    private String rapidApiKey;

    @Value("${rapidapi.addressr.queryParam:q}")
    private String queryParam;

    // When false (default), we fail-open: if key missing or API fails, accept non-blank input in dev.
    @Value("${rapidapi.addressr.strict:false}")
    private boolean strictMode;

    public LocationValidationService(RestTemplate restTemplate) {
        this.restTemplate = restTemplate;
    }

    /**
     * Returns true if Addressr (RapidAPI) returns at least one address for the query.
     * If strictMode=false, missing key or API failures will allow non-blank inputs to pass
     * so developers aren't blocked locally.
     */
    public boolean isValidLocation(String location) {
        if (location == null || location.isBlank()) return false;
        String q = location.trim();
        if (q.length() > 200) return false;

        // No key present
        if (rapidApiKey == null || rapidApiKey.isBlank()) {
            log.warn("Address validation disabled: rapidapi.addressr.key is not set. strictMode={}.", strictMode);
            return !strictMode; // fail-open when not strict
        }

        try {
            UriComponentsBuilder b = UriComponentsBuilder.fromUriString(baseUrl)
                    .queryParam(queryParam, q);
            // Add common alt param name used by some endpoints
            if (!"query".equalsIgnoreCase(queryParam)) {
                b.queryParam("query", q);
            }
            URI uri = b.build(true).toUri();

            HttpHeaders headers = new HttpHeaders();
            headers.add("x-rapidapi-host", "addressr.p.rapidapi.com");
            headers.add("x-rapidapi-key", rapidApiKey);

            HttpEntity<Void> entity = new HttpEntity<>(headers);
            // Use Object to support either Map (object) or List (array) responses
            ResponseEntity<Object> resp = restTemplate.exchange(uri, HttpMethod.GET, entity, Object.class);
            if (!resp.getStatusCode().is2xxSuccessful() || resp.getBody() == null) {
                log.warn("Addressr response not successful: status={}", resp.getStatusCode());
                return strictMode ? false : true;
            }

            Object body = resp.getBody();
            if (body instanceof java.util.Map<?, ?> mapBody) {
                Object results = mapBody.get("results");
                if (results instanceof java.util.List<?> list) {
                    return !list.isEmpty();
                }
                // Sometimes providers use different top-level keys
                if (results == null) {
                    // Heuristic: if map has any list-like value, use that
                    for (Object v : mapBody.values()) {
                        if (v instanceof java.util.List<?> l) return !l.isEmpty();
                    }
                }
                return false;
            }
            if (body instanceof java.util.List<?> listBody) {
                return !listBody.isEmpty();
            }

            // Unknown shape
            log.warn("Addressr returned unexpected payload type: {}", body.getClass());
            return strictMode ? false : true;
        } catch (Exception e) {
            log.warn("Address validation error calling Addressr: {}", e.toString());
            return strictMode ? false : true;
        }
    }
}
