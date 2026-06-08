package br.com.ianpos.gertec.infrastructure.sankhya;

import br.com.ianpos.gertec.domain.product.Product;
import br.com.ianpos.gertec.infrastructure.config.ProductCacheProperties;
import br.com.ianpos.gertec.infrastructure.sankhya.dto.DbExplorerResult;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

/**
 * Pre-carrega todos os produtos do Sankhya OM em memoria para consulta instantanea.
 *
 * <p>Na inicializacao e periodicamente (configuravel), executa queries paginadas
 * (5000 linhas por pagina) buscando todos os codigos de barras e precos.
 * O resultado e armazenado no {@link ProductCache} como mapa imutavel,
 * substituido atomicamente a cada ciclo.
 *
 * <p>Se a carga falhar (Sankhya indisponivel, erro de rede, etc.), os dados
 * da carga anterior permanecem — nunca substitui dados bons por nada.
 */
@Component
@Profile("sankhya")
public class ProductPreloader {

    private static final Logger log = LoggerFactory.getLogger(ProductPreloader.class);

    private final DbExplorerService dbExplorer;
    private final ProductCache cache;
    private final ProductCacheProperties props;

    private final ScheduledExecutorService scheduler = Executors.newSingleThreadScheduledExecutor(r -> {
        Thread t = new Thread(r, "product-preloader");
        t.setDaemon(true);
        return t;
    });

    public ProductPreloader(DbExplorerService dbExplorer,
                            ProductCache cache,
                            ProductCacheProperties props) {
        this.dbExplorer = dbExplorer;
        this.cache      = cache;
        this.props      = props;
    }

    @PostConstruct
    public void start() {
        if (!props.preloadEnabled()) {
            log.info("Pre-carga de produtos desabilitada");
            return;
        }
        scheduler.scheduleWithFixedDelay(
                this::load, 0, props.preloadIntervalMinutes(), TimeUnit.MINUTES);
        log.info("Pre-carga agendada — intervalo={}min, pageSize={}",
                props.preloadIntervalMinutes(), props.preloadPageSize());
    }

    @PreDestroy
    public void stop() {
        scheduler.shutdownNow();
    }

    private void load() {
        log.info("Iniciando pre-carga de produtos...");
        Map<String, Product> products = new HashMap<>();
        int offset = 0;
        int pageSize = props.preloadPageSize();

        try {
            while (true) {
                String sql = buildPageQuery(offset, pageSize);
                Duration queryTimeout = Duration.ofSeconds(60);
                DbExplorerResult result = dbExplorer.executeQuery(sql, queryTimeout)
                        .block(queryTimeout.plusSeconds(5));

                if (result == null || result.rowsAsObjects().isEmpty()) break;

                for (Map<String, Object> row : result.rowsAsObjects()) {
                    String barcode = stringValue(row, "CODBARRA");
                    if (barcode.isEmpty()) continue;
                    products.put(barcode, mapToProduct(row));
                }

                int pageCount = result.rowsAsObjects().size();
                log.debug("Pre-carga: pagina carregada — {} registros (offset={})", pageCount, offset);

                if (pageCount < pageSize) break;
                offset += pageSize;
            }

            cache.preload(products);
            log.info("Pre-carga concluida: {} produtos em memoria", products.size());

        } catch (Exception e) {
            log.error("Falha na pre-carga de produtos (dados anteriores mantidos): {}", e.getMessage());
        }
    }

    private String buildPageQuery(int offset, int pageSize) {
        String sql = """
                SELECT BAR.CODBARRA, BAR.CODPROD, PRO.DESCRPROD, EXC.VLRVENDA \
                FROM TGFBAR BAR \
                INNER JOIN TGFPRO PRO ON PRO.CODPROD = BAR.CODPROD \
                INNER JOIN ( \
                    SELECT EXC.CODPROD, EXC.VLRVENDA, \
                           ROW_NUMBER() OVER (PARTITION BY EXC.CODPROD ORDER BY EXC.NUTAB DESC) AS RN \
                    FROM TGFEXC EXC \
                ) EXC ON EXC.CODPROD = BAR.CODPROD AND EXC.RN = 1 \
                ORDER BY BAR.CODBARRA""";

        if (offset > 0) {
            sql += " OFFSET " + offset + " ROWS";
        }
        sql += " FETCH FIRST " + pageSize + " ROWS ONLY";
        return sql;
    }

    private Product mapToProduct(Map<String, Object> row) {
        return new Product(
                stringValue(row, "CODPROD"),
                stringValue(row, "DESCRPROD"),
                decimalOrZero(row, "VLRVENDA")
        );
    }

    private String stringValue(Map<String, Object> row, String key) {
        Object val = row.get(key);
        return val == null ? "" : String.valueOf(val).trim();
    }

    private BigDecimal decimalOrZero(Map<String, Object> row, String key) {
        Object val = row.get(key);
        if (val == null) return BigDecimal.ZERO;
        String str = String.valueOf(val).trim();
        if (str.isEmpty()) return BigDecimal.ZERO;
        try {
            return new BigDecimal(str.replace(",", "."));
        } catch (NumberFormatException e) {
            return BigDecimal.ZERO;
        }
    }
}
