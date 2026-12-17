package com.app.listings.web.dto;

import com.app.listings.domain.Category;
import com.app.listings.domain.entity.Listing;
import com.fasterxml.jackson.annotation.JsonInclude;
import java.math.BigDecimal;
import java.time.Instant;

@JsonInclude(JsonInclude.Include.NON_NULL)
public class ListingResponseDto {
    private Long id;
    private String title;
    private String description;
    private BigDecimal price;
    private Category category;
    private Instant creationDate;

    public static ListingResponseDto from(Listing listing) {
        if (listing == null) return null;
        return new ListingResponseDto().withId(listing.getId()).withTitle(listing.getTitle())
                .withDescription(listing.getDescription()).withPrice(listing.getPrice())
                .withCategory(listing.getCategory()).withCreationDate(listing.getCreationDate());
    }
    public Long getId() { return id; }
    public ListingResponseDto withId(Long id) { this.id = id; return this; }
    public String getTitle() { return title; }
    public ListingResponseDto withTitle(String title) { this.title = title; return this; }
    public String getDescription() { return description; }
    public ListingResponseDto withDescription(String description) { this.description = description; return this; }
    public BigDecimal getPrice() { return price; }
    public ListingResponseDto withPrice(BigDecimal price) { this.price = price; return this; }
    public Category getCategory() { return category; }
    public ListingResponseDto withCategory(Category category) { this.category = category; return this; }
    public Instant getCreationDate() { return creationDate; }
    public ListingResponseDto withCreationDate(Instant creationDate) { this.creationDate = creationDate; return this; }
}
