package com.corales.webdev2.catalog.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.corales.webdev2.catalog.model.Product;
import com.corales.webdev2.catalog.model.ProductStatus;

public interface ProductRepository extends JpaRepository<Product, Long> {

    Page<Product> findByCategoryId(Long categoryId, Pageable pageable);

    Page<Product> findBySku(String sku, Pageable pageable);

    @Query("select p from Product p where p.status = :status")
    Page<Product> findByStatus(@Param("status") ProductStatus status, Pageable pageable);

    boolean existsBySkuIgnoreCase(String sku);

    boolean existsBySkuIgnoreCaseAndIdNot(String sku, Long id);
}
