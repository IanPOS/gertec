package br.com.ianpos.gertec.infrastructure.sankhya;

import java.util.List;

/**
 * Validacao de seguranca para queries SQL enviadas ao Sankhya via DbExplorer.
 *
 * <p>Garante que apenas consultas de leitura (SELECT/WITH) com limitador de linhas
 * sejam executadas, bloqueando INSERT, UPDATE, DELETE, DDL e outros tokens perigosos.
 */
public final class SqlValidator {

    private static final int MAX_LENGTH = 20_000;

    private static final List<String> DANGEROUS_TOKENS = List.of(
            ";",
            " INSERT ", " UPDATE ", " DELETE ", " MERGE ",
            " DROP ", " ALTER ", " CREATE ", " TRUNCATE ",
            " GRANT ", " REVOKE ", " COMMIT", " ROLLBACK"
    );

    private SqlValidator() {}

    public static String validate(String sql) {
        if (sql == null || sql.isBlank() || sql.length() > MAX_LENGTH) {
            throw new IllegalArgumentException("SQL inválido");
        }

        String normalized = normalize(sql).toUpperCase();

        if (!normalized.startsWith("SELECT ") && !normalized.startsWith("WITH ")) {
            throw new IllegalArgumentException("Apenas consultas de leitura são permitidas");
        }

        for (String token : DANGEROUS_TOKENS) {
            if (normalized.contains(token)) {
                throw new IllegalArgumentException("Apenas consultas de leitura são permitidas");
            }
        }

        if (!hasRowLimit(normalized)) {
            throw new IllegalArgumentException(
                    "Inclua um limitador de linhas (ex.: FETCH FIRST ... ROWS ONLY)");
        }

        return normalize(sql);
    }

    private static String normalize(String sql) {
        return sql.trim().replaceAll("\\s+", " ");
    }

    private static boolean hasRowLimit(String normalized) {
        return normalized.contains(" FETCH FIRST ")
                || normalized.contains(" ROWNUM")
                || normalized.contains(" OFFSET ")
                || normalized.contains(" LIMIT ");
    }
}
