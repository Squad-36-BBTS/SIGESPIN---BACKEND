package br.com.bbts.sigespin.controller;

import br.com.bbts.sigespin.dto.radar.AvaliacaoRadarResponse;
import br.com.bbts.sigespin.dto.radar.RegistrarRadarRequest;
import br.com.bbts.sigespin.service.AvaliacaoRadarService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Leituras do radar do projeto. Lista da mais recente para a mais antiga. */
@RestController
@RequestMapping("/api/projetos/{projetoId}/avaliacoes-radar")
public class AvaliacaoRadarController {
    private final AvaliacaoRadarService radar;

    public AvaliacaoRadarController(AvaliacaoRadarService radar) {
        this.radar = radar;
    }

    @GetMapping
    @PreAuthorize("isAuthenticated()")
    public List<AvaliacaoRadarResponse> listar(@PathVariable("projetoId") Long projetoId) {
        return radar.listar(projetoId);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('ANALISTA', 'ESPECIALISTA')")
    public AvaliacaoRadarResponse registrar(@PathVariable("projetoId") Long projetoId,
            @Valid @RequestBody RegistrarRadarRequest entrada) {
        return radar.registrar(projetoId, entrada);
    }
}
