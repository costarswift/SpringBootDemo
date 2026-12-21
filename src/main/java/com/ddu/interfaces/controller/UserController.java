package com.ddu.interfaces.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.ddu.domain.entity.User;
import com.ddu.domain.service.IUserService;
import com.ddu.interfaces.dto.CreateUserRequest;
import com.ddu.interfaces.dto.UpdateUserRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;

import java.util.List;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;


@RestController
@RequestMapping("/users")
@Validated
@RequiredArgsConstructor
public class UserController {

    private final IUserService userService;

    @PostMapping("/batch")
    public List<User> selectBatchIds(
            @RequestBody @Size(max = 1000) List<@NotNull @Min(1) Long> ids) {
        return userService.selectBatchIds(ids);
    }

    @GetMapping("/{id}")
    public User getUserById(@PathVariable Long id) {
        return userService.getUserById(id);
    }

    @PostMapping
    public boolean saveUser(@Valid @RequestBody CreateUserRequest request) {
        return userService.saveUser(request);
    }

    @PostMapping("/{id}/identity-number")
    public boolean generateIdentityNumber(@PathVariable @Min(1) Long id) {
        return userService.generateIdentityNumber(id);
    }

    @PutMapping("/{id}")
    public boolean updateUser(@PathVariable Long id,
                              @Valid @RequestBody UpdateUserRequest request) {
        return userService.updateUser(id, request);
    }

    @DeleteMapping("/{id}")
    public boolean deleteUser(@PathVariable Long id) {
        return userService.deleteUser(id);
    }

    @GetMapping("/page")
    public IPage<User> getUserPage(
            @RequestParam(defaultValue = "1") @Min(1) int pageNum,
            @RequestParam(defaultValue = "10") @Min(1) @Max(100) int pageSize) {
        return userService.getUserPage(pageNum, pageSize);
    }
}
