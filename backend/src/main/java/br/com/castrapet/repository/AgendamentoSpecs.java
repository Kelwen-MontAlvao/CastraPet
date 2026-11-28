package br.com.castrapet.repository;

import br.com.castrapet.domain.Agendamento;
import br.com.castrapet.domain.StatusAgendamento;
import jakarta.persistence.criteria.JoinType;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public final class AgendamentoSpecs {

    private AgendamentoSpecs() {
    }

    public static Specification<Agendamento> filtrar(LocalDate data, StatusAgendamento status) {
        return (root, query, cb) -> {
            Class<?> tipo = query.getResultType();
            if (tipo != Long.class && tipo != long.class) {
                root.fetch("pet", JoinType.INNER).fetch("tutor", JoinType.INNER);
                root.fetch("veterinario", JoinType.LEFT);
            }
            List<Predicate> predicados = new ArrayList<>();
            if (data != null) {
                predicados.add(cb.equal(root.get("dataAgendamento"), data));
            }
            if (status != null) {
                predicados.add(cb.equal(root.get("status"), status));
            }
            return cb.and(predicados.toArray(new Predicate[0]));
        };
    }
}
