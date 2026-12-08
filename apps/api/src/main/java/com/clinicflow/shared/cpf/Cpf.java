package com.clinicflow.shared.cpf;

/**
 * Regras de CPF, sem dependência de framework: normalizar, validar os dígitos
 * verificadores e mascarar para exibição.
 */
public final class Cpf {

    private Cpf() {
    }

    /** Mantém só os dígitos: "123.456.789-09" vira "12345678909". */
    public static String digits(String value) {
        return value == null ? "" : value.replaceAll("[^0-9]", "");
    }

    /** Valida tamanho, sequências repetidas (111.111.111-11) e os dois dígitos verificadores. */
    public static boolean isValid(String value) {
        String cpf = digits(value);
        if (cpf.length() != 11 || cpf.chars().distinct().count() == 1) {
            return false;
        }
        return checkDigit(cpf, 9) == cpf.charAt(9) - '0'
                && checkDigit(cpf, 10) == cpf.charAt(10) - '0';
    }

    /** Calcula o dígito verificador na posição informada (9 ou 10). */
    static int checkDigit(String cpf, int position) {
        int sum = 0;
        for (int i = 0; i < position; i++) {
            sum += (cpf.charAt(i) - '0') * (position + 1 - i);
        }
        int rest = (sum * 10) % 11;
        return rest == 10 ? 0 : rest;
    }

    /** Completa 9 dígitos base com os 2 verificadores (útil para gerar CPFs fictícios válidos). */
    public static String withCheckDigits(String nineDigits) {
        String base = digits(nineDigits);
        if (base.length() != 9) {
            throw new IllegalArgumentException("Informe 9 dígitos");
        }
        String withFirst = base + checkDigit(base + "00", 9);
        return withFirst + checkDigit(withFirst + "0", 10);
    }

    /** Máscara de exibição: "12345678909" vira "***.456.789-**". */
    public static String mask(String value) {
        String cpf = digits(value);
        if (cpf.length() != 11) {
            return "***.***.***-**";
        }
        return "***." + cpf.substring(3, 6) + "." + cpf.substring(6, 9) + "-**";
    }
}
