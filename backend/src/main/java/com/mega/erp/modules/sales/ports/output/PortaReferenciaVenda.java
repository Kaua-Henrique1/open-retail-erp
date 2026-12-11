package com.mega.erp.modules.sales.ports.output;

import java.util.UUID;

public interface PortaReferenciaVenda {

    boolean clienteExiste(UUID clienteId);

    boolean filialExiste(UUID filialId);
}
