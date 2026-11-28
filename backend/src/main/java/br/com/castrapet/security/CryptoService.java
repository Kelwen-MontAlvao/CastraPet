package br.com.castrapet.security;

import br.com.castrapet.config.AppProperties;
import org.springframework.stereotype.Service;

import javax.crypto.Cipher;
import javax.crypto.Mac;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.HexFormat;

/**
 * Cifra dados pessoais em repouso (AES-256-GCM) e gera índices HMAC-SHA256 para buscas/unicidade.
 * A chave vem de CRYPTO_KEY (32 bytes em Base64) e nunca é registrada em log.
 */
@Service
public class CryptoService {

    private static final int IV_BYTES = 12;
    private static final int TAG_BITS = 128;

    private final SecretKeySpec chaveAes;
    private final SecretKeySpec chaveIndice;
    private final SecureRandom random = new SecureRandom();

    public CryptoService(AppProperties props) {
        String base64 = props.crypto() == null || props.crypto().key() == null ? "" : props.crypto().key().trim();
        byte[] bruta;
        try {
            bruta = Base64.getDecoder().decode(base64);
        } catch (IllegalArgumentException e) {
            bruta = new byte[0];
        }
        if (bruta.length != 32) {
            throw new IllegalStateException(
                    "CRYPTO_KEY inválida: informe 32 bytes em Base64 (gere com: openssl rand -base64 32)");
        }
        this.chaveAes = new SecretKeySpec(bruta, "AES");
        this.chaveIndice = new SecretKeySpec(hmac(bruta, "castrapet-index-v1"), "HmacSHA256");
    }

    public String encrypt(String texto) {
        if (texto == null) {
            return null;
        }
        try {
            byte[] iv = new byte[IV_BYTES];
            random.nextBytes(iv);
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.ENCRYPT_MODE, chaveAes, new GCMParameterSpec(TAG_BITS, iv));
            byte[] cifrado = cipher.doFinal(texto.getBytes(StandardCharsets.UTF_8));
            return Base64.getEncoder().encodeToString(ByteBuffer.allocate(iv.length + cifrado.length)
                    .put(iv).put(cifrado).array());
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("Falha ao cifrar dado", e);
        }
    }

    public String decrypt(String valor) {
        if (valor == null) {
            return null;
        }
        try {
            byte[] dados = Base64.getDecoder().decode(valor);
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.DECRYPT_MODE, chaveAes, new GCMParameterSpec(TAG_BITS, dados, 0, IV_BYTES));
            return new String(cipher.doFinal(dados, IV_BYTES, dados.length - IV_BYTES), StandardCharsets.UTF_8);
        } catch (GeneralSecurityException | IllegalArgumentException e) {
            throw new IllegalStateException("Falha ao decifrar dado", e);
        }
    }

    /** Hash determinístico (HMAC-SHA256) para garantir unicidade sem armazenar o valor em claro. */
    public String indexHash(String valor) {
        return HexFormat.of().formatHex(hmac(chaveIndice.getEncoded(), valor));
    }

    private static byte[] hmac(byte[] chave, String mensagem) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(chave, "HmacSHA256"));
            return mac.doFinal(mensagem.getBytes(StandardCharsets.UTF_8));
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("Falha ao calcular HMAC", e);
        }
    }
}
