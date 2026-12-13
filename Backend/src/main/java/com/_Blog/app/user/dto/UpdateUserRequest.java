package com._Blog.app.user.dto;

// DTO for updating a user's own profile via PUT /api/users/{id}.
// Only the fields present (non-null) will be applied.
// Role and passwordHash are never accepted here.
public class UpdateUserRequest {
    private String username;
    private String bio;

    public UpdateUserRequest() {
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getBio() {
        return bio;
    }

    public void setBio(String bio) {
        this.bio = bio;
    }
}
