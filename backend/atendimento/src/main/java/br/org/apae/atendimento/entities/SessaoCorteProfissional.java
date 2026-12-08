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
import java.util.UUID;

@Entity
@Table(name = "sessao_corte_profissional", schema = "atendimento")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class SessaoCorteProfissional {

    @Id
    @Column(name = "profissional_id", nullable = false)
    private UUID profissionalId;

    @Column(name = "invalidar_antes_de", nullable = false)
    private Instant invalidarAntesDe;
}
