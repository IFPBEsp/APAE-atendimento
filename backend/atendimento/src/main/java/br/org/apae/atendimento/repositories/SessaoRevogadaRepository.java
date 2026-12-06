package br.org.apae.atendimento.repositories;

import br.org.apae.atendimento.entities.SessaoRevogada;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

@Repository
public interface SessaoRevogadaRepository extends JpaRepository<SessaoRevogada, String> {

    @Transactional
    @Modifying
    @Query(value = "INSERT INTO atendimento.sessao_revogada (jti, expira_em) VALUES (:jti, :expiraEm) ON CONFLICT (jti) DO NOTHING", nativeQuery = true)
    int registrar(@Param("jti") String jti, @Param("expiraEm") Instant expiraEm);

    @Transactional
    @Modifying
    @Query("DELETE FROM SessaoRevogada s WHERE s.expiraEm < :limite")
    int removerExpiradas(@Param("limite") Instant limite);
}
