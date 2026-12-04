package com.ejurevics.motolog.motorcycle;

import org.springframework.data.jpa.repository.JpaRepository;

interface MotorcycleRepository extends JpaRepository<Motorcycle, Long> {

    boolean existsByPlate(String plate);

    boolean existsByPlateAndIdNot(String plate, Long id);
}
