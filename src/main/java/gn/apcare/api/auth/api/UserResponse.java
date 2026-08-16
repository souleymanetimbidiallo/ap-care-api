package gn.apcare.api.auth.api;

import gn.apcare.api.users.domain.User;
import java.util.List;
import java.util.UUID;

public record UserResponse(UUID id, String firstName, String lastName, String phone, String email, List<String> roles) {
    public static UserResponse from(User user) {
        return new UserResponse(user.getId(), user.getFirstName(), user.getLastName(), user.getPhone(), user.getEmail(),
                user.getRoles().stream().map(role -> role.getCode()).sorted().toList());
    }
}
