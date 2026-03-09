package com.mail.send.whatsapporderbot.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class MessageRequest {

    @NotBlank
    @Size(max = 30)
    private String phone;

    @NotBlank
    @Size(max = 200)
    private String message;
}
