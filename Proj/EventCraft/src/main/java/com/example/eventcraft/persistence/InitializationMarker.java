package com.example.eventcraft.persistence;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "eventcraft_initialization")
public class InitializationMarker {
    @Id
    private String id;

    protected InitializationMarker() {
    }

    InitializationMarker(String id) {
        this.id = id;
    }
}
