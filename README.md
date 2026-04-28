# 🎙️ TTS Studio — Voz Clonada con XTTS v2

Stack completo para convertir texto a voz entrenando el modelo con la voz que desees clonar, 100% local y gratuito.

```
Frontend (puerto 3000)
      │
      ▼
Spring Boot API (puerto 8080)
      │
      ▼
Python + XTTS v2 (puerto 5000)
      │
      ▼
 voice_samples/  ← tus audios de Fish Audio
```

---

## 📁 Estructura

```
tts-project/
├── docker-compose.yml
├── voice_samples/          ← 📌 PONER AQUÍ TUS AUDIOS
├── python-tts/
│   ├── app.py
│   ├── requirements.txt
│   └── Dockerfile
├── spring-boot-api/
│   ├── pom.xml
│   ├── Dockerfile
│   └── src/
│       └── main/java/com/tts/
│           ├── TtsApiApplication.java
│           ├── config/
│           │   ├── WebClientConfig.java
│           │   └── CorsConfig.java
│           ├── controller/
│           │   ├── TtsController.java
│           │   └── GlobalExceptionHandler.java
│           ├── service/
│           │   └── TtsService.java
│           └── dto/
│               ├── TtsRequest.java
│               └── ApiError.java
└── frontend/
    └── index.html
```

---

## 🚀 Setup paso a paso

### 1. Copiar tus audios de Fish Audio

```bash
# Crea la carpeta (si no existe)
mkdir -p voice_samples

# Copia tus archivos descargados de Fish Audio
cp ~/Descargas/audio_fish_1.mp3 voice_samples/
cp ~/Descargas/audio_fish_2.mp3 voice_samples/
# ... cuantos tengas
```

**Tips sobre los audios:**
- Duración ideal: 6 a 30 segundos cada uno
- Sin música de fondo (solo voz)
- Puedes poner varios archivos: más = mejor clonación
- Formatos soportados: `.wav`, `.mp3`, `.ogg`, `.flac`, `.m4a`

---

### 2. Levantar con Docker

```bash
# Construir e iniciar todo
docker compose up --build

# Primera vez: descarga el modelo XTTS v2 (~2GB), puede tardar varios minutos
# El modelo se cachea en un volumen Docker, próximas veces es instantáneo
```

Cuando veas esto en los logs, todo está listo:

```
python-tts  | ✅ Modelo cargado correctamente
python-tts  | * Running on http://0.0.0.0:5000
spring-api  | Started TtsApiApplication in 3.2 seconds
```

---

### 3. Abrir el frontend

👉 **http://localhost:3000**

O prueba la API directo:

```bash
# Verificar estado
curl http://localhost:8080/api/tts/health

# Generar audio
curl -X POST http://localhost:8080/api/tts \
  -H "Content-Type: application/json" \
  -d '{"text": "Páginas que deberían estar prohibidas parte 11", "language": "es"}' \
  --output resultado.wav
```

---

## ⚡ Sin Docker (desarrollo local)

### Python

```bash
cd python-tts
pip install -r requirements.txt

# Copia tus audios
mkdir voice_samples
cp tus_audios.mp3 voice_samples/

python app.py
# → http://localhost:5000
```

### Spring Boot

```bash
cd spring-boot-api
./mvnw spring-boot:run
# → http://localhost:8080
```

### Frontend

Abre `frontend/index.html` directo en el navegador (o con Live Server en VS Code).

---

## 🖥️ ¿GPU o CPU?

| Setup       | Tiempo por frase (~10 palabras) |
|-------------|--------------------------------|
| GPU NVIDIA  | 1–3 segundos                   |
| CPU moderna | 20–60 segundos                 |

**Para activar GPU:** en `docker-compose.yml` cambia:
```yaml
environment:
  - USE_GPU=true
```
Y agrega en el servicio python-tts:
```yaml
deploy:
  resources:
    reservations:
      devices:
        - driver: nvidia
          count: 1
          capabilities: [gpu]
```

---

## 🔌 Endpoints de la API

### `POST /api/tts`
Genera audio WAV.

**Body:**
```json
{
  "text": "Tu texto aquí (máx 5000 caracteres)",
  "language": "es"
}
```

**Respuesta:** `audio/wav` (bytes)

**Idiomas soportados:** `es`, `en`, `fr`, `de`, `pt`, `it`, `zh-cn`, `ja`, `ko`, `ru`, `ar`, `pl`, `nl`, `cs`, `tr`, `hu`

---

### `GET /api/tts/health`
Verifica el estado del sistema.

```json
{
  "status": "ok",
  "model_loaded": true,
  "samples_found": 3,
  "samples": ["audio1.mp3", "audio2.mp3", "audio3.mp3"],
  "language": "es",
  "gpu": false
}
```

---

## ❓ Troubleshooting

**"No se encontraron audios en voice_samples"**
→ Copia tus archivos MP3/WAV a la carpeta `voice_samples/`

**"No se puede conectar al servicio TTS"**
→ Verifica que Python está corriendo: `curl http://localhost:5000/health`

**Audio generado suena muy diferente a la voz original**
→ Usa audios de mayor calidad y sin ruido de fondo. 15-30 segundos por archivo es lo ideal.

**Primera generación tarda mucho**
→ Normal. El modelo XTTS v2 (~2GB) se descarga y carga en RAM. Las siguientes son más rápidas.



## 🚀 Primer arranque

### 1. Copiar tus audios de referencia

```bash
cp tu_audio.mp3 voice_samples/
```

Formatos soportados: `.wav` `.mp3` `.ogg` `.flac` `.m4a`
Duración ideal por archivo: 6 a 30 segundos, sin música de fondo.

### 2. Levantar todo

```powershell
docker compose up --build
```

La primera vez descarga el modelo XTTS v2 (~2GB). Cuando veas esto, todo está listo:



## ✏️ Aplicar cambios después de editar código

| Qué cambiaste | Comando |
|---|---|
| `frontend/index.html` | `docker compose restart tts-frontend` |
| `python-tts/app.py` | `docker compose restart python-tts` |
| `requirements.txt` o `Dockerfile` de Python | `docker compose up --build python-tts` |
| Código Java (`src/` o `application.properties`) | `docker compose up --build spring-api` |
| `pom.xml` | `docker compose build --no-cache spring-api && docker compose up` |

---

## ⚠️ Error: "container name already in use"

Ocurre cuando ya existen contenedores con el mismo nombre de un proyecto anterior.

```powershell
docker rm -f python-tts spring-api tts-frontend
docker compose up
```

---

## 🔌 API

### `POST /api/tts` — Generar audio

```bash
curl -X POST http://localhost:8080/api/tts \
  -H "Content-Type: application/json" \
  -d '{"text": "Hola mundo", "language": "es"}' \
  --output audio.wav
```

**Body:**
```json
{
  "text": "Tu texto aquí (máx 5000 caracteres)",
  "language": "es"
}
```

**Idiomas:** `es` `en` `fr` `de` `pt` `it` `zh-cn` `ja` `ko` `ru` `ar`

**Respuesta:** archivo `audio/wav`

### `GET /api/tts/health` — Estado del sistema

```bash
curl http://localhost:8080/api/tts/health
```

---

## ⚡ ¿GPU o CPU?

| Setup | Tiempo por generación |
|---|---|
| GPU NVIDIA | 1–3 segundos |
| CPU | 20–60 segundos |

Para activar GPU, en `docker-compose.yml` cambia:
```yaml
environment:
  - USE_GPU=true
```

---

