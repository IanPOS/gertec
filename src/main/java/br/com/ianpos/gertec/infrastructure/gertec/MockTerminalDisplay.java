package br.com.ianpos.gertec.infrastructure.gertec;

import br.com.ianpos.gertec.domain.terminal.BarcodeEvent;
import br.com.ianpos.gertec.domain.terminal.TerminalDisplay;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.annotation.Profile;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

/**
 * Implementacao mock do TerminalDisplay para desenvolvimento local.
 * Ativo somente no profile "dev" — nao requer Linux nem a lib nativa.
 *
 * Simula a leitura de um codigo de barras a cada 15 segundos para
 * permitir testar o fluxo completo (barcode -> ProductRepository -> display)
 * sem nenhum terminal fisico conectado.
 */
@Service
@Profile("dev")
@EnableScheduling
public class MockTerminalDisplay implements TerminalDisplay {

    private static final Logger log = LoggerFactory.getLogger(MockTerminalDisplay.class);

    private static final int    MOCK_TERMINAL_ID = 1;
    private static final String MOCK_BARCODE     = "7891234560001";

    private final ApplicationEventPublisher eventPublisher;

    public MockTerminalDisplay(ApplicationEventPublisher eventPublisher) {
        this.eventPublisher = eventPublisher;
        log.info("MockTerminalDisplay ativo — lib nativa NÃO está sendo usada (profile=dev)");
    }

    @Scheduled(fixedDelay = 15_000, initialDelay = 5_000)
    public void simulateBarcode() {
        log.info("[MOCK] Simulando leitura de barcode: terminal={} barcode={}",
                MOCK_TERMINAL_ID, MOCK_BARCODE);
        eventPublisher.publishEvent(new BarcodeEvent(MOCK_TERMINAL_ID, MOCK_BARCODE));
    }

    @Override
    public void sendProductPrice(int terminalId, String name, String price) {
        log.info("[MOCK] sendProductPrice → terminal={} | {} | {}", terminalId, name, price);
    }

    @Override
    public void sendProductNotFound(int terminalId) {
        log.info("[MOCK] sendProductNotFound → terminal={}", terminalId);
    }

    @Override
    public void sendText(int terminalId, String line1, String line2) {
        log.info("[MOCK] sendText → terminal={} | '{}' | '{}'", terminalId, line1, line2);
    }
}
