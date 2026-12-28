package com.ejurevics.motolog.maintenance;

import com.ejurevics.motolog.motorcycle.Motorcycle;
import com.ejurevics.motolog.motorcycle.MotorcycleNotFoundException;
import com.ejurevics.motolog.motorcycle.MotorcycleService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MaintenanceServiceTest {

    private static final long MOTO_ID = 1L;
    private static final LocalDate APRIL_1 = LocalDate.of(2026, 4, 1);

    @Mock
    private MaintenanceRepository repository;

    @Mock
    private MotorcycleService motorcycleService;

    private MaintenanceService service;
    private Motorcycle motorcycle;

    @BeforeEach
    void setUp() {
        service = new MaintenanceService(repository, motorcycleService);
        motorcycle = withId(new Motorcycle("CG 160", 2020, 10_000, null), MOTO_ID);
    }

    // ---------- criação e regra de km ----------

    @Test
    void create_withHigherKm_savesAndRaisesMotorcycleKm() {
        givenMotorcycleExists();
        givenNeighbors(Optional.of(10_000), Optional.empty());
        givenSaveAssignsId(10L);

        MaintenanceResponse response = service.create(MOTO_ID, request(APRIL_1, 12_000));

        assertThat(response.id()).isEqualTo(10L);
        assertThat(response.motorcycleId()).isEqualTo(MOTO_ID);
        assertThat(motorcycle.getCurrentKm()).isEqualTo(12_000);
    }

    @Test
    void create_retroactiveBetweenNeighbors_isAcceptedAndDoesNotLowerMotorcycleKm() {
        givenMotorcycleExists();
        givenNeighbors(Optional.of(8_000), Optional.of(9_500));
        givenSaveAssignsId(10L);

        service.create(MOTO_ID, request(APRIL_1, 9_000));

        verify(repository).save(any(Maintenance.class));
        assertThat(motorcycle.getCurrentKm()).isEqualTo(10_000);
    }

    @Test
    void create_withKmEqualToNeighbors_isAccepted() {
        givenMotorcycleExists();
        givenNeighbors(Optional.of(9_000), Optional.of(9_000));
        givenSaveAssignsId(10L);

        service.create(MOTO_ID, request(APRIL_1, 9_000));

        verify(repository).save(any(Maintenance.class));
    }

    @Test
    void create_withKmLowerThanPrevious_throws422() {
        givenMotorcycleExists();
        when(repository.findMaxKmBefore(MOTO_ID, APRIL_1, -1L)).thenReturn(Optional.of(10_000));

        assertThatThrownBy(() -> service.create(MOTO_ID, request(APRIL_1, 9_999)))
                .isInstanceOf(KmOutOfSequenceException.class)
                .hasMessage("O km 9999 é menor que o de uma manutenção anterior (10000 km).");
        verify(repository, never()).save(any());
    }

    @Test
    void create_withKmHigherThanNext_throws422() {
        givenMotorcycleExists();
        givenNeighbors(Optional.empty(), Optional.of(9_000));

        assertThatThrownBy(() -> service.create(MOTO_ID, request(APRIL_1, 9_001)))
                .isInstanceOf(KmOutOfSequenceException.class)
                .hasMessage("O km 9001 é maior que o de uma manutenção posterior (9000 km).");
        verify(repository, never()).save(any());
    }

    @Test
    void create_whenMotorcycleMissing_throws404() {
        when(motorcycleService.findEntityById(99L)).thenThrow(new MotorcycleNotFoundException(99L));

        assertThatThrownBy(() -> service.create(99L, request(APRIL_1, 1_000)))
                .isInstanceOf(MotorcycleNotFoundException.class);
        verifyNoInteractions(repository);
    }

    // ---------- listagem e filtro ----------

    @Test
    void findAll_withoutPeriod_usesWideDefaultsAndFixedOrder() {
        givenMotorcycleExists();
        PageRequest expectedPage = PageRequest.of(0, 20, MaintenanceService.LIST_ORDER);
        when(repository.findByMotorcycleIdAndServiceDateBetween(
                MOTO_ID, MaintenanceService.MIN_DATE, MaintenanceService.MAX_DATE, expectedPage))
                .thenReturn(new PageImpl<>(List.of(maintenance(5L, APRIL_1, 9_000)), expectedPage, 1));

        assertThat(service.findAll(MOTO_ID, null, null, 0, 20).getContent())
                .extracting(MaintenanceResponse::id)
                .containsExactly(5L);
    }

    @Test
    void findAll_withPeriod_passesDatesAndCapsPageSize() {
        givenMotorcycleExists();
        LocalDate from = LocalDate.of(2026, 1, 1);
        LocalDate to = LocalDate.of(2026, 6, 30);
        when(repository.findByMotorcycleIdAndServiceDateBetween(eq(MOTO_ID), eq(from), eq(to), any(Pageable.class)))
                .thenReturn(Page.empty());

        service.findAll(MOTO_ID, from, to, 1, 1000);

        verify(repository).findByMotorcycleIdAndServiceDateBetween(
                MOTO_ID, from, to, PageRequest.of(1, 100, MaintenanceService.LIST_ORDER));
    }

    @Test
    void findAll_withFromAfterTo_throws400() {
        LocalDate from = LocalDate.of(2026, 6, 30);
        LocalDate to = LocalDate.of(2026, 1, 1);

        assertThatThrownBy(() -> service.findAll(MOTO_ID, from, to, 0, 20))
                .isInstanceOf(InvalidPeriodException.class);
        verifyNoInteractions(repository);
    }

    @Test
    void findAll_whenMotorcycleMissing_throws404() {
        when(motorcycleService.findEntityById(99L)).thenThrow(new MotorcycleNotFoundException(99L));

        assertThatThrownBy(() -> service.findAll(99L, null, null, 0, 20))
                .isInstanceOf(MotorcycleNotFoundException.class);
    }

    // ---------- busca, edição e exclusão ----------

    @Test
    void findById_fromAnotherMotorcycle_throws404() {
        when(repository.findByIdAndMotorcycleId(5L, MOTO_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.findById(MOTO_ID, 5L))
                .isInstanceOf(MaintenanceNotFoundException.class)
                .hasMessage("Manutenção com id 5 não encontrada na moto 1.");
    }

    @Test
    void update_ignoresItselfInKmCheck_andRaisesMotorcycleKm() {
        Maintenance existing = maintenance(5L, APRIL_1, 9_000);
        when(repository.findByIdAndMotorcycleId(5L, MOTO_ID)).thenReturn(Optional.of(existing));
        when(repository.findMaxKmBefore(MOTO_ID, APRIL_1, 5L)).thenReturn(Optional.empty());
        when(repository.findMinKmAfter(MOTO_ID, APRIL_1, 5L)).thenReturn(Optional.empty());

        MaintenanceResponse response = service.update(MOTO_ID, 5L, request(APRIL_1, 11_000));

        assertThat(response.km()).isEqualTo(11_000);
        assertThat(motorcycle.getCurrentKm()).isEqualTo(11_000);
    }

    @Test
    void update_withKmOutOfSequence_throws422AndKeepsData() {
        Maintenance existing = maintenance(5L, APRIL_1, 9_000);
        when(repository.findByIdAndMotorcycleId(5L, MOTO_ID)).thenReturn(Optional.of(existing));
        when(repository.findMaxKmBefore(MOTO_ID, APRIL_1, 5L)).thenReturn(Optional.of(8_000));

        assertThatThrownBy(() -> service.update(MOTO_ID, 5L, request(APRIL_1, 7_000)))
                .isInstanceOf(KmOutOfSequenceException.class);
        assertThat(existing.getKm()).isEqualTo(9_000);
    }

    @Test
    void delete_removesMaintenanceAndKeepsMotorcycleKm() {
        Maintenance existing = maintenance(5L, APRIL_1, 9_000);
        when(repository.findByIdAndMotorcycleId(5L, MOTO_ID)).thenReturn(Optional.of(existing));

        service.delete(MOTO_ID, 5L);

        verify(repository).delete(existing);
        assertThat(motorcycle.getCurrentKm()).isEqualTo(10_000);
    }

    @Test
    void delete_whenMissing_throws404() {
        when(repository.findByIdAndMotorcycleId(anyLong(), eq(MOTO_ID))).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.delete(MOTO_ID, 5L))
                .isInstanceOf(MaintenanceNotFoundException.class);
        verify(repository, never()).delete(any());
    }

    // ---------- helpers ----------

    private void givenMotorcycleExists() {
        when(motorcycleService.findEntityById(MOTO_ID)).thenReturn(motorcycle);
    }

    private void givenNeighbors(Optional<Integer> previousKm, Optional<Integer> nextKm) {
        when(repository.findMaxKmBefore(MOTO_ID, APRIL_1, -1L)).thenReturn(previousKm);
        when(repository.findMinKmAfter(MOTO_ID, APRIL_1, -1L)).thenReturn(nextKm);
    }

    private void givenSaveAssignsId(long id) {
        when(repository.save(any(Maintenance.class))).thenAnswer(invocation -> withId(invocation.getArgument(0), id));
    }

    private Maintenance maintenance(long id, LocalDate date, int km) {
        return withId(new Maintenance(motorcycle, date, km, MaintenanceType.OIL_CHANGE, new BigDecimal("89.90"), null), id);
    }

    private static MaintenanceRequest request(LocalDate date, int km) {
        return new MaintenanceRequest(date, km, MaintenanceType.OIL_CHANGE, new BigDecimal("89.90"), "  ");
    }

    private static <T> T withId(T entity, long id) {
        ReflectionTestUtils.setField(entity, "id", id);
        return entity;
    }
}
