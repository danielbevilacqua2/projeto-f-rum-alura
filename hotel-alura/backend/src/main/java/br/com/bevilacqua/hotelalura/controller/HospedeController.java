package br.com.bevilacqua.hotelalura.controller;

import br.com.bevilacqua.hotelalura.domain.hospede.HospedeRequest;
import br.com.bevilacqua.hotelalura.domain.hospede.HospedeResponse;
import br.com.bevilacqua.hotelalura.domain.usuario.Usuario;
import br.com.bevilacqua.hotelalura.service.HospedeService;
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
@RequestMapping("/api/hospedes")
@Tag(name = "Hóspedes", description = "CRUD completo e busca de hóspedes")
public class HospedeController {

    private final HospedeService hospedeService;

    public HospedeController(HospedeService hospedeService) {
        this.hospedeService = hospedeService;
    }

    @GetMapping
    @Operation(summary = "Lista todos os hóspedes ou filtra por sobrenome/nome parcial")
    public ResponseEntity<List<HospedeResponse>> listar(@RequestParam(required = false) String termo) {
        return ResponseEntity.ok(hospedeService.listar(termo));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Busca um hóspede pelo ID")
    public ResponseEntity<HospedeResponse> buscarPorId(@PathVariable Long id) {
        return ResponseEntity.ok(hospedeService.buscarPorId(id));
    }

    @PostMapping
    @Operation(summary = "Cadastra um novo hóspede vinculado ao usuário autenticado")
    public ResponseEntity<HospedeResponse> criar(
            @RequestBody @Valid HospedeRequest request,
            @AuthenticationPrincipal Usuario usuarioAutenticado,
            UriComponentsBuilder uriBuilder
    ) {
        HospedeResponse response = hospedeService.criar(request, usuarioAutenticado);
        URI location = uriBuilder.path("/api/hospedes/{id}").buildAndExpand(response.id()).toUri();
        return ResponseEntity.created(location).body(response);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Atualiza os dados de um hóspede existente")
    public ResponseEntity<HospedeResponse> atualizar(
            @PathVariable Long id,
            @RequestBody @Valid HospedeRequest request
    ) {
        return ResponseEntity.ok(hospedeService.atualizar(id, request));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Exclui um hóspede (bloqueia com 409 Conflict se possuir reservas vinculadas)")
    public ResponseEntity<Void> excluir(@PathVariable Long id) {
        hospedeService.excluir(id);
        return ResponseEntity.noContent().build();
    }
}
