package br.com.castrapet.web;

import br.com.castrapet.domain.Perfil;
import br.com.castrapet.dto.Dtos.AlterarAtivoRequest;
import br.com.castrapet.dto.Dtos.CriarUsuarioRequest;
import br.com.castrapet.dto.Dtos.ResumoResponse;
import br.com.castrapet.dto.Dtos.UsuarioResponse;
import br.com.castrapet.security.UsuarioPrincipal;
import br.com.castrapet.service.AgendamentoService;
import br.com.castrapet.service.UsuarioService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Painel do administrador: indicadores e gestão de usuários (veterinários e administradores). */
@RestController
@RequestMapping("/api/admin")
public class AdminController {

    private final UsuarioService usuarios;
    private final AgendamentoService agendamentos;

    public AdminController(UsuarioService usuarios, AgendamentoService agendamentos) {
        this.usuarios = usuarios;
        this.agendamentos = agendamentos;
    }

    @GetMapping("/resumo")
    public ResumoResponse resumo() {
        return agendamentos.resumo();
    }

    @GetMapping("/usuarios")
    public List<UsuarioResponse> listar(@RequestParam(required = false) Perfil perfil) {
        return usuarios.listar(perfil);
    }

    @PostMapping("/usuarios")
    @ResponseStatus(HttpStatus.CREATED)
    public UsuarioResponse criar(@Valid @RequestBody CriarUsuarioRequest req) {
        return usuarios.criar(req);
    }

    @PatchMapping("/usuarios/{id}/ativo")
    public UsuarioResponse alterarAtivo(@AuthenticationPrincipal UsuarioPrincipal p, @PathVariable Long id,
                                        @Valid @RequestBody AlterarAtivoRequest req) {
        return usuarios.alterarAtivo(p.getId(), id, req.ativo());
    }
}
