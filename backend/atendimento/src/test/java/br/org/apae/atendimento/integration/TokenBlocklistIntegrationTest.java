package br.org.apae.atendimento.integration;

import br.org.apae.atendimento.security.TokenBlocklistService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Date;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TokenBlocklistIntegrationTest extends AbstractIntegrationTest {

    private static final Instant AGORA = Instant.now().truncatedTo(ChronoUnit.SECONDS);

    @Autowired
    private TokenBlocklistService tokenBlocklistService;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @BeforeEach
    void limparTabelas() {
        jdbcTemplate.update("DELETE FROM atendimento.sessao_revogada");
        jdbcTemplate.update("DELETE FROM atendimento.sessao_corte_profissional");
    }

    private int contarRevogadas(String jti) {
        Integer total = jdbcTemplate.queryForObject(
                "SELECT count(*) FROM atendimento.sessao_revogada WHERE jti = ?", Integer.class, jti);
        return total == null ? 0 : total;
    }

    @Test
    @DisplayName("Deve manter o token revogado gravado no banco")
    void deveManterTokenRevogadoNoBanco() {
        String jti = UUID.randomUUID().toString();

        tokenBlocklistService.revogar(jti, Date.from(AGORA.plusSeconds(1800)));

        assertTrue(tokenBlocklistService.estaRevogado(jti));
        assertFalse(tokenBlocklistService.estaRevogado(UUID.randomUUID().toString()));
        assertEquals(1, contarRevogadas(jti));
    }

    @Test
    @DisplayName("Deve aceitar a revogacao repetida do mesmo token")
    void deveAceitarRevogacaoRepetida() {
        String jti = UUID.randomUUID().toString();

        tokenBlocklistService.revogar(jti, Date.from(AGORA.plusSeconds(1800)));
        tokenBlocklistService.revogar(jti, Date.from(AGORA.plusSeconds(1800)));

        assertEquals(1, contarRevogadas(jti));
    }

    @Test
    @DisplayName("Deve invalidar apenas os tokens emitidos antes do corte")
    void deveInvalidarApenasTokensEmitidosAntesDoCorte() {
        UUID profissionalId = UUID.randomUUID();
        UUID outroProfissionalId = UUID.randomUUID();

        tokenBlocklistService.invalidarSessoesAnteriores(profissionalId, AGORA);

        assertTrue(tokenBlocklistService.sessaoInvalidada(profissionalId, Date.from(AGORA.minusSeconds(1))));
        assertFalse(tokenBlocklistService.sessaoInvalidada(profissionalId, Date.from(AGORA)));
        assertFalse(tokenBlocklistService.sessaoInvalidada(profissionalId, Date.from(AGORA.plusSeconds(30))));
        assertFalse(tokenBlocklistService.sessaoInvalidada(outroProfissionalId, Date.from(AGORA.minusSeconds(1))));
    }

    @Test
    @DisplayName("Nao deve retroceder o corte quando chega um corte mais antigo")
    void naoDeveRetrocederCorte() {
        UUID profissionalId = UUID.randomUUID();

        tokenBlocklistService.invalidarSessoesAnteriores(profissionalId, AGORA);
        tokenBlocklistService.invalidarSessoesAnteriores(profissionalId, AGORA.minusSeconds(60));

        assertTrue(tokenBlocklistService.sessaoInvalidada(profissionalId, Date.from(AGORA.minusSeconds(30))));
    }

    @Test
    @DisplayName("Deve remover na limpeza apenas as sessoes revogadas expiradas")
    void deveRemoverApenasExpiradasNaLimpeza() {
        String expirado = UUID.randomUUID().toString();
        String valido = UUID.randomUUID().toString();

        tokenBlocklistService.revogar(expirado, Date.from(AGORA.minusSeconds(60)));
        tokenBlocklistService.revogar(valido, Date.from(AGORA.plusSeconds(1800)));

        tokenBlocklistService.limparExpiradas();

        assertEquals(0, contarRevogadas(expirado));
        assertEquals(1, contarRevogadas(valido));
    }
}
