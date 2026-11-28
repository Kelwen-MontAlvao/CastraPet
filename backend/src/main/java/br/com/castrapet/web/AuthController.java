package br.com.castrapet.web;

import br.com.castrapet.dto.Dtos.CadastroRequest;
import br.com.castrapet.dto.Dtos.LoginRequest;
import br.com.castrapet.dto.Dtos.UsuarioResponse;
import br.com.castrapet.security.LoginAttemptService;
import br.com.castrapet.security.UsuarioPrincipal;
import br.com.castrapet.service.UsuarioService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private static final Logger log = LoggerFactory.getLogger(AuthController.class);
    private static final String MSG_LOGIN_INVALIDO = "E-mail ou senha inválidos.";

    private final AuthenticationManager authManager;
    private final LoginAttemptService tentativas;
    private final UsuarioService usuarioService;
    private final HttpSessionSecurityContextRepository contextRepo = new HttpSessionSecurityContextRepository();

    public AuthController(AuthenticationManager authManager, LoginAttemptService tentativas,
                          UsuarioService usuarioService) {
        this.authManager = authManager;
        this.tentativas = tentativas;
        this.usuarioService = usuarioService;
    }

    /** O cookie de CSRF é HttpOnly; o front obtém o token por aqui e o envia no header X-XSRF-TOKEN. */
    @GetMapping("/csrf")
    public Map<String, String> csrf(CsrfToken token) {
        return Map.of("headerName", token.getHeaderName(), "token", token.getToken());
    }

    @PostMapping("/cadastro")
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, String> cadastro(@Valid @RequestBody CadastroRequest req) {
        usuarioService.cadastrarTutor(req);
        return Map.of("message", "Cadastro realizado com sucesso.");
    }

    @PostMapping("/login")
    public ResponseEntity<UsuarioResponse> login(@Valid @RequestBody LoginRequest req,
                                                 HttpServletRequest request, HttpServletResponse response) {
        String email = UsuarioService.normalizarEmail(req.email());
        String ip = request.getRemoteAddr();

        if (tentativas.bloqueado(email, ip)) {
            log.warn("Login bloqueado por excesso de tentativas");
            throw new NegocioException(HttpStatus.TOO_MANY_REQUESTS,
                    "Muitas tentativas. Aguarde alguns minutos e tente novamente.");
        }

        Authentication auth;
        try {
            auth = authManager.authenticate(UsernamePasswordAuthenticationToken.unauthenticated(email, req.senha()));
        } catch (AuthenticationException e) {
            // mesma resposta para usuário inexistente, senha errada ou conta desativada
            tentativas.falha(email, ip);
            log.warn("Falha de autenticação");
            throw new NegocioException(HttpStatus.UNAUTHORIZED, MSG_LOGIN_INVALIDO);
        }
        tentativas.sucesso(email, ip);

        // evita fixação de sessão: troca o ID se já havia sessão
        if (request.getSession(false) != null) {
            request.changeSessionId();
        } else {
            request.getSession(true);
        }
        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(auth);
        SecurityContextHolder.setContext(context);
        contextRepo.saveContext(context, request, response);

        UsuarioPrincipal p = (UsuarioPrincipal) auth.getPrincipal();
        log.info("Login realizado");
        return ResponseEntity.ok(respostaDe(p));
    }

    @GetMapping("/me")
    public UsuarioResponse me(Authentication auth) {
        return respostaDe((UsuarioPrincipal) auth.getPrincipal());
    }

    private static UsuarioResponse respostaDe(UsuarioPrincipal p) {
        return new UsuarioResponse(p.getId(), p.getNome(), p.getEmail(), p.getPerfil(), p.getCrmv(), true, null);
    }
}
