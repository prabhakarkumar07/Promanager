package com.promanage.event;

import java.util.UUID;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;

//─── UserRegisteredEvent ─────────────────────────────────────────────────────
@Getter @NoArgsConstructor @AllArgsConstructor
public class UserRegisteredEvent {
 UUID userId;
 String email;
 String fullName;
 String tenantSlug;
}