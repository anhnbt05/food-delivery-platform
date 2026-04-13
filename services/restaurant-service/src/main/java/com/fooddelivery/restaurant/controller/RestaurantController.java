package com.fooddelivery.restaurant.controller;

import com.fooddelivery.restaurant.model.Restaurant;
import com.fooddelivery.restaurant.service.RestaurantService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/restaurants")
@RequiredArgsConstructor
public class RestaurantController {

    private final RestaurantService restaurantService;

    @GetMapping
    public ResponseEntity<List<Restaurant>> listRestaurants(
            @RequestParam(required = false) String name,
            @RequestParam(required = false) String cuisine) {
        if (name != null) {
            return ResponseEntity.ok(restaurantService.searchByName(name));
        }
        if (cuisine != null) {
            return ResponseEntity.ok(restaurantService.searchByCuisine(cuisine));
        }
        return ResponseEntity.ok(restaurantService.getAllRestaurants());
    }

    @GetMapping("/{id}")
    public ResponseEntity<Restaurant> getRestaurant(@PathVariable String id) {
        return ResponseEntity.ok(restaurantService.getById(id));
    }

    @GetMapping("/{id}/menu")
    public ResponseEntity<Restaurant.Menu> getMenu(@PathVariable String id) {
        Restaurant restaurant = restaurantService.getById(id);
        return ResponseEntity.ok(restaurant.getMenu());
    }

    @PostMapping
    public ResponseEntity<Restaurant> createRestaurant(@RequestBody Restaurant restaurant) {
        Restaurant created = restaurantService.create(restaurant);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @PutMapping("/{id}/menu")
    public ResponseEntity<Restaurant> updateMenu(
            @PathVariable String id,
            @RequestBody Restaurant.Menu menu) {
        return ResponseEntity.ok(restaurantService.updateMenu(id, menu));
    }

    @PatchMapping("/{id}/status")
    public ResponseEntity<Restaurant> updateStatus(
            @PathVariable String id,
            @RequestBody Map<String, Boolean> body) {
        Boolean isActive = body.get("isActive");
        return ResponseEntity.ok(restaurantService.updateStatus(id, isActive));
    }
}
