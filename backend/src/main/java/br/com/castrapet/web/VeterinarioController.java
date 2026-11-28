package br.com.castrapet.web;

import br.com.castrapet.domain.StatusAgendamento;
import br.com.castrapet.dto.Dtos.AgendamentoResponse;
import br.com.castrapet.dto.Dtos.FinalizarAtendimentoRequest;
import br.com.castrapet.security.UsuarioPrincipal;
import br.com.castrapet.service.AgendamentoService;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

/** Painel do veterinário: fila de atendimento e registro do procedimento. */
@RestController
@RequestMapping("/api/vet")
public class VeterinarioController {

    private final AgendamentoService service;

    public VeterinarioController(AgendamentoService service) {
        this.service = service;
    }

    @GetMapping("/agendamentos")
    public List<AgendamentoResponse> fila(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate data,
            @RequestParam(required = false) StatusAgendamento status) {
        return service.fila(data, status);
    }

    @PostMapping("/agendamentos/{id}/iniciar")
    public AgendamentoResponse iniciar(@AuthenticationPrincipal UsuarioPrincipal p, @PathVariable Long id) {
        return service.iniciar(p.getId(), id);
    }

    @PostMapping("/agendamentos/{id}/finalizar")
    public AgendamentoResponse finalizar(@AuthenticationPrincipal UsuarioPrincipal p, @PathVariable Long id,
                                         @Valid @RequestBody FinalizarAtendimentoRequest req) {
        return service.finalizar(p.getId(), id, req);
    }
}
