package com.pegasus.hososearch.messaging;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public record SyncDataEvent(String hoSoId, String action) {

    public boolean hasValidHoSoId() {
        return hoSoId != null && !hoSoId.isBlank();
    }

    public boolean isInvalidationAction() {
        return "UPDATE".equalsIgnoreCase(action) || "DELETE".equalsIgnoreCase(action);
    }
}
