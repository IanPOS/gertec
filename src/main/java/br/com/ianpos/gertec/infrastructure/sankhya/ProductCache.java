package br.com.ianpos.gertec.infrastructure.sankhya;

import br.com.ianpos.gertec.domain.product.Product;
import br.com.ianpos.gertec.infrastructure.config.ProductCacheProperties;
import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.TimeUnit;

/**
 * Cache de produtos com pre-carga em massa e 3 tiers Caffeine de fallback.
 *
 * <p>Fluxo de lookup ({@link #get}):
 * <ol>
 *   <li><b>productCache</b> (Caffeine, TTL curto) — resultados de consultas individuais recentes</li>
 *   <li><b>preloadedProducts</b> (Map em memoria, atualizado periodicamente) — base completa de produtos</li>
 * </ol>
 *
 * <p>A pre-carga e gerenciada por {@link ProductPreloader}, que substitui o mapa atomicamente.
 * Consultas individuais (cache miss em ambos) ainda passam pelo Sankhya e alimentam o Caffeine.
 */
@Component
@Profile("sankhya")
public class ProductCache {

    private static final Logger log = LoggerFactory.getLogger(ProductCache.class);

    private final Cache<String, Product> productCache;
    private final Cache<String, Boolean> notFoundCache;
    private final Cache<String, Product> fallbackCache;

    /** Mapa pre-carregado — substituido atomicamente pelo ProductPreloader. */
    private volatile Map<String, Product> preloadedProducts = Map.of();

    public ProductCache(ProductCacheProperties props) {
        this.productCache = Caffeine.newBuilder()
                .expireAfterWrite(props.productTtlMinutes(), TimeUnit.MINUTES)
                .maximumSize(props.maxSize())
                .recordStats()
                .build();

        this.notFoundCache = Caffeine.newBuilder()
                .expireAfterWrite(props.notFoundTtlMinutes(), TimeUnit.MINUTES)
                .maximumSize(props.maxSize() / 2)
                .recordStats()
                .build();

        this.fallbackCache = Caffeine.newBuilder()
                .expireAfterWrite(props.fallbackTtlHours(), TimeUnit.HOURS)
                .maximumSize(props.maxSize())
                .build();

        log.info("Cache de produtos inicializado — "
                        + "product={}min, notFound={}min, fallback={}h, maxSize={}",
                props.productTtlMinutes(), props.notFoundTtlMinutes(),
                props.fallbackTtlHours(), props.maxSize());
    }

    /**
     * Busca um produto por barcode — verifica Caffeine primeiro, depois o mapa pre-carregado.
     */
    public Optional<Product> get(String barcode) {
        Product cached = productCache.getIfPresent(barcode);
        if (cached != null) return Optional.of(cached);

        Product preloaded = preloadedProducts.get(barcode);
        if (preloaded != null) return Optional.of(preloaded);

        return Optional.empty();
    }

    public boolean isKnownNotFound(String barcode) {
        return notFoundCache.getIfPresent(barcode) != null;
    }

    public Optional<Product> getFallback(String barcode) {
        return Optional.ofNullable(fallbackCache.getIfPresent(barcode));
    }

    public void putProduct(String barcode, Product product) {
        productCache.put(barcode, product);
        fallbackCache.put(barcode, product);
        notFoundCache.invalidate(barcode);
    }

    public void putNotFound(String barcode) {
        notFoundCache.put(barcode, Boolean.TRUE);
    }

    /**
     * Substitui atomicamente o mapa de produtos pre-carregados.
     * Chamado pelo {@link ProductPreloader} apos cada ciclo de carga paginada.
     */
    void preload(Map<String, Product> products) {
        this.preloadedProducts = Map.copyOf(products);
    }

    public void invalidate(String barcode) {
        productCache.invalidate(barcode);
        notFoundCache.invalidate(barcode);
        fallbackCache.invalidate(barcode);
    }

    public void invalidateAll() {
        productCache.invalidateAll();
        notFoundCache.invalidateAll();
        fallbackCache.invalidateAll();
        log.info("Cache de produtos invalidado por completo");
    }

    public Map<String, Object> stats() {
        var ps = productCache.stats();
        var ns = notFoundCache.stats();
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("preloaded", Map.of("size", preloadedProducts.size()));
        result.put("product", Map.of(
                "size", productCache.estimatedSize(),
                "hitCount", ps.hitCount(),
                "missCount", ps.missCount(),
                "hitRate", formatRate(ps.hitCount(), ps.missCount())
        ));
        result.put("notFound", Map.of(
                "size", notFoundCache.estimatedSize(),
                "hitCount", ns.hitCount(),
                "missCount", ns.missCount(),
                "hitRate", formatRate(ns.hitCount(), ns.missCount())
        ));
        result.put("fallback", Map.of("size", fallbackCache.estimatedSize()));
        return result;
    }

    private static double formatRate(long hits, long misses) {
        long total = hits + misses;
        return total > 0 ? (double) hits / total : 0.0;
    }
}
