package com.balikuep.auth;

import com.balikuep.user.Role;
import com.balikuep.user.User;

/** The signed-in user's own details. Never use this for other people. */
public record UserResponse(Long id, String fullName, String email, String contactNumber, Role role) {

    static UserResponse from(User user) {
        return new UserResponse(
                user.getId(), user.getFullName(), user.getEmail(), user.getContactNumber(), user.getRole());
    }
}
