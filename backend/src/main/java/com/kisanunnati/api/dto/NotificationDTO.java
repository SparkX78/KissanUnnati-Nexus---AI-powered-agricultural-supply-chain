package com.kisanunnati.api.dto;

import lombok.*;

import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class NotificationDTO {
    private String id;
    private String type;
    private String title;
    private String message;
    private Long targetUserId;
    private boolean read;
    private LocalDateTime timestamp;
}
