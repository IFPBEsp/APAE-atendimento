package br.org.apae.atendimento.security;

import br.org.apae.atendimento.entities.SessaoCorteProfissional;
import br.org.apae.atendimento.repositories.SessaoCorteProfissionalRepository;
import br.org.apae.atendimento.repositories.SessaoRevogadaRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataAccessResourceFailureException;

import java.time.Instant;
import java.util.Date;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TokenBlocklistServiceTest {

    private static final String JTI = "jti-123";
    private static final Instant CORTE = Instant.parse("2026-12-05T12:00:00Z");

    @Mock
    private SessaoRevogadaRepository sessaoRevogadaRepository;

    @Mock
    private SessaoCorteProfissionalRepository sessaoCorteProfissionalRepository;

    @InjectMocks
    private TokenBlocklistService service;

    @Test
    @DisplayName("Deve registrar o jti revogado com a expiracao do token")
    void deveRegistrarJtiRevogado() {
        Date expiracao = Date.from(CORTE);

        service.revogar(JTI, expiracao);

        verify(sessaoRevogadaRepository).registrar(JTI, CORTE);
    }

    @Test
    @DisplayName("Nao deve registrar quando jti ou expiracao forem invalidos")
    void naoDeveRegistrarQuandoDadosInvalidos() {
        service.revogar(null, Date.from(CORTE));
        service.revogar(" ", Date.from(CORTE));
        service.revogar(JTI, null);

        verifyNoInteractions(sessaoRevogadaRepository);
    }

    @Test
    @DisplayName("Deve informar que o token esta revogado quando o jti existe no banco")
    void deveInformarRevogadoQuandoExiste() {
        when(sessaoRevogadaRepository.existsById(JTI)).thenReturn(true);

        assertTrue(service.estaRevogado(JTI));
    }

    @Test
    @DisplayName("Deve informar que o token nao esta revogado quando o jti nao existe")
    void deveInformarNaoRevogadoQuandoNaoExiste() {
        when(sessaoRevogadaRepository.existsById(JTI)).thenReturn(false);

        assertFalse(service.estaRevogado(JTI));
    }

    @Test
    @DisplayName("Deve negar acesso quando a consulta de revogados falhar")
    void deveNegarAcessoQuandoConsultaDeRevogadosFalhar() {
        when(sessaoRevogadaRepository.existsById(JTI))
                .thenThrow(new DataAccessResourceFailureException("banco indisponivel"));

        assertTrue(service.estaRevogado(JTI));
    }

    @Test
    @DisplayName("Deve gravar o corte de sessao do profissional")
    void deveGravarCorteDeSessao() {
        UUID profissionalId = UUID.randomUUID();

        service.invalidarSessoesAnteriores(profissionalId, CORTE);

        verify(sessaoCorteProfissionalRepository).definirCorte(profissionalId, CORTE);
    }

    @Test
    @DisplayName("Nao deve gravar corte com dados nulos")
    void naoDeveGravarCorteComDadosNulos() {
        service.invalidarSessoesAnteriores(null, CORTE);
        service.invalidarSessoesAnteriores(UUID.randomUUID(), null);

        verifyNoInteractions(sessaoCorteProfissionalRepository);
    }

    @Test
    @DisplayName("Deve invalidar token emitido antes do corte")
    void deveInvalidarTokenEmitidoAntesDoCorte() {
        UUID profissionalId = UUID.randomUUID();
        when(sessaoCorteProfissionalRepository.findById(profissionalId))
                .thenReturn(Optional.of(new SessaoCorteProfissional(profissionalId, CORTE)));

        assertTrue(service.sessaoInvalidada(profissionalId, Date.from(CORTE.minusSeconds(1))));
    }

    @Test
    @DisplayName("Nao deve invalidar token emitido no corte ou depois dele")
    void naoDeveInvalidarTokenEmitidoDepoisDoCorte() {
        UUID profissionalId = UUID.randomUUID();
        when(sessaoCorteProfissionalRepository.findById(profissionalId))
                .thenReturn(Optional.of(new SessaoCorteProfissional(profissionalId, CORTE)));

        assertFalse(service.sessaoInvalidada(profissionalId, Date.from(CORTE)));
        assertFalse(service.sessaoInvalidada(profissionalId, Date.from(CORTE.plusSeconds(5))));
    }

    @Test
    @DisplayName("Nao deve invalidar quando o profissional nao tem corte")
    void naoDeveInvalidarQuandoNaoHaCorte() {
        UUID profissionalId = UUID.randomUUID();
        when(sessaoCorteProfissionalRepository.findById(profissionalId)).thenReturn(Optional.empty());

        assertFalse(service.sessaoInvalidada(profissionalId, Date.from(CORTE)));
    }

    @Test
    @DisplayName("Deve invalidar quando a data de emissao ou o profissional forem nulos")
    void deveInvalidarQuandoDadosNulos() {
        assertTrue(service.sessaoInvalidada(null, Date.from(CORTE)));
        assertTrue(service.sessaoInvalidada(UUID.randomUUID(), null));

        verify(sessaoCorteProfissionalRepository, never()).findById(null);
    }

    @Test
    @DisplayName("Deve negar acesso quando a consulta do corte falhar")
    void deveNegarAcessoQuandoConsultaDoCorteFalhar() {
        UUID profissionalId = UUID.randomUUID();
        when(sessaoCorteProfissionalRepository.findById(profissionalId))
                .thenThrow(new DataAccessResourceFailureException("banco indisponivel"));

        assertTrue(service.sessaoInvalidada(profissionalId, Date.from(CORTE)));
    }

    @Test
    @DisplayName("Deve remover as sessoes revogadas expiradas na limpeza agendada")
    void deveRemoverExpiradasNaLimpeza() {
        service.limparExpiradas();

        verify(sessaoRevogadaRepository).removerExpiradas(org.mockito.ArgumentMatchers.any(Instant.class));
    }
}
