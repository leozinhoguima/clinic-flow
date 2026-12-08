package com.clinicflow.shared;

import com.clinicflow.shared.cpf.Cpf;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;

class CpfTest {

    @Test
    void generatesValidCheckDigits() {
        String cpf = Cpf.withCheckDigits("123456789");

        assertThat(cpf).isEqualTo("12345678909");
        assertThat(Cpf.isValid(cpf)).isTrue();
        assertThat(Cpf.isValid("123.456.789-09")).isTrue();
    }

    @ParameterizedTest
    @ValueSource(strings = {"123.456.789-00", "111.111.111-11", "123", "", "abc.def.ghi-jk"})
    void rejectsInvalidCpfs(String cpf) {
        assertThat(Cpf.isValid(cpf)).isFalse();
    }

    @Test
    void masksAllButTheMiddleDigits() {
        assertThat(Cpf.mask("12349210800")).isEqualTo("***.492.108-**");
        assertThat(Cpf.mask("inválido")).isEqualTo("***.***.***-**");
    }
}
