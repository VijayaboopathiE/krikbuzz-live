package com.krikbuzz.backend.dto;


import com.krikbuzz.backend.entity.Role;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class UserResponse {


    private Long id;
    private String name;
    private String email;
    private Role role;
}
