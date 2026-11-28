package br.com.castrapet.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "castrapet")
public record AppProperties(int vagasPorDia, int antecedenciaMaximaDias, Admin admin, Crypto crypto) {

    public record Admin(String nome, String email, String senha) {
    }

    /** Chave AES-256 em Base64 (32 bytes). Nunca é registrada em log. */
    public record Crypto(String key) {
    }
}
