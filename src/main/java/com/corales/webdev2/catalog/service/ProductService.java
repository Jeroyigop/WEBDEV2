package com.corales.webdev2.catalog.service;

import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.corales.webdev2.ResourceConflictException;
import com.corales.webdev2.ResourceNotFoundException;
import com.corales.webdev2.catalog.dto.ProductRequestDTO;
import com.corales.webdev2.catalog.dto.ProductResponseDTO;
import com.corales.webdev2.catalog.exception.CatalogRequestValidationException;
import com.corales.webdev2.catalog.model.Category;
import com.corales.webdev2.catalog.model.Product;
import com.corales.webdev2.catalog.model.ProductStatus;
import com.corales.webdev2.catalog.repository.CategoryRepository;
import com.corales.webdev2.catalog.repository.ProductRepository;

@Service
@Transactional
public class ProductService {

    private static final int MAX_PAGE_SIZE = 100;
    private static final List<String> SORT_FIELDS = List.of("id", "name", "sku", "price", "stockQuantity", "status");

    private final ProductRepository productRepository;
    private final CategoryRepository categoryRepository;

    public ProductService(ProductRepository productRepository, CategoryRepository categoryRepository) {
        this.productRepository = productRepository;
        this.categoryRepository = categoryRepository;
    }

    @Transactional(readOnly = true)
    public Page<ProductResponseDTO> findAll(Pageable requestedPage, Long categoryId) {
        if (requestedPage.getPageNumber() < 0) {
            throw new CatalogRequestValidationException("page", "Page must be zero or greater.");
        }
        if (requestedPage.getPageSize() < 1) {
            throw new CatalogRequestValidationException("size", "Page size must be at least 1.");
        }
        requestedPage.getSort().forEach(order -> {
            if (!SORT_FIELDS.contains(order.getProperty())) {
                throw new CatalogRequestValidationException("sort",
                        "Sort must use one of: " + String.join(", ", SORT_FIELDS) + ".");
            }
        });
        Pageable pageable = PageRequest.of(requestedPage.getPageNumber(),
                Math.min(requestedPage.getPageSize(), MAX_PAGE_SIZE), requestedPage.getSort());
        Page<Product> products = categoryId == null
                ? productRepository.findAll(pageable)
                : productRepository.findByCategoryId(categoryId, pageable);
        return products.map(this::toResponse);
    }

    @Transactional(readOnly = true)
    public ProductResponseDTO findById(Long id) {
        return toResponse(findProduct(id));
    }

    public ProductResponseDTO create(ProductRequestDTO request) {
        if (productRepository.existsBySkuIgnoreCase(request.sku())) {
            throw new ResourceConflictException("A product with that SKU already exists.");
        }
        Category category = findCategory(request.categoryId());
        Product product = new Product(request.name(), request.sku(), request.price(),
                request.stockQuantity(), statusOrActive(request.status()), category);
        return toResponse(productRepository.saveAndFlush(product));
    }

    public ProductResponseDTO update(Long id, ProductRequestDTO request) {
        Product product = findProduct(id);
        if (productRepository.existsBySkuIgnoreCaseAndIdNot(request.sku(), id)) {
            throw new ResourceConflictException("A product with that SKU already exists.");
        }
        Category category = findCategory(request.categoryId());
        product.setName(request.name());
        product.setSku(request.sku());
        product.setPrice(request.price());
        product.setStockQuantity(request.stockQuantity());
        product.setStatus(statusOrActive(request.status()));
        product.setCategory(category);
        return toResponse(productRepository.saveAndFlush(product));
    }

    public void delete(Long id) {
        Product product = findProduct(id);
        productRepository.delete(product);
        productRepository.flush();
    }

    private Product findProduct(Long id) {
        return productRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Product with ID " + id + " was not found."));
    }

    private Category findCategory(Long id) {
        return categoryRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Category with ID " + id + " was not found."));
    }

    private ProductStatus statusOrActive(ProductStatus status) {
        return status == null ? ProductStatus.ACTIVE : status;
    }

    private ProductResponseDTO toResponse(Product product) {
        return new ProductResponseDTO(product.getId(), product.getName(), product.getSku(), product.getPrice(),
                product.getStockQuantity(), product.getStatus(), product.getCategory().getId(),
                product.getCategory().getName());
    }
}
