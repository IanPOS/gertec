package br.com.ianpos.gertec.infrastructure.sankhya;

import br.com.ianpos.gertec.domain.product.Product;
import br.com.ianpos.gertec.domain.product.ProductRepository;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

import java.math.BigDecimal;

/**
 * Stub do ProductRepository — ativo quando o profile "sankhya" NAO esta habilitado.
 *
 * Alterna entre produto com e sem promocao para permitir testar os dois fluxos
 * sem depender do ERP Sankhya OM:
 *   - Barcode com ultimo digito par  -> retorna produto SEM promocao
 *   - Barcode com ultimo digito impar -> retorna produto COM promocao
 */
@Component
@Profile("!sankhya")
public class StubProductRepository implements ProductRepository {

    @Override
    public Mono<Product> findProductByBarcode(String barcode) {
        boolean hasPromo = hasPromotion(barcode);

        if (hasPromo) {
            return Mono.just(new Product(
                    "0",
                    "PRODUTO TESTE",
                    new BigDecimal("12,00".replace(",", ".")),
                    new BigDecimal("7,90".replace(",", "."))
            ));
        } else {
            return Mono.just(new Product(
                    "0",
                    "PRODUTO TESTE",
                    new BigDecimal("12,00".replace(",", "."))
            ));
        }
    }

    private boolean hasPromotion(String barcode) {
        if (barcode == null || barcode.isEmpty()) return false;
        char last = barcode.charAt(barcode.length() - 1);
        return Character.isDigit(last) && (last - '0') % 2 != 0;
    }
}
