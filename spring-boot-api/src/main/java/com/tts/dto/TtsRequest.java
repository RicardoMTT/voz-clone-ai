package com.tts.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class TtsRequest {

    @NotBlank(message = "El campo 'text' no puede estar vacío")
    @Size(max = 5000, message = "El texto no puede superar los 5000 caracteres")
    private String text;

    /**
     * Idioma del texto. Por defecto "es" (español).
     * Valores válidos: es, en, fr, de, it, pt, pl, tr, ru, nl, cs, ar, zh-cn, ja, hu, ko
     */
    private String language = "es";
}
