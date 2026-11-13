package org.example.service;

import org.example.entity.Profile;
import org.example.repository.ProfileRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import jakarta.annotation.PostConstruct;

@Service
public class ProfileService {

    private final ProfileRepository repository;

    public ProfileService(ProfileRepository repository) {
        this.repository = repository;
    }

    @PostConstruct
    @Transactional
    public void seed() {
        if (repository.count() == 0) {
            repository.save(new Profile("Henrique", "henriquefreitas967@gmail.com"));
        }
    }

    @Transactional(readOnly = true)
    public Profile get() {
        return repository.findAll().stream().findFirst()
                .orElseGet(() -> repository.save(new Profile("Henrique", null)));
    }

    @Transactional
    public Profile update(Profile incoming) {
        Profile p = get();
        if (incoming.getName() != null) p.setName(incoming.getName());
        if (incoming.getEmail() != null) p.setEmail(incoming.getEmail());
        if (incoming.getAvatarUrl() != null) p.setAvatarUrl(incoming.getAvatarUrl());
        return repository.save(p);
    }
}
