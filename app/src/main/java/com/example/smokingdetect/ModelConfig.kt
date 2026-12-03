package com.example.smokingdetect

/** Kontrak model dengan tim ML. Ubah di sini jika kontrak berubah. */
object ModelConfig {
    /** Input float32 [1, 224, 224, 3], RGB, nilai mentah 0..255 (tanpa normalisasi di aplikasi). */
    const val INPUT_SIZE = 224

    /** Output float32 [1, 2] softmax, urutan [not_smoking, smoking]. */
    const val NUM_CLASSES = 2
    const val IDX_NOT_SMOKING = 0
    const val IDX_SMOKING = 1

    const val MODEL_DIR = "models"
    const val DEFAULT_MODEL = "mobilenetv3large"
    val MODELS = listOf("mobilenetv3large", "efficientnetb3")

    const val CAMERA_MAX_FPS = 5
}
