package br.com.ianpos.gertec.infrastructure.sankhya.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

public record SankhyaServiceRequest(
        @JsonProperty("serviceName")  String serviceName,
        @JsonProperty("requestBody")  Object requestBody
) {}
