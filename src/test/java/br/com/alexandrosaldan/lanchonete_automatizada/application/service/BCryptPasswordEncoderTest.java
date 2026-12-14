package br.com.alexandrosaldan.lanchonete_automatizada.application.service;

import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.junit.jupiter.api.Assertions.*;

class BCryptPasswordEncoderTest {

    private final PasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    @Test
    void deveValidarSenhaCorreta() {
        String senha = "Hamburguer123";
        String hash = passwordEncoder.encode(senha);

        assertNotEquals(senha, hash);
        assertTrue(passwordEncoder.matches(senha, hash));
    }

    @Test
    void deveRejeitarSenhaIncorreta() {
        String hash = passwordEncoder.encode("Hamburguer123");

        assertFalse(passwordEncoder.matches("SenhaErrada", hash));
    }
}
