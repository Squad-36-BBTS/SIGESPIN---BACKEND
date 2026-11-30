package br.com.bbts.sigespin.service;

import br.com.bbts.sigespin.dto.radar.AvaliacaoRadarResponse;
import br.com.bbts.sigespin.dto.radar.RegistrarRadarRequest;
import br.com.bbts.sigespin.dto.radar.ScoresRadarRequest;
import br.com.bbts.sigespin.exception.RecursoNaoEncontradoException;
import br.com.bbts.sigespin.model.entity.AvaliacaoRadar;
import br.com.bbts.sigespin.model.entity.Projeto;
import br.com.bbts.sigespin.model.enums.PerfilUsuario;
import br.com.bbts.sigespin.model.enums.TipoLeituraRadar;
import br.com.bbts.sigespin.repository.analise.AvaliacaoRadarRepository;
import br.com.bbts.sigespin.repository.portfolio.ProjetoRepository;
import br.com.bbts.sigespin.security.UsuarioAtualService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Leituras do radar (negócio, produto, time e receita, de 0 a 4). A leitura INICIAL é única por projeto e
 * nasce no cadastro (notas sugeridas pela IA e revisadas pelo Demandante) ou na primeira avaliação; as
 * seguintes são ATUAL. O painel compara a média das iniciais com a leitura mais recente de cada projeto.
 */
@Service
@Validated
public class AvaliacaoRadarService {
    private final AvaliacaoRadarRepository leituras;
    private final ProjetoRepository projetos;
    private final UsuarioAtualService usuarioAtual;

    public AvaliacaoRadarService(AvaliacaoRadarRepository leituras, ProjetoRepository projetos,
            UsuarioAtualService usuarioAtual) {
        this.leituras = leituras;
        this.projetos = projetos;
        this.usuarioAtual = usuarioAtual;
    }

    @Transactional
    @PreAuthorize("hasAnyRole('ANALISTA', 'ESPECIALISTA')")
    public AvaliacaoRadarResponse registrar(@NotNull @Positive Long projetoId,
            @NotNull @Valid RegistrarRadarRequest entrada) {
        usuarioAtual.exigirUmDosPerfis(PerfilUsuario.ANALISTA, PerfilUsuario.ESPECIALISTA);
        Projeto projeto = projetos.findAtivoParaAtualizacao(projetoId)
                .orElseThrow(() -> new RegraNegocioException("Projeto não encontrado ou arquivado."));
        return AvaliacaoRadarResponse.de(gravar(projeto, entrada.notas(), entrada.tipoLeitura()));
    }

    @Transactional(readOnly = true)
    @PreAuthorize("isAuthenticated()")
    public List<AvaliacaoRadarResponse> listar(@NotNull @Positive Long projetoId) {
        usuarioAtual.obterAtivo();
        if (!projetos.existsById(projetoId)) throw new RecursoNaoEncontradoException("Projeto não encontrado.");
        return leituras.findByProjetoIdOrderByDataAvaliacaoDesc(projetoId).stream()
                .map(AvaliacaoRadarResponse::de).toList();
    }

    /**
     * Grava a leitura dentro da transação de quem chama (cadastro, avaliação de TRL ou esta rota).
     * Sem tipo, vira INICIAL se o projeto ainda não tem uma, senão ATUAL.
     */
    public AvaliacaoRadar gravar(Projeto projeto, ScoresRadarRequest notas, TipoLeituraRadar tipo) {
        boolean temInicial = leituras.findByProjetoIdAndTipoLeitura(projeto.getId(), TipoLeituraRadar.INICIAL)
                .isPresent();
        TipoLeituraRadar efetivo = tipo != null ? tipo : (temInicial ? TipoLeituraRadar.ATUAL : TipoLeituraRadar.INICIAL);
        if (efetivo == TipoLeituraRadar.INICIAL && temInicial) {
            throw new RegraNegocioException("O projeto já tem a leitura inicial do radar; registre uma leitura ATUAL.");
        }
        AvaliacaoRadar leitura = new AvaliacaoRadar();
        leitura.setProjeto(projeto);
        leitura.setTipoLeitura(efetivo);
        leitura.setScoreNegocio(notas.negocio());
        leitura.setScoreProduto(notas.produto());
        leitura.setScoreTime(notas.time());
        leitura.setScoreReceita(notas.receita());
        leitura.setDataAvaliacao(LocalDateTime.now());
        return leituras.saveAndFlush(leitura);
    }
}
