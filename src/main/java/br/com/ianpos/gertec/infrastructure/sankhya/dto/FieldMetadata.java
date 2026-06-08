package br.com.ianpos.gertec.infrastructure.sankhya.dto;

public record FieldMetadata(
        String  name,
        String  description,
        Integer order,
        String  userType,
        Integer precision
) {}
