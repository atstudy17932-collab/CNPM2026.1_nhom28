package com.bluemoon.account.dto;

import lombok.Getter;
import lombok.Setter;

@Getter @Setter
public class ChangePasswordForm {
    private String oldPassword;
    private String newPassword;
    private String confirm;
}
