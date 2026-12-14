package br.com.alexandrosaldan.lanchonete_automatizada.application.service;

import br.com.alexandrosaldan.lanchonete_automatizada.domain.entity.Funcionario;
import br.com.alexandrosaldan.lanchonete_automatizada.domain.enums.PerfilFuncionario;
import br.com.alexandrosaldan.lanchonete_automatizada.domain.exception.LoginJaCadastradoException;
import br.com.alexandrosaldan.lanchonete_automatizada.domain.exception.FuncionarioNaoEncontradoException;
import br.com.alexandrosaldan.lanchonete_automatizada.domain.repository.FuncionarioRepository;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class FuncionarioServiceTest {

    @Mock
    private FuncionarioRepository funcionarioRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @InjectMocks
    private FuncionarioService funcionarioService;

    @Test
    void deveCadastrarFuncionarioComLoginNormalizadoESenhaProtegida() {

        when(funcionarioRepository.existsByLogin("maria"))
                .thenReturn(false);

        when(passwordEncoder.encode("Hamburguer123"))
                .thenReturn("hash-simulado");

        when(funcionarioRepository.saveAndFlush(any(Funcionario.class)))
                .thenAnswer(invocacao -> invocacao.getArgument(0));

        Funcionario resultado = funcionarioService.cadastrar(
                " Maria ", " MARIA ", "Hamburguer123",
                PerfilFuncionario.ATENDENTE);

        assertEquals("Maria", resultado.getNome());
        assertEquals("maria", resultado.getLogin());
        assertEquals("hash-simulado", resultado.getSenhaHash());
        assertEquals(PerfilFuncionario.ATENDENTE, resultado.getPerfil());
        assertTrue(resultado.getAtivo());

        verify(passwordEncoder).encode("Hamburguer123");
        verify(funcionarioRepository).saveAndFlush(resultado);
    }

    @Test
    void deveRejeitarLoginDuplicado() {

        when(funcionarioRepository.existsByLogin("maria"))
                .thenReturn(true);

        assertThrows(LoginJaCadastradoException.class,
                () -> funcionarioService.cadastrar(
                        "Maria", "MARIA", "Hamburguer123",
                        PerfilFuncionario.ATENDENTE));

        verifyNoInteractions(passwordEncoder);
        verify(funcionarioRepository, never())
                .saveAndFlush(any(Funcionario.class));
    }

    @Test
    void deveRejeitarSenhaCurta() {

        assertThrows(IllegalArgumentException.class,
                () -> funcionarioService.cadastrar(
                        "Maria", "maria", "123456",
                        PerfilFuncionario.ATENDENTE));

        verifyNoInteractions(funcionarioRepository, passwordEncoder);
    }

    @Test
    void deveRejeitarSenhaAcimaDoLimiteDeBytes() {

        assertThrows(IllegalArgumentException.class,
                () -> funcionarioService.cadastrar(
                        "Maria", "maria", "á".repeat(37),
                        PerfilFuncionario.ATENDENTE));

        verifyNoInteractions(funcionarioRepository, passwordEncoder);
    }

    @Test
    void deveLancarExcecaoQuandoFuncionarioNaoExistir() {

        when(funcionarioRepository.findById(99L))
                .thenReturn(Optional.empty());

        assertThrows(FuncionarioNaoEncontradoException.class,
                () -> funcionarioService.buscarPorId(99L));
    }
}
