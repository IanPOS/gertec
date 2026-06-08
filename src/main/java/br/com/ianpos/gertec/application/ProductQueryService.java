package br.com.ianpos.gertec.application;

import br.com.ianpos.gertec.domain.product.Product;
import br.com.ianpos.gertec.domain.product.ProductRepository;
import br.com.ianpos.gertec.domain.terminal.BarcodeEvent;
import br.com.ianpos.gertec.domain.terminal.TerminalDisplay;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.regex.Pattern;

/**
 * Orquestra o fluxo principal de consulta de preco:
 *   BarcodeEvent -> ProductRepository -> TerminalDisplay (sendProductPrice, sendText ou sendProductNotFound)
 */
@Service
public class ProductQueryService {

    private static final Logger log = LoggerFactory.getLogger(ProductQueryService.class);

    /** Limite de caracteres por linha no display do terminal. */
    private static final int DISPLAY_LINE_MAX = 20;

    /** Prefixo de classificacao Sankhya: "03.16 - ", "01.020 - ", etc. */
    private static final Pattern DESC_PREFIX = Pattern.compile("^\\d{2}\\.\\d{3}\\s*-\\s*");

    private final TerminalDisplay terminalDisplay;
    private final ProductRepository productRepository;

    public ProductQueryService(TerminalDisplay terminalDisplay, ProductRepository productRepository) {
        this.terminalDisplay = terminalDisplay;
        this.productRepository = productRepository;
    }

    @EventListener
    public void onBarcodeEvent(BarcodeEvent event) {
        productRepository.findProductByBarcode(event.barcode())
                .doOnNext(product -> displayProduct(event.terminalId(), product))
                .switchIfEmpty(Mono.fromRunnable(() -> {
                    log.info("Produto não encontrado → terminal={} barcode={}",
                            event.terminalId(), event.barcode());
                    terminalDisplay.sendProductNotFound(event.terminalId());
                }))
                .onErrorResume(error -> {
                    log.error("Erro ao consultar produto → terminal={} barcode={} erro={}",
                            event.terminalId(), event.barcode(), error.getMessage());
                    terminalDisplay.sendProductNotFound(event.terminalId());
                    return Mono.empty();
                })
                .subscribe();
    }

    private void displayProduct(int terminalId, Product product) {
        String cleanName = cleanDescription(product.description());

        if (product.hasPromotion()) {
            String name  = truncate(cleanName, DISPLAY_LINE_MAX);
            String promo = "PROMO " + formatPrice(product.promoPrice());
            log.info("Promoção encontrada → terminal={} descricao='{}' promo={}",
                    terminalId, cleanName, promo);
            terminalDisplay.sendText(terminalId, name, promo);
        } else {
            String price = formatPrice(product.price());
            log.info("Produto encontrado → terminal={} descricao='{}' preco={}",
                    terminalId, cleanName, price);
            terminalDisplay.sendProductPrice(terminalId, cleanName, price);
        }
    }

    private String formatPrice(BigDecimal value) {
        if (value == null) return "";
        return "R$ " + value.setScale(2, RoundingMode.HALF_UP)
                            .toPlainString()
                            .replace(".", ",");
    }

    private static String cleanDescription(String description) {
        if (description == null) return "";
        return DESC_PREFIX.matcher(description).replaceFirst("").trim();
    }

    private String truncate(String text, int max) {
        if (text == null) return "";
        return text.length() <= max ? text : text.substring(0, max);
    }
}
