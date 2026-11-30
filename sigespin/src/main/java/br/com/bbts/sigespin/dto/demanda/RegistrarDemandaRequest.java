package br.com.bbts.sigespin.dto.demanda;

import jakarta.validation.Valid;
import br.com.bbts.sigespin.dto.radar.ScoresRadarRequest;
import br.com.bbts.sigespin.model.enums.OrigemDemanda;
import jakarta.validation.constraints.*;

/** Dados de entrada do caso de uso; autoria e etapa são definidas pelo servidor. */
public record RegistrarDemandaRequest(
        @NotBlank @Size(max = 255) String titulo,
        @NotBlank String descricaoDor,
        @NotNull @Positive Long areaDemandanteId,
        @NotNull OrigemDemanda origem,
        @Positive Long acaoMobilizacaoId,
        @NotNull @Min(1) @Max(9) Integer trlInicialDeclarado,
        String hipoteseSolucao,
        /** Notas do radar no cadastro (sugeridas pela IA e revisadas); opcional. Viram a leitura INICIAL. */
        @Valid ScoresRadarRequest radarInicial) {

    public RegistrarDemandaRequest(String titulo, String descricaoDor, Long areaDemandanteId, OrigemDemanda origem,
            Long acaoMobilizacaoId, Integer trlInicialDeclarado, String hipoteseSolucao) {
        this(titulo, descricaoDor, areaDemandanteId, origem, acaoMobilizacaoId, trlInicialDeclarado, hipoteseSolucao,
                null);
    }
}
