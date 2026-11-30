package br.com.bbts.sigespin.dto.radar;

import br.com.bbts.sigespin.model.enums.TipoLeituraRadar;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

/**
 * Nova leitura do radar, com as notas de 0,00 a 4,00. Sem {@code tipoLeitura}, a primeira leitura do projeto
 * vira INICIAL e as demais ATUAL.
 */
public record RegistrarRadarRequest(
        TipoLeituraRadar tipoLeitura,
        @NotNull @DecimalMin("0.00") @DecimalMax("4.00") @Digits(integer = 1, fraction = 2) BigDecimal negocio,
        @NotNull @DecimalMin("0.00") @DecimalMax("4.00") @Digits(integer = 1, fraction = 2) BigDecimal produto,
        @NotNull @DecimalMin("0.00") @DecimalMax("4.00") @Digits(integer = 1, fraction = 2) BigDecimal time,
        @NotNull @DecimalMin("0.00") @DecimalMax("4.00") @Digits(integer = 1, fraction = 2) BigDecimal receita
) {
    public ScoresRadarRequest notas() {
        return new ScoresRadarRequest(negocio, produto, time, receita);
    }
}
