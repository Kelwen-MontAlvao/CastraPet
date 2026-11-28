package br.com.castrapet.service;

import br.com.castrapet.config.AppProperties;
import br.com.castrapet.domain.Perfil;
import br.com.castrapet.domain.Usuario;
import br.com.castrapet.repository.UsuarioRepository;
import br.com.castrapet.validation.Documentos;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** Cria o primeiro administrador a partir de ADMIN_EMAIL / ADMIN_PASSWORD, se ainda não houver nenhum. */
@Component
public class AdminSeeder implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(AdminSeeder.class);

    private final UsuarioRepository usuarios;
    private final PasswordEncoder encoder;
    private final AppProperties props;

    public AdminSeeder(UsuarioRepository usuarios, PasswordEncoder encoder, AppProperties props) {
        this.usuarios = usuarios;
        this.encoder = encoder;
        this.props = props;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (usuarios.existsByPerfil(Perfil.ADMIN)) {
            return;
        }
        var cfg = props.admin();
        if (cfg == null || cfg.email() == null || cfg.email().isBlank() || cfg.senha() == null || cfg.senha().isBlank()) {
            log.warn("Nenhum administrador existe. Defina ADMIN_EMAIL e ADMIN_PASSWORD para criar o primeiro.");
            return;
        }
        String email = UsuarioService.normalizarEmail(cfg.email());
        if (!email.matches("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$") || !Documentos.senhaValida(cfg.senha())) {
            throw new IllegalStateException(
                    "ADMIN_EMAIL inválido ou ADMIN_PASSWORD fraca (mínimo 8 caracteres, com letra e número).");
        }
        usuarios.save(new Usuario(cfg.nome().trim(), null, null, null, email,
                encoder.encode(cfg.senha()), Perfil.ADMIN, null));
        log.info("Administrador inicial criado.");
    }
}
