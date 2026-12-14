package com.ticketmanagement.entity;

import jakarta.validation.constraints.NotBlank;

public class ResolutionRequest {
    @NotBlank(message = "Resolution Notes are required")
    private String resolutionNotes;

    public void setResolutionNotes(String resolutionNotes) {
        this.resolutionNotes = resolutionNotes;
    }

    public String getResolutionNotes() {
        return resolutionNotes;
    }
}
