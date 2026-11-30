package br.com.bbts.sigespin.repository.kanban;

import br.com.bbts.sigespin.model.entity.NotificacaoKanban;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface NotificacaoKanbanRepository extends JpaRepository<NotificacaoKanban, Long> {

    // Movimentação, projeto e autor na mesma consulta: a resposta mostra o título e quem moveu.
    @Override
    @EntityGraph(attributePaths = {"movimentacao", "movimentacao.projeto", "movimentacao.autor"})
    Page<NotificacaoKanban> findAll(Pageable pagina);
}
