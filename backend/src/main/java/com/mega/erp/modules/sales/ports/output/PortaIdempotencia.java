package com.mega.erp.modules.sales.ports.output;

public interface PortaIdempotencia {

    boolean existe(String chave);

    void salvar(String chave);
}
