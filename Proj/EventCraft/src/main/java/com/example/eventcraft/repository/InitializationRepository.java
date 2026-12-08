package com.example.eventcraft.repository;

import com.example.eventcraft.persistence.InitializationMarker;
import org.springframework.data.jpa.repository.JpaRepository;

public interface InitializationRepository extends JpaRepository<InitializationMarker, String> {
}
