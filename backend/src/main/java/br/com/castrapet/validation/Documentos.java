package br.com.castrapet.validation;

import java.nio.charset.StandardCharsets;

/** Utilitários de normalização e validação de documentos e credenciais. */
public final class Documentos {

    private Documentos() {
    }

    public static String digitos(String valor) {
        return valor == null ? "" : valor.replaceAll("\\D", "");
    }

    public static boolean cpfValido(String valor) {
        String cpf = digitos(valor);
        if (cpf.length() != 11 || cpf.chars().distinct().count() == 1) {
            return false;
        }
        return digitoVerificador(cpf, 9) == cpf.charAt(9) - '0'
                && digitoVerificador(cpf, 10) == cpf.charAt(10) - '0';
    }

    private static int digitoVerificador(String cpf, int tamanho) {
        int soma = 0;
        for (int i = 0; i < tamanho; i++) {
            soma += (cpf.charAt(i) - '0') * (tamanho + 1 - i);
        }
        int resto = (soma * 10) % 11;
        return resto == 10 ? 0 : resto;
    }

    /** Telefone brasileiro com DDD: 10 dígitos (fixo) ou 11 dígitos (celular, iniciando em 9). */
    public static boolean telefoneValido(String valor) {
        String tel = digitos(valor);
        if (tel.length() != 10 && tel.length() != 11) {
            return false;
        }
        if (tel.charAt(0) == '0' || tel.charAt(1) == '0') {
            return false;
        }
        return tel.length() == 10 || tel.charAt(2) == '9';
    }

    /** 8 a 72 bytes (limite do BCrypt), com ao menos uma letra e um número. */
    public static boolean senhaValida(String senha) {
        if (senha == null || senha.length() < 8) {
            return false;
        }
        if (senha.getBytes(StandardCharsets.UTF_8).length > 72) {
            return false;
        }
        boolean letra = senha.chars().anyMatch(Character::isLetter);
        boolean numero = senha.chars().anyMatch(Character::isDigit);
        return letra && numero;
    }
}
