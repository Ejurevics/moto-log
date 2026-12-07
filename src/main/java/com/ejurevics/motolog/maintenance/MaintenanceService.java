package com.ejurevics.motolog.maintenance;

import com.ejurevics.motolog.motorcycle.Motorcycle;
import com.ejurevics.motolog.motorcycle.MotorcycleService;
import com.ejurevics.motolog.shared.pagination.PageRequests;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;

@Service
public class MaintenanceService {

    /** Na criação ainda não existe id para ignorar nas consultas da regra de km. */
    private static final long NO_ID = -1L;

    /** Limites usados quando o filtro de período não é informado. */
    static final LocalDate MIN_DATE = LocalDate.of(1900, 1, 1);
    static final LocalDate MAX_DATE = LocalDate.of(9999, 12, 31);

    /** Ordenação fixa: mais recente primeiro; no mesmo dia, a cadastrada por último primeiro. */
    static final Sort LIST_ORDER = Sort.by(Sort.Order.desc("serviceDate"), Sort.Order.desc("id"));

    private final MaintenanceRepository repository;
    private final MotorcycleService motorcycleService;

    MaintenanceService(MaintenanceRepository repository, MotorcycleService motorcycleService) {
        this.repository = repository;
        this.motorcycleService = motorcycleService;
    }

    @Transactional
    public MaintenanceResponse create(Long motorcycleId, MaintenanceRequest request) {
        Motorcycle motorcycle = motorcycleService.findEntityById(motorcycleId);
        validateKmSequence(motorcycleId, request, NO_ID);

        Maintenance saved = repository.save(MaintenanceMapper.toEntity(motorcycle, request));
        motorcycle.raiseKmTo(request.km());
        return MaintenanceMapper.toResponse(saved);
    }

    @Transactional(readOnly = true)
    public Page<MaintenanceResponse> findAll(Long motorcycleId, LocalDate from, LocalDate to, int page, int size) {
        if (from != null && to != null && from.isAfter(to)) {
            throw new InvalidPeriodException(from, to);
        }
        motorcycleService.findEntityById(motorcycleId);

        return repository.findByMotorcycleIdAndServiceDateBetween(
                        motorcycleId,
                        from != null ? from : MIN_DATE,
                        to != null ? to : MAX_DATE,
                        PageRequests.of(page, size, LIST_ORDER))
                .map(MaintenanceMapper::toResponse);
    }

    @Transactional(readOnly = true)
    public MaintenanceResponse findById(Long motorcycleId, Long id) {
        return MaintenanceMapper.toResponse(getOrThrow(motorcycleId, id));
    }

    @Transactional
    public MaintenanceResponse update(Long motorcycleId, Long id, MaintenanceRequest request) {
        Maintenance maintenance = getOrThrow(motorcycleId, id);
        validateKmSequence(motorcycleId, request, id);

        MaintenanceMapper.updateEntity(maintenance, request);
        maintenance.getMotorcycle().raiseKmTo(request.km());
        return MaintenanceMapper.toResponse(maintenance);
    }

    /** Excluir nunca quebra a sequência de km, então é sempre permitido. O km da moto não é reduzido. */
    @Transactional
    public void delete(Long motorcycleId, Long id) {
        repository.delete(getOrThrow(motorcycleId, id));
    }

    /**
     * Regra de km: ordenando as manutenções por data, o km nunca diminui.
     * O km informado precisa ficar entre o maior km das manutenções anteriores
     * e o menor km das posteriores. Manutenções no mesmo dia não são comparadas entre si.
     */
    private void validateKmSequence(Long motorcycleId, MaintenanceRequest request, Long excludeId) {
        int km = request.km();
        repository.findMaxKmBefore(motorcycleId, request.serviceDate(), excludeId)
                .filter(previousKm -> km < previousKm)
                .ifPresent(previousKm -> {
                    throw KmOutOfSequenceException.lowerThanPrevious(km, previousKm);
                });
        repository.findMinKmAfter(motorcycleId, request.serviceDate(), excludeId)
                .filter(nextKm -> km > nextKm)
                .ifPresent(nextKm -> {
                    throw KmOutOfSequenceException.higherThanNext(km, nextKm);
                });
    }

    private Maintenance getOrThrow(Long motorcycleId, Long id) {
        return repository.findByIdAndMotorcycleId(id, motorcycleId)
                .orElseThrow(() -> new MaintenanceNotFoundException(id, motorcycleId));
    }
}
