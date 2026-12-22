package com.bluemoon.account.dto;

import com.bluemoon.account.Role;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

@Getter @Setter
public class CreateAccountForm {
    @NotBlank(message = "Nhập tên đăng nhập.")
    private String username;
    @NotBlank(message = "Nhập họ tên.")
    private String fullName;
    @NotNull(message = "Chọn vai trò.")
    private Role role;
    @NotBlank(message = "Nhập mật khẩu ban đầu.")
    private String password;
}
