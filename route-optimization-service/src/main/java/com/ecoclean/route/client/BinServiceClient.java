package com.ecoclean.route.client;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.client.loadbalancer.LoadBalanced;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

/**
 * Client for retrieving bin coordinates and metadata from
 * bin-monitoring-service via Eureka.
 */
@Service
public class BinServiceClient {

    private static final Logger log = LoggerFactory.getLogger(BinServiceClient.class);
    private static final String BIN_SERVICE_URL = "http://BIN-MONITORING-SERVICE/bins";

    private final RestTemplate restTemplate;

    public BinServiceClient(RestTemplate restTemplate) {
        this.restTemplate = restTemplate;
    }

    public BinSummary getBinDetails(Long binId) {
        try {
            BinSummary summary = restTemplate.getForObject(BIN_SERVICE_URL + "/" + binId, BinSummary.class);
            if (summary != null) {
                return summary;
            }
        } catch (Exception e) {
            log.warn("Could not fetch bin {} from bin-monitoring-service: {}", binId, e.getMessage());
        }
        BinSummary fallback = new BinSummary();
        fallback.setBinId(binId);
        fallback.setLocation("Municipal Bin #" + binId);
        return fallback;
    }

    public static class BinSummary {
        private Long binId;
        private String location;
        private Double fillLevel;
        private Double latitude;
        private Double longitude;

        public Long getBinId() {
            return binId;
        }

        public void setBinId(Long binId) {
            this.binId = binId;
        }

        public String getLocation() {
            return location;
        }

        public void setLocation(String location) {
            this.location = location;
        }

        public Double getFillLevel() {
            return fillLevel;
        }

        public void setFillLevel(Double fillLevel) {
            this.fillLevel = fillLevel;
        }

        public Double getLatitude() {
            return latitude;
        }

        public void setLatitude(Double latitude) {
            this.latitude = latitude;
        }

        public Double getLongitude() {
            return longitude;
        }

        public void setLongitude(Double longitude) {
            this.longitude = longitude;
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

    public static org.springframework.http.client.ClientHttpRequestInterceptor internalServiceInterceptor(
            String serviceSecret) {
        return (request, body, execution) -> {
            request.getHeaders().set("X-Internal-Service-Secret", serviceSecret);
            return execution.execute(request, body);
        };
    }
}
