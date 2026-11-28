package br.com.castrapet.security;

import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Limita tentativas de login em memória (por e-mail e por IP) para mitigar força bruta.
 * Em ambiente com várias instâncias, troque por um armazenamento compartilhado (ex.: Redis).
 */
@Component
public class LoginAttemptService {

    private static final int MAX_POR_EMAIL = 5;
    private static final int MAX_POR_IP = 30;
    private static final Duration JANELA = Duration.ofMinutes(15);
    private static final int LIMITE_CHAVES = 50_000;

    private record Contador(int falhas, Instant inicio) {
    }

    private final ConcurrentHashMap<String, Contador> contadores = new ConcurrentHashMap<>();
    private final Clock clock;

    public LoginAttemptService(Clock clock) {
        this.clock = clock;
    }

    public boolean bloqueado(String email, String ip) {
        return excedeu("e:" + email, MAX_POR_EMAIL) || excedeu("i:" + ip, MAX_POR_IP);
    }

    public void falha(String email, String ip) {
        limparSeNecessario();
        registrar("e:" + email);
        registrar("i:" + ip);
    }

    public void sucesso(String email, String ip) {
        contadores.remove("e:" + email);
    }

    private boolean excedeu(String chave, int max) {
        Contador c = contadores.get(chave);
        if (c == null) {
            return false;
        }
        if (expirou(c)) {
            contadores.remove(chave, c);
            return false;
        }
        return c.falhas() >= max;
    }

    private void registrar(String chave) {
        Instant agora = clock.instant();
        contadores.merge(chave, new Contador(1, agora),
                (atual, novo) -> expirou(atual) ? novo : new Contador(atual.falhas() + 1, atual.inicio()));
    }

    private boolean expirou(Contador c) {
        return c.inicio().plus(JANELA).isBefore(clock.instant());
    }

    private void limparSeNecessario() {
        if (contadores.size() > LIMITE_CHAVES) {
            contadores.entrySet().removeIf(e -> expirou(e.getValue()));
        }
    }
}
