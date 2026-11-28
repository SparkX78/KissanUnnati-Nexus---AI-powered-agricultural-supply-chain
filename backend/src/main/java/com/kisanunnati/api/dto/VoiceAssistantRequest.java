package com.kisanunnati.api.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class VoiceAssistantRequest {

    @NotBlank(message = "Query cannot be blank")
    private String query;

    private String role; // farmer, owner, partner, public
}
