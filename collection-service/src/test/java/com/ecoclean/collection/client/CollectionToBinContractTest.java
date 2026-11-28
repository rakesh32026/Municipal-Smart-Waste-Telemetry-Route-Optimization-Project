package com.ecoclean.collection.client;

import com.ecoclean.collection.dto.BinResponse;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestTemplate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.client.ExpectedCount.once;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.*;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class CollectionToBinContractTest {

    @Test
    void getBinDetails_And_EmptyBin_MatchBinServiceContract() {
        String secret = "EcoCleanServiceSecret2026InternalTrustKey";
        RestTemplate restTemplate = new RestTemplate();
        restTemplate.getInterceptors().add(RestTemplateConfig.internalServiceInterceptor(secret));

        MockRestServiceServer server = MockRestServiceServer.bindTo(restTemplate).build();
        server.expect(once(), requestTo("http://BIN-MONITORING-SERVICE/bins/2"))
                .andExpect(method(HttpMethod.GET))
                .andExpect(header("X-Internal-Service-Secret", secret))
                .andRespond(withSuccess(
                        "{\"binId\":2,\"location\":\"Downtown Metro Terminal\",\"fillLevel\":85.5,\"status\":\"FULL\",\"latitude\":40.758896,\"longitude\":-73.98513}",
                        MediaType.APPLICATION_JSON));

        server.expect(once(), requestTo("http://BIN-MONITORING-SERVICE/bins/2/empty"))
                .andExpect(method(HttpMethod.PUT))
                .andExpect(header("X-Internal-Service-Secret", secret))
                .andRespond(withSuccess(
                        "{\"binId\":2,\"fillLevel\":0.0,\"status\":\"NORMAL\"}",
                        MediaType.APPLICATION_JSON));

        BinServiceClient client = new BinServiceClient(restTemplate);
        BinResponse response = client.getBinDetails(2L);

        assertThat(response).isNotNull();
        assertThat(response.getBinId()).isEqualTo(2L);
        assertThat(response.getLocation()).isEqualTo("Downtown Metro Terminal");
        assertThat(response.getFillLevel()).isEqualTo(85.5);

        client.emptyBin(2L);
        server.verify();
    }
}
