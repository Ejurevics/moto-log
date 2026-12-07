package com.ejurevics.motolog.motorcycle;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

interface MotorcycleRepository extends JpaRepository<Motorcycle, Long> {

    boolean existsByPlate(String plate);

    boolean existsByPlateAndIdNot(String plate, Long id);

    /*
     * As consultas abaixo leem a tabela de manutenções pelo nome da entidade no JPQL ("Maintenance"),
     * sem importar classes do pacote maintenance. Assim o pacote motorcycle não depende do maintenance
     * (só o contrário), e não criamos dependência circular entre os pacotes.
     */

    @Query("select count(m) > 0 from Maintenance m where m.motorcycle.id = :motorcycleId")
    boolean hasMaintenances(@Param("motorcycleId") Long motorcycleId);

    @Query("select max(m.km) from Maintenance m where m.motorcycle.id = :motorcycleId")
    Optional<Integer> findMaxMaintenanceKm(@Param("motorcycleId") Long motorcycleId);
}
