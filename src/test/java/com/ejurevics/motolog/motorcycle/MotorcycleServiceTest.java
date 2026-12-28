package com.ejurevics.motolog.motorcycle;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MotorcycleServiceTest {

    @Mock
    private MotorcycleRepository repository;

    private MotorcycleService service;

    @BeforeEach
    void setUp() {
        service = new MotorcycleService(repository);
    }

    @Test
    void create_normalizesPlateAndSaves() {
        when(repository.existsByPlate("ABC1D23")).thenReturn(false);
        when(repository.save(any(Motorcycle.class))).thenAnswer(invocation -> withId(invocation.getArgument(0), 1L));

        MotorcycleResponse response = service.create(new MotorcycleRequest(" CG 160 ", 2020, 15300, "abc-1d23"));

        ArgumentCaptor<Motorcycle> saved = ArgumentCaptor.forClass(Motorcycle.class);
        verify(repository).save(saved.capture());
        assertThat(saved.getValue().getPlate()).isEqualTo("ABC1D23");
        assertThat(saved.getValue().getModel()).isEqualTo("CG 160");
        assertThat(response).isEqualTo(new MotorcycleResponse(1L, "CG 160", 2020, 15300, "ABC1D23"));
    }

    @Test
    void create_withoutPlate_skipsUniquenessCheck() {
        when(repository.save(any(Motorcycle.class))).thenAnswer(invocation -> withId(invocation.getArgument(0), 1L));

        MotorcycleResponse response = service.create(new MotorcycleRequest("CG 160", 2020, 0, "  "));

        assertThat(response.plate()).isNull();
        verify(repository, never()).existsByPlate(anyString());
    }

    @Test
    void create_withDuplicatePlate_throwsConflict() {
        when(repository.existsByPlate("ABC1234")).thenReturn(true);

        assertThatThrownBy(() -> service.create(new MotorcycleRequest("CG 160", 2020, 0, "ABC1234")))
                .isInstanceOf(DuplicatePlateException.class)
                .hasMessageContaining("ABC1234");
        verify(repository, never()).save(any());
    }

    @Test
    void findAll_mapsPageWithFixedOrder() {
        PageRequest expected = PageRequest.of(0, 20, MotorcycleService.LIST_ORDER);
        when(repository.findAll(expected)).thenReturn(new PageImpl<>(List.of(
                withId(new Motorcycle("CG 160", 2020, 100, null), 1L),
                withId(new Motorcycle("XRE 300", 2023, 200, "ABC1D23"), 2L)), expected, 2));

        Page<MotorcycleResponse> page = service.findAll(0, 20);

        assertThat(page.getContent()).extracting(MotorcycleResponse::id).containsExactly(1L, 2L);
        assertThat(page.getTotalElements()).isEqualTo(2);
    }

    @Test
    void findAll_withSizeAboveMax_isCappedAt100() {
        when(repository.findAll(any(Pageable.class))).thenReturn(Page.empty());

        service.findAll(2, 500);

        ArgumentCaptor<Pageable> pageable = ArgumentCaptor.forClass(Pageable.class);
        verify(repository).findAll(pageable.capture());
        assertThat(pageable.getValue().getPageNumber()).isEqualTo(2);
        assertThat(pageable.getValue().getPageSize()).isEqualTo(100);
    }

    @Test
    void findById_whenMissing_throwsNotFound() {
        when(repository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.findById(99L))
                .isInstanceOf(MotorcycleNotFoundException.class)
                .hasMessageContaining("99");
    }

    @Test
    void update_changesAllFields() {
        Motorcycle existing = withId(new Motorcycle("CG 160", 2020, 100, null), 1L);
        when(repository.findById(1L)).thenReturn(Optional.of(existing));
        when(repository.existsByPlateAndIdNot("ABC1234", 1L)).thenReturn(false);

        MotorcycleResponse response = service.update(1L, new MotorcycleRequest("CG 160 Titan", 2021, 50, "abc 1234"));

        assertThat(response).isEqualTo(new MotorcycleResponse(1L, "CG 160 Titan", 2021, 50, "ABC1234"));
    }

    @Test
    void update_withPlateOfAnotherMotorcycle_throwsConflict() {
        Motorcycle existing = withId(new Motorcycle("CG 160", 2020, 100, null), 1L);
        when(repository.findById(1L)).thenReturn(Optional.of(existing));
        when(repository.existsByPlateAndIdNot("ABC1234", 1L)).thenReturn(true);

        assertThatThrownBy(() -> service.update(1L, new MotorcycleRequest("CG 160", 2020, 100, "ABC1234")))
                .isInstanceOf(DuplicatePlateException.class);
        assertThat(existing.getPlate()).isNull();
    }

    @Test
    void update_whenMissing_throwsNotFound() {
        when(repository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.update(99L, new MotorcycleRequest("CG 160", 2020, 0, null)))
                .isInstanceOf(MotorcycleNotFoundException.class);
    }

    @Test
    void update_withKmBelowHighestMaintenance_throws422() {
        Motorcycle existing = withId(new Motorcycle("CG 160", 2020, 12_000, null), 1L);
        when(repository.findById(1L)).thenReturn(Optional.of(existing));
        when(repository.findMaxMaintenanceKm(1L)).thenReturn(Optional.of(11_000));

        assertThatThrownBy(() -> service.update(1L, new MotorcycleRequest("CG 160", 2020, 10_999, null)))
                .isInstanceOf(KmBelowLastMaintenanceException.class)
                .hasMessage("O km atual (10999) não pode ser menor que o da manutenção de maior km (11000 km).");
        assertThat(existing.getCurrentKm()).isEqualTo(12_000);
    }

    @Test
    void update_withKmEqualToHighestMaintenance_isAccepted() {
        Motorcycle existing = withId(new Motorcycle("CG 160", 2020, 12_000, null), 1L);
        when(repository.findById(1L)).thenReturn(Optional.of(existing));
        when(repository.findMaxMaintenanceKm(1L)).thenReturn(Optional.of(11_000));

        MotorcycleResponse response = service.update(1L, new MotorcycleRequest("CG 160", 2020, 11_000, null));

        assertThat(response.currentKm()).isEqualTo(11_000);
    }

    @Test
    void delete_withMaintenances_throws409AndKeepsHistory() {
        Motorcycle existing = withId(new Motorcycle("CG 160", 2020, 100, null), 1L);
        when(repository.findById(1L)).thenReturn(Optional.of(existing));
        when(repository.hasMaintenances(1L)).thenReturn(true);

        assertThatThrownBy(() -> service.delete(1L))
                .isInstanceOf(MotorcycleHasMaintenancesException.class);
        verify(repository, never()).delete(any());
    }

    @Test
    void delete_removesExistingMotorcycle() {
        Motorcycle existing = withId(new Motorcycle("CG 160", 2020, 100, null), 1L);
        when(repository.findById(1L)).thenReturn(Optional.of(existing));

        service.delete(1L);

        verify(repository).delete(existing);
    }

    @Test
    void delete_whenMissing_throwsNotFound() {
        when(repository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.delete(99L))
                .isInstanceOf(MotorcycleNotFoundException.class);
        verify(repository, never()).delete(any());
    }

    /** Simula o id que o banco geraria ao salvar. */
    private static Motorcycle withId(Motorcycle motorcycle, Long id) {
        ReflectionTestUtils.setField(motorcycle, "id", id);
        return motorcycle;
    }
}
