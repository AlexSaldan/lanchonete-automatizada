package br.com.alexandrosaldan.lanchonete_automatizada.application.service;

import br.com.alexandrosaldan.lanchonete_automatizada.domain.entity.Funcionario;
import br.com.alexandrosaldan.lanchonete_automatizada.domain.enums.PerfilFuncionario;
import br.com.alexandrosaldan.lanchonete_automatizada.domain.exception.FuncionarioNaoEncontradoException;
import br.com.alexandrosaldan.lanchonete_automatizada.domain.exception.LoginJaCadastradoException;
import br.com.alexandrosaldan.lanchonete_automatizada.domain.repository.FuncionarioRepository;

import org.hibernate.exception.ConstraintViolationException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Locale;

@Service
public class FuncionarioService {

    private final FuncionarioRepository funcionarioRepository;
    private final PasswordEncoder passwordEncoder;

    public FuncionarioService(FuncionarioRepository funcionarioRepository,
                              PasswordEncoder passwordEncoder) {
        this.funcionarioRepository = funcionarioRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public Funcionario cadastrar(String nome, String login,
                                 String senha, PerfilFuncionario perfil) {

        if (nome == null || nome.isBlank() || nome.strip().length() > 100) {
            throw new IllegalArgumentException("Nome inválido.");
        }

        if (login == null || login.isBlank()) {
            throw new IllegalArgumentException("Login obrigatório.");
        }

        String loginNormalizado = login.strip().toLowerCase(Locale.ROOT);

        if (!loginNormalizado.matches("[a-z0-9._-]{3,100}")) {
            throw new IllegalArgumentException("Login inválido.");
        }

        if (senha == null || senha.isBlank() || senha.length() < 12
                || senha.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new IllegalArgumentException(
                    "A senha deve ter no mínimo 12 caracteres e no máximo 72 bytes.");
        }

        if (perfil == null) {
            throw new IllegalArgumentException("Perfil obrigatório.");
        }

        if (funcionarioRepository.existsByLogin(loginNormalizado)) {
            throw new LoginJaCadastradoException("Login já cadastrado.");
        }

        String senhaHash = passwordEncoder.encode(senha);

        Funcionario funcionario = new Funcionario(
                nome.strip(), loginNormalizado, senhaHash, perfil);

        try {
            return funcionarioRepository.saveAndFlush(funcionario);
        } catch (DataIntegrityViolationException ex) {
            Throwable causa = ex;

            while (causa != null) {
                if (causa instanceof ConstraintViolationException violacao) {
                    String restricao = violacao.getConstraintName();

                    if (restricao != null
                            && (restricao.equalsIgnoreCase("uk_funcionarios_login")
                            || restricao.toLowerCase(Locale.ROOT)
                                    .endsWith(".uk_funcionarios_login"))) {
                        throw new LoginJaCadastradoException("Login já cadastrado.");
                    }
                }

                causa = causa.getCause();
            }

            throw ex;
        }
    }

    @Transactional(readOnly = true)
    public List<Funcionario> listarFuncionarios() {
        return funcionarioRepository.findAll();
    }

    @Transactional(readOnly = true)
    public Funcionario buscarPorId(Long id) {
        return funcionarioRepository.findById(id)
                .orElseThrow(() -> new FuncionarioNaoEncontradoException(
                        "Funcionário não encontrado."));
    }
}
