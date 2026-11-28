package br.com.castrapet.service;

import br.com.castrapet.domain.Perfil;
import br.com.castrapet.domain.Usuario;
import br.com.castrapet.dto.Dtos.CadastroRequest;
import br.com.castrapet.dto.Dtos.CriarUsuarioRequest;
import br.com.castrapet.dto.Dtos.UsuarioResponse;
import br.com.castrapet.repository.UsuarioRepository;
import br.com.castrapet.security.CryptoService;
import br.com.castrapet.validation.Documentos;
import br.com.castrapet.web.NegocioException;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;
import java.util.Map;

@Service
public class UsuarioService {

    private final UsuarioRepository usuarios;
    private final PasswordEncoder encoder;
    private final CryptoService crypto;

    public UsuarioService(UsuarioRepository usuarios, PasswordEncoder encoder, CryptoService crypto) {
        this.usuarios = usuarios;
        this.encoder = encoder;
        this.crypto = crypto;
    }

    @Transactional
    public Usuario cadastrarTutor(CadastroRequest req) {
        String email = normalizarEmail(req.email());
        String cpf = Documentos.digitos(req.cpf());
        String cpfHash = crypto.indexHash(cpf);

        if (usuarios.existsByEmail(email)) {
            throw new NegocioException(HttpStatus.CONFLICT, "Este e-mail já está cadastrado.", Map.of("email", "E-mail já cadastrado"));
        }
        if (usuarios.existsByCpfHash(cpfHash)) {
            throw new NegocioException(HttpStatus.CONFLICT, "Este CPF já está cadastrado.", Map.of("cpf", "CPF já cadastrado"));
        }
        return usuarios.save(new Usuario(req.nome().trim(), crypto.encrypt(cpf), cpfHash,
                crypto.encrypt(Documentos.digitos(req.telefone())), email, encoder.encode(req.senha()),
                Perfil.TUTOR, null));
    }

    @Transactional
    public UsuarioResponse criar(CriarUsuarioRequest req) {
        String email = normalizarEmail(req.email());
        if (req.perfil() == Perfil.TUTOR) {
            throw new NegocioException(HttpStatus.BAD_REQUEST,
                    "Tutores se cadastram pela página pública.", Map.of("perfil", "Perfil inválido"));
        }
        if (req.perfil() == Perfil.VETERINARIO && (req.crmv() == null || req.crmv().isBlank())) {
            throw new NegocioException(HttpStatus.BAD_REQUEST,
                    "Verifique os campos informados.", Map.of("crmv", "CRMV é obrigatório para veterinários"));
        }
        if (usuarios.existsByEmail(email)) {
            throw new NegocioException(HttpStatus.CONFLICT, "Este e-mail já está cadastrado.", Map.of("email", "E-mail já cadastrado"));
        }
        String telefone = req.telefone() == null || req.telefone().isBlank()
                ? null : crypto.encrypt(Documentos.digitos(req.telefone()));
        String crmv = req.perfil() == Perfil.VETERINARIO ? req.crmv().trim().toUpperCase(Locale.ROOT) : null;
        Usuario u = usuarios.save(new Usuario(req.nome().trim(), null, null, telefone, email,
                encoder.encode(req.senha()), req.perfil(), crmv));
        return paraResposta(u);
    }

    @Transactional(readOnly = true)
    public List<UsuarioResponse> listar(Perfil perfil) {
        List<Usuario> lista = perfil == null ? usuarios.findAllByOrderByNomeAsc()
                : usuarios.findByPerfilOrderByNomeAsc(perfil);
        return lista.stream().map(UsuarioService::paraResposta).toList();
    }

    @Transactional
    public UsuarioResponse alterarAtivo(Long adminLogadoId, Long id, boolean ativo) {
        Usuario alvo = usuarios.findById(id)
                .orElseThrow(() -> new NegocioException(HttpStatus.NOT_FOUND, "Usuário não encontrado."));
        if (!ativo && alvo.getId().equals(adminLogadoId)) {
            throw new NegocioException(HttpStatus.BAD_REQUEST, "Você não pode desativar a própria conta.");
        }
        if (!ativo && alvo.getPerfil() == Perfil.ADMIN && alvo.isAtivo()
                && usuarios.countByPerfilAndAtivoTrue(Perfil.ADMIN) <= 1) {
            throw new NegocioException(HttpStatus.BAD_REQUEST, "É necessário manter ao menos um administrador ativo.");
        }
        alvo.setAtivo(ativo);
        return paraResposta(alvo);
    }

    public static UsuarioResponse paraResposta(Usuario u) {
        return new UsuarioResponse(u.getId(), u.getNome(), u.getEmail(), u.getPerfil(), u.getCrmv(),
                u.isAtivo(), u.getCriadoEm());
    }

    public static String normalizarEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }
}
