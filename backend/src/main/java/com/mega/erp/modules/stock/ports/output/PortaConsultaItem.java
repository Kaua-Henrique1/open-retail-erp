package com.mega.erp.modules.stock.ports.output;

import java.util.List;

public interface PortaConsultaItem {
    List<ProjecaoEstoqueItem> findByBarcodesIn(List<String> barcodes);
}