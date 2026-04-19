package com.example.taskmanager.dto;

public record TaskResponse(
    Long id,
    String title,
    String description,
    String createdAt,
    String ownerUsername
) {}
