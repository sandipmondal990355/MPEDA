package com.mpeda.app.controller;

import com.mpeda.app.config.OpenApiConfig;
import com.mpeda.app.dto.TodayCountResponse;
import com.mpeda.app.exception.ErrorResponse;
import com.mpeda.app.exception.GlobalExceptionHandler;
import com.mpeda.app.service.HaulService;
import com.mpeda.app.service.LandingService;
import com.mpeda.app.service.TripEventService;
import com.mpeda.app.service.TripService;
import io.swagger.v3.oas.models.OpenAPI;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.server.ServletServerHttpRequest;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class TripControllerTodayCountTest {

    @Mock
    private TripService tripService;

    @Mock
    private HaulService haulService;

    @Mock
    private TripEventService tripEventService;

    @Mock
    private LandingService landingService;

    @Test
    void getTodayCountsEndpointReturns200WithDbLandingCount() throws Exception {
        TripController controller = new TripController(tripService, haulService, tripEventService, landingService);

        MockMvc mockMvc = MockMvcBuilders.standaloneSetup(controller)
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();

        when(landingService.getTodayCounts()).thenReturn(TodayCountResponse.builder()
                .date(LocalDate.of(2026, 12, 2))
                .todaysLandings(1L)
                .pendingWeighing(8L)
                .completed(16L)
                .pendingPurchase(5L)
                .build());

        mockMvc.perform(get("/api/v1/trips/today/count"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.date").value("2026-12-02"))
                .andExpect(jsonPath("$.todaysLandings").value(1))
                .andExpect(jsonPath("$.pendingWeighing").value(8))
                .andExpect(jsonPath("$.completed").value(16))
                .andExpect(jsonPath("$.pendingPurchase").value(5));
    }

    @Test
    void unmatchedResourceReturns404InsteadOf500() {
        GlobalExceptionHandler handler = new GlobalExceptionHandler();
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/vessel-trip/api/v1/trips/today/count");
        NoResourceFoundException ex = new NoResourceFoundException(
                HttpMethod.GET, "/vessel-trip/api/v1/trips/today/count", "vessel-trip/api/v1/trips/today/count");

        ResponseEntity<ErrorResponse> response = handler.endpointNotFound(ex, request);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().status()).isEqualTo(404);
        assertThat(response.getBody().path()).isEqualTo("/vessel-trip/api/v1/trips/today/count");
    }

    @Test
    void openApiConfigResolvesLocalAndNginxGatewayServersDynamically() {
        OpenApiConfig config = new OpenApiConfig();
        OpenAPI openApi = config.customOpenAPI();
        assertThat(openApi.getServers()).isNullOrEmpty();
        assertThat(openApi.getComponents().getSchemas())
                .containsKeys("TripStatus", "HaulStatus", "StakeholderType");

        var customizer = config.serverBaseUrlCustomizer();

        MockHttpServletRequest localReq = new MockHttpServletRequest("GET", "/v3/api-docs");
        localReq.addHeader(HttpHeaders.REFERER, "http://localhost:8083/swagger-ui/index.html");
        assertThat(customizer.customize("http://localhost:8083", new ServletServerHttpRequest(localReq)))
                .isEqualTo("/");

        MockHttpServletRequest nginxRefererReq = new MockHttpServletRequest("GET", "/v3/api-docs");
        nginxRefererReq.addHeader(HttpHeaders.REFERER, "http://16.4.128.229/vessel-trip/swagger-ui/index.html");
        assertThat(customizer.customize("http://16.4.128.229", new ServletServerHttpRequest(nginxRefererReq)))
                .isEqualTo("/vessel-trip");

        MockHttpServletRequest forwardedPrefixReq = new MockHttpServletRequest("GET", "/v3/api-docs");
        forwardedPrefixReq.addHeader("X-Forwarded-Prefix", "/vessel-trip/");
        assertThat(customizer.customize("http://16.4.128.229", new ServletServerHttpRequest(forwardedPrefixReq)))
                .isEqualTo("/vessel-trip");

        MockHttpServletRequest proxyHeaderReq = new MockHttpServletRequest("GET", "/v3/api-docs");
        proxyHeaderReq.addHeader("X-Real-IP", "10.0.0.1");
        assertThat(customizer.customize("http://localhost:8083", new ServletServerHttpRequest(proxyHeaderReq)))
                .isEqualTo("/vessel-trip");

        ReflectionTestUtils.setField(config, "configuredServerUrl", "/vessel-trip");
        assertThat(customizer.customize("http://localhost:8083", new ServletServerHttpRequest(localReq)))
                .isEqualTo("/vessel-trip");
    }
}
