package br.com.castrapet.repository;

import br.com.castrapet.domain.Agendamento;
import br.com.castrapet.domain.StatusAgendamento;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface AgendamentoRepository extends JpaRepository<Agendamento, Long>, JpaSpecificationExecutor<Agendamento> {

    @EntityGraph(attributePaths = {"pet", "pet.tutor", "veterinario"})
    List<Agendamento> findByPetTutorIdOrderByDataAgendamentoDescIdDesc(Long tutorId);

    @EntityGraph(attributePaths = {"pet", "pet.tutor", "veterinario"})
    Optional<Agendamento> findWithDetalhesById(Long id);

    long countByDataAgendamentoAndStatusNot(LocalDate data, StatusAgendamento status);

    boolean existsByPetIdAndStatusIn(Long petId, Collection<StatusAgendamento> status);

    @Query("select a.status, count(a) from Agendamento a group by a.status")
    List<Object[]> contarPorStatus();

    /** Serializa agendamentos concorrentes para a mesma data (lock consultivo até o fim da transação). */
    @Query(value = "select count(*) from (select pg_advisory_xact_lock(:chave) as l) t", nativeQuery = true)
    long travarData(@Param("chave") long chave);
}
