package br.org.apae.atendimento.repositories;

import br.org.apae.atendimento.entities.SessaoCorteProfissional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.UUID;

@Repository
public interface SessaoCorteProfissionalRepository extends JpaRepository<SessaoCorteProfissional, UUID> {

    @Transactional
    @Modifying
    @Query(value = "INSERT INTO atendimento.sessao_corte_profissional (profissional_id, invalidar_antes_de) VALUES (:profissionalId, :corte) ON CONFLICT (profissional_id) DO UPDATE SET invalidar_antes_de = GREATEST(atendimento.sessao_corte_profissional.invalidar_antes_de, EXCLUDED.invalidar_antes_de)", nativeQuery = true)
    int definirCorte(@Param("profissionalId") UUID profissionalId, @Param("corte") Instant corte);
}
