package br.com.alexandrosaldan.lanchonete_automatizada.application.service;

import br.com.alexandrosaldan.lanchonete_automatizada.domain.entity.Funcionario;
import br.com.alexandrosaldan.lanchonete_automatizada.domain.enums.PerfilFuncionario;
import br.com.alexandrosaldan.lanchonete_automatizada.domain.repository.FuncionarioRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class FuncionarioUserDetailsServiceTest {

    @Mock
    private FuncionarioRepository funcionarioRepository;

    @InjectMocks
    private FuncionarioUserDetailsService funcionarioUserDetailsService;

    @Test
    void deveCarregarGerenteAtivoComPermissaoCorreta() {
        Funcionario gerente = new Funcionario(
                "Joao",
                "joao",
                "hash-ficticio",
                PerfilFuncionario.GERENTE
        );

        when(funcionarioRepository.findByLogin("joao"))
                .thenReturn(Optional.of(gerente));

        UserDetails resultado =
                funcionarioUserDetailsService.loadUserByUsername("joao");

        assertEquals("joao", resultado.getUsername());
        assertEquals("hash-ficticio", resultado.getPassword());
        assertTrue(resultado.isEnabled());
        assertTrue(resultado.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_GERENTE")));

        verify(funcionarioRepository).findByLogin("joao");
    }

    @Test
    void deveCarregarFuncionarioDesativadoComoDesabilitado() {
        Funcionario funcionario = new Funcionario(
                "Joao",
                "joao",
                "hash-ficticio",
                PerfilFuncionario.GERENTE
        );

        funcionario.desativar();

        when(funcionarioRepository.findByLogin("joao"))
                .thenReturn(Optional.of(funcionario));

        UserDetails resultado =
                funcionarioUserDetailsService.loadUserByUsername("joao");

        assertFalse(resultado.isEnabled());

        verify(funcionarioRepository).findByLogin("joao");
    }

    @Test
    void deveLancarExcecaoQuandoLoginNaoExistir() {
        when(funcionarioRepository.findByLogin("desconhecido"))
                .thenReturn(Optional.empty());

        assertThrows(
                UsernameNotFoundException.class,
                () -> funcionarioUserDetailsService.loadUserByUsername("desconhecido")
        );

        verify(funcionarioRepository).findByLogin("desconhecido");
    }
}
