package com.app.listings.web.dto;

/**
 * V2 request: the V1 fields (inherited, same validation) plus the V2 fields
 * (exercise.md Step 6b). A V2 field absent or null leaves the stored value
 * unchanged on PUT.
 */
public class ListingV2RequestDto extends ListingRequestDto {

    private Boolean negotiable;
    private String streetAddress;
    private String city;
    private String postalCode;
    private String country;
    private Double latitude;
    private Double longitude;

    public Boolean getNegotiable() { return negotiable; }
    public String getStreetAddress() { return streetAddress; }
    public String getCity() { return city; }
    public String getPostalCode() { return postalCode; }
    public String getCountry() { return country; }
    public Double getLatitude() { return latitude; }
    public Double getLongitude() { return longitude; }
}
