package com.mega.erp.infra.security.service;

import com.mega.erp.infra.security.entity.User;
import com.mega.erp.infra.security.repository.UtilizadorRepository;
import com.mega.erp.infra.security.config.AuthConfig;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import java.util.Locale;
import java.util.UUID;

@Service
public class UserPrincipalService implements UserDetailsService {

    private final UtilizadorRepository utilizadorRepository;

    public UserPrincipalService(UtilizadorRepository utilizadorRepository) {
        this.utilizadorRepository = utilizadorRepository;
    }

    @Override
    public UserDetails loadUserByUsername(String emailLogin) throws UsernameNotFoundException {
        String normalizedEmail = emailLogin.trim().toLowerCase(Locale.ROOT);
        return utilizadorRepository.findByEmailLoginIgnoreCase(normalizedEmail)
                .map(AuthConfig::from)
                .orElseThrow(() -> new UsernameNotFoundException("Utilizador não encontrado"));
    }

    public AuthConfig loadById(UUID id) throws UsernameNotFoundException {
        User user = utilizadorRepository.findById(id)
                .orElseThrow(() -> new UsernameNotFoundException("Utilizador não encontrado"));
        return AuthConfig.from(user);
    }
}
