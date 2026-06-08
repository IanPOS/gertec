package br.com.ianpos.gertec.domain.terminal;

/**
 * Evento de dominio publicado quando um terminal le um cartao magnetico.
 *
 * Publicado por: GertecTerminalDisplay (cmd=69).
 *
 * @param terminalId ID do terminal que leu o cartao
 * @param track1     dados da trilha 1
 * @param track2     dados da trilha 2
 */
public record CardEvent(int terminalId, String track1, String track2) {}
