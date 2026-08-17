package com.knowsphere.user.mapper;

import com.knowsphere.user.dto.UserRequest;
import com.knowsphere.user.dto.UserResponse;
import com.knowsphere.user.entity.User;

public class UserMapper {

    public static User toEntity(UserRequest request) {

        User user = new User();

        user.setFullName(request.getFullName());
        user.setEmail(request.getEmail());
        user.setPassword(request.getPassword());

        return user;
    }

    public static UserResponse toResponse(User user) {

        return new UserResponse(
                user.getId(),
                user.getFullName(),
                user.getEmail()
        );
    }
}
