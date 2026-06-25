package ecdc.payment.external;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpStatusCodeException;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.server.ResponseStatusException;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.springframework.http.HttpStatus.BAD_GATEWAY;

@Service
@RequiredArgsConstructor
@Slf4j
public class ExternalServiceUtil {

    private final RestTemplate restTemplate;
    private final ObjectMapper objectMapper;

    public Map<String, Object> makeRequestForMap(HttpMethod method,
                                                 String serviceName,
                                                 String url,
                                                 Object body,
                                                 boolean includeSignatureHeaders) {
        log.info("Calling {} -> {} {}", serviceName, method, url);

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.setAccept(List.of(MediaType.APPLICATION_JSON));

        HttpEntity<Object> entity = new HttpEntity<>(body, headers);

        try {
            ResponseEntity<String> response = restTemplate.exchange(url, method, entity, String.class);
            return parseResponse(response.getBody());
        } catch (HttpStatusCodeException ex) {
            log.error("{} request failed with status {}", serviceName, ex.getStatusCode(), ex);
            throw new ResponseStatusException(BAD_GATEWAY, serviceName + " request failed: " + ex.getStatusText());
        } catch (Exception ex) {
            log.error("{} request failed", serviceName, ex);
            throw new ResponseStatusException(BAD_GATEWAY, serviceName + " request failed: " + ex.getMessage());
        }
    }

    public void postJson(String serviceName, String url, Object body) {
        log.info("Posting JSON to {} -> {}", serviceName, url);

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.setAccept(List.of(MediaType.APPLICATION_JSON));

        HttpEntity<Object> entity = new HttpEntity<>(body, headers);

        try {
            restTemplate.postForEntity(url, entity, Void.class);
        } catch (HttpStatusCodeException ex) {
            log.error("{} callback failed with status {}", serviceName, ex.getStatusCode(), ex);
            throw new IllegalStateException(serviceName + " callback failed: " + ex.getStatusText(), ex);
        } catch (Exception ex) {
            log.error("{} callback failed", serviceName, ex);
            throw new IllegalStateException(serviceName + " callback failed: " + ex.getMessage(), ex);
        }
    }

    private Map<String, Object> parseResponse(String body) {
        try {
            if (body == null || body.isBlank()) {
                return new LinkedHashMap<>();
            }
            return objectMapper.readValue(body, new TypeReference<>() {
            });
        } catch (Exception e) {
            Map<String, Object> fallback = new LinkedHashMap<>();
            fallback.put("rawBody", body);
            return fallback;
        }
    }
}
