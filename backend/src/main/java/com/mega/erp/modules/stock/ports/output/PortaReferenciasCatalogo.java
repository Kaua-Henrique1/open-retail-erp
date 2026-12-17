package com.mega.erp.modules.stock.ports.output;

import java.util.Optional;
import java.util.UUID;

public interface PortaReferenciasCatalogo {

    boolean empresaExiste(UUID id);

    Optional<UUID> buscarEmpresaDaCategoria(UUID categoriaId);

    Optional<UUID> buscarEmpresaDaFilial(UUID filialId);
}
