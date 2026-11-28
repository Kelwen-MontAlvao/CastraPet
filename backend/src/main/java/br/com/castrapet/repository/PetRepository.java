package br.com.castrapet.repository;

import br.com.castrapet.domain.Especie;
import br.com.castrapet.domain.Pet;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface PetRepository extends JpaRepository<Pet, Long> {

    Optional<Pet> findByTutorIdAndNomeIgnoreCaseAndEspecie(Long tutorId, String nome, Especie especie);
}
