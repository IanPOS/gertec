package br.com.ianpos.gertec.application;

import br.com.ianpos.gertec.domain.product.Product;
import br.com.ianpos.gertec.domain.product.ProductRepository;
import br.com.ianpos.gertec.domain.terminal.BarcodeEvent;
import br.com.ianpos.gertec.domain.terminal.TerminalDisplay;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import reactor.core.publisher.Mono;

import java.math.BigDecimal;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ProductQueryServiceTest {

    @Mock ProductRepository productRepository;
    @Mock TerminalDisplay   terminalDisplay;

    @InjectMocks
    ProductQueryService productQueryService;

    @Test
    void onBarcodeEvent_produtoEncontrado_deveChamarSendProductPrice() {
        var produto = new Product("123", "Arroz 5kg", new BigDecimal("12.90"));
        when(productRepository.findProductByBarcode("7891234560001"))
                .thenReturn(Mono.just(produto));

        productQueryService.onBarcodeEvent(new BarcodeEvent(1, "7891234560001"));

        verify(terminalDisplay).sendProductPrice(eq(1), eq("Arroz 5kg"), eq("R$ 12,90"));
        verify(terminalDisplay, never()).sendProductNotFound(anyInt());
    }

    @Test
    void onBarcodeEvent_produtoNaoEncontrado_deveChamarSendProductNotFound() {
        when(productRepository.findProductByBarcode("0000000000000"))
                .thenReturn(Mono.empty());

        productQueryService.onBarcodeEvent(new BarcodeEvent(1, "0000000000000"));

        verify(terminalDisplay).sendProductNotFound(1);
        verify(terminalDisplay, never()).sendProductPrice(anyInt(), anyString(), anyString());
    }

    @Test
    void onBarcodeEvent_erroComunicacao_deveChamarSendProductNotFound() {
        when(productRepository.findProductByBarcode(anyString()))
                .thenReturn(Mono.error(new RuntimeException("timeout")));

        productQueryService.onBarcodeEvent(new BarcodeEvent(1, "7891234560001"));

        verify(terminalDisplay).sendProductNotFound(1);
    }
}
