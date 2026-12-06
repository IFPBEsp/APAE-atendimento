package br.org.apae.atendimento.security;

import br.org.apae.atendimento.repositories.SessaoCorteProfissionalRepository;
import br.org.apae.atendimento.repositories.SessaoRevogadaRepository;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Date;
import java.util.UUID;

@Service
public class TokenBlocklistService {

    private final SessaoRevogadaRepository sessaoRevogadaRepository;
    private final SessaoCorteProfissionalRepository sessaoCorteProfissionalRepository;

    public TokenBlocklistService(SessaoRevogadaRepository sessaoRevogadaRepository,
                                 SessaoCorteProfissionalRepository sessaoCorteProfissionalRepository) {
        this.sessaoRevogadaRepository = sessaoRevogadaRepository;
        this.sessaoCorteProfissionalRepository = sessaoCorteProfissionalRepository;
    }

    public void revogar(String jti, Date expiracaoToken) {
        if (jti == null || jti.isBlank() || expiracaoToken == null) return;
        sessaoRevogadaRepository.registrar(jti, expiracaoToken.toInstant());
    }

    public boolean estaRevogado(String jti) {
        if (jti == null || jti.isBlank()) return false;
        return sessaoRevogadaRepository.existsById(jti);
    }

    public void invalidarSessoesAnteriores(UUID profissionalId, Instant corte) {
        if (profissionalId == null || corte == null) return;
        sessaoCorteProfissionalRepository.definirCorte(profissionalId, corte);
    }

    public boolean sessaoInvalidada(UUID profissionalId, Date emitidoEm) {
        if (profissionalId == null || emitidoEm == null) return true;
        return sessaoCorteProfissionalRepository.findById(profissionalId)
                .map(corte -> emitidoEm.toInstant()
                        .isBefore(corte.getInvalidarAntesDe().truncatedTo(ChronoUnit.SECONDS)))
                .orElse(false);
    }

    @Scheduled(cron = "${auth.revogacao.limpeza-cron:0 0 * * * *}")
    public void limparExpiradas() {
        sessaoRevogadaRepository.removerExpiradas(Instant.now());
    }
}
