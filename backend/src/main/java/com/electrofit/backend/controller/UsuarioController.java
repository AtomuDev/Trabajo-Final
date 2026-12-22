package com.electrofit.backend.controller;

import com.electrofit.backend.dto.request.UsuarioRequest;
import com.electrofit.backend.dto.response.UsuarioResponse;
import com.electrofit.backend.service.UsuarioService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/usuarios")
@RequiredArgsConstructor
public class UsuarioController {

    private final UsuarioService usuarioService;

    @GetMapping
    public List<UsuarioResponse> listar() {
        return usuarioService.listar();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public UsuarioResponse crear(@Valid @RequestBody UsuarioRequest request) {
        return usuarioService.crear(request);
    }

    @PutMapping("/{id}")
    public UsuarioResponse editar(@PathVariable Long id,
                                  @Valid @RequestBody UsuarioRequest request,
                                  Authentication auth) {
        return usuarioService.editar(id, request, auth.getName());
    }

    @PatchMapping("/{id}/estado")
    public UsuarioResponse cambiarEstado(@PathVariable Long id,
                                         @RequestParam boolean activo,
                                         Authentication auth) {
        return usuarioService.cambiarEstado(id, activo, auth.getName());
    }
}
