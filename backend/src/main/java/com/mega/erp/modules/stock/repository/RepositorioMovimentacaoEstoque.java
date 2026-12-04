package com.mega.erp.modules.stock.repository;

import com.mega.erp.modules.stock.domain.MovimentacaoEstoque;
import com.mega.erp.modules.stock.domain.MotivoOperacao;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface RepositorioMovimentacaoEstoque extends JpaRepository<MovimentacaoEstoque, UUID> {

    List<MovimentacaoEstoque> findByOriginDocument(String originDocument);
    boolean existsByOriginDocumentAndReason(String originDocument, MotivoOperacao reason);
}