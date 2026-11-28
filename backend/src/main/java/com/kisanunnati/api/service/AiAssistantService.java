package com.kisanunnati.api.service;

import java.util.Map;

public interface AiAssistantService {
    Map<String, Object> askAssistant(String query, String userEmail);
}
