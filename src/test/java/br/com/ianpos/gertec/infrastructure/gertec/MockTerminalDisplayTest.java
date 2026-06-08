package br.com.ianpos.gertec.infrastructure.gertec;

import br.com.ianpos.gertec.domain.terminal.BarcodeEvent;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class MockTerminalDisplayTest {

    @Mock
    ApplicationEventPublisher eventPublisher;

    @InjectMocks
    MockTerminalDisplay mockTerminalDisplay;

    @Test
    void simulateBarcode_devePublicarBarcodeEvent() {
        mockTerminalDisplay.simulateBarcode();

        ArgumentCaptor<BarcodeEvent> captor = ArgumentCaptor.forClass(BarcodeEvent.class);
        verify(eventPublisher).publishEvent(captor.capture());

        BarcodeEvent event = captor.getValue();
        assertThat(event.terminalId()).isEqualTo(1);
        assertThat(event.barcode()).isNotBlank();
    }

    @Test
    void sendProductPrice_naoDeveLancarExcecao() {
        mockTerminalDisplay.sendProductPrice(1, "Produto Teste", "R$ 9,99");
    }

    @Test
    void sendProductNotFound_naoDeveLancarExcecao() {
        mockTerminalDisplay.sendProductNotFound(1);
    }
}
