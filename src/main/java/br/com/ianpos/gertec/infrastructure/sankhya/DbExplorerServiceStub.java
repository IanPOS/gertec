package br.com.ianpos.gertec.infrastructure.sankhya;

import br.com.ianpos.gertec.infrastructure.sankhya.dto.DbExplorerResult;
import br.com.ianpos.gertec.infrastructure.sankhya.dto.FieldMetadata;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

import java.util.List;
import java.util.Map;

/**
 * Stub do DbExplorerService — retorna dados fixos para desenvolvimento sem Sankhya.
 * Ativo quando o profile "sankhya" NAO esta habilitado.
 */
@Component
@Profile("!sankhya")
public class DbExplorerServiceStub implements DbExplorerService {

    private static final Logger log = LoggerFactory.getLogger(DbExplorerServiceStub.class);

    @Override
    public Mono<DbExplorerResult> executeQuery(String sql) {
        log.debug("DbExplorer [STUB] → {}", sql);

        List<FieldMetadata> metadata = List.of(
                new FieldMetadata("CODPROD",      "Código",    0, "I", 0),
                new FieldMetadata("DESCRPROD",    "Descrição", 1, "S", 0),
                new FieldMetadata("VLRVENDA",     "Preço",     2, "F", 2),
                new FieldMetadata("VLRPROMOCAO",  "Promoção",  3, "F", 2)
        );

        List<Object> row = List.of("0", "PRODUTO STUB", "12.00", "");
        List<List<Object>> rows = List.of(row);

        List<Map<String, Object>> rowsAsObjects = List.of(Map.of(
                "CODPROD",     "0",
                "DESCRPROD",   "PRODUTO STUB",
                "VLRVENDA",    "12.00",
                "VLRPROMOCAO", ""
        ));

        return Mono.just(new DbExplorerResult(metadata, rows, rowsAsObjects));
    }
}
