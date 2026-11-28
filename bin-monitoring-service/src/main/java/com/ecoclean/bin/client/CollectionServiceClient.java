package com.ecoclean.bin.client;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.client.loadbalancer.LoadBalanced;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.Map;

/**
 * Client for dispatching automated pickup requests to collection-service via Eureka.
 */
@Service
public class CollectionServiceClient {

    private static final Logger log = LoggerFactory.getLogger(CollectionServiceClient.class);
    private static final String COLLECTION_SCHEDULE_URL = "http://COLLECTION-SERVICE/collections/schedule";

    private final RestTemplate restTemplate;

    public CollectionServiceClient(RestTemplate restTemplate) {
        this.restTemplate = restTemplate;
    }

    public void requestAutomatedPickup(Long binId, Double fillLevel) {
        try {
            Map<String, Object> payload = Map.of(
                    "binId", binId,
                    "notes", String.format("Automated threshold alert (%.1f%% fill)", fillLevel)
            );
            restTemplate.postForObject(COLLECTION_SCHEDULE_URL, payload, Object.class);
        } catch (Exception e) {
            log.warn("Could not notify collection-service for bin {}: {}", binId, e.getMessage());
        }
    }
}

@Configuration
class RestTemplateConfig {

    @Bean
    @LoadBalanced
    public RestTemplate restTemplate(
            @Value("${internal.service.secret:EcoCleanServiceSecret2026InternalTrustKey}") String serviceSecret) {
        RestTemplate rt = new RestTemplate();
        rt.getInterceptors().add(internalServiceInterceptor(serviceSecret));
        return rt;
    }

    public static org.springframework.http.client.ClientHttpRequestInterceptor internalServiceInterceptor(String serviceSecret) {
        return (request, body, execution) -> {
            request.getHeaders().set("X-Internal-Service-Secret", serviceSecret);
            return execution.execute(request, body);
        };
    }
}
