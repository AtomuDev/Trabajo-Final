package com.electrofit.backend.service;

import com.electrofit.backend.dto.request.LoginRequest;
import com.electrofit.backend.dto.response.LoginResponse;
import com.electrofit.backend.model.Usuario;
import com.electrofit.backend.repository.UsuarioRepository;
import com.electrofit.backend.security.JwtService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final AuthenticationManager authenticationManager;
    private final UsuarioRepository usuarioRepository;
    private final JwtService jwtService;

    public LoginResponse login(LoginRequest request) {
        var auth = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(request.email(), request.password()));

        String token = jwtService.generarToken((UserDetails) auth.getPrincipal());
        Usuario usuario = usuarioRepository.findByEmail(request.email()).orElseThrow();

        return new LoginResponse(token, usuario.getNombre(), usuario.getApellido(), usuario.getRol());
    }
}
