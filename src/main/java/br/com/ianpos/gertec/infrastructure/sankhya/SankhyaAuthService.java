package br.com.ianpos.gertec.infrastructure.sankhya;

import reactor.core.publisher.Mono;

/**
 * Servico de autenticacao OAuth 2.0 para a API do Sankhya OM.
 *
 * @see SankhyaAuthServiceImpl
 */
public interface SankhyaAuthService {

    /** Retorna o token de acesso, reutilizando o cache se ainda valido. */
    Mono<String> getToken();

    /** Forca a renovacao do token, invalidando o cache atual. */
    Mono<String> refreshToken();
}
