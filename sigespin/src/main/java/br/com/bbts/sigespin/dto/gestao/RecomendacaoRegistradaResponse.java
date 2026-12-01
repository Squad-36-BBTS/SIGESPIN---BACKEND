package br.com.bbts.sigespin.dto.gestao;

import br.com.bbts.sigespin.dto.projeto.UsuarioResumoResponse;
import br.com.bbts.sigespin.model.enums.StatusRecomendacao;
import java.time.LocalDateTime;

/**
 * Recomendação com os ids de sempre e, desde 30/11, as pessoas e o projeto já resolvidos, para o
 * Demandante (que não consulta /api/usuarios) ver nomes em vez de ids.
 */
public record RecomendacaoRegistradaResponse(Long id, Long autorId, Long destinatarioId,
        String titulo, String descricao, StatusRecomendacao status, Long projetoId,
        LocalDateTime criadoEm, LocalDateTime encerradoEm, String justificativaEncerramento,
        UsuarioResumoResponse autor, UsuarioResumoResponse destinatario, ProjetoResumo projeto) {

    public record ProjetoResumo(Long id, String titulo) { }
}
