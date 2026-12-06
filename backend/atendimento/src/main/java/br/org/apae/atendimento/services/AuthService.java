package br.org.apae.atendimento.services;

import br.org.apae.atendimento.dtos.request.EsqueciSenhaRequestDTO;
import br.org.apae.atendimento.dtos.request.LoginRequestDTO;
import br.org.apae.atendimento.dtos.request.RedefinirSenhaRequestDTO;
import br.org.apae.atendimento.dtos.response.AutenticacaoResponseDTO;
import br.org.apae.atendimento.entities.ProfissionalSaude;
import br.org.apae.atendimento.exceptions.notfound.ProfissionalSaudeNotFoundException;
import br.org.apae.atendimento.repositories.ProfissionalSaudeRepository;
import br.org.apae.atendimento.security.JwtService;
import br.org.apae.atendimento.security.TokenBlocklistService;

import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Locale;
import java.util.UUID;

@Service
public class AuthService{

    private static final String CARGO_ATENDIMENTO = "ATENDIMENTO";
    private static final String MSG_CREDENCIAIS_INVALIDAS = "Credenciais inválidas";
    private static final String REDIRECT_PRIMEIRO_ACESSO = "/auth/redefinir-senha";
    private static final String MSG_DADOS_NAO_CONFEREM = "Os dados informados não conferem";

    private final ProfissionalSaudeRepository profissionalRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final TokenBlocklistService tokenBlocklistService;

    public AuthService(ProfissionalSaudeRepository profissionalRepository,
                       PasswordEncoder passwordEncoder,
                       JwtService jwtService,
                       TokenBlocklistService tokenBlocklistService) {
        this.profissionalRepository = profissionalRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.tokenBlocklistService = tokenBlocklistService;
    }

    public AutenticacaoResponseDTO autenticar(LoginRequestDTO requestDTO) {
        String emailSanitizado = requestDTO.email().trim().toLowerCase(Locale.ROOT);
        String senhaInformada = requestDTO.password() == null ? "" : requestDTO.password();

        ProfissionalSaude usuario = profissionalRepository.findByEmailIgnoreCase(emailSanitizado)
                .orElseThrow(() -> new BadCredentialsException(MSG_CREDENCIAIS_INVALIDAS));

        validarUsuarioAtendimento(usuario);

        boolean primeiroAcesso = Boolean.TRUE.equals(usuario.getPrimeiroAcesso());

        if (primeiroAcesso) {
            validarSenhaCpf(usuario, senhaInformada);
        } else {
            validarSenhaCadastrada(usuario, senhaInformada);
        }

        return new AutenticacaoResponseDTO(
                jwtService.gerarToken(usuario),
                primeiroAcesso,
                primeiroAcesso ? REDIRECT_PRIMEIRO_ACESSO : null
        );
    }

    @Transactional
    public String redefinirSenha(UUID profissionalId, RedefinirSenhaRequestDTO requestDTO) {
        ProfissionalSaude profissional = profissionalRepository.findById(profissionalId)
                .orElseThrow(ProfissionalSaudeNotFoundException::new);

        validarUsuarioAtendimento(profissional);

        String senhaHash = passwordEncoder.encode(requestDTO.novaSenha());
        profissionalRepository.definirSenhaPrimeiroAcesso(profissional.getUsuarioId(), senhaHash);
        tokenBlocklistService.invalidarSessoesAnteriores(profissional.getId(), Instant.now());
        return jwtService.gerarToken(profissional);
    }

    @Transactional
    public void esqueciSenha(EsqueciSenhaRequestDTO requestDTO) {
        String emailSanitizado = requestDTO.email().trim().toLowerCase(Locale.ROOT);
        String cpfInformado = somenteDigitos(requestDTO.cpf());

        ProfissionalSaude usuario = profissionalRepository.findByEmailIgnoreCase(emailSanitizado)
                .orElseThrow(() -> new BadCredentialsException(MSG_DADOS_NAO_CONFEREM));

        String cpfUsuario = somenteDigitos(usuario.getCpf());

        validarUsuarioAtendimento(usuario, MSG_DADOS_NAO_CONFEREM);

        if (cpfUsuario.isBlank() || !cpfUsuario.equals(cpfInformado)) {
            throw new BadCredentialsException(MSG_DADOS_NAO_CONFEREM);
        }

        String senhaHash = passwordEncoder.encode(requestDTO.novaSenha());
        profissionalRepository.definirSenhaPrimeiroAcesso(usuario.getUsuarioId(), senhaHash);
        tokenBlocklistService.invalidarSessoesAnteriores(usuario.getId(), Instant.now());
    }

    private boolean isUsuarioAtendimentoAtivo(ProfissionalSaude usuario) {
        return Boolean.TRUE.equals(usuario.getAtivo())
                && usuario.getPerfil() != null
                && CARGO_ATENDIMENTO.equals(usuario.getPerfil().trim().toUpperCase(Locale.ROOT));
    }

    private void validarUsuarioAtendimento(ProfissionalSaude usuario) {
        validarUsuarioAtendimento(usuario, MSG_CREDENCIAIS_INVALIDAS);
    }

    private void validarUsuarioAtendimento(ProfissionalSaude usuario, String mensagemErro) {
        if (!isUsuarioAtendimentoAtivo(usuario)) {
            throw new BadCredentialsException(mensagemErro);
        }
    }

    private void validarSenhaCpf(ProfissionalSaude usuario, String senhaInformada) {
        String cpf = somenteDigitos(usuario.getCpf());
        String senha = somenteDigitos(senhaInformada);

        if (cpf.isBlank() || !cpf.equals(senha)) {
            throw new BadCredentialsException(MSG_CREDENCIAIS_INVALIDAS);
        }
    }

    private void validarSenhaCadastrada(ProfissionalSaude usuario, String senhaInformada) {
        String senhaHash = usuario.getSenha();

        if (senhaHash == null || senhaHash.isBlank()) {
            throw new BadCredentialsException(MSG_CREDENCIAIS_INVALIDAS);
        }

        if (!passwordEncoder.matches(senhaInformada, senhaHash)) {
            throw new BadCredentialsException(MSG_CREDENCIAIS_INVALIDAS);
        }
    }

    private String somenteDigitos(String valor) {
        return valor == null ? "" : valor.replaceAll("\\D", "");
    }
}