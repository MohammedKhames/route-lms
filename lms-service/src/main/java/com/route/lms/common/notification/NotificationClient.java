package com.route.lms.common.notification;

import jakarta.annotation.PreDestroy;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import tools.jackson.databind.ObjectMapper;

import java.math.BigDecimal;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Semaphore;

@Slf4j
@Component
public class NotificationClient {

    private static final String INTERNAL_KEY_HEADER = "X-Internal-Key";

    private final NotificationProperties properties;
    private final ObjectMapper objectMapper;
    private final String internalKey;
    private final URI endpoint;
    private final ExecutorService executor;
    private final Semaphore permits;
    private final HttpClient httpClient;

    public NotificationClient(NotificationProperties properties,
                              ObjectMapper objectMapper,
                              @Value("${app.internal-key}") String internalKey) {
        this.properties = properties;
        this.objectMapper = objectMapper;
        this.internalKey = internalKey;
        this.endpoint = URI.create(properties.baseUrl() + "/internal/notifications");
        this.executor = Executors.newVirtualThreadPerTaskExecutor();
        this.permits = new Semaphore(properties.maxConcurrent());
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(properties.timeout())
                .executor(executor)
                .build();
    }

    public void enrollmentConfirmed(Long userId, String courseTitle, String cohortName) {
        Map<String, Object> event = new LinkedHashMap<>();
        event.put("type", "ENROLLMENT_CONFIRMED");
        event.put("courseTitle", courseTitle);
        event.put("cohortName", cohortName);
        send(userId, event);
    }

    public void submissionGraded(Long userId, String assignmentTitle, BigDecimal finalScore) {
        Map<String, Object> event = new LinkedHashMap<>();
        event.put("type", "SUBMISSION_GRADED");
        event.put("assignmentTitle", assignmentTitle);
        event.put("finalScore", finalScore);
        send(userId, event);
    }

    public void certificateIssued(Long userId, String courseTitle, String verificationCode) {
        Map<String, Object> event = new LinkedHashMap<>();
        event.put("type", "CERTIFICATE_ISSUED");
        event.put("courseTitle", courseTitle);
        event.put("verificationCode", verificationCode);
        send(userId, event);
    }

    /** Fire-and-forget: returns immediately; the HTTP call runs on a virtual thread. */
    private void send(Long userId, Map<String, Object> event) {
        executor.submit(() -> deliver(userId, event));
    }

    private void deliver(Long userId, Map<String, Object> event) {
        Object type = event.get("type");
        try {
            permits.acquire();
            try {
                String body = objectMapper.writeValueAsString(Map.of("userId", userId, "event", event));

                HttpRequest request = HttpRequest.newBuilder(endpoint)
                        .timeout(properties.timeout())
                        .header("Content-Type", "application/json")
                        .header(INTERNAL_KEY_HEADER, internalKey)
                        .POST(HttpRequest.BodyPublishers.ofString(body))
                        .build();

                HttpResponse<Void> response = httpClient.send(request, HttpResponse.BodyHandlers.discarding());

                if (response.statusCode() / 100 == 2) {
                    log.info("Notification {} sent to user {}", type, userId);
                } else {
                    log.warn("Notification service answered {} for {} to user {}", response.statusCode(), type, userId);
                }
            } finally {
                permits.release();
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            log.warn("Sending {} to user {} was interrupted", type, userId);
        } catch (Exception e) {
            log.warn("Could not send {} to user {}: {}", type, userId, e.toString());
        }
    }

    @PreDestroy
    void shutdown() {
        executor.close();
    }
}