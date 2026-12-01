package br.com.bbts.sigespin.dto.kanban;

import br.com.bbts.sigespin.dto.projeto.UsuarioResumoResponse;
import java.time.LocalDateTime;

/** Notificação no formato {@code Notificacao} do frontend: com o título do projeto e quem fez a movimentação. */
public record NotificacaoKanbanResponse(Long id, Long movimentacaoId, Long projetoId,
        String mensagem, LocalDateTime criadaEm, String projetoTitulo, UsuarioResumoResponse autor) {
}
