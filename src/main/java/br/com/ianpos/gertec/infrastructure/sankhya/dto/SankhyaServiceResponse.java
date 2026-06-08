package br.com.ianpos.gertec.infrastructure.sankhya.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

@JsonIgnoreProperties(ignoreUnknown = true)
public record SankhyaServiceResponse(
        @JsonProperty("status")        String status,
        @JsonProperty("statusMessage") String statusMessage,
        @JsonProperty("responseBody")  Object responseBody
) {
    public boolean isSuccess() {
        return "1".equals(status);
    }
}
