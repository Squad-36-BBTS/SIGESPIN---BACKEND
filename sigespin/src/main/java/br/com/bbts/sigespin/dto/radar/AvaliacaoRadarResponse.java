package br.com.bbts.sigespin.dto.radar;

import br.com.bbts.sigespin.model.entity.AvaliacaoRadar;
import br.com.bbts.sigespin.model.enums.TipoLeituraRadar;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** Leitura do radar no formato {@code AvaliacaoRadar} do frontend. */
public record AvaliacaoRadarResponse(Long id, Long projetoId, TipoLeituraRadar tipoLeitura, BigDecimal scoreNegocio,
        BigDecimal scoreProduto, BigDecimal scoreTime, BigDecimal scoreReceita, LocalDateTime dataAvaliacao) {

    public static AvaliacaoRadarResponse de(AvaliacaoRadar r) {
        return new AvaliacaoRadarResponse(r.getId(), r.getProjeto().getId(), r.getTipoLeitura(), r.getScoreNegocio(),
                r.getScoreProduto(), r.getScoreTime(), r.getScoreReceita(), r.getDataAvaliacao());
    }
}
