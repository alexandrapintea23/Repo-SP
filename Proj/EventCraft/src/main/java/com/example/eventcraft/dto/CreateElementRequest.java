package com.example.eventcraft.dto;

import com.example.eventcraft.model.NodeType;

public record CreateElementRequest(Long parentId, NodeType type, ElementInput data) {
}
