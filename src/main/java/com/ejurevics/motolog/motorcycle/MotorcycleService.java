package com.ejurevics.motolog.motorcycle;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class MotorcycleService {

    private final MotorcycleRepository repository;

    MotorcycleService(MotorcycleRepository repository) {
        this.repository = repository;
    }

    @Transactional
    public MotorcycleResponse create(MotorcycleRequest request) {
        Motorcycle motorcycle = MotorcycleMapper.toEntity(request);
        if (motorcycle.getPlate() != null && repository.existsByPlate(motorcycle.getPlate())) {
            throw new DuplicatePlateException(motorcycle.getPlate());
        }
        return MotorcycleMapper.toResponse(repository.save(motorcycle));
    }

    @Transactional(readOnly = true)
    public List<MotorcycleResponse> findAll() {
        return repository.findAll().stream()
                .map(MotorcycleMapper::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public MotorcycleResponse findById(Long id) {
        return MotorcycleMapper.toResponse(getOrThrow(id));
    }

    @Transactional
    public MotorcycleResponse update(Long id, MotorcycleRequest request) {
        Motorcycle motorcycle = getOrThrow(id);
        String plate = MotorcycleMapper.normalizePlate(request.plate());
        if (plate != null && repository.existsByPlateAndIdNot(plate, id)) {
            throw new DuplicatePlateException(plate);
        }
        repository.findMaxMaintenanceKm(id)
                .filter(maxKm -> request.currentKm() < maxKm)
                .ifPresent(maxKm -> {
                    throw new KmBelowLastMaintenanceException(request.currentKm(), maxKm);
                });
        MotorcycleMapper.updateEntity(motorcycle, request);
        return MotorcycleMapper.toResponse(motorcycle);
    }

    /** Moto com manutenções não pode ser excluída: o histórico é preservado (409). */
    @Transactional
    public void delete(Long id) {
        Motorcycle motorcycle = getOrThrow(id);
        if (repository.hasMaintenances(id)) {
            throw new MotorcycleHasMaintenancesException(id);
        }
        repository.delete(motorcycle);
    }

    /**
     * Devolve a entidade para outras funcionalidades (ex.: manutenções) que precisam se relacionar com a moto.
     * Lança 404 se ela não existir. Participa da transação de quem chama, então a entidade
     * devolvida continua gerenciada e alterações nela são salvas no fim da transação.
     */
    public Motorcycle findEntityById(Long id) {
        return getOrThrow(id);
    }

    private Motorcycle getOrThrow(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new MotorcycleNotFoundException(id));
    }
}
