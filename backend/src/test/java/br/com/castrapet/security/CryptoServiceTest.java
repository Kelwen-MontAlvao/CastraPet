package br.com.castrapet.security;

import br.com.castrapet.config.AppProperties;
import org.junit.jupiter.api.Test;

import java.util.Base64;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class CryptoServiceTest {

    private static AppProperties props(String chave) {
        return new AppProperties(30, 180, null, new AppProperties.Crypto(chave));
    }

    private static String chaveValida() {
        return Base64.getEncoder().encodeToString(new byte[32]);
    }

    @Test
    void cifraEDecifraComIvAleatorio() {
        CryptoService c = new CryptoService(props(chaveValida()));
        String a = c.encrypt("52998224725");
        String b = c.encrypt("52998224725");
        assertNotEquals("52998224725", a);
        assertNotEquals(a, b);
        assertEquals("52998224725", c.decrypt(a));
    }

    @Test
    void hashDeIndiceEDeterministico() {
        CryptoService c = new CryptoService(props(chaveValida()));
        assertEquals(c.indexHash("52998224725"), c.indexHash("52998224725"));
        assertNotEquals(c.indexHash("52998224725"), c.indexHash("52998224726"));
    }

    @Test
    void rejeitaDadoAdulterado() {
        CryptoService c = new CryptoService(props(chaveValida()));
        byte[] bytes = Base64.getDecoder().decode(c.encrypt("segredo"));
        bytes[bytes.length - 1] ^= 1;
        String adulterado = Base64.getEncoder().encodeToString(bytes);
        assertThrows(IllegalStateException.class, () -> c.decrypt(adulterado));
    }

    @Test
    void rejeitaChaveInvalida() {
        assertThrows(IllegalStateException.class, () -> new CryptoService(props("curta")));
        assertThrows(IllegalStateException.class, () -> new CryptoService(props(null)));
    }
}
