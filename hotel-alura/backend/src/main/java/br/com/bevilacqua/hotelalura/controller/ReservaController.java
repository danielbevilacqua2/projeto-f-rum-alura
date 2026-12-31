package br.com.bevilacqua.hotelalura.controller;

import br.com.bevilacqua.hotelalura.domain.reserva.ReservaRequest;
import br.com.bevilacqua.hotelalura.domain.reserva.ReservaResponse;
import br.com.bevilacqua.hotelalura.domain.usuario.Usuario;
import br.com.bevilacqua.hotelalura.service.ReservaService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.util.UriComponentsBuilder;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/reservas")
@Tag(name = "Reservas", description = "CRUD de reservas, cálculo automático de diárias e busca unificada")
public class ReservaController {

    private final ReservaService reservaService;

    public ReservaController(ReservaService reservaService) {
        this.reservaService = reservaService;
    }

    @GetMapping
    @Operation(summary = "Lista reservas (vazio = todas; numérico = nº da reserva/ID; texto = sobrenome parcial)")
    public ResponseEntity<List<ReservaResponse>> listar(@RequestParam(required = false) String termo) {
        return ResponseEntity.ok(reservaService.listar(termo));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Busca uma reserva pelo ID")
    public ResponseEntity<ReservaResponse> buscarPorId(@PathVariable Long id) {
        return ResponseEntity.ok(reservaService.buscarPorId(id));
    }

    @PostMapping
    @Operation(summary = "Cria uma nova reserva com cálculo automático de diárias e vínculo ao usuário autenticado")
    public ResponseEntity<ReservaResponse> criar(
            @RequestBody @Valid ReservaRequest request,
            @AuthenticationPrincipal Usuario usuarioAutenticado,
            UriComponentsBuilder uriBuilder
    ) {
        ReservaResponse response = reservaService.criar(request, usuarioAutenticado);
        URI location = uriBuilder.path("/api/reservas/{id}").buildAndExpand(response.id()).toUri();
        return ResponseEntity.created(location).body(response);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Atualiza uma reserva recalculando o valor total automaticamente")
    public ResponseEntity<ReservaResponse> atualizar(
            @PathVariable Long id,
            @RequestBody @Valid ReservaRequest request
    ) {
        return ResponseEntity.ok(reservaService.atualizar(id, request));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Exclui uma reserva")
    public ResponseEntity<Void> excluir(@PathVariable Long id) {
        reservaService.excluir(id);
        return ResponseEntity.noContent().build();
    }
}
