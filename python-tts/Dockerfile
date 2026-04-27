FROM python:3.11-slim

# Sistema
RUN apt-get update && apt-get install -y \
    ffmpeg \
    libsndfile1 \
    git \
    && rm -rf /var/lib/apt/lists/*

WORKDIR /app

# Dependencias Python - torch CPU primero (evita descargar CUDA ~8GB)
RUN pip install --no-cache-dir \
    torch==2.4.0+cpu \
    torchaudio==2.4.0+cpu \
    --index-url https://download.pytorch.org/whl/cpu

COPY requirements.txt .
RUN pip install --no-cache-dir -r requirements.txt

# Código
COPY app.py .

# Carpetas necesarias
RUN mkdir -p voice_samples outputs

# Puerto
EXPOSE 5000

# Variables de entorno por defecto
ENV SAMPLES_DIR=/app/voice_samples
ENV OUTPUT_DIR=/app/outputs
ENV TTS_LANGUAGE=es
ENV USE_GPU=false
ENV COQUI_TOS_AGREED=1

CMD ["python", "app.py"]
