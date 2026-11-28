package com.ecoclean.bin.client;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestTemplate;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.client.ExpectedCount.once;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.*;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class BinToCollectionContractTest {

    @Test
    void requestAutomatedPickup_MatchesCollectionScheduleContract() {
        String secret = "EcoCleanServiceSecret2026InternalTrustKey";
        RestTemplate restTemplate = new RestTemplate();
        restTemplate.getInterceptors().add(RestTemplateConfig.internalServiceInterceptor(secret));

        MockRestServiceServer server = MockRestServiceServer.bindTo(restTemplate).build();
        server.expect(once(), requestTo("http://COLLECTION-SERVICE/collections/schedule"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header("X-Internal-Service-Secret", secret))
                .andExpect(jsonPath("$.binId").value(2))
                .andExpect(jsonPath("$.notes").value(containsString("88.5%")))
                .andRespond(withSuccess(
                        "{\"collectionId\":10,\"binId\":2,\"status\":\"REQUESTED\"}",
                        MediaType.APPLICATION_JSON));

        CollectionServiceClient client = new CollectionServiceClient(restTemplate);
        assertThatCode(() -> client.requestAutomatedPickup(2L, 88.5)).doesNotThrowAnyException();
        server.verify();
    }
}

