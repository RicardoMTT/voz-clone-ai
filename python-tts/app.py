import os
import io
import uuid
import re
import logging
import tempfile
from pathlib import Path
from flask import Flask, request, send_file, jsonify
from flask_cors import CORS

logging.basicConfig(level=logging.INFO, format="%(asctime)s %(levelname)s %(message)s")
logger = logging.getLogger(__name__)

app = Flask(__name__)
CORS(app)

# ── Configuración ──────────────────────────────────────────────────────────────
SAMPLES_DIR = Path(os.getenv("SAMPLES_DIR", "./voice_samples"))
OUTPUT_DIR  = Path(os.getenv("OUTPUT_DIR",  "./outputs"))
LANGUAGE    = os.getenv("TTS_LANGUAGE", "es")
USE_GPU     = os.getenv("USE_GPU", "false").lower() == "true"

SAMPLES_DIR.mkdir(parents=True, exist_ok=True)
OUTPUT_DIR.mkdir(parents=True, exist_ok=True)

# ── Cargar modelo (una sola vez al iniciar) ────────────────────────────────────
tts_model = None



def preprocess_text(text: str) -> str:
    # Abreviaciones comunes
    replacements = {
        r'\bIA\b':    'Inteligencia Artificial',
        r'\bAI\b':    'Artificial Intelligence',
        r'\bURL\b':   'URL',
        r'\bAPI\b':   'API',
        r'\bEEUU\b':  'Estados Unidos',
        r'\bEE\.UU\.' : 'Estados Unidos',
        # Puntuación que se lee mal
        r'\.{3}':     ',',   # "..." → pausa natural
        r'\…':        ',',
    }
    for pattern, replacement in replacements.items():
        text = re.sub(pattern, replacement, text)
    return text

def load_model():
    global tts_model

    if tts_model is not None:
        return tts_model
    try:
        os.environ["COQUI_TOS_AGREED"] = "1"
        from TTS.api import TTS
        logger.info("Cargando modelo XTTS v2... (puede tardar la primera vez)")
        tts_model = TTS("tts_models/multilingual/multi-dataset/xtts_v2", gpu=USE_GPU)
        logger.info("✅ Modelo cargado correctamente")
    except Exception as e:
        logger.error(f"❌ Error al cargar modelo: {e}")
        raise
    return tts_model

def get_sample_files():
    extensions = {".wav", ".mp3", ".ogg", ".flac", ".m4a"}
    files = [
        str(f) for f in SAMPLES_DIR.iterdir()
        if f.suffix.lower() in extensions
    ]
    if not files:
        raise FileNotFoundError(
            f"No se encontraron audios en '{SAMPLES_DIR}'. "
            "Copia tus archivos .wav/.mp3 descargados de Fish Audio ahí."
        )
    logger.info(f"Usando {len(files)} archivo(s) de referencia: {[Path(f).name for f in files]}")
    return files

# ── Endpoints ──────────────────────────────────────────────────────────────────

@app.get("/health")
def health():
    samples = list(SAMPLES_DIR.iterdir())
    return jsonify({
        "status": "ok",
        "model_loaded": tts_model is not None,
        "samples_found": len(samples),
        "samples": [f.name for f in samples],
        "language": LANGUAGE,
        "gpu": USE_GPU,
    })

@app.post("/tts")
def text_to_speech():
    data = request.get_json(silent=True) or {}
    text = (data.get("text") or "").strip()
    text = preprocess_text(text)
    lang = data.get("language") or LANGUAGE

    if not text:
        return jsonify({"error": "El campo 'text' es requerido"}), 400
    if len(text) > 5000:
        return jsonify({"error": "El texto no puede superar los 5000 caracteres"}), 400

    try:
        model   = load_model()
        samples = get_sample_files()
    except FileNotFoundError as e:
        return jsonify({"error": str(e)}), 503
    except Exception as e:
        return jsonify({"error": f"Error al cargar el modelo: {e}"}), 503

    output_path = OUTPUT_DIR / f"{uuid.uuid4().hex}.wav"

    try:
        logger.info(f"Generando audio para: '{text[:60]}...' ({lang})")
        model.tts_to_file(
            text=text,
            speaker_wav=samples,
            language=lang,
            file_path=str(output_path),
        )
        logger.info(f"✅ Audio generado: {output_path.name}")

        # Leer el archivo en memoria y devolverlo — evita que Flask lo borre
        # antes de que el cliente (Spring Boot) termine de leerlo
        audio_bytes = output_path.read_bytes()
        output_path.unlink(missing_ok=True)

        return app.response_class(
            response=audio_bytes,
            status=200,
            mimetype="audio/wav",
            headers={"Content-Disposition": "inline; filename=audio.wav",
                     "Content-Length": str(len(audio_bytes))}
        )
    except Exception as e:
        logger.error(f"Error al generar TTS: {e}")
        output_path.unlink(missing_ok=True)
        return jsonify({"error": f"Error al generar audio: {e}"}), 500

@app.get("/samples")
def list_samples():
    files = [
        {"name": f.name, "size_kb": round(f.stat().st_size / 1024, 1)}
        for f in SAMPLES_DIR.iterdir()
        if f.suffix.lower() in {".wav", ".mp3", ".ogg", ".flac", ".m4a"}
    ]
    return jsonify({"samples": files, "total": len(files)})

if __name__ == "__main__":
    try:
        load_model()
    except Exception:
        logger.warning("El modelo no se pudo precargar. Se intentará al primer request.")
    app.run(host="0.0.0.0", port=5000, debug=False)
