package com.amex.prep.transactionservice.controller;

import com.amex.prep.transactionservice.dto.CreateUserRequest;
import com.amex.prep.transactionservice.dto.UpdateUserRequest;
import com.amex.prep.transactionservice.dto.UserResponse;
import com.amex.prep.transactionservice.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;
import java.util.List;

@RestController
@RequestMapping("/api/v1/users")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;

    @GetMapping
    public List<UserResponse> list() {
        return userService.list();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public UserResponse create(@Valid @RequestBody CreateUserRequest request, Principal principal) {
        return userService.create(request, principal.getName());
    }

    @PatchMapping("/{username}")
    public UserResponse update(@PathVariable("username") String username,
                               @Valid @RequestBody UpdateUserRequest request, Principal principal) {
        return userService.update(username, request, principal.getName());
    }
}
