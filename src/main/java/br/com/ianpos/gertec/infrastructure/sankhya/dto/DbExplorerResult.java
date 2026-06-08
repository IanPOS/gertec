package br.com.ianpos.gertec.infrastructure.sankhya.dto;

import java.util.List;
import java.util.Map;

public record DbExplorerResult(
        List<FieldMetadata>        fieldsMetadata,
        List<List<Object>>         rows,
        List<Map<String, Object>>  rowsAsObjects
) {}
