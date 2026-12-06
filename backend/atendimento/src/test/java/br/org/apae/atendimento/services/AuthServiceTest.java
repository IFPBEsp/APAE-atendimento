package br.org.apae.atendimento.services;

import br.org.apae.atendimento.dtos.request.EsqueciSenhaRequestDTO;
import br.org.apae.atendimento.dtos.request.LoginRequestDTO;
import br.org.apae.atendimento.dtos.request.RedefinirSenhaRequestDTO;
import br.org.apae.atendimento.dtos.response.AutenticacaoResponseDTO;
import br.org.apae.atendimento.entities.ProfissionalSaude;
import br.org.apae.atendimento.repositories.ProfissionalSaudeRepository;
import br.org.apae.atendimento.security.JwtService;
import br.org.apae.atendimento.security.TokenBlocklistService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @InjectMocks
    private AuthService authService;

    @Mock
    private ProfissionalSaudeRepository profissionalRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private JwtService jwtService;

    @Mock
    private TokenBlocklistService tokenBlocklistService;

    @Test
    @DisplayName("Esqueci senha: deve atualizar a senha com hash quando e-mail e CPF conferem")
    void esqueciSenhaDeveAtualizarSenhaComHash() {
        UUID usuarioId = UUID.randomUUID();
        EsqueciSenhaRequestDTO requestDTO = new EsqueciSenhaRequestDTO("  USER@EMAIL.COM  ", "000.000.010-82", "novaSenha123");
        ProfissionalSaude usuario = mock(ProfissionalSaude.class);

        when(profissionalRepository.findByEmailIgnoreCase("user@email.com")).thenReturn(Optional.of(usuario));
        when(usuario.getAtivo()).thenReturn(true);
        when(usuario.getPerfil()).thenReturn("ATENDIMENTO");
        when(usuario.getCpf()).thenReturn("00000001082");
        when(usuario.getUsuarioId()).thenReturn(usuarioId);
        when(passwordEncoder.encode("novaSenha123")).thenReturn("novaSenhaHash");

        authService.esqueciSenha(requestDTO);

        verify(passwordEncoder).encode("novaSenha123");
        verify(profissionalRepository).definirSenhaPrimeiroAcesso(usuarioId, "novaSenhaHash");
    }

    @Test
    @DisplayName("Esqueci senha: deve lançar erro genérico quando e-mail não existe")
    void esqueciSenhaDeveLancarErroGenericoQuandoEmailNaoExiste() {
        EsqueciSenhaRequestDTO requestDTO = new EsqueciSenhaRequestDTO("inexistente@email.com", "000.000.010-82", "novaSenha123");
        when(profissionalRepository.findByEmailIgnoreCase("inexistente@email.com")).thenReturn(Optional.empty());

        BadCredentialsException ex = assertThrows(BadCredentialsException.class,
                () -> authService.esqueciSenha(requestDTO));

        assertEquals("Os dados informados não conferem", ex.getMessage());
        verify(passwordEncoder, never()).encode(anyString());
        verify(profissionalRepository, never()).definirSenhaPrimeiroAcesso(any(), anyString());
    }

    @Test
    @DisplayName("Esqueci senha: deve lançar erro genérico quando CPF não confere com o e-mail")
    void esqueciSenhaDeveLancarErroGenericoQuandoCpfNaoConfere() {
        EsqueciSenhaRequestDTO requestDTO = new EsqueciSenhaRequestDTO("user@email.com", "000.000.110-82", "novaSenha123");
        ProfissionalSaude usuario = mock(ProfissionalSaude.class);

        when(profissionalRepository.findByEmailIgnoreCase("user@email.com")).thenReturn(Optional.of(usuario));
        when(usuario.getAtivo()).thenReturn(true);
        when(usuario.getPerfil()).thenReturn("ATENDIMENTO");
        when(usuario.getCpf()).thenReturn("000.000.010-82");

        BadCredentialsException ex = assertThrows(BadCredentialsException.class,
                () -> authService.esqueciSenha(requestDTO));

        assertEquals("Os dados informados não conferem", ex.getMessage());
        verify(passwordEncoder, never()).encode(anyString());
        verify(profissionalRepository, never()).definirSenhaPrimeiroAcesso(any(), anyString());
    }

    @Test
    @DisplayName("Esqueci senha: deve usar a mesma mensagem genérica para usuário inativo")
    void esqueciSenhaDeveLancarErroGenericoQuandoUsuarioInativo() {
        EsqueciSenhaRequestDTO requestDTO = new EsqueciSenhaRequestDTO("user@email.com", "000.000.010-82", "novaSenha123");
        ProfissionalSaude usuario = mock(ProfissionalSaude.class);

        when(profissionalRepository.findByEmailIgnoreCase("user@email.com")).thenReturn(Optional.of(usuario));
        when(usuario.getAtivo()).thenReturn(false);
        when(usuario.getCpf()).thenReturn("000.000.010-82");

        BadCredentialsException ex = assertThrows(BadCredentialsException.class,
                () -> authService.esqueciSenha(requestDTO));

        assertEquals("Os dados informados não conferem", ex.getMessage());
        verify(profissionalRepository, never()).definirSenhaPrimeiroAcesso(any(), anyString());
    }

    @Test
    @DisplayName("Deve autenticar com sucesso e gerar token JWT")
    void deveAutenticarComSucesso() {
        LoginRequestDTO requestDTO = new LoginRequestDTO("  USER@EMAIL.COM  ", "senha123");
        ProfissionalSaude usuario = mock(ProfissionalSaude.class);

        when(profissionalRepository.findByEmailIgnoreCase("user@email.com")).thenReturn(Optional.of(usuario));
        when(usuario.getAtivo()).thenReturn(true);
        when(usuario.getPerfil()).thenReturn("ATENDIMENTO");
        when(usuario.getSenha()).thenReturn("hash");
        when(passwordEncoder.matches("senha123", "hash")).thenReturn(true);
        when(jwtService.gerarToken(usuario)).thenReturn("jwt-token");

        AutenticacaoResponseDTO response = authService.autenticar(requestDTO);
        String token = response.token();

        assertEquals("jwt-token", token);
        verify(profissionalRepository).findByEmailIgnoreCase("user@email.com");
        verify(passwordEncoder).matches("senha123", "hash");
        verify(jwtService).gerarToken(usuario);
    }

    @Test
    @DisplayName("Deve lançar erro para e-mail não encontrado")
    void deveLancarErroQuandoEmailNaoEncontrado() {
        LoginRequestDTO requestDTO = new LoginRequestDTO("inexistente@email.com", "senha123");
        when(profissionalRepository.findByEmailIgnoreCase("inexistente@email.com")).thenReturn(Optional.empty());

        BadCredentialsException ex = assertThrows(BadCredentialsException.class,
                () -> authService.autenticar(requestDTO));

        assertEquals("Credenciais inválidas", ex.getMessage());
        verify(passwordEncoder, never()).matches(anyString(), anyString());
        verify(jwtService, never()).gerarToken(any());
    }

    @Test
    @DisplayName("Deve lançar erro quando usuário estiver inativo")
    void deveLancarErroQuandoUsuarioInativo() {
        LoginRequestDTO requestDTO = new LoginRequestDTO("user@email.com", "senha123");
        ProfissionalSaude usuario = mock(ProfissionalSaude.class);

        when(profissionalRepository.findByEmailIgnoreCase("user@email.com")).thenReturn(Optional.of(usuario));
        when(usuario.getAtivo()).thenReturn(false);

        BadCredentialsException ex = assertThrows(BadCredentialsException.class,
                () -> authService.autenticar(requestDTO));

        assertEquals("Credenciais inválidas", ex.getMessage());
        verify(passwordEncoder, never()).matches(anyString(), anyString());
        verify(jwtService, never()).gerarToken(any());
    }

    @Test
    @DisplayName("Deve lançar erro quando senha for inválida")
    void deveLancarErroQuandoSenhaInvalida() {
        LoginRequestDTO requestDTO = new LoginRequestDTO("user@email.com", "senhaErrada");
        ProfissionalSaude usuario = mock(ProfissionalSaude.class);

        when(profissionalRepository.findByEmailIgnoreCase("user@email.com")).thenReturn(Optional.of(usuario));
        when(usuario.getAtivo()).thenReturn(true);
        when(usuario.getPerfil()).thenReturn("ATENDIMENTO");
        when(usuario.getSenha()).thenReturn("hash");
        when(passwordEncoder.matches("senhaErrada", "hash")).thenReturn(false);

        BadCredentialsException ex = assertThrows(BadCredentialsException.class,
                () -> authService.autenticar(requestDTO));

        assertEquals("Credenciais inválidas", ex.getMessage());
        verify(jwtService, never()).gerarToken(any());
    }

    @Test
    @DisplayName("Esqueci senha: deve invalidar as sessoes anteriores do profissional")
    void esqueciSenhaDeveInvalidarSessoesAnteriores() {
        UUID usuarioId = UUID.randomUUID();
        UUID profissionalId = UUID.randomUUID();
        EsqueciSenhaRequestDTO requestDTO = new EsqueciSenhaRequestDTO("user@email.com", "000.000.010-82", "novaSenha123");
        ProfissionalSaude usuario = mock(ProfissionalSaude.class);

        when(profissionalRepository.findByEmailIgnoreCase("user@email.com")).thenReturn(Optional.of(usuario));
        when(usuario.getAtivo()).thenReturn(true);
        when(usuario.getPerfil()).thenReturn("ATENDIMENTO");
        when(usuario.getCpf()).thenReturn("00000001082");
        when(usuario.getUsuarioId()).thenReturn(usuarioId);
        when(usuario.getId()).thenReturn(profissionalId);
        when(passwordEncoder.encode("novaSenha123")).thenReturn("novaSenhaHash");

        authService.esqueciSenha(requestDTO);

        verify(tokenBlocklistService).invalidarSessoesAnteriores(eq(profissionalId), any(Instant.class));
    }

    @Test
    @DisplayName("Esqueci senha: nao deve invalidar sessoes quando o CPF nao confere")
    void esqueciSenhaNaoDeveInvalidarSessoesQuandoCpfNaoConfere() {
        EsqueciSenhaRequestDTO requestDTO = new EsqueciSenhaRequestDTO("user@email.com", "111.111.111-11", "novaSenha123");
        ProfissionalSaude usuario = mock(ProfissionalSaude.class);

        when(profissionalRepository.findByEmailIgnoreCase("user@email.com")).thenReturn(Optional.of(usuario));
        when(usuario.getAtivo()).thenReturn(true);
        when(usuario.getPerfil()).thenReturn("ATENDIMENTO");
        when(usuario.getCpf()).thenReturn("00000001082");

        assertThrows(BadCredentialsException.class, () -> authService.esqueciSenha(requestDTO));

        verifyNoInteractions(tokenBlocklistService);
    }

    @Test
    @DisplayName("Redefinir senha: deve gravar a senha, invalidar as sessoes anteriores e emitir token novo nessa ordem")
    void redefinirSenhaDeveInvalidarSessoesEEmitirTokenNovo() {
        UUID usuarioId = UUID.randomUUID();
        UUID profissionalId = UUID.randomUUID();
        ProfissionalSaude profissional = mock(ProfissionalSaude.class);

        when(profissionalRepository.findById(profissionalId)).thenReturn(Optional.of(profissional));
        when(profissional.getAtivo()).thenReturn(true);
        when(profissional.getPerfil()).thenReturn("ATENDIMENTO");
        when(profissional.getUsuarioId()).thenReturn(usuarioId);
        when(profissional.getId()).thenReturn(profissionalId);
        when(passwordEncoder.encode("novaSenha123")).thenReturn("novaSenhaHash");
        when(jwtService.gerarToken(profissional)).thenReturn("token-novo");

        String token = authService.redefinirSenha(profissionalId, new RedefinirSenhaRequestDTO("novaSenha123"));

        assertEquals("token-novo", token);
        ArgumentCaptor<Instant> corte = ArgumentCaptor.forClass(Instant.class);
        InOrder ordem = inOrder(profissionalRepository, tokenBlocklistService, jwtService);
        ordem.verify(profissionalRepository).definirSenhaPrimeiroAcesso(usuarioId, "novaSenhaHash");
        ordem.verify(tokenBlocklistService).invalidarSessoesAnteriores(eq(profissionalId), corte.capture());
        ordem.verify(jwtService).gerarToken(profissional);
        assertFalse(corte.getValue().isAfter(Instant.now()));
    }

    @Test
    @DisplayName("Redefinir senha: nao deve invalidar sessoes nem emitir token quando o usuario esta inativo")
    void redefinirSenhaNaoDeveInvalidarSessoesQuandoUsuarioInativo() {
        UUID profissionalId = UUID.randomUUID();
        ProfissionalSaude profissional = mock(ProfissionalSaude.class);

        when(profissionalRepository.findById(profissionalId)).thenReturn(Optional.of(profissional));
        when(profissional.getAtivo()).thenReturn(false);

        assertThrows(BadCredentialsException.class,
                () -> authService.redefinirSenha(profissionalId, new RedefinirSenhaRequestDTO("novaSenha123")));

        verifyNoInteractions(tokenBlocklistService);
        verify(jwtService, never()).gerarToken(any());
    }

    @Test
    @DisplayName("Esqueci senha: o corte de sessao nao deve ficar no futuro")
    void esqueciSenhaNaoDeveDeslocarOCorteParaOFuturo() {
        UUID usuarioId = UUID.randomUUID();
        UUID profissionalId = UUID.randomUUID();
        EsqueciSenhaRequestDTO requestDTO = new EsqueciSenhaRequestDTO("user@email.com", "000.000.010-82", "novaSenha123");
        ProfissionalSaude usuario = mock(ProfissionalSaude.class);

        when(profissionalRepository.findByEmailIgnoreCase("user@email.com")).thenReturn(Optional.of(usuario));
        when(usuario.getAtivo()).thenReturn(true);
        when(usuario.getPerfil()).thenReturn("ATENDIMENTO");
        when(usuario.getCpf()).thenReturn("00000001082");
        when(usuario.getUsuarioId()).thenReturn(usuarioId);
        when(usuario.getId()).thenReturn(profissionalId);
        when(passwordEncoder.encode("novaSenha123")).thenReturn("novaSenhaHash");

        authService.esqueciSenha(requestDTO);

        ArgumentCaptor<Instant> corte = ArgumentCaptor.forClass(Instant.class);
        verify(tokenBlocklistService).invalidarSessoesAnteriores(eq(profissionalId), corte.capture());
        assertFalse(corte.getValue().isAfter(Instant.now()));
    }
}
