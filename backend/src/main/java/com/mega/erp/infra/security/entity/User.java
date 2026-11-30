package com.mega.erp.infra.security.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;

import java.util.UUID;

@Getter
@Entity
@Table(name = "utilizador")
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "email_login", nullable = false, length = 100)
    private String emailLogin;

    @Column(name = "senha_hash", nullable = false, length = 255)
    private String senhaHash;

    @Enumerated(EnumType.STRING)
    @Column(name = "perfil_acesso", nullable = false, length = 50)
    private Perfil perfilAcesso;

    @Column(name = "ativo")
    private Boolean ativo;

    protected User() {
    }

    public static User criar(String emailLogin, String senhaHash, Perfil perfilAcesso) {
        User user = new User();
        user.emailLogin = emailLogin;
        user.senhaHash = senhaHash;
        user.perfilAcesso = perfilAcesso;
        user.ativo = true;
        return user;
    }
}
