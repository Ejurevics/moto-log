package com.ejurevics.motolog.motorcycle;

import com.ejurevics.motolog.shared.pagination.PageRequests;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.data.web.PagedModel;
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

@RestController
@RequestMapping("/motorcycles")
@Tag(name = "Motos", description = "Cadastro das motos")
class MotorcycleController {

    private final MotorcycleService service;

    MotorcycleController(MotorcycleService service) {
        this.service = service;
    }

    @PostMapping
    @Operation(summary = "Cadastrar moto")
    @ApiResponse(responseCode = "201", description = "Moto cadastrada")
    @ApiResponse(responseCode = "400", description = "Dados inválidos",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "409", description = "Placa já cadastrada",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    ResponseEntity<MotorcycleResponse> create(@Valid @RequestBody MotorcycleRequest request) {
        MotorcycleResponse created = service.create(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(created.id())
                .toUri();
        return ResponseEntity.created(location).body(created);
    }

    @GetMapping
    @Operation(summary = "Listar motos", description = "Paginado e ordenado por modelo (A→Z).")
    @ApiResponse(responseCode = "200", description = "Página de motos")
    @ApiResponse(responseCode = "400", description = "Parâmetros de paginação inválidos",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    PagedModel<MotorcycleResponse> findAll(
            @Parameter(description = "Número da página, começando em 0")
            @RequestParam(defaultValue = "0") @Min(0) @Max(PageRequests.MAX_PAGE) int page,
            @Parameter(description = "Itens por página (máximo " + PageRequests.MAX_SIZE + ")")
            @RequestParam(defaultValue = PageRequests.DEFAULT_SIZE) @Min(1) int size) {
        return new PagedModel<>(service.findAll(page, size));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Buscar moto por id")
    @ApiResponse(responseCode = "200", description = "Moto encontrada")
    @ApiResponse(responseCode = "404", description = "Moto não encontrada",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    MotorcycleResponse findById(@PathVariable Long id) {
        return service.findById(id);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Editar moto")
    @ApiResponse(responseCode = "200", description = "Moto atualizada")
    @ApiResponse(responseCode = "400", description = "Dados inválidos",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "404", description = "Moto não encontrada",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "409", description = "Placa já cadastrada em outra moto",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    MotorcycleResponse update(@PathVariable Long id, @Valid @RequestBody MotorcycleRequest request) {
        return service.update(id, request);
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Excluir moto")
    @ApiResponse(responseCode = "204", description = "Moto excluída")
    @ApiResponse(responseCode = "404", description = "Moto não encontrada",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    ResponseEntity<Void> delete(@PathVariable Long id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }
}
