package br.com.ianpos.gertec.infrastructure.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.http.client.reactive.ReactorClientHttpConnector;
import org.springframework.web.reactive.function.client.ExchangeStrategies;
import org.springframework.web.reactive.function.client.WebClient;

/**
 * Configuracao Spring — registra o bean WebClient e habilita os @ConfigurationProperties.
 * Cria variantes do WebClient para os profiles "sankhya" (com alerta de HTTPS) e "!sankhya".
 */
@Configuration
@EnableConfigurationProperties({SankhyaProperties.class, GertecProperties.class, ProductCacheProperties.class})
public class WebClientConfig {

    private static final Logger log = LoggerFactory.getLogger(WebClientConfig.class);

    private static final int MAX_BUFFER_SIZE = 16 * 1024 * 1024;

    @Bean
    @Profile("!sankhya")
    public WebClient sankhyaWebClient(SankhyaProperties props) {
        return WebClient.builder()
                .baseUrl(props.baseUrl())
                .exchangeStrategies(largeBufferStrategy())
                .build();
    }

    @Bean
    @Profile("sankhya")
    public WebClient sankhyaWebClientProd(SankhyaProperties props) {
        String baseUrl = props.baseUrl();

        if (!baseUrl.startsWith("https://")) {
            log.warn("sankhya.base-url não usa HTTPS ({}). "
                    + "Credenciais trafegarão em texto plano!", baseUrl);
        }

        return WebClient.builder()
                .baseUrl(baseUrl)
                .exchangeStrategies(largeBufferStrategy())
                .build();
    }

    private ExchangeStrategies largeBufferStrategy() {
        return ExchangeStrategies.builder()
                .codecs(c -> c.defaultCodecs().maxInMemorySize(MAX_BUFFER_SIZE))
                .build();
    }
}
