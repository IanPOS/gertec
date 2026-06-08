package br.com.ianpos.gertec.infrastructure.gertec.lib;

import com.sun.jna.Library;
import com.sun.jna.Pointer;
import com.sun.jna.ptr.IntByReference;

/**
 * Interface JNA — mapeamento completo da libTCgertec_x64.so.
 * Fonte: Manual libTCGertec REV.05.
 *
 * <p>Carregamento: {@code Native.load("TCgertec", LibTCGertec.class)}
 * <p>Pre-requisito: libTCgertec.so instalada em /usr/local/lib (Linux x64).
 *
 * @see <a href="../../../../../docs/API_REFERENCE.md">API_REFERENCE.md</a>
 */
public interface LibTCGertec extends Library {

    // ─── Inicializacao ────────────────────────────────────────────────────────

    /**
     * Inicia o controle de conexao dos terminais. Deve ser a primeira funcao chamada.
     * <p><b>Bloqueante</b> — executar em thread dedicada (daemon).
     * <p>Compatibilidade: todos os modelos.
     */
    int StartServer();

    // ─── Recebendo Comandos ───────────────────────────────────────────────────

    /**
     * Verifica se algum terminal (protocolo 501) enviou comando.
     *
     * <p>Valores possiveis em {@code buffer}:
     * <ul>
     *   <li>{@code +<dados>} — codigo de barras lido</li>
     *   <li>{@code #img_ok} / {@code #img_error} — status de envio de imagem</li>
     *   <li>{@code #restartsoft_ok} — terminal reiniciado</li>
     *   <li>{@code <tipo_terminal>} — terminal acabou de conectar</li>
     * </ul>
     *
     * @param buffer byte[512] que recebera a informacao do terminal
     * @return ID do terminal ({@code >= 0}) ou {@code -1} se nenhum comando pendente
     */
    int CheckCMD(byte[] buffer);

    /**
     * Verifica se algum terminal TC504 (protocolo 504) enviou comando.
     * <p>Executar em loop com polling — nunca na thread principal.
     *
     * @param id  recebe o ID do terminal que enviou
     * @param cmd recebe o codigo do comando (ver {@link GertecCmd})
     * @return {@code 1} se ha comando pendente, {@code 0} caso contrario
     */
    int CheckCMD_504(IntByReference id, IntByReference cmd);

    // ─── Recebendo Dados (TC504) ──────────────────────────────────────────────

    /**
     * Recebe o codigo de barras lido pelo terminal TC504.
     * Chamar apos receber {@link GertecCmd#BARCODE} (89) via {@link #CheckCMD_504}.
     *
     * @param id     ID do terminal
     * @param buffer byte[] que recebera o codigo de barras
     * @return {@code 0} = OK, {@code 1} = terminal nao existe
     */
    int ReceiveBAR(int id, byte[] buffer);

    /**
     * Recebe as trilhas do cartao magnetico lido pelo terminal TC504.
     * Chamar apos receber {@link GertecCmd#MCR} (69) via {@link #CheckCMD_504}.
     *
     * @param id     ID do terminal
     * @param track1 byte[] que recebera os dados da trilha 1
     * @param track2 byte[] que recebera os dados da trilha 2
     * @return {@code 0} = OK, {@code 1} = terminal nao existe
     */
    int ReceiveMCR(int id, byte[] track1, byte[] track2);

    /**
     * Recebe a tecla pressionada no terminal TC504.
     * Chamar apos receber {@link GertecCmd#CHAR} (53) via {@link #CheckCMD_504}.
     *
     * @param id        ID do terminal
     * @param caractere byte[] que recebera o caractere ('a', 'b', 'c' ou 'd')
     * @return {@code 0} = OK, {@code 1} = terminal nao existe
     */
    int ReceiveCHAR(int id, byte[] caractere);

    // ─── Funcoes Diversas ─────────────────────────────────────────────────────

    /**
     * Converte IP em formato string ("192.168.1.100") para unsigned long.
     *
     * @param ip endereco IP em formato ponto-decimal
     * @return IP em formato inteiro
     */
    long Inet_addr(String ip);

    /**
     * Converte IP em formato unsigned long para string ponto-decimal.
     * Inverso de {@link #Inet_addr}.
     *
     * @param ip endereco IP em formato inteiro
     * @return IP em formato string (ex: "192.168.1.100")
     */
    String Inet_ntoa(long ip);

    /**
     * Preenche a estrutura TabConec com informacoes de todos os terminais conectados.
     * <p>Compatibilidade: todos os modelos.
     *
     * @param tabela Pointer para memoria com pelo menos 4096 bytes
     * @see NativeTypes.TabConec
     */
    void GetTabConec(Pointer tabela);

    // ─── Pedindo / Recebendo Configuracoes (protocolo 501) ────────────────────

    /**
     * Solicita ao terminal suas configuracoes gerais.
     * A informacao fica armazenada na lib ate ser lida com {@link #GetConfig}.
     *
     * @param id ID do terminal
     * @return {@code 0} = OK, {@code 1} = terminal nao existe
     */
    int SendGetConfig(int id);

    /**
     * Le as configuracoes gerais recebidas apos {@link #SendGetConfig}.
     *
     * @param id   ID do terminal
     * @param conf estrutura que recebera as configuracoes
     * @return {@code 0} = OK, {@code 1} = terminal nao existe
     */
    int GetConfig(int id, NativeTypes.Config conf);

    /**
     * Solicita ao terminal seus parametros de rede.
     * Ler com {@link #GetParamConfig} apos esta chamada.
     *
     * @param id ID do terminal
     * @return {@code 0} = OK, {@code 1} = terminal nao existe
     */
    int SendGetParamConfig(int id);

    /**
     * Le os parametros de rede recebidos apos {@link #SendGetParamConfig}.
     *
     * @param id    ID do terminal
     * @param param estrutura que recebera os parametros
     * @return {@code 0} = OK, {@code 1} = terminal nao existe
     */
    int GetParamConfig(int id, NativeTypes.PARAMConfig param);

    /**
     * Solicita ao terminal suas configuracoes de atualizacao.
     * Ler com {@link #GetUpdConfig} apos esta chamada.
     *
     * @param id ID do terminal
     * @return {@code 0} = OK, {@code 1} = terminal nao existe
     */
    int SendGetUpdConfig(int id);

    /**
     * Le as configuracoes de atualizacao recebidas apos {@link #SendGetUpdConfig}.
     *
     * @param id  ID do terminal
     * @param upd estrutura que recebera as configuracoes
     * @return {@code 0} = OK, {@code 1} = terminal nao existe
     */
    int GetUpdConfig(int id, NativeTypes.UPDConfig upd);

    // ─── Pedindo / Recebendo Configuracoes (protocolo 504) ────────────────────

    /**
     * Solicita ao terminal TC504 suas configuracoes de rede.
     * Ler com {@link #GetSetup_504} apos esta chamada.
     *
     * @param id ID do terminal
     * @return {@code 0} = OK, {@code 1} = terminal nao existe
     */
    int SendGetSetup_504(int id);

    /**
     * Le as configuracoes TC504 recebidas apos {@link #SendGetSetup_504}.
     *
     * @param id    ID do terminal
     * @param setup estrutura que recebera as configuracoes
     * @return {@code 0} = OK, {@code 1} = terminal nao existe
     */
    int GetSetup_504(int id, NativeTypes.ArgSetupTcp setup);

    /**
     * Solicita ao terminal TC504 a lista de midias da memoria interna.
     * Ler com {@link #GetListMedias} apos esta chamada.
     *
     * @param id ID do terminal
     * @return {@code 0} = OK, {@code 1} = terminal nao existe
     */
    int SendGetListMedias(int id);

    /**
     * Le a lista de midias recebida apos {@link #SendGetListMedias}.
     *
     * @param id           ID do terminal
     * @param bufferMedias byte[] que recebera a lista de midias
     * @return {@code 0} = OK, {@code 1} = terminal nao existe
     */
    int GetListMedias(int id, byte[] bufferMedias);

    /**
     * Solicita ao terminal TC504 a configuracao de propagandas.
     * Ler com {@link #GetMediasConf} apos esta chamada.
     *
     * @param id ID do terminal
     * @return {@code 0} = OK, {@code 1} = terminal nao existe
     */
    int SendGetMediasConf(int id);

    /**
     * Le a configuracao de propagandas recebida apos {@link #SendGetMediasConf}.
     *
     * @param id               ID do terminal
     * @param bufferMediasConf byte[] que recebera a configuracao
     * @return {@code 0} = OK, {@code 1} = terminal nao existe
     */
    int GetMediasConf(int id, byte[] bufferMediasConf);

    /**
     * Solicita ao terminal TC504 o status do audio.
     * Ler com {@link #GetStatusAudio} apos esta chamada.
     *
     * @param id ID do terminal
     * @return {@code 0} = OK, {@code 1} = terminal nao existe
     */
    int SendGetStatusAudio(int id);

    /**
     * Le o status do audio recebido apos {@link #SendGetStatusAudio}.
     *
     * @param id          ID do terminal
     * @param statusAudio ponteiro que recebera o status
     * @return {@code 0} = OK, {@code 1} = terminal nao existe
     */
    int GetStatusAudio(int id, IntByReference statusAudio);

    /**
     * Solicita ao terminal TC504 suas configuracoes HTTP.
     * Ler com {@link #GetHttpConf} apos esta chamada.
     *
     * @param id ID do terminal
     * @return {@code 0} = OK, {@code 1} = terminal nao existe
     */
    int SendGetHttpConf(int id);

    /**
     * Le as configuracoes HTTP recebidas apos {@link #SendGetHttpConf}.
     *
     * @param id       ID do terminal
     * @param httpConf estrutura que recebera as configuracoes
     * @return {@code 0} = OK, {@code 1} = terminal nao existe
     */
    int GetHttpConf(int id, NativeTypes.HttpConfig httpConf);

    // ─── Enviando Configuracoes ───────────────────────────────────────────────

    /**
     * Envia novas configuracoes gerais para o terminal (protocolo 501).
     * <p><b>Importante:</b> sempre ler a config atual antes de enviar — campos em branco sobrescrevem.
     * Reiniciar o terminal apos enviar com {@link #SendRestart}.
     *
     * @param id   ID do terminal
     * @param conf estrutura com as novas configuracoes
     * @return {@code 0} = OK, {@code 1} = terminal nao existe
     */
    int SendConfig(int id, NativeTypes.Config conf);

    /**
     * Envia novos parametros de rede para o terminal (protocolo 501).
     * Reiniciar o terminal apos enviar.
     *
     * @param id    ID do terminal
     * @param param estrutura com os novos parametros
     * @return {@code 0} = OK, {@code 1} = terminal nao existe
     */
    int SendParamConfig(int id, NativeTypes.PARAMConfig param);

    /**
     * Envia novas configuracoes de atualizacao para o terminal (protocolo 501).
     * Reiniciar o terminal apos enviar.
     *
     * @param id  ID do terminal
     * @param upd estrutura com as novas configuracoes
     * @return {@code 0} = OK, {@code 1} = terminal nao existe
     */
    int SendUpdConfig(int id, NativeTypes.UPDConfig upd);

    /**
     * Envia novas configuracoes para o terminal TC504.
     * Reiniciar o terminal apos enviar com {@link #Restart_504}.
     *
     * @param id    ID do terminal
     * @param setup estrutura com as novas configuracoes
     * @return {@code 0} = OK, {@code 1} = terminal nao existe
     */
    int SendSetup_504(int id, NativeTypes.ArgSetupTcp setup);

    /**
     * Envia uma midia (.bmp ou .jpeg) para a memoria interna do TC504.
     *
     * @param id         ID do terminal
     * @param fileName   nome e extensao da midia
     * @param bufferFile buffer com o conteudo da midia
     * @param size       tamanho da midia em bytes
     * @return {@code 0} = OK, {@code 1} = terminal nao existe
     */
    int SendMedias(int id, String fileName, byte[] bufferFile, int size);

    /**
     * Remove uma midia especifica da memoria interna do TC504.
     *
     * @param id     ID do terminal
     * @param medias nome e extensao da midia a remover
     * @return {@code 0} = OK, {@code 1} = terminal nao existe
     */
    int RemoveMedias(int id, String medias);

    /**
     * Remove todas as midias da memoria interna do TC504.
     *
     * @param id ID do terminal
     * @return {@code 0} = OK, {@code 1} = terminal nao existe
     */
    int RemoveAllMedias(int id);

    /**
     * Envia a configuracao de propagandas de midias para o TC504.
     * <p>Formato: {@code \nmedia_<indice>=<nome>|<tempo>|<loop>|\n}
     *
     * @param id         ID do terminal
     * @param mediasConf string com a lista de propagandas
     * @return {@code 0} = OK, {@code 1} = terminal nao existe
     */
    int SendMediasConf(int id, String mediasConf);

    // ─── Display — Protocolo 501 ──────────────────────────────────────────────

    /**
     * Envia texto para as duas linhas do display do terminal.
     * <p>Se ambas as linhas forem vazias, limpa o display e o buffer interno.
     * <p>Compatibilidade: TC500, TC501, TC502, TC505, Busca Preco.
     *
     * @param id    ID do terminal
     * @param line1 texto da linha 1
     * @param line2 texto da linha 2
     * @param time  tempo de exibicao em segundos
     * @return {@code 0} = OK, {@code 1} = terminal nao existe
     */
    int SendText(int id, String line1, String line2, int time);

    /**
     * Envia nome e preco do produto para o display.
     * <p>Compatibilidade: TC500, TC501, TC502, TC505, Busca Preco.
     *
     * @param id    ID do terminal
     * @param name  descricao do produto (linha 1)
     * @param price preco do produto (linha 2)
     * @return {@code 0} = OK, {@code 1} = terminal nao existe
     */
    int SendProductPrice(int id, String name, String price);

    /**
     * Envia nome e preco do produto com controle de cor por campo.
     *
     * @param id         ID do terminal
     * @param colorProd  cor do nome (ver {@link GertecColor})
     * @param name       descricao do produto
     * @param colorPrice cor do preco (ver {@link GertecColor})
     * @param price      preco do produto
     * @return {@code 0} = OK, {@code 1} = terminal nao existe
     */
    int SendProductPriceColor(int id, int colorProd, String name, int colorPrice, String price);

    /**
     * Exibe a mensagem padrao de "produto nao encontrado" no terminal.
     * <p>Compatibilidade: TC500, TC501, TC502, TC505, Busca Preco.
     *
     * @param id ID do terminal
     * @return {@code 0} = OK, {@code 1} = terminal nao existe
     */
    int SendProductNotFound(int id);

    /**
     * Exibe "produto nao encontrado" com cor de texto selecionavel.
     *
     * @param id    ID do terminal
     * @param color cor do texto (ver {@link GertecColor})
     * @return {@code 0} = OK, {@code 1} = terminal nao existe
     */
    int SendProductNotFoundColor(int id, int color);

    /**
     * Envia imagem GIF animado ou BMP para o terminal (protocolo 501).
     *
     * @param id       ID do terminal
     * @param filename caminho do arquivo de imagem
     * @param width    largura do display (usar 128)
     * @param height   altura do display (usar 64)
     * @param div      divisor (usar 8)
     * @param index    numero da imagem (qualquer valor > 0 se ficara em loop)
     * @param loop     {@code > 0} = entra no loop de propagandas, {@code 0} = nao entra
     * @param pause    tempo de exibicao em segundos
     * @return {@code 0} = OK, {@code 1} = terminal nao existe
     */
    int SendImageFromFile(int id, String filename, int width, int height, int div, int index, int loop, int pause);

    /**
     * Envia GIF animado para o terminal (protocolo 501).
     *
     * @param id       ID do terminal
     * @param filename caminho do arquivo GIF
     * @param mode     0=instantanea, 1=loop, 254=consulta de preco, 255=limpar loop
     * @param loop     {@code > 0} = entra no loop, {@code 0} = nao entra
     * @param pause    tempo de exibicao em segundos
     * @return {@code 0} = OK, {@code 1} = terminal nao existe
     */
    int SendImageGifFromFile(int id, String filename, int mode, int loop, int pause);

    /**
     * Envia imagem .jpeg/.bmp como resposta a leitura de codigo de barras.
     *
     * @param id       ID do terminal
     * @param filename caminho do arquivo (.jpeg ou .bmp)
     * @param loop     {@code > 0} = entra no loop, {@code 0} = nao entra
     * @param pause    tempo de exibicao em segundos
     * @return {@code 0} = OK, {@code 1} = terminal nao existe
     */
    int SendImageBmpJpgPrice(int id, String filename, int loop, int pause);

    /**
     * Envia imagem .jpeg/.bmp para o terminal (protocolo 501).
     *
     * @param id       ID do terminal
     * @param filename caminho do arquivo (.jpeg ou .bmp)
     * @param mode     0=instantanea, 1=loop, 254=consulta de preco, 255=limpar loop
     * @param loop     {@code > 0} = entra no loop, {@code 0} = nao entra
     * @param pause    tempo de exibicao em segundos
     * @return {@code 0} = OK, {@code 1} = terminal nao existe
     */
    int SendImageBmpJpgFromFile(int id, String filename, int mode, int loop, int pause);

    /**
     * Envia audio com descricao e preco do produto para o terminal.
     *
     * @param id        ID do terminal
     * @param filename  caminho do arquivo de audio
     * @param prodName  descricao do produto (linha 1)
     * @param prodPrice preco do produto (linha 2)
     * @param duration  duracao do audio em segundos (2 a 7)
     * @param volume    0=Baixo, 1=Medio, 2=Alto, 3=Muito Alto
     * @return {@code 0} = OK, {@code 1} = terminal nao existe
     */
    int SendAudioPrice(int id, String filename, String prodName, String prodPrice, int duration, int volume);

    /**
     * Envia audio com descricao e preco do produto com controle de cor.
     *
     * @param id         ID do terminal
     * @param filename   caminho do arquivo de audio
     * @param colorProd  cor do nome (ver {@link GertecColor})
     * @param prodName   descricao do produto
     * @param colorPrice cor do preco (ver {@link GertecColor})
     * @param prodPrice  preco do produto
     * @param duration   duracao do audio em segundos (2 a 7)
     * @param volume     0=Baixo, 1=Medio, 2=Alto, 3=Muito Alto
     * @return {@code 0} = OK, {@code 1} = terminal nao existe
     */
    int SendAudioPriceColor(int id, String filename, int colorProd, String prodName, int colorPrice, String prodPrice, int duration, int volume);

    // ─── Display — Protocolo 504 ──────────────────────────────────────────────

    /**
     * Preenche a tela do TC504 com uma cor.
     *
     * @param id    ID do terminal
     * @param color cor em hexadecimal para preencher o display
     * @return {@code 0} = OK, {@code 1} = terminal nao existe
     */
    int ClearDisp(int id, short color);

    /**
     * Envia texto para o TC504 com controle de posicao, fonte, tamanho e cor.
     *
     * @param id   ID do terminal
     * @param text estrutura com todas as informacoes de exibicao
     * @return {@code 0} = OK, {@code 1} = terminal nao existe
     * @see NativeTypes.ArgDisplayText
     */
    int SendText_504(int id, NativeTypes.ArgDisplayText text);

    /**
     * Envia imagem para a tela do TC504.
     *
     * @param id      ID do terminal
     * @param paleta  byte[786] com a paleta de cores
     * @param imagem  byte[768000] com os dados de cada pixel
     * @return {@code 0} = OK, {@code 1} = terminal nao existe
     */
    int SendImage_504(int id, byte[] paleta, byte[] imagem);

    /**
     * Exibe uma pre-imagem armazenada na memoria interna do TC504.
     *
     * @param id    ID do terminal
     * @param frame numero da imagem pre-carregada
     * @return {@code 0} = OK, {@code 1} = terminal nao existe
     */
    int LoadImage(int id, int frame);

    /**
     * Configura o tempo que textos e imagens ficam na tela do TC504.
     *
     * @param id   ID do terminal
     * @param time tempo em segundos
     * @return {@code 0} = OK, {@code 1} = terminal nao existe
     */
    int SetTime(int id, short time);

    /** Inicia o loop de propagandas no TC504. */
    int StartLoop(int id);

    /** Para o loop de propagandas no TC504. */
    int StopLoop(int id);

    // ─── Reiniciar ────────────────────────────────────────────────────────────

    /**
     * Reinicia o terminal (protocolo 501).
     * <p>Obrigatorio apos enviar novas configuracoes via {@link #SendConfig}.
     *
     * @param id ID do terminal
     * @return {@code 0} = OK, {@code 1} = terminal nao existe
     */
    int SendRestart(int id);

    /**
     * Reinicia o terminal TC504 (protocolo 504).
     * <p>Obrigatorio apos enviar novas configuracoes via {@link #SendSetup_504}.
     *
     * @param id ID do terminal
     * @return {@code 0} = OK, {@code 1} = terminal nao existe
     */
    int Restart_504(int id);

    // ─── Extras TC504 ─────────────────────────────────────────────────────────

    /**
     * Envia um arquivo para o TC504 (ex: images.cfg).
     * <p>Nome do arquivo: maximo 8 caracteres. Enviar para a pasta correta
     * para evitar problemas no programa interno do terminal.
     *
     * @param id     ID do terminal
     * @param origem nome do arquivo de origem
     * @param dest   caminho de destino no terminal
     * @return {@code 0} = OK, {@code 1} = terminal nao existe
     */
    int SendFile(int id, String origem, String dest);

    /** Recarrega na memoria do TC504 as imagens de propagandas. */
    int ReloadADV(int id);

    /** Apaga todas as imagens de propagandas (pasta c:\images) do TC504. */
    int DeleteADV(int id);

    /** Recarrega na memoria do TC504 as imagens pre-selecionadas. */
    int ReloadPreImage(int id);

    /** Apaga as imagens pre-selecionadas (pasta c:\preimages) do TC504. */
    int DeletePreImage(int id);

    /**
     * Habilita ou desabilita o leitor do TC504.
     *
     * @param id  ID do terminal
     * @param arg {@code 1} = habilita, {@code 0} = desabilita
     * @return {@code 0} = OK, {@code 1} = terminal nao existe
     */
    int SendSetLec(int id, int arg);

    /**
     * Habilita ou desabilita o teclado do TC504.
     *
     * @param id  ID do terminal
     * @param arg {@code 1} = habilita, {@code 0} = desabilita
     * @return {@code 0} = OK, {@code 1} = terminal nao existe
     */
    int SetEnableKey(int id, int arg);
}
