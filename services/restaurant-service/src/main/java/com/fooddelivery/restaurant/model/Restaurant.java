package com.fooddelivery.restaurant.model;

import lombok.*;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Document(collection = "restaurants")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Restaurant {

    @Id
    private String id;

    private String name;
    private String ownerId;
    private String description;
    private RestaurantAddress address;
    private List<String> cuisineType;
    @Builder.Default
    private Boolean isActive = true;
    private Map<String, OperatingHour> operatingHours;
    @Builder.Default
    private Double avgRating = 0.0;
    @Builder.Default
    private Integer totalReviews = 0;
    private Menu menu;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class RestaurantAddress {
        private String line;
        private Double lat;
        private Double lng;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class OperatingHour {
        private String open;
        private String close;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class Menu {
        private List<MenuCategory> categories;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class MenuCategory {
        private String name;
        private List<MenuItem> items;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class MenuItem {
        private String id;
        private String name;
        private String description;
        private Long price;
        private String imageUrl;
        @Builder.Default
        private Boolean isAvailable = true;
        private List<MenuOption> options;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class MenuOption {
        private String name;
        private List<MenuChoice> choices;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class MenuChoice {
        private String label;
        private Long priceModifier;
    }
}
