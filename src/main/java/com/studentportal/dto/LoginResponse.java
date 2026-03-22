package com.studentportal.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Builder;
import lombok.Data;

@Data
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public class LoginResponse {
    private String accessToken;
    private String refreshToken;
    private long accessTokenExpiresIn;   // seconds
    private long refreshTokenExpiresIn;  // seconds
    private String username;
    private String name;
}
