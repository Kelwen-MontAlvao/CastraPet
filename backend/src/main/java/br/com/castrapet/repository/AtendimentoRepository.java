package br.com.castrapet.repository;

import br.com.castrapet.domain.Atendimento;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;

public interface AtendimentoRepository extends JpaRepository<Atendimento, Long> {

    boolean existsByAgendamentoId(Long agendamentoId);

    @Query("select at from Atendimento at join fetch at.agendamento where at.agendamento.id in :ids")
    List<Atendimento> buscarPorAgendamentos(@Param("ids") Collection<Long> ids);
}
