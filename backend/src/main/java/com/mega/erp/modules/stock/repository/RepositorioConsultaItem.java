package com.mega.erp.modules.stock.repository;

import com.mega.erp.modules.stock.domain.Item;
import com.mega.erp.modules.stock.dto.RespostaProdutoComSaldoDTO;
import com.mega.erp.modules.stock.ports.output.PortaConsultaCatalogo;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

public interface RepositorioConsultaItem extends JpaRepository<Item, UUID>, PortaConsultaCatalogo {

    String SALDO = """
            coalesce((select sum(e.currentBalance) from EstoqueFilial e
                      where e.itemId = i.id and (cast(:filialId as uuid) is null or e.branchId = :filialId)), 0)
            """;

    String SELECAO_COM_SALDO = """
            select new com.mega.erp.modules.stock.dto.RespostaProdutoComSaldoDTO(
                i.id, i.name, i.barcode, i.sku, i.brand, i.type, i.defaultSalePrice,
                i.categoryId, c.name, i.unitOfMeasure, i.stockControlled,
            """ + SALDO + ") from Item i left join Categoria c on c.id = i.categoryId ";

    String FILTROS = """
            where (cast(:padraoNome as string) is null
                   or lower(i.name) like lower(cast(:padraoNome as string)) escape '!')
              and (:ean is null or i.barcode = :ean)
              and (cast(:categoriaId as uuid) is null or i.categoryId = :categoriaId)
              and (:tipo is null or i.type = :tipo)
              and (:apenasComEstoque = false or
            """ + SALDO + " > 0)";

    Optional<Item> findByBarcode(String barcode);

    @Override
    @Query("select i from Item i where i.barcode = :codigoBarras")
    Optional<Item> findByCodigoBarras(@Param("codigoBarras") String codigoBarras);

    @Override
    @Query(value = SELECAO_COM_SALDO + FILTROS, countQuery = "select count(i) from Item i " + FILTROS)
    Page<RespostaProdutoComSaldoDTO> listarComSaldo(@Param("padraoNome") String padraoNome,
                                                   @Param("ean") String ean,
                                                   @Param("categoriaId") UUID categoriaId,
                                                   @Param("tipo") String tipo,
                                                   @Param("filialId") UUID filialId,
                                                   @Param("apenasComEstoque") boolean apenasComEstoque,
                                                   Pageable pageable);

    @Override
    @Query(SELECAO_COM_SALDO + "where i.id = :id")
    Optional<RespostaProdutoComSaldoDTO> buscarComSaldo(@Param("id") UUID id, @Param("filialId") UUID filialId);
}
