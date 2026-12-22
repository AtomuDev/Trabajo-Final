package com.electrofit.backend.service;

import com.electrofit.backend.dto.request.UsuarioRequest;
import com.electrofit.backend.dto.response.UsuarioResponse;
import com.electrofit.backend.enums.Rol;
import com.electrofit.backend.model.Usuario;
import com.electrofit.backend.repository.UsuarioRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional
public class UsuarioService {

    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;

    public List<UsuarioResponse> listar() {
        return usuarioRepository.findAll().stream().map(this::aResponse).toList();
    }

    public UsuarioResponse crear(UsuarioRequest request) {
        if (request.password() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La contraseña es obligatoria");
        }
        if (usuarioRepository.existsByEmail(request.email())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Ya existe un usuario con ese email");
        }

        Usuario usuario = new Usuario();
        copiarDatos(request, usuario);
        return aResponse(usuarioRepository.save(usuario));
    }

    public UsuarioResponse editar(Long id, UsuarioRequest request, String emailActual) {
        Usuario usuario = buscar(id);

        if (!usuario.getEmail().equals(request.email())
                && usuarioRepository.existsByEmail(request.email())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Ya existe un usuario con ese email");
        }
        if (usuario.getEmail().equals(emailActual) && request.rol() != Rol.ADMIN) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "No podés cambiar tu propio rol");
        }

        copiarDatos(request, usuario);
        return aResponse(usuario);
    }

    public UsuarioResponse cambiarEstado(Long id, boolean activo, String emailActual) {
        Usuario usuario = buscar(id);

        if (!activo && usuario.getEmail().equals(emailActual)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "No podés desactivar tu propia cuenta");
        }

        usuario.setActivo(activo);
        return aResponse(usuario);
    }

    private Usuario buscar(Long id) {
        return usuarioRepository.findById(id).orElseThrow(
                () -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Usuario no encontrado"));
    }

    private void copiarDatos(UsuarioRequest request, Usuario usuario) {
        usuario.setNombre(request.nombre());
        usuario.setApellido(request.apellido());
        usuario.setEmail(request.email());
        usuario.setRol(request.rol());
        if (request.password() != null) {
            usuario.setPasswordHash(passwordEncoder.encode(request.password()));
        }
    }

    private UsuarioResponse aResponse(Usuario u) {
        return new UsuarioResponse(u.getId(), u.getNombre(), u.getApellido(),
                u.getEmail(), u.getRol(), u.isActivo());
    }
}
