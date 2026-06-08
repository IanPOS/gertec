package br.com.ianpos.gertec.infrastructure.gertec.lib;

import com.sun.jna.Structure;
import com.sun.jna.Structure.FieldOrder;

/**
 * Estruturas nativas da libTCGertec mapeadas para JNA.
 * Fonte: Manual libTCGertec REV.05 — capitulo Estruturas.
 *
 * <p><b>ATENCAO:</b> Nao altere a ordem nem o tipo dos campos.
 * A lib nativa le a memoria byte a byte — qualquer divergencia causa comportamento indefinido.
 */
public final class NativeTypes {

    private NativeTypes() {}

    /** Numero maximo de terminais suportados simultaneamente pela lib. */
    public static final int MAX_TC = 50;

    /** Comprimento do nome de identificacao de cada terminal. */
    public static final int TERM_NAME_LEN = 20;

    /**
     * Tabela de terminais conectados, preenchida por {@link LibTCGertec#GetTabConec}.
     *
     * <p>Campos: ID, IP (unsigned long), tipo (1=TC504, 0=demais), nome e contagem.
     */
    @FieldOrder({ "ID", "IP", "type", "name", "NumTerm" })
    public static class TabConec extends Structure {
        public int[] ID = new int[MAX_TC];
        public long[] IP = new long[MAX_TC];
        /** 1 = TC504, 0 = demais modelos (TC500/501/502/505/Busca Preco). */
        public int[] type = new int[MAX_TC];
        public byte[] name = new byte[MAX_TC * TERM_NAME_LEN];
        public int NumTerm;
    }

    /**
     * Configuracoes gerais do terminal (protocolo 501).
     * Lida via {@link LibTCGertec#GetConfig}, enviada via {@link LibTCGertec#SendConfig}.
     */
    @FieldOrder({ "host", "address", "netMask", "line1", "line2", "line3", "line4", "time" })
    public static class Config extends Structure {
        /** IP do servidor. */
        public byte[] host    = new byte[21];
        /** IP do terminal. */
        public byte[] address = new byte[21];
        /** Mascara de rede. */
        public byte[] netMask = new byte[21];
        /** Linhas 1-4 de dados do display. */
        public byte[] line1   = new byte[21];
        public byte[] line2   = new byte[21];
        public byte[] line3   = new byte[21];
        public byte[] line4   = new byte[21];
        /** Tempo de exibicao de imagens/textos em segundos. */
        public int time;
    }

    /**
     * Parametros de rede do terminal (protocolo 501).
     * Lida via {@link LibTCGertec#GetParamConfig}, enviada via {@link LibTCGertec#SendParamConfig}.
     */
    @FieldOrder({ "Ipdinamico", "BuscaServer" })
    public static class PARAMConfig extends Structure {
        /** 0 = IP fixo, 1 = DHCP. */
        public byte Ipdinamico;
        /** 0 = desabilitado, 1 = habilitado. */
        public byte BuscaServer;
    }

    /**
     * Configuracoes de atualizacao do terminal (protocolo 501).
     * Lida via {@link LibTCGertec#GetUpdConfig}, enviada via {@link LibTCGertec#SendUpdConfig}.
     */
    @FieldOrder({ "gateway", "nameserv", "TCname", "UpdServ", "Updser", "UpdPass" })
    public static class UPDConfig extends Structure {
        /** IP do gateway. */
        public byte[] gateway  = new byte[21];
        /** IP do servidor DNS. */
        public byte[] nameserv = new byte[21];
        /** Nome do terminal. */
        public byte[] TCname   = new byte[21];
        /** Endereco do servidor de atualizacoes. */
        public byte[] UpdServ  = new byte[99];
        /** Usuario FTP. */
        public byte[] Updser   = new byte[21];
        /** Senha FTP. */
        public byte[] UpdPass  = new byte[21];
    }

    /**
     * Configuracoes de rede do terminal TC504 (protocolo 504).
     * Lida via {@link LibTCGertec#GetSetup_504}, enviada via {@link LibTCGertec#SendSetup_504}.
     */
    @FieldOrder({
        "dwMY_IP_ADD", "dwServer_IP", "dwNetMask", "dwGateway",
        "dwNameServer", "TCName", "wPortsv", "FTPs", "FTPu", "FTPp",
        "dwDHCP", "dwSearchServer"
    })
    public static class ArgSetupTcp extends Structure {
        /** IP do terminal (unsigned long, converter com {@link LibTCGertec#Inet_addr}). */
        public long dwMY_IP_ADD;
        /** IP do servidor. */
        public long dwServer_IP;
        public long dwNetMask;
        public long dwGateway;
        /** Servidor DNS. */
        public long dwNameServer;
        public byte[] TCName = new byte[32];
        /** Porta de comunicacao. */
        public short wPortsv;
        /** Servidor FTP. */
        public byte[] FTPs = new byte[100];
        /** Usuario FTP. */
        public byte[] FTPu = new byte[30];
        /** Senha FTP. */
        public byte[] FTPp = new byte[30];
        /** 0 = IP fixo, 1 = DHCP. */
        public long dwDHCP;
        /** 0 = desabilitado, 1 = habilitado. */
        public long dwSearchServer;
    }

    /**
     * Texto para exibicao no display do TC504 com controle de posicao, fonte e cor.
     * Usado em {@link LibTCGertec#SendText_504}.
     */
    @FieldOrder({ "wPosX", "wPosY", "sText", "sFont", "wSize", "wColor", "wBGColor" })
    public static class ArgDisplayText extends Structure {
        /** Posicao horizontal (pixels). */
        public short wPosX;
        /** Posicao vertical (pixels). */
        public short wPosY;
        /** Texto para exibicao (max 128 bytes). */
        public byte[] sText = new byte[128];
        /** Fonte (ex: "c:\\fonts\\LUCIDA12.BMP"). */
        public byte[] sFont = new byte[32];
        /** Tamanho do texto. */
        public short wSize;
        /** Cor da fonte (hexadecimal). */
        public short wColor;
        /** Cor de fundo (hexadecimal). */
        public short wBGColor;
    }

    /**
     * Configuracao HTTP do terminal TC504.
     * Lida via {@link LibTCGertec#GetHttpConf}, enviada via {@link LibTCGertec#SendGetHttpConf}.
     */
    @FieldOrder({ "identification", "httpData" })
    public static class HttpConfig extends Structure {
        /** 0 = Busca Preco, 1 = Busca Preco G2 / TC506S, 2 = HTTP. */
        public byte identification;
        /** URL do servidor HTTP (max 110 bytes). */
        public byte[] httpData = new byte[110];
    }
}
