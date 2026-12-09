package com.corales.webdev2.catalog.service;

import java.util.List;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.corales.webdev2.ResourceConflictException;
import com.corales.webdev2.ResourceNotFoundException;
import com.corales.webdev2.catalog.dto.CategoryRequestDTO;
import com.corales.webdev2.catalog.dto.CategoryResponseDTO;
import com.corales.webdev2.catalog.model.Category;
import com.corales.webdev2.catalog.repository.CategoryRepository;

@Service
@Transactional
public class CategoryService {

    private final CategoryRepository categoryRepository;

    public CategoryService(CategoryRepository categoryRepository) {
        this.categoryRepository = categoryRepository;
    }

    @Transactional(readOnly = true)
    public List<CategoryResponseDTO> findAll() {
        return categoryRepository.findAll().stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public CategoryResponseDTO findById(Long id) {
        return toResponse(findCategory(id));
    }

    public CategoryResponseDTO create(CategoryRequestDTO request) {
        if (categoryRepository.existsByNameIgnoreCase(request.name())) {
            throw new ResourceConflictException("A category with that name already exists.");
        }
        return toResponse(categoryRepository.saveAndFlush(new Category(request.name(), request.description())));
    }

    public CategoryResponseDTO update(Long id, CategoryRequestDTO request) {
        Category category = findCategory(id);
        if (categoryRepository.existsByNameIgnoreCaseAndIdNot(request.name(), id)) {
            throw new ResourceConflictException("A category with that name already exists.");
        }
        category.setName(request.name());
        category.setDescription(request.description());
        return toResponse(categoryRepository.saveAndFlush(category));
    }

    public void delete(Long id) {
        Category category = findCategory(id);
        if (categoryRepository.existsByIdAndProductsIsNotEmpty(id)) {
            throw new ResourceConflictException("A category with products cannot be deleted.");
        }
        categoryRepository.delete(category);
        categoryRepository.flush();
    }

    private Category findCategory(Long id) {
        return categoryRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Category with ID " + id + " was not found."));
    }

    private CategoryResponseDTO toResponse(Category category) {
        return new CategoryResponseDTO(category.getId(), category.getName(), category.getDescription());
    }
}
