package br.org.apae.atendimento.entities;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

@Entity
@Table(name = "sessao_revogada", schema = "atendimento")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class SessaoRevogada {

    @Id
    @Column(name = "jti", nullable = false, length = 64)
    private String jti;

    @Column(name = "expira_em", nullable = false)
    private Instant expiraEm;
}
