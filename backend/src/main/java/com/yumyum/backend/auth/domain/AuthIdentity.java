package com.yumyum.backend.auth.domain;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class AuthIdentity {
    private Long id;
    private Long userId;
    private String provider;
    private String providerUid;
    private String email;
    private String passwordHash;
}
