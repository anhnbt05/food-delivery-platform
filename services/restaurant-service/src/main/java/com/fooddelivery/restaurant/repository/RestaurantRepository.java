package com.fooddelivery.restaurant.repository;

import com.fooddelivery.restaurant.model.Restaurant;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface RestaurantRepository extends MongoRepository<Restaurant, String> {

    List<Restaurant> findByOwnerId(String ownerId);

    List<Restaurant> findByCuisineTypeContaining(String cuisineType);

    List<Restaurant> findByIsActiveTrue();

    List<Restaurant> findByNameContainingIgnoreCase(String name);
}
