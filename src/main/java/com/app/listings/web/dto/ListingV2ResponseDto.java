package com.app.listings.web.dto;

import com.app.listings.domain.entity.Listing;

/**
 * V2 response (exercise.md Step 6b): the V1 fields, plus `negotiable` for
 * everyone, plus `active` and the address for the owner only. The private
 * fields stay null for a non-owner, and null fields are not serialized
 * (`non_null` in application.yml).
 */
public class ListingV2ResponseDto extends ListingResponseDto {

    private Boolean negotiable;
    private Boolean active;
    private String streetAddress;
    private String city;
    private String postalCode;
    private String country;
    private Double latitude;
    private Double longitude;

    public static ListingV2ResponseDto from(Listing listing, boolean isOwner) {
        if (listing == null) return null;
        ListingV2ResponseDto dto = new ListingV2ResponseDto();
        dto.withId(listing.getId()).withTitle(listing.getTitle())
                .withDescription(listing.getDescription()).withPrice(listing.getPrice())
                .withCategory(listing.getCategory()).withCreationDate(listing.getCreationDate());
        dto.negotiable = listing.getNegotiable();
        if (isOwner) {
            dto.active = listing.isActive();
            dto.streetAddress = listing.getStreetAddress();
            dto.city = listing.getCity();
            dto.postalCode = listing.getPostalCode();
            dto.country = listing.getCountry();
            dto.latitude = listing.getLatitude();
            dto.longitude = listing.getLongitude();
        }
        return dto;
    }

    public Boolean getNegotiable() { return negotiable; }
    public Boolean getActive() { return active; }
    public String getStreetAddress() { return streetAddress; }
    public String getCity() { return city; }
    public String getPostalCode() { return postalCode; }
    public String getCountry() { return country; }
    public Double getLatitude() { return latitude; }
    public Double getLongitude() { return longitude; }
}
