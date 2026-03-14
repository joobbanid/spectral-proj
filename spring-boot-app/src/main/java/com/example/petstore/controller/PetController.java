package com.example.petstore.controller;

import com.example.petstore.model.Pet;
import com.example.petstore.service.PetService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@Slf4j
@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class PetController {

    private final PetService petService;

    /**
     * GET /api/pets?status=available
     * Returns all pets filtered by status.
     */
    @GetMapping("/pets")
    public ResponseEntity<Map<String, Object>> getAllPets(
            @RequestParam(defaultValue = "available") String status) {

        List<Pet> pets = petService.getPetsByStatus(status);
        return ResponseEntity.ok(Map.of(
                "data", pets,
                "count", pets.size()
        ));
    }

    /**
     * GET /api/pets/{petId}
     * Returns a single pet by ID.
     */
    @GetMapping("/pets/{petId}")
    public ResponseEntity<Pet> getPetById(@PathVariable Long petId) {
        Pet pet = petService.getPetById(petId);
        if (pet == null) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(pet);
    }

    /**
     * GET /api/pets/find-by-tags?tags=tag1&tags=tag2
     * Returns pets matching the given tags.
     */
    @GetMapping("/pets/find-by-tags")
    public ResponseEntity<Map<String, Object>> findPetsByTags(
            @RequestParam List<String> tags) {

        List<Pet> pets = petService.getPetsByTags(tags);
        return ResponseEntity.ok(Map.of(
                "data", pets,
                "count", pets.size()
        ));
    }

    /**
     * GET /health
     * Application health check.
     */
    @GetMapping("/health")
    public ResponseEntity<Map<String, String>> health() {
        boolean upstreamReachable = petService.isUpstreamReachable();
        return ResponseEntity.ok(Map.of(
                "status", "UP",
                "upstreamPetStore", upstreamReachable ? "REACHABLE" : "UNREACHABLE"
        ));
    }
}
