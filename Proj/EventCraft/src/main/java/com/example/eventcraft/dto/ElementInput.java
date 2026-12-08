package com.example.eventcraft.dto;

import java.math.BigDecimal;

public record ElementInput(String name, String description, String text, BigDecimal amount,
                           Integer minutes, Boolean completed) {
}
