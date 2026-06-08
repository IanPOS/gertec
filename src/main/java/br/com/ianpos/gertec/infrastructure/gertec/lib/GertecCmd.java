package br.com.ianpos.gertec.infrastructure.gertec.lib;

/**
 * Constantes dos comandos recebidos via {@link LibTCGertec#CheckCMD_504}.
 * Fonte: Manual libTCGertec REV.05 — protocolo GERTEC 504 (TC504).
 */
public final class GertecCmd {

    private GertecCmd() {}

    /** Terminal recebeu as configuracoes enviadas. */
    public static final int CONFIG_RECEIVED          = 24;
    /** Display foi limpo. */
    public static final int DISPLAY_CLEARED          = 34;
    /** Texto foi recebido pelo terminal. */
    public static final int TEXT_RECEIVED            = 36;
    /** Imagem foi recebida pelo terminal. */
    public static final int IMAGE_RECEIVED           = 38;
    /** Novo tempo de exibicao foi recebido. */
    public static final int TIME_UPDATED             = 40;
    /** Loop de propagandas foi iniciado. */
    public static final int LOOP_STARTED             = 44;
    /** Loop de propagandas foi cancelado. */
    public static final int LOOP_STOPPED             = 46;
    /** Configuracao do teclado foi recebida. */
    public static final int KEYBOARD_CONFIG_RECEIVED = 50;
    /** Tecla pressionada — ler com {@link LibTCGertec#ReceiveCHAR}. */
    public static final int CHAR                     = 53;
    /** Configuracao do leitor foi recebida. */
    public static final int READER_CONFIG_RECEIVED   = 66;
    /** Cartao magnetico lido — ler trilhas com {@link LibTCGertec#ReceiveMCR}. */
    public static final int MCR                      = 69;
    /** Codigo de barras lido — ler com {@link LibTCGertec#ReceiveBAR}. */
    public static final int BARCODE                  = 89;
    /** Arquivo foi recebido pelo terminal. */
    public static final int FILE_RECEIVED            = 100;
    /** Propagandas deletadas com sucesso. */
    public static final int ADV_DELETED              = 102;
    /** Propagandas carregadas na memoria. */
    public static final int ADV_RELOADED             = 118;
    /** Pre-imagens carregadas na memoria. */
    public static final int PRE_IMAGE_RELOADED       = 120;
    /** Terminal foi reiniciado. */
    public static final int RESTARTED                = 122;
}
