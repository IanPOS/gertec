package br.com.ianpos.gertec.domain.terminal;

/**
 * Evento de dominio publicado quando um terminal le um codigo de barras.
 *
 * Publicado por: GertecTerminalDisplay (cmd=89) e MockTerminalDisplay (simulado).
 * Consumido por: ProductQueryService.
 *
 * @param terminalId ID do terminal que leu o codigo
 * @param barcode    codigo de barras lido
 */
public record BarcodeEvent(int terminalId, String barcode) {}
