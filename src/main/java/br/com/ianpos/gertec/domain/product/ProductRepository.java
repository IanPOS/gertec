package br.com.ianpos.gertec.domain.product;

import reactor.core.publisher.Mono;

/**
 * Port de saida para consulta de produtos por codigo de barras.
 *
 * Implementacoes:
 *   - SankhyaProductRepository  -> profile "sankhya" (ERP real via WebClient)
 *   - StubProductRepository     -> profile "!sankhya" (mock para dev/teste)
 */
public interface ProductRepository {

    /**
     * Consulta um produto pelo codigo de barras.
     *
     * @param barcode codigo de barras lido pelo terminal
     * @return Mono com o produto encontrado, ou Mono.empty() se nao existir
     */
    Mono<Product> findProductByBarcode(String barcode);
}
