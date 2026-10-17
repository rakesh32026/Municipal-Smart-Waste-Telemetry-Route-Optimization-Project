package com.ecoclean.collection.client;

import com.ecoclean.collection.dto.BinResponse;
import org.springframework.cloud.client.loadbalancer.LoadBalanced;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

@Service
public class BinServiceClient {

    private final RestTemplate restTemplate;
    private static final String BIN_SERVICE_URL = "http://BIN-MONITORING-SERVICE/bins";

    public BinServiceClient(RestTemplate restTemplate) {
        this.restTemplate = restTemplate;
    }

    public BinResponse getBinDetails(Long binId) {
        try {
            return restTemplate.getForObject(BIN_SERVICE_URL + "/" + binId, BinResponse.class);
        } catch (Exception e) {
            // Fallback object if bin service is offline or starting up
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
            // Ignore offline fallback
        }
    }
}

@Configuration
class RestTemplateConfig {

    @Bean
    @LoadBalanced
    public RestTemplate restTemplate() {
        return new RestTemplate();
    }
}

