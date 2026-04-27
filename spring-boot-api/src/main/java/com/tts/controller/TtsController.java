package com.tts.controller;

import com.tts.dto.ApiError;
import com.tts.dto.TtsRequest;
import com.tts.service.TtsService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Mono;

@Slf4j
@RestController
@RequestMapping("/api/tts")
@RequiredArgsConstructor
public class TtsController {

    private final TtsService ttsService;

    /**
     * POST /api/tts
     *
     * Genera un audio WAV a partir del texto enviado.
     *
     * Body:
     * {
     *   "text": "Tu texto aquí",
     *   "language": "es"
     * }
     *
     * Responde con el archivo WAV como bytes (audio/wav).
     */
    @PostMapping(
            consumes = MediaType.APPLICATION_JSON_VALUE,
            produces = "audio/wav"
    )
    public ResponseEntity<?> textToSpeech(@Valid @RequestBody TtsRequest request) {
        try {
            byte[] audioBytes = ttsService.generateAudio(request);

            if (audioBytes == null || audioBytes.length == 0) {
                return ResponseEntity
                        .status(HttpStatus.INTERNAL_SERVER_ERROR)
                        .body(ApiError.builder().error("El servicio TTS devolvió audio vacío").build());
            }

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.parseMediaType("audio/wav"));
            headers.setContentDispositionFormData("attachment", "audio.wav");
            headers.setContentLength(audioBytes.length);

            return new ResponseEntity<>(audioBytes, headers, HttpStatus.OK);

        } catch (TtsService.TtsException e) {
            log.error("Error TTS: {}", e.getMessage());
            return ResponseEntity
                    .status(HttpStatus.SERVICE_UNAVAILABLE)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(ApiError.builder()
                            .error(e.getMessage())
                            .build());
        }
    }

    /**
     * GET /api/tts/health
     * Verifica el estado del microservicio Python.
     */
    @GetMapping("/health")
    public Mono<ResponseEntity<String>> health() {
        return ttsService.healthCheck()
                .map(body -> ResponseEntity.ok()
                        .contentType(MediaType.APPLICATION_JSON)
                        .body(body));
    }
}
