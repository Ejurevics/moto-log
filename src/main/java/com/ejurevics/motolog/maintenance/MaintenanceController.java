package com.ejurevics.motolog.maintenance;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/motorcycles/{motorcycleId}/maintenances")
@Tag(name = "Manutenções", description = "Histórico de manutenções de uma moto")
class MaintenanceController {

    private final MaintenanceService service;

    MaintenanceController(MaintenanceService service) {
        this.service = service;
    }

    @PostMapping
    @Operation(summary = "Registrar manutenção",
            description = "O km precisa respeitar a ordem cronológica das manutenções da moto. "
                    + "Se for maior que o km atual da moto, o km da moto é atualizado.")
    @ApiResponse(responseCode = "201", description = "Manutenção registrada")
    @ApiResponse(responseCode = "400", description = "Dados inválidos",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "404", description = "Moto não encontrada",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "422", description = "Km fora da sequência das manutenções",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    ResponseEntity<MaintenanceResponse> create(@PathVariable Long motorcycleId,
                                               @Valid @RequestBody MaintenanceRequest request) {
        MaintenanceResponse created = service.create(motorcycleId, request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(created.id())
                .toUri();
        return ResponseEntity.created(location).body(created);
    }

    @GetMapping
    @Operation(summary = "Listar manutenções",
            description = "Ordenadas da mais recente para a mais antiga. O período é opcional e inclusivo.")
    @ApiResponse(responseCode = "200", description = "Lista de manutenções")
    @ApiResponse(responseCode = "400", description = "Período inválido (from depois de to)",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "404", description = "Moto não encontrada",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    List<MaintenanceResponse> findAll(
            @PathVariable Long motorcycleId,
            @Parameter(description = "Data inicial (inclusiva)", example = "2026-01-01")
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @Parameter(description = "Data final (inclusiva)", example = "2026-12-31")
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return service.findAll(motorcycleId, from, to);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Buscar manutenção")
    @ApiResponse(responseCode = "200", description = "Manutenção encontrada")
    @ApiResponse(responseCode = "404", description = "Manutenção não encontrada nesta moto",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    MaintenanceResponse findById(@PathVariable Long motorcycleId, @PathVariable Long id) {
        return service.findById(motorcycleId, id);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Editar manutenção")
    @ApiResponse(responseCode = "200", description = "Manutenção atualizada")
    @ApiResponse(responseCode = "400", description = "Dados inválidos",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "404", description = "Manutenção não encontrada nesta moto",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "422", description = "Km fora da sequência das manutenções",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    MaintenanceResponse update(@PathVariable Long motorcycleId, @PathVariable Long id,
                               @Valid @RequestBody MaintenanceRequest request) {
        return service.update(motorcycleId, id, request);
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Excluir manutenção")
    @ApiResponse(responseCode = "204", description = "Manutenção excluída")
    @ApiResponse(responseCode = "404", description = "Manutenção não encontrada nesta moto",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    ResponseEntity<Void> delete(@PathVariable Long motorcycleId, @PathVariable Long id) {
        service.delete(motorcycleId, id);
        return ResponseEntity.noContent().build();
    }
}
