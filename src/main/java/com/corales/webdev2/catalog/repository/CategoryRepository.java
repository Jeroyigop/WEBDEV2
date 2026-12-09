package com.corales.webdev2.catalog.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.corales.webdev2.catalog.model.Category;

public interface CategoryRepository extends JpaRepository<Category, Long> {

    boolean existsByNameIgnoreCase(String name);

    boolean existsByNameIgnoreCaseAndIdNot(String name, Long id);

    boolean existsByIdAndProductsIsNotEmpty(Long id);
}
