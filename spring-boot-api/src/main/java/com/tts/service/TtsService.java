package com.tts.service;

import com.tts.dto.TtsRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.buffer.DataBufferUtils;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class TtsService {

    private final WebClient pythonTtsClient;

    public byte[] generateAudio(TtsRequest request) {
        log.info("Generando TTS para texto de {} caracteres [lang={}]",
                request.getText().length(), request.getLanguage());

        Map<String, String> body = Map.of(
                "text", request.getText(),
                "language", request.getLanguage()
        );

        try {
            byte[] audioBytes = pythonTtsClient.post()
                    .uri("/tts")
                    .contentType(MediaType.APPLICATION_JSON)
                    .bodyValue(body)
                    .exchangeToMono(response -> {
                        log.info("Respuesta Python: status={} contentType={}",
                                response.statusCode(), response.headers().contentType());

                        // Leer todos los DataBuffers y concatenarlos en un byte[]
                        return DataBufferUtils.join(response.bodyToFlux(
                                        org.springframework.core.io.buffer.DataBuffer.class))
                                .map(dataBuffer -> {
                                    byte[] bytes = new byte[dataBuffer.readableByteCount()];
                                    dataBuffer.read(bytes);
                                    DataBufferUtils.release(dataBuffer);
                                    return bytes;
                                });
                    })
                    .block();

            if (audioBytes == null || audioBytes.length == 0) {
                throw new TtsException("El servicio TTS devolvió una respuesta vacía", null);
            }

            log.info("✅ Audio recibido: {} bytes", audioBytes.length);
            return audioBytes;

        } catch (TtsException e) {
            throw e;
        } catch (Exception e) {
            log.error("Error al conectar: {}", e.getMessage(), e);
            throw new TtsException("Error al comunicarse con el servicio TTS: " + e.getMessage(), e);
        }
    }

    public Mono<String> healthCheck() {
        return pythonTtsClient.get()
                .uri("/health")
                .retrieve()
                .bodyToMono(String.class)
                .onErrorReturn("{\"status\": \"unreachable\"}");
    }

    public static class TtsException extends RuntimeException {
        public TtsException(String message, Throwable cause) {
            super(message, cause);
        }
    }
}
