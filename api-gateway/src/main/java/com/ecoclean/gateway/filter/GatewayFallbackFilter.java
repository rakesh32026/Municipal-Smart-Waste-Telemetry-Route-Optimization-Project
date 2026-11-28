package com.ecoclean.gateway.filter;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.net.ConnectException;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Global gateway fallback filter that returns standardized 503 payloads when downstream
 * services are unavailable in Eureka or unreachable.
 */
@Component
public class GatewayFallbackFilter implements GlobalFilter, Ordered {

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Override
    public int getOrder() {
        // Run after AuthenticationFilter (401/403) and wrap ReactiveLoadBalancerClientFilter (10150)
        return 10100;
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        return chain.filter(exchange).onErrorResume(ex -> {
            if (isServiceUnavailable(ex)) {
                return writeFallbackResponse(exchange, exchange.getRequest().getURI().getPath());
            }
            return Mono.error(ex);
        });
    }

    private boolean isServiceUnavailable(Throwable ex) {
        if (ex instanceof ConnectException) {
            return true;
        }
        if (ex instanceof ResponseStatusException rse) {
            return rse.getStatusCode().value() == HttpStatus.SERVICE_UNAVAILABLE.value()
                    || rse.getStatusCode().value() == HttpStatus.GATEWAY_TIMEOUT.value();
        }
        return ex.getCause() != null && isServiceUnavailable(ex.getCause());
    }

    private Mono<Void> writeFallbackResponse(ServerWebExchange exchange, String path) {
        String message;
        if (path.startsWith("/bins")) {
            message = "Bin Monitoring Service is temporarily unavailable. Telemetry cache active.";
        } else if (path.startsWith("/collections")) {
            message = "Collection Service is temporarily unreachable. Dispatches queued.";
        } else if (path.startsWith("/routes")) {
            message = "Route Optimization Service is currently unavailable. Using default municipal transit grid.";
        } else {
            message = "Downstream service is temporarily unavailable. Please retry shortly.";
        }

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("timestamp", LocalDateTime.now().toString());
        body.put("status", HttpStatus.SERVICE_UNAVAILABLE.value());
        body.put("error", "Service Unavailable");
        body.put("message", message);
        body.put("path", path);

        ServerHttpResponse response = exchange.getResponse();
        response.setStatusCode(HttpStatus.SERVICE_UNAVAILABLE);
        response.getHeaders().setContentType(MediaType.APPLICATION_JSON);

        byte[] bytes;
        try {
            bytes = objectMapper.writeValueAsBytes(body);
        } catch (JsonProcessingException e) {
            bytes = "{\"status\":503,\"error\":\"Service Unavailable\"}".getBytes();
        }
        DataBuffer buffer = response.bufferFactory().wrap(bytes);
        return response.writeWith(Mono.just(buffer));
    }
}

