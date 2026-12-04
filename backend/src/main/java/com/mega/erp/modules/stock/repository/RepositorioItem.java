package com.mega.erp.modules.stock.repository;

import com.mega.erp.modules.stock.domain.Item;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

@Repository
public interface RepositorioItem extends JpaRepository<Item, UUID> {

    List<Item> findByBarcodeIn(Collection<String> barcodes);
}
