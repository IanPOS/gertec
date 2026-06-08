package br.com.ianpos.gertec.infrastructure.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.annotation.Profile;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

import java.util.Set;

/**
 * Valida na startup que as credenciais OAuth 2.0 do Sankhya nao sao placeholders.
 * Falha rapido com excecao se SANKHYA_CLIENT_ID, SANKHYA_CLIENT_SECRET ou SANKHYA_TOKEN
 * contiverem valores padroes, evitando erros de autenticacao confusos em runtime.
 */
@Component
@Profile("sankhya")
public class SankhyaCredentialValidator {

    private static final Logger log = LoggerFactory.getLogger(SankhyaCredentialValidator.class);

    private static final Set<String> PLACEHOLDER_VALUES = Set.of(
            "dev-client", "dev-secret", "dev-token", "dev-key",
            "dev", "changeme", "placeholder", ""
    );

    private final SankhyaProperties props;

    public SankhyaCredentialValidator(SankhyaProperties props) {
        this.props = props;
    }

    @EventListener(ApplicationReadyEvent.class)
    public void validate() {
        boolean invalid = false;

        if (isPlaceholder(props.clientId())) {
            log.error("sankhya.client-id contém valor padrão/placeholder — configure SANKHYA_CLIENT_ID");
            invalid = true;
        }
        if (isPlaceholder(props.clientSecret())) {
            log.error("sankhya.client-secret contém valor padrão/placeholder — configure SANKHYA_CLIENT_SECRET");
            invalid = true;
        }
        if (isPlaceholder(props.token())) {
            log.error("sankhya.token contém valor padrão/placeholder — configure SANKHYA_TOKEN");
            invalid = true;
        }

        if (invalid) {
            throw new IllegalStateException(
                    "Credenciais Sankhya OAuth 2.0 não configuradas. "
                    + "Defina SANKHYA_CLIENT_ID, SANKHYA_CLIENT_SECRET e SANKHYA_TOKEN.");
        }

        log.info("Credenciais Sankhya OAuth 2.0 validadas com sucesso");
    }

    private static boolean isPlaceholder(String value) {
        return value == null || PLACEHOLDER_VALUES.contains(value.trim().toLowerCase());
    }
}
