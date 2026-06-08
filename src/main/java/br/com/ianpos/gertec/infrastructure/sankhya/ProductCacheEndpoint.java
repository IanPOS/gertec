package br.com.ianpos.gertec.infrastructure.sankhya;

import org.springframework.boot.actuate.endpoint.annotation.Endpoint;
import org.springframework.boot.actuate.endpoint.annotation.ReadOperation;
import org.springframework.boot.actuate.endpoint.annotation.WriteOperation;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * Endpoint Actuator para monitoramento e invalidacao do cache de produtos.
 *
 * <p>GET {@code /actuator/productcache} — retorna estatisticas (hit/miss/size) de cada tier.
 * <p>POST {@code /actuator/productcache} — invalida por barcode ou todos se omitido.
 */
@Component
@Profile("sankhya")
@Endpoint(id = "productcache")
public class ProductCacheEndpoint {

    private final ProductCache cache;

    public ProductCacheEndpoint(ProductCache cache) {
        this.cache = cache;
    }

    @ReadOperation
    public Map<String, Object> stats() {
        return cache.stats();
    }

    @WriteOperation
    public Map<String, String> invalidate(String barcode) {
        if (barcode != null && !barcode.isBlank()) {
            cache.invalidate(barcode);
            return Map.of("status", "invalidated", "barcode", barcode);
        }
        cache.invalidateAll();
        return Map.of("status", "all_invalidated");
    }
}
