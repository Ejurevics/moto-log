package com.ejurevics.motolog.maintenance;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.Optional;

interface MaintenanceRepository extends JpaRepository<Maintenance, Long> {

    Optional<Maintenance> findByIdAndMotorcycleId(Long id, Long motorcycleId);

    Page<Maintenance> findByMotorcycleIdAndServiceDateBetween(
            Long motorcycleId, LocalDate from, LocalDate to, Pageable pageable);

    /**
     * Maior km entre as manutenções da moto com data ANTERIOR a {@code date},
     * ignorando a manutenção {@code excludeId} (usado na edição; passe -1 na criação).
     */
    @Query("""
            select max(m.km) from Maintenance m
            where m.motorcycle.id = :motorcycleId
              and m.serviceDate < :date
              and m.id <> :excludeId
            """)
    Optional<Integer> findMaxKmBefore(@Param("motorcycleId") Long motorcycleId,
                                      @Param("date") LocalDate date,
                                      @Param("excludeId") Long excludeId);

    /** Menor km entre as manutenções da moto com data POSTERIOR a {@code date}, ignorando {@code excludeId}. */
    @Query("""
            select min(m.km) from Maintenance m
            where m.motorcycle.id = :motorcycleId
              and m.serviceDate > :date
              and m.id <> :excludeId
            """)
    Optional<Integer> findMinKmAfter(@Param("motorcycleId") Long motorcycleId,
                                     @Param("date") LocalDate date,
                                     @Param("excludeId") Long excludeId);
}
