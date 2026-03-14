package com.example.petstore.service;

import com.example.petstore.model.Pet;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class PetService {

    private final WebClient petstoreWebClient;

    /**
     * Fetch all pets filtered by status from the upstream PetStore API.
     */
    public List<Pet> getPetsByStatus(String status) {
        log.info("Fetching pets with status: {}", status);
        return petstoreWebClient.get()
                .uri(uriBuilder -> uriBuilder
                        .path("/pet/findByStatus")
                        .queryParam("status", status)
                        .build())
                .retrieve()
                .bodyToFlux(Pet.class)
                .collectList()
                .block();
    }

    /**
     * Fetch a single pet by its ID from the upstream PetStore API.
     */
    public Pet getPetById(Long petId) {
        log.info("Fetching pet with ID: {}", petId);
        return petstoreWebClient.get()
                .uri("/pet/{petId}", petId)
                .retrieve()
                .bodyToMono(Pet.class)
                .block();
    }

    /**
     * Fetch pets by one or more tags from the upstream PetStore API.
     */
    public List<Pet> getPetsByTags(List<String> tags) {
        log.info("Fetching pets with tags: {}", tags);
        return petstoreWebClient.get()
                .uri(uriBuilder -> uriBuilder
                        .path("/pet/findByTags")
                        .queryParam("tags", tags.toArray())
                        .build())
                .retrieve()
                .bodyToFlux(Pet.class)
                .collectList()
                .block();
    }

    /**
     * Check if the upstream PetStore API is reachable.
     */
    public boolean isUpstreamReachable() {
        try {
            petstoreWebClient.get()
                    .uri("/pet/findByStatus?status=available")
                    .retrieve()
                    .toBodilessEntity()
                    .block();
            return true;
        } catch (Exception e) {
            log.warn("Upstream PetStore not reachable: {}", e.getMessage());
            return false;
        }
    }
}
