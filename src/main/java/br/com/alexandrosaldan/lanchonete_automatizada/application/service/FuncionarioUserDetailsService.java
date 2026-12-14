package br.com.alexandrosaldan.lanchonete_automatizada.application.service;

import br.com.alexandrosaldan.lanchonete_automatizada.domain.entity.Funcionario;
import br.com.alexandrosaldan.lanchonete_automatizada.domain.repository.FuncionarioRepository;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import java.util.Locale;

@Service
public class FuncionarioUserDetailsService implements UserDetailsService {

    private final FuncionarioRepository funcionarioRepository;

    public FuncionarioUserDetailsService(FuncionarioRepository funcionarioRepository) {
        this.funcionarioRepository = funcionarioRepository;
    }

    @Override
    public UserDetails loadUserByUsername(String login) throws UsernameNotFoundException {
        if (login == null || login.isBlank()) {
            throw new UsernameNotFoundException("Credenciais inválidas");
        }

        String loginNormalizado = login.strip().toLowerCase(Locale.ROOT);

        Funcionario funcionario = funcionarioRepository.findByLogin(loginNormalizado)
                .orElseThrow(() -> new UsernameNotFoundException("Credenciais inválidas"));

        return User.withUsername(funcionario.getLogin())
                .password(funcionario.getSenhaHash())
                .roles(funcionario.getPerfil().name())
                .disabled(!Boolean.TRUE.equals(funcionario.getAtivo()))
                .build();
    }
}
