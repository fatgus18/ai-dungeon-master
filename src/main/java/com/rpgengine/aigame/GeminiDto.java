package com.rpgengine.aigame;

import java.util.List;

public class GeminiDto {

    public record GeminiRequest(List<Content> contents) {}

    public record Content(List<Part> parts) {}

    public record Part(String text) {}

    public record GeminiResponse(List<Candidate> candidates) {}

    public record Candidate(Content content) {}

    public record GameApiResponse(
        String narrative,
        String worldStateSummary,
        PlayerStateChanges playerStateChanges
    ) {}

    public record PlayerStateChanges(
        int health,
        String inventory
    ) {}
}