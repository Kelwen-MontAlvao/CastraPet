package br.com.castrapet.security;

import br.com.castrapet.repository.UsuarioRepository;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/**
 * Revalida a sessão a cada chamada da API: se o usuário foi desativado, removido ou teve o perfil
 * alterado pelo administrador, a sessão é encerrada. Instanciado diretamente na cadeia de segurança
 * (não é um bean) para não ser registrado duas vezes.
 */
public class SessaoAtivaFilter extends OncePerRequestFilter {

    private final UsuarioRepository usuarios;

    public SessaoAtivaFilter(UsuarioRepository usuarios) {
        this.usuarios = usuarios;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return !request.getRequestURI().startsWith("/api/");
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getPrincipal() instanceof UsuarioPrincipal p) {
            boolean valido = usuarios.findById(p.getId())
                    .map(u -> u.isAtivo() && u.getPerfil() == p.getPerfil())
                    .orElse(false);
            if (!valido) {
                SecurityContextHolder.clearContext();
                HttpSession sessao = request.getSession(false);
                if (sessao != null) {
                    sessao.invalidate();
                }
            }
        }
        chain.doFilter(request, response);
    }
}
