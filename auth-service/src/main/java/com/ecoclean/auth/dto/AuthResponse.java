package com.ecoclean.auth.dto;

public class AuthResponse {

    private String token;
    private Long id;
    private String username;
    private String email;
    private String role;
    private String fullName;

    public AuthResponse() {
    }

    public AuthResponse(String token, Long id, String username, String email, String role, String fullName) {
        this.token = token;
        this.id = id;
        this.username = username;
        this.email = email;
        this.role = role;
        this.fullName = fullName;
    }

    public String getToken() {
        return token;
    }
    public void setToken(String token) {
        this.token = token;
    }
    public Long getId() {
        return id;
    }
    public void setId(Long id) {
        this.id = id;
    }
    public String getUsername() {
        return username;
    }
    public void setUsername(String username) {
        this.username = username;
    }
    public String getEmail() {
        return email;
    }
    public void setEmail(String email) {
        this.email = email;
    }
    public String getRole() {
        return role;
    }
    public void setRole(String role) {
        this.role = role;
    }
    public String getFullName() {
        return fullName;
    }
    public void setFullName(String fullName) {
        this.fullName = fullName;
    }

    public static AuthResponseBuilder builder() {
        return new AuthResponseBuilder();
    }

    public static class AuthResponseBuilder {
        private String token;
        private Long id;
        private String username;
        private String email;
        private String role;
        private String fullName;

        public AuthResponseBuilder token(String token) {
            this.token = token;
            return this;
        }
        public AuthResponseBuilder id(Long id) {
            this.id = id;
            return this;
        }
        public AuthResponseBuilder username(String username) {
            this.username = username;
            return this;
        }
        public AuthResponseBuilder email(String email) {
            this.email = email;
            return this;
        }
        public AuthResponseBuilder role(String role) {
            this.role = role;
            return this;
        }
        public AuthResponseBuilder fullName(String fullName) {
            this.fullName = fullName;
            return this;
        }
        public AuthResponse build() {
            return new AuthResponse(token, id, username, email, role, fullName);
        }
    }
}
