package br.com.ianpos.gertec.domain.terminal;

/**
 * Port de saida para comunicacao com os terminais de consulta de preco.
 *
 * Implementacoes:
 *   - GertecTerminalDisplay  -> profile "prod" (usa libTCgertec_x64.so via JNA)
 *   - MockTerminalDisplay    -> profile "dev"  (simula eventos sem a lib nativa)
 */
public interface TerminalDisplay {

    /**
     * Envia nome e preco de um produto para o display do terminal.
     *
     * @param terminalId ID do terminal de destino
     * @param name       descricao do produto (linha 1)
     * @param price      preco formatado (linha 2), ex: "R$ 12,90"
     */
    void sendProductPrice(int terminalId, String name, String price);

    /**
     * Exibe a mensagem padrao de produto nao encontrado no terminal.
     *
     * @param terminalId ID do terminal de destino
     */
    void sendProductNotFound(int terminalId);

    /**
     * Envia texto livre para as duas linhas do display.
     * Usado para exibir promocoes, mensagens customizadas, etc.
     *
     * @param terminalId ID do terminal de destino
     * @param line1      texto da linha 1 (max ~20 caracteres)
     * @param line2      texto da linha 2 (max ~20 caracteres)
     */
    void sendText(int terminalId, String line1, String line2);
}
