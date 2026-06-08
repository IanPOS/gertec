package br.com.ianpos.gertec.domain.product;

import java.math.BigDecimal;

/**
 * Produto retornado pela consulta de preco.
 *
 * @param code        codigo interno do produto (CODPROD)
 * @param description descricao do produto (DESCRPROD)
 * @param price       preco de venda (VLRVENDA)
 * @param promoPrice  preco promocional — null quando nao ha promocao ativa
 */
public record Product(
        String     code,
        String     description,
        BigDecimal price,
        BigDecimal promoPrice
) {
    public Product(String code, String description, BigDecimal price) {
        this(code, description, price, null);
    }

    public boolean hasPromotion() {
        return promoPrice != null && promoPrice.compareTo(BigDecimal.ZERO) > 0;
    }
}
