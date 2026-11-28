package br.com.castrapet.web;

import br.com.castrapet.dto.Dtos.AgendamentoRequest;
import br.com.castrapet.dto.Dtos.AgendamentoResponse;
import br.com.castrapet.dto.Dtos.VagasResponse;
import br.com.castrapet.security.UsuarioPrincipal;
import br.com.castrapet.service.AgendamentoService;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

/** Área do tutor: só enxerga e altera os próprios agendamentos. */
@RestController
@RequestMapping("/api/tutor")
public class TutorController {

    private final AgendamentoService service;

    public TutorController(AgendamentoService service) {
        this.service = service;
    }

    @GetMapping("/agendamentos")
    public List<AgendamentoResponse> listar(@AuthenticationPrincipal UsuarioPrincipal p) {
        return service.listarDoTutor(p.getId());
    }

    @PostMapping("/agendamentos")
    @ResponseStatus(HttpStatus.CREATED)
    public AgendamentoResponse criar(@AuthenticationPrincipal UsuarioPrincipal p,
                                     @Valid @RequestBody AgendamentoRequest req) {
        return service.criar(p.getId(), req);
    }

    @PostMapping("/agendamentos/{id}/cancelar")
    public AgendamentoResponse cancelar(@AuthenticationPrincipal UsuarioPrincipal p, @PathVariable Long id) {
        return service.cancelar(p.getId(), id);
    }

    @GetMapping("/vagas")
    public VagasResponse vagas(@RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate data) {
        return service.vagas(data);
    }
}
