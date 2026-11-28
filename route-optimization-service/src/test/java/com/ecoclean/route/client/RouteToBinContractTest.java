package com.ecoclean.route.client;

import com.ecoclean.route.client.BinServiceClient.BinSummary;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestTemplate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.client.ExpectedCount.once;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.*;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class RouteToBinContractTest {

    @Test
    void getBinDetails_MatchesBinMonitoringContract() {
        String secret = "EcoCleanServiceSecret2026InternalTrustKey";
        RestTemplate restTemplate = new RestTemplate();
        restTemplate.getInterceptors().add(RestTemplateConfig.internalServiceInterceptor(secret));

        MockRestServiceServer server = MockRestServiceServer.bindTo(restTemplate).build();
        server.expect(once(), requestTo("http://BIN-MONITORING-SERVICE/bins/4"))
                .andExpect(method(HttpMethod.GET))
                .andExpect(header("X-Internal-Service-Secret", secret))
                .andRespond(withSuccess(
                        "{\"binId\":4,\"location\":\"Harbor Bay Promenade\",\"fillLevel\":91.0,\"latitude\":40.706086,\"longitude\":-74.008851}",
                        MediaType.APPLICATION_JSON));

        BinServiceClient client = new BinServiceClient(restTemplate);
        BinSummary summary = client.getBinDetails(4L);

        assertThat(summary).isNotNull();
        assertThat(summary.getBinId()).isEqualTo(4L);
        assertThat(summary.getLocation()).isEqualTo("Harbor Bay Promenade");
        assertThat(summary.getLatitude()).isEqualTo(40.706086);
        assertThat(summary.getLongitude()).isEqualTo(-74.008851);
        assertThat(summary.getFillLevel()).isEqualTo(91.0);
        server.verify();
    }
}
