package com.ecoclean.collection.client;

import com.ecoclean.collection.dto.BinResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.client.loadbalancer.LoadBalanced;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

@Service
public class BinServiceClient {

    private static final Logger log = LoggerFactory.getLogger(BinServiceClient.class);
    private final RestTemplate restTemplate;
    private static final String BIN_SERVICE_URL = "http://BIN-MONITORING-SERVICE/bins";

    public BinServiceClient(RestTemplate restTemplate) {
        this.restTemplate = restTemplate;
    }

    public BinResponse getBinDetails(Long binId) {
        try {
            return restTemplate.getForObject(BIN_SERVICE_URL + "/" + binId, BinResponse.class);
        } catch (Exception e) {
            log.warn("Could not fetch bin {} details from bin-monitoring-service: {}", binId, e.getMessage());
            return BinResponse.builder()
                    .binId(binId)
                    .location("Unknown / Fallback Location")
                    .fillLevel(0.0)
                    .status("NORMAL")
                    .build();
        }
    }

    public void emptyBin(Long binId) {
        try {
            restTemplate.put(BIN_SERVICE_URL + "/" + binId + "/empty", null);
        } catch (Exception e) {
            log.warn("Could not reset bin {} fill level in bin-monitoring-service: {}", binId, e.getMessage());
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
