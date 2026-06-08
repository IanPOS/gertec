package br.com.ianpos.gertec.infrastructure.sankhya;

import br.com.ianpos.gertec.infrastructure.sankhya.dto.DbExplorerResult;
import reactor.core.publisher.Mono;

import java.time.Duration;

/**
 * Servico de execucao de queries SQL no Sankhya OM via DbExplorerSP.
 *
 * <p>A query e validada por {@link SqlValidator} antes do envio — apenas SELECT/WITH
 * com limitador de linhas sao permitidos.
 *
 * @see DbExplorerServiceImpl
 */
public interface DbExplorerService {

    /**
     * Executa uma query SQL read-only no Sankhya OM usando o timeout padrao.
     *
     * @param sql query SELECT ou WITH com limitador de linhas (FETCH FIRST, ROWNUM, etc.)
     * @return resultado com metadados de campo e linhas retornadas
     */
    Mono<DbExplorerResult> executeQuery(String sql);

    /**
     * Executa uma query SQL read-only no Sankhya OM com timeout customizado.
     * Usado pelo {@link ProductPreloader} para queries paginadas que retornam milhares de linhas.
     */
    default Mono<DbExplorerResult> executeQuery(String sql, Duration timeout) {
        return executeQuery(sql);
    }
}
