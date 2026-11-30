package com.mega.erp.infra.security.config;

import com.mega.erp.infra.security.entity.Perfil;
import com.mega.erp.infra.security.entity.User;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Getter;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

@Getter
@AllArgsConstructor(access = AccessLevel.PRIVATE)
public final class AuthConfig implements UserDetails {

    private final UUID id;
    private final String email;
    private final String passwordHash;
    private final Perfil perfil;
    private final boolean ativo;

    public static AuthConfig from(User user) {
        return new AuthConfig(
                user.getId(),
                user.getEmailLogin(),
                user.getSenhaHash(),
                user.getPerfilAcesso(),
                Boolean.TRUE.equals(user.getAtivo())
        );
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return List.of(new SimpleGrantedAuthority(perfil.authority()));
    }

    @Override
    public String getPassword() {
        return passwordHash;
    }

    @Override
    public String getUsername() {
        return email;
    }

    @Override
    public boolean isEnabled() {
        return ativo;
    }
}