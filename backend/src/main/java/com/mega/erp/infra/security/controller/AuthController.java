package com.mega.erp.infra.security.controller;

import com.mega.erp.infra.security.entity.User;
import com.mega.erp.infra.security.repository.UtilizadorRepository;
import com.mega.erp.infra.security.config.AuthConfig;
import com.mega.erp.infra.security.config.TokenConfig;
import com.mega.erp.infra.security.exception.EmailJaCadastradoException;
import com.mega.erp.infra.security.dto.LoginRequestDTO;
import com.mega.erp.infra.security.dto.LoginResponseDTO;
import com.mega.erp.infra.security.dto.RegisterRequestDTO;
import com.mega.erp.infra.security.dto.RegisterResponseDTO;
import jakarta.validation.Valid;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Locale;

@RestController
@RequestMapping("/api/v1/autenticacao")
public class AuthController {

    private final AuthenticationManager authenticationManager;
    private final TokenConfig tokenConfig;
    private final UtilizadorRepository utilizadorRepository;
    private final PasswordEncoder passwordEncoder;

    public AuthController(
            AuthenticationManager authenticationManager,
            TokenConfig tokenConfig,
            UtilizadorRepository utilizadorRepository,
            PasswordEncoder passwordEncoder
    ) {
        this.authenticationManager = authenticationManager;
        this.tokenConfig = tokenConfig;
        this.utilizadorRepository = utilizadorRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @PostMapping("/entrar")
    public ResponseEntity<LoginResponseDTO> login(@Valid @RequestBody LoginRequestDTO request) {
        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(request.email(), request.password()));
        AuthConfig principal = (AuthConfig) authentication.getPrincipal();

        return ResponseEntity.ok(new LoginResponseDTO(
                tokenConfig.generateToken(principal),
                "Bearer",
                7200,
                principal.getId(),
                principal.getPerfil().authority()
        ));
    }

    @PostMapping("/registrar")
    @PreAuthorize("hasRole('ADMIN')")
    @SecurityRequirement(name = "bearerAuth")
    public ResponseEntity<RegisterResponseDTO> register(@Valid @RequestBody RegisterRequestDTO request) {
        String email = request.email().trim().toLowerCase(Locale.ROOT);
        if (utilizadorRepository.existsByEmailLoginIgnoreCase(email)) {
            throw new EmailJaCadastradoException();
        }

        User user = User.criar(
                email,
                passwordEncoder.encode(request.password()),
                request.role()
        );

        try {
            User salvo = utilizadorRepository.saveAndFlush(user);
            return ResponseEntity.status(HttpStatus.CREATED).body(new RegisterResponseDTO(
                    salvo.getId(),
                    salvo.getEmailLogin(),
                    salvo.getPerfilAcesso().authority()
            ));
        } catch (DataIntegrityViolationException exception) {
            throw new EmailJaCadastradoException(exception);
        }
    }
}
