package br.com.bbts.sigespin.dto.radar;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

/**
 * As quatro notas do radar, de 0,00 a 4,00. Mesmo formato do {@code scoresRadar} devolvido pela IA,
 * para o frontend repassar a sugestão sem conversão.
 */
public record ScoresRadarRequest(
        @NotNull @DecimalMin("0.00") @DecimalMax("4.00") @Digits(integer = 1, fraction = 2) BigDecimal negocio,
        @NotNull @DecimalMin("0.00") @DecimalMax("4.00") @Digits(integer = 1, fraction = 2) BigDecimal produto,
        @NotNull @DecimalMin("0.00") @DecimalMax("4.00") @Digits(integer = 1, fraction = 2) BigDecimal time,
        @NotNull @DecimalMin("0.00") @DecimalMax("4.00") @Digits(integer = 1, fraction = 2) BigDecimal receita
) { }
