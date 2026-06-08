package br.com.ianpos.gertec.infrastructure.gertec;

import br.com.ianpos.gertec.domain.terminal.BarcodeEvent;
import br.com.ianpos.gertec.domain.terminal.CardEvent;
import br.com.ianpos.gertec.domain.terminal.TerminalDisplay;
import br.com.ianpos.gertec.infrastructure.config.GertecProperties;
import br.com.ianpos.gertec.infrastructure.gertec.lib.GertecCmd;
import br.com.ianpos.gertec.infrastructure.gertec.lib.LibTCGertec;
import br.com.ianpos.gertec.infrastructure.gertec.lib.NativeTypes;
import com.sun.jna.Memory;
import com.sun.jna.ptr.IntByReference;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Implementacao real do TerminalDisplay.
 * Carrega a libTCgertec_x64.so via JNA e gerencia o polling de eventos.
 *
 * Ativo somente no profile "prod" — requer Linux x64 com a lib instalada.
 */
@Service
@Profile("prod")
public class GertecTerminalDisplay implements TerminalDisplay {

    private static final Logger log = LoggerFactory.getLogger(GertecTerminalDisplay.class);

    private final LibTCGertec              lib;
    private final ApplicationEventPublisher eventPublisher;
    private final GertecProperties          props;

    private volatile boolean running = false;
    private Thread serverThread;
    private Thread poll501Thread;
    private Thread poll504Thread;
    private Thread monitorThread;

    private int lastKnownTc504Count = 0;
    private final Set<Integer> configuredTerminals = ConcurrentHashMap.newKeySet();

    public GertecTerminalDisplay(ApplicationEventPublisher eventPublisher, GertecProperties props) {
        this.eventPublisher = eventPublisher;
        this.props          = props;
        this.lib            = com.sun.jna.Native.load("TCgertec", LibTCGertec.class);
        log.info("libTCgertec carregada via JNA");
    }

    @PostConstruct
    public void start() {
        running = true;

        serverThread = new Thread(lib::StartServer, "gertec-server");
        serverThread.setDaemon(true);
        serverThread.start();

        poll501Thread = new Thread(this::pollLoop501, "gertec-poll-501");
        poll501Thread.setDaemon(true);
        poll501Thread.start();

        poll504Thread = new Thread(this::pollLoop504, "gertec-poll-504");
        poll504Thread.setDaemon(true);
        poll504Thread.start();

        monitorThread = new Thread(this::monitorLoop, "gertec-monitor");
        monitorThread.setDaemon(true);
        monitorThread.start();

        log.info("GertecTerminalDisplay iniciado — porta 6500, intervalo={}ms", props.pollingIntervalMs());
    }

    @PreDestroy
    public void stop() {
        running = false;
        if (poll501Thread != null) poll501Thread.interrupt();
        if (poll504Thread != null) poll504Thread.interrupt();
        if (monitorThread != null) monitorThread.interrupt();
        log.info("GertecTerminalDisplay encerrado");
    }

    /**
     * Polling de eventos do protocolo 501 (TC500/501/502/505/Busca Preco).
     * O buffer retornado por CheckCMD contem o tipo de evento como prefixo da string.
     */
    private void pollLoop501() {
        byte[] buffer = new byte[512];

        try { Thread.sleep(3000); } catch (InterruptedException e) { Thread.currentThread().interrupt(); return; }

        while (running && !Thread.currentThread().isInterrupted()) {
            try {
                Arrays.fill(buffer, (byte) 0);
                int termId = lib.CheckCMD(buffer);
                if (termId >= 0) handle501(termId, buffer);

                Thread.sleep(props.pollingIntervalMs());

            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            } catch (Exception e) {
                log.error("[501] erro no poll: {}", e.getMessage(), e);
                try { Thread.sleep(props.pollingIntervalMs()); } catch (InterruptedException ie) { Thread.currentThread().interrupt(); }
            }
        }
    }

    /**
     * Polling de eventos do protocolo 504 (TC504).
     * Retorno e tratado por {@link #handle504} conforme o codigo do comando.
     */
    private void pollLoop504() {
        IntByReference id  = new IntByReference();
        IntByReference cmd = new IntByReference();

        try { Thread.sleep(3000); } catch (InterruptedException e) { Thread.currentThread().interrupt(); return; }

        while (running && !Thread.currentThread().isInterrupted()) {
            try {
                int r = lib.CheckCMD_504(id, cmd);
                if (r == 1) {
                    handle504(id.getValue(), cmd.getValue());
                } else {
                    Thread.sleep(props.pollingIntervalMs());
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            } catch (Exception e) {
                log.error("[504] erro no poll: {}", e.getMessage(), e);
                try { Thread.sleep(props.pollingIntervalMs()); } catch (InterruptedException ie) { Thread.currentThread().interrupt(); }
            }
        }
    }

    /**
     * Monitora terminais TC504 conectados via GetTabConec a cada 10 segundos.
     *
     * <p>GetTabConec rastreia apenas terminais TC504 (protocolo 504).
     * Terminais protocolo 501 (TC500/501/502/505/Busca Preco) sao detectados via CheckCMD.
     *
     * <p>Layout real do struct (confirmado por sentinel scan em campo):
     * NumTerm (int) = offset 0, name[MAX_TC][20] = offset 2400, struct size = 3200 bytes.
     * Memory(4096) garante margem segura contra overflow com a lib nativa.
     */
    private void monitorLoop() {
        Memory buf = new Memory(4096);

        while (running && !Thread.currentThread().isInterrupted()) {
            try {
                buf.clear();
                lib.GetTabConec(buf);

                int count = buf.getInt(0);
                if (count < 0 || count > 100) count = 0;

                if (count != lastKnownTc504Count) {
                    if (count == 0) log.info("TC504: nenhum terminal conectado");
                    else            log.info("TC504: {} terminal(is) conectado(s)", count);
                    lastKnownTc504Count = count;
                }

                Thread.sleep(10_000);

            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            } catch (Exception e) {
                log.error("Erro no monitor TC504: {}", e.getMessage(), e);
                try { Thread.sleep(10_000); } catch (InterruptedException ie) { Thread.currentThread().interrupt(); }
            }
        }
    }

    private void handle504(int terminalId, int cmd) {
        switch (cmd) {

            case GertecCmd.BARCODE -> {
                byte[] buf = new byte[256];
                lib.ReceiveBAR(terminalId, buf);
                String barcode = toStr(buf);
                log.info("BARCODE [terminal={}] → '{}'", terminalId, barcode);
                eventPublisher.publishEvent(new BarcodeEvent(terminalId, barcode));
            }

            case GertecCmd.MCR -> {
                byte[] t1 = new byte[128];
                byte[] t2 = new byte[128];
                lib.ReceiveMCR(terminalId, t1, t2);
                log.info("MCR [terminal={}] track1='{}'", terminalId, toStr(t1));
                eventPublisher.publishEvent(new CardEvent(terminalId, toStr(t1), toStr(t2)));
            }

            case GertecCmd.RESTARTED ->
                log.info("Terminal reiniciado [terminal={}]", terminalId);

            case GertecCmd.CONFIG_RECEIVED ->
                log.info("Configurações recebidas [terminal={}]", terminalId);

            case GertecCmd.TEXT_RECEIVED ->
                log.debug("Texto confirmado [terminal={}]", terminalId);

            case GertecCmd.IMAGE_RECEIVED ->
                log.debug("Imagem confirmada [terminal={}]", terminalId);

            default ->
                log.debug("Evento TC504 [terminal={}] cmd={}", terminalId, cmd);
        }
    }

    private void handle501(int terminalId, byte[] buffer) {
        String msg = toStr(buffer);
        if (msg.isEmpty()) return;

        if (msg.startsWith("+")) {
            String barcode = msg.substring(1);
            log.info("BARCODE [terminal={}] → '{}'", terminalId, barcode);
            eventPublisher.publishEvent(new BarcodeEvent(terminalId, barcode));

        } else if (msg.startsWith("#") && msg.length() > 1 && Character.isDigit(msg.charAt(1))) {
            String barcode = msg.substring(1);
            log.info("BARCODE [terminal={}] → '{}'", terminalId, barcode);
            eventPublisher.publishEvent(new BarcodeEvent(terminalId, barcode));

        } else if (msg.startsWith("#queryprocessfailure")) {
            log.warn("Terminal [{}]: timeout de consulta — resposta não chegou a tempo", terminalId);

        } else if (msg.startsWith("#img_ok")) {
            log.debug("Imagem enviada [terminal={}]", terminalId);

        } else if (msg.startsWith("#img_error")) {
            log.warn("Falha ao enviar imagem [terminal={}]", terminalId);

        } else if (msg.startsWith("#restartsoft_ok")) {
            log.info("Terminal reiniciado [terminal={}]", terminalId);

        } else {
            log.info("Terminal conectado [id={}] tipo='{}'", terminalId, msg);
            configureTerminalDisplayTime(terminalId);
        }
    }

    /**
     * Configura o tempo de exibicao do display na primeira conexao de cada terminal.
     * Le a config atual (para nao sobrescrever campos em branco), altera o campo time
     * e reinicia o terminal para aplicar.
     */
    private void configureTerminalDisplayTime(int terminalId) {
        if (!configuredTerminals.add(terminalId)) return;

        int desiredTime = props.displayTimeSeconds();

        try {
            lib.SendGetConfig(terminalId);
            Thread.sleep(500);

            NativeTypes.Config config = new NativeTypes.Config();
            int r = lib.GetConfig(terminalId, config);
            if (r != 0) {
                log.warn("Falha ao ler config [terminal={}] result={}", terminalId, r);
                return;
            }

            if (config.time == desiredTime) {
                log.debug("Display time já é {}s [terminal={}]", desiredTime, terminalId);
                return;
            }

            config.time = desiredTime;
            lib.SendConfig(terminalId, config);
            lib.SendRestart(terminalId);
            log.info("Display time atualizado [terminal={}] → {}s (reiniciando terminal)",
                    terminalId, desiredTime);

        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } catch (Exception e) {
            log.error("Erro ao configurar display time [terminal={}]: {}", terminalId, e.getMessage());
            configuredTerminals.remove(terminalId);
        }
    }

    @Override
    public void sendProductPrice(int terminalId, String name, String price) {
        int result = lib.SendProductPrice(terminalId, name, price);
        if (result == 0) log.info("sendProductPrice OK [terminal={}] '{}'  {}", terminalId, name, price);
        else             log.warn("sendProductPrice FALHOU result={} [terminal={}]", result, terminalId);
    }

    @Override
    public void sendProductNotFound(int terminalId) {
        int result = lib.SendProductNotFound(terminalId);
        if (result == 0) log.info("sendProductNotFound OK [terminal={}]", terminalId);
        else             log.warn("sendProductNotFound FALHOU result={} [terminal={}]", result, terminalId);
    }

    @Override
    public void sendText(int terminalId, String line1, String line2) {
        int result = lib.SendText(terminalId, line1, line2, 0);
        if (result == 0) log.info("sendText OK [terminal={}] '{}' / '{}'", terminalId, line1, line2);
        else             log.warn("sendText FALHOU result={} [terminal={}]", result, terminalId);
    }

    private static String toStr(byte[] buf) {
        String s = new String(buf, StandardCharsets.UTF_8);
        int nullIdx = s.indexOf('\0');
        return (nullIdx >= 0 ? s.substring(0, nullIdx) : s).trim();
    }
}
