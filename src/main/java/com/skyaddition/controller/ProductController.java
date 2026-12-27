package com.skyaddition.controller;

import com.skyaddition.dto.ProductDtos.ProductRequest;
import com.skyaddition.model.Product;
import com.skyaddition.model.StoreLink;
import com.skyaddition.repository.ProductRepository;
import com.skyaddition.util.SlugUtils;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.Collections;
import java.util.List;
import java.util.Locale;

@RestController
public class ProductController {

    private final ProductRepository productRepository;

    public ProductController(ProductRepository productRepository) {
        this.productRepository = productRepository;
    }

    @GetMapping("/api/products")
    public List<Product> listPublicProducts() {
        return productRepository.findAllByOrderByFeaturedDescCreatedAtDesc();
    }

    @GetMapping("/api/products/{slug}")
    public Product getBySlug(@PathVariable String slug) {
        return productRepository.findBySlug(slug)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Scène introuvable"));
    }

    @GetMapping("/api/admin/products")
    public List<Product> listAdminProducts() {
        return productRepository.findAllByOrderByFeaturedDescCreatedAtDesc();
    }

    @PostMapping("/api/admin/products")
    public ResponseEntity<Product> createProduct(@Valid @RequestBody ProductRequest request) {
        Product product = new Product();
        applyRequest(product, request, true);
        Product saved = productRepository.save(product);
        return ResponseEntity.status(HttpStatus.CREATED).body(saved);
    }

    @PutMapping("/api/admin/products/{id}")
    public Product updateProduct(@PathVariable Long id, @Valid @RequestBody ProductRequest request) {
        Product product = productRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Scène introuvable"));
        applyRequest(product, request, false);
        return productRepository.save(product);
    }

    @DeleteMapping("/api/admin/products/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteProduct(@PathVariable Long id) {
        if (!productRepository.existsById(id)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Scène introuvable");
        }
        productRepository.deleteById(id);
    }

    private void applyRequest(Product product, ProductRequest request, boolean isNew) {
        product.setTitle(request.title().trim());

        String baseSlug = (request.slug() != null && !request.slug().isBlank())
                ? SlugUtils.toSlug(request.slug())
                : SlugUtils.toSlug(
                        (request.icao() != null && !request.icao().isBlank() ? request.icao() + " " : "")
                                + request.title()
                );

        if (isNew || !baseSlug.equals(product.getSlug())) {
            String candidate = baseSlug;
            int counter = 2;
            while (productRepository.existsBySlug(candidate)
                    && (product.getId() == null || !candidate.equals(product.getSlug()))) {
                candidate = baseSlug + "-" + counter++;
            }
            product.setSlug(candidate);
        }

        product.setIcao(request.icao() != null && !request.icao().isBlank()
                ? request.icao().trim().toUpperCase(Locale.ROOT)
                : null);
        product.setRegion(trimToNull(request.region()));
        product.setCoordinates(trimToNull(request.coordinates()));
        product.setSimulator(request.simulator() != null && !request.simulator().isBlank()
                ? request.simulator().trim()
                : "MSFS 2024");
        product.setVersion(trimToNull(request.version()));
        product.setPrice(request.freeware() ? null : request.price());
        product.setFreeware(request.freeware());
        product.setStatus(request.status());
        product.setFeatured(request.featured());
        product.setShortDescription(request.shortDescription().trim());
        product.setDescription(request.description());
        product.setHeroImageUrl(trimToNull(request.heroImageUrl()));
        product.setReleaseDate(request.releaseDate());

        product.setGalleryImages(request.galleryImages() != null
                ? request.galleryImages().stream().map(String::trim).filter(s -> !s.isEmpty()).toList()
                : Collections.emptyList());

        product.setFeatures(request.features() != null
                ? request.features().stream().map(String::trim).filter(s -> !s.isEmpty()).toList()
                : Collections.emptyList());

        List<StoreLink> links = request.storeLinks() != null
                ? request.storeLinks().stream()
                    .filter(l -> l.storeName() != null && !l.storeName().isBlank() && l.url() != null && !l.url().isBlank())
                    .map(l -> new StoreLink(l.storeName().trim(), l.url().trim(), trimToNull(l.label())))
                    .toList()
                : Collections.emptyList();
        product.setStoreLinks(links);
    }

    private String trimToNull(String value) {
        if (value == null) return null;
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
