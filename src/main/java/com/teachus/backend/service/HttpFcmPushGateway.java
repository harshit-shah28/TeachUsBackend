package com.teachus.backend.service;

import com.teachus.backend.config.FcmProperties;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.LinkedHashMap;
import java.util.Map;

@Slf4j
@Component
@RequiredArgsConstructor
public class HttpFcmPushGateway implements FcmPushGateway {

    private final FcmProperties fcmProperties;
    private final RestClient restClient = RestClient.create();

    @Override
    public boolean sendPush(String fcmToken, String title, String body, Map<String, String> data) {
        if (!fcmProperties.isEnabled()
                || fcmProperties.getEndpoint() == null || fcmProperties.getEndpoint().isBlank()
                || fcmProperties.getServerKey() == null || fcmProperties.getServerKey().isBlank()) {
            log.debug("FCM dispatch skipped because FCM is disabled or unconfigured.");
            return false;
        }
        try {
            Map<String, Object> payload = new LinkedHashMap<>();
            payload.put("to", fcmToken);
            payload.put("notification", Map.of("title", title, "body", body));
            if (data != null && !data.isEmpty()) {
                payload.put("data", data);
            }
            restClient.post()
                    .uri(fcmProperties.getEndpoint())
                    .contentType(MediaType.APPLICATION_JSON)
                    .header("Authorization", "key=" + fcmProperties.getServerKey())
                    .body(payload)
                    .retrieve()
                    .toBodilessEntity();
            return true;
        } catch (Exception ex) {
            log.warn("FCM push delivery failed for token suffix {}: {}",
                    fcmToken.length() > 6 ? fcmToken.substring(fcmToken.length() - 6) : "***",
                    ex.getMessage());
            return false;
        }
    }
}
