package ee.ria.govsso.enduserselfservice.govssosession;

import ee.ria.govsso.enduserselfservice.BaseTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.equalTo;
import static com.github.tomakehurst.wiremock.client.WireMock.get;
import static java.util.Map.entry;
import static org.assertj.core.api.Assertions.assertThat;

public class GovssoSessionServiceIntegrationTest extends BaseTest {

    public static final String SUBJECT = "EE30011220125";

    @Autowired
    private GovssoSessionConfigurationProperties properties;

    @Autowired
    private GovssoSessionService service;

    @Test
    void getSubjectSessions_thenResponseDerivedFromGovssoSessionResponse() {
        String validAuthorizationValue = "Bearer " + properties.apiKey();
        String responseFile = "mock_responses/govsso-session/getSubjectSessions/%s/simple.json".formatted(SUBJECT);
        SESSION_MOCK_SERVER.stubFor(
                get("/admin/sessions/" + SUBJECT)
                        .withHeader(HttpHeaders.AUTHORIZATION, equalTo(validAuthorizationValue))
                        .willReturn(aResponse()
                                .withStatus(200)
                                .withHeader("Content-Type", "application/json; charset=UTF-8")
                                .withBodyFile(responseFile)));
        List<GovssoSession> expected = List.of(
                GovssoSession.builder()
                        .sessionId("ef82951a-6133-4ee1-87ea-f17cd4b468d1")
                        .authenticatedAt(OffsetDateTime.parse("2026-12-09T12:00:00+02:00"))
                        .ipInfos(List.of(
                                GovssoSession.IpInfo.builder()
                                        .ipAddress("1.1.1.1")
                                        .country("EE")
                                        .build()
                        ))
                        .userAgent("The User-Agent")
                        .os("Ubuntu")
                        .browser("Firefox")
                        .services(List.of(
                                GovssoSession.Service.builder()
                                        .clientNames(Map.ofEntries(
                                                entry("et", "service (et)"),
                                                entry("en", "service (en)")
                                        ))
                                        .authenticatedAt(OffsetDateTime.parse("2026-12-09T13:00:00+02:00"))
                                        .expiresAt(OffsetDateTime.parse("2026-12-09T15:00:00+02:00"))
                                        .lastUpdatedAt(OffsetDateTime.parse("2026-12-09T14:00:00+02:00"))
                                        .build()
                        ))
                        .build()
        );

        List<GovssoSession> result = service.getSubjectSessions(SUBJECT);

        assertThat(result)
                .isEqualTo(expected);
    }



}
