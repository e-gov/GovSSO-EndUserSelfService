package ee.ria.govsso.enduserselfservice.govssosession;

import ee.ria.govsso.enduserselfservice.logging.ClientRequestLogger;
import io.netty.handler.ssl.SslContext;
import io.netty.handler.ssl.SslContextBuilder;
import lombok.SneakyThrows;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpHeaders;
import org.springframework.http.client.reactive.ReactorClientHttpConnector;
import org.springframework.http.codec.json.JacksonJsonDecoder;
import org.springframework.web.reactive.function.client.ExchangeFilterFunction;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;
import reactor.netty.http.client.HttpClient;
import tools.jackson.databind.json.JsonMapper;

import javax.net.ssl.TrustManagerFactory;
import java.io.InputStream;
import java.security.KeyStore;

import static ee.ria.govsso.enduserselfservice.logging.ClientRequestLogger.Service.SESSION;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static tools.jackson.databind.PropertyNamingStrategies.SNAKE_CASE;

@Configuration
public class GovssoSessionRestConfiguration {

    @Bean
    public ClientRequestLogger govssoSessionRequestLogger() {
        return new ClientRequestLogger(SESSION, GovssoSessionService.class);
    }

    @Bean
    public WebClient govssoSessionWebClient(KeyStore govssoSessionTrustStore,
                                            GovssoSessionConfigurationProperties properties,
                                            JsonMapper objectMapper,
                                            ClientRequestLogger requestLogger) {
        SslContext sslContext = initSslContext(govssoSessionTrustStore);

        HttpClient httpClient = HttpClient.create()
                .secure(sslProviderBuilder -> sslProviderBuilder.sslContext(sslContext));
        return WebClient.builder()
                .baseUrl(properties.baseUrl().toString())
                .defaultHeader(HttpHeaders.AUTHORIZATION, "Bearer " + properties.apiKey())
                .clientConnector(new ReactorClientHttpConnector(httpClient))
                .codecs(configurer -> {
                    configurer.defaultCodecs().jacksonJsonDecoder(
                            new JacksonJsonDecoder(customizeObjectMapper(objectMapper), APPLICATION_JSON));
                })
                .filter(responseFilter(requestLogger))
                .build();
    }

    private JsonMapper customizeObjectMapper(JsonMapper objectMapper) {
        return objectMapper.rebuild()
                .propertyNamingStrategy(SNAKE_CASE)
                .build();
    }

    @Bean
    @SneakyThrows
    public KeyStore govssoSessionTrustStore(GovssoSessionConfigurationProperties.Tls tlsProperties) {
        KeyStore trustStore = KeyStore.getInstance(tlsProperties.trustStoreType());
        char[] password = tlsProperties.trustStorePassword().toCharArray();
        try (InputStream trustStoreFile = tlsProperties.trustStore().getInputStream()) {
            trustStore.load(trustStoreFile, password);
        }
        return trustStore;
    }

    @SneakyThrows
    private SslContext initSslContext(KeyStore trustStore) {
        TrustManagerFactory trustManagerFactory = TrustManagerFactory.getInstance(TrustManagerFactory.getDefaultAlgorithm());
        trustManagerFactory.init(trustStore);
        return SslContextBuilder.forClient().trustManager(trustManagerFactory).build();
    }

    private ExchangeFilterFunction responseFilter(ClientRequestLogger requestLogger) {
        // TODO Catch connection errors.
        return ExchangeFilterFunction.ofResponseProcessor(clientResponse -> {
            if (clientResponse.statusCode().isError()) {
                return clientResponse.bodyToMono(String.class)
                        .defaultIfEmpty("")
                        .flatMap(responseBody -> {
                            try {
                                requestLogger.logResponse(clientResponse.statusCode().value(), responseBody);
                                return Mono.just(clientResponse);
                            } catch (Exception ex) {
                                return Mono.error(new IllegalStateException("Failed to log response", ex));
                            }
                        });
            } else {
                return Mono.just(clientResponse);
            }
        });
    }
}
