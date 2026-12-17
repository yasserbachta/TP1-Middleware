package com.app.listings.ai.tools;

import com.app.listings.application.service.ListingService;
import com.app.listings.application.service.UserService;
import com.app.listings.domain.Category;
import com.app.listings.domain.entity.Listing;
import com.app.listings.web.dto.ListingRequestDto;
import com.app.listings.web.dto.ListingResponseDto;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

@Component
public class ListingTools {

    private final ListingService listingService;
    private final UserService userService;

    public ListingTools(ListingService listingService, UserService userService) {
        this.listingService = listingService;
        this.userService = userService;
    }

    @Tool(name = "get_listing",
          description = "Look up one listing of the classifieds site by its id: title, description, price, category and creation date.")
    public ListingResponseDto getListing(@ToolParam(description = "id of the listing") Long id) {
        try {
            return ListingResponseDto.from(listingService.findById(id, currentUserId()));
        } catch (RuntimeException e) {
            throw AiErrorMapper.map(e);
        }
    }

    @Tool(name = "list_listings",
          description = "Search the listings for sale. Both filters are optional and can be combined. Returns at most 100 listings.")
    public List<ListingResponseDto> listListings(
            @ToolParam(required = false, description = "category: ELECTRONICS, FURNITURE, CLOTHING, BOOKS, VEHICLES, SPORTS, HOUSEHOLD, GARDEN or OTHER") String category,
            @ToolParam(required = false, description = "maximum price in euros, inclusive") BigDecimal maxPrice) {
        Category cat = null;
        if (category != null && !category.isBlank()) {
            cat = Category.valueOf(category.toUpperCase());
        }
        return listingService.list(currentUserId(), cat, maxPrice, PageRequest.of(0, 100))
                .map(ListingResponseDto::from)
                .getContent();
    }

    @Tool(name = "change_listing_price",
          description = "Change the price of a listing owned by the logged-in seller. "
                  + "Fails with 403 if the listing belongs to someone else, 404 if it does not exist, 422 if the price is not positive.",
          resultConverter = TextResultConverter.class)
    public String changeListingPrice(@ToolParam(description = "id of the listing") Long id,
                                     @ToolParam(description = "new price in euros, greater than 0") BigDecimal newPrice) {
        if (newPrice == null || newPrice.signum() <= 0) {
            throw new RuntimeException("422 newPrice must be greater than 0");
        }
        try {
            Long userId = currentUserId();
            Listing listing = listingService.findById(id, userId);
            ListingRequestDto dto = new ListingRequestDto()
                    .withTitle(listing.getTitle())
                    .withDescription(listing.getDescription())
                    .withCategory(listing.getCategory())
                    .withPrice(newPrice);
            listingService.update(id, userId, dto);
            return "OK new price " + newPrice.setScale(2, RoundingMode.HALF_UP) + " for listing " + id;
        } catch (RuntimeException e) {
            throw AiErrorMapper.map(e);
        }
    }

    private Long currentUserId() {
        String email = SecurityContextHolder.getContext().getAuthentication().getName();
        return userService.findByEmail(email).getId();
    }
}
