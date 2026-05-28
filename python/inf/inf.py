import os
# Forzar la compatibilidad del backend gráfico de OpenCV en sistemas Linux/X11
os.environ["QT_QPA_PLATFORM"] = "xcb"

import cv2
import mediapipe as mp
import numpy as np
from ai_edge_litert.interpreter import Interpreter

# ============================================================================
# AUTOR: Dilan Mackdiel Cuevas Nava
# PROYECTO: Visión LSM (Trabajo Terminal - IPN)
# DESCRIPCIÓN GENERAL: Script de inferencia en tiempo real para PC.
#   Carga el modelo optimizado .tflite y simula el comportamiento de la app
#   móvil (Android-like) al realizar la normalización al vuelo por cada frame
#   capturado por la webcam. Incluye el renderizado del Bounding Box y landmarks.
# ============================================================================

RUTA_MODELO = "./model_lsm_v3_datav2.tflite" 
RUTA_LABELS = "./labels.txt"
CAMARA_ID = 0

# Carga síncrona del diccionario de clases
with open(RUTA_LABELS, "r", encoding="utf-8") as f:
    labels = [line.strip() for line in f if line.strip()]

print("Modelo TFLite cargado:", RUTA_MODELO)
print("Clases:", labels)

# Inicialización del intérprete de LiteRT (TensorFlow Lite Edge)
interpreter = Interpreter(model_path=RUTA_MODELO)
interpreter.allocate_tensors()

input_details = interpreter.get_input_details()
output_details = interpreter.get_output_details()

print("Input details:", input_details)
print("Output details:", output_details)

# Configuración del flujo continuo de MediaPipe Hands
mp_hands = mp.solutions.hands
mp_drawing = mp.solutions.drawing_utils

hands = mp_hands.Hands(
    static_image_mode=False,       # Modo video activo (reutiliza bounding boxes previos)
    max_num_hands=1,
    min_detection_confidence=0.5,
    min_tracking_confidence=0.5
)

cap = cv2.VideoCapture(CAMARA_ID)
if not cap.isOpened():
    raise RuntimeError("No se pudo abrir la cámara")


def extraer_features_android_like(hand_landmarks):
    """
    Réplica exacta de la lógica de normalización implementada en Kotlin para Android.
    Calcula el Bounding Box local y transforma las coordenadas al rango [0.0, 1.0].
    """
    x_list = []
    y_list = []

    for landmark in hand_landmarks.landmark:
        x_list.append(landmark.x)
        y_list.append(landmark.y)

    min_x = min(x_list)
    min_y = min(y_list)
    max_x = max(x_list)
    max_y = max(y_list)

    width = max_x - min_x
    height = max_y - min_y

    # Épsilon de seguridad contra divisiones por cero
    safe_width = width if width != 0 else 0.00001
    safe_height = height if height != 0 else 0.00001

    features = []
    # Construcción secuencial del vector intercalado [x0, y0, x1, y1...]
    for i in range(21):
        features.append((x_list[i] - min_x) / safe_width)
        features.append((y_list[i] - min_y) / safe_height)

    # Reajuste dimensional para cumplir con el shape de entrada (1, 42) de la red
    x = np.asarray(features, dtype=np.float32).reshape(1, -1)
    return x, x_list, y_list


def predecir_tflite(x):
    """Ejecuta la inferencia matemática dentro del grafo de TensorFlow Lite."""
    input_dtype = input_details[0]["dtype"]
    x = x.astype(input_dtype)

    # Inyección del tensor en el índice de entrada asignado por el compilador
    interpreter.set_tensor(input_details[0]["index"], x)
    interpreter.invoke()

    # Extracción de la distribución de probabilidad resultante (Softmax)
    output = interpreter.get_tensor(output_details[0]["index"])[0]

    idx = int(np.argmax(output))
    conf = float(output[idx])
    pred = labels[idx] if 0 <= idx < len(labels) else "?"

    return pred, conf, output


print("\nInferencia estilo Android en laptop")
print("Presiona Q para salir\n")

while True:
    ret, frame = cap.read()
    if not ret:
        print("No se pudo leer frame de la cámara")
        break

    frame = cv2.flip(frame, 1)
    H, W, _ = frame.shape

    frame_rgb = cv2.cvtColor(frame, cv2.COLOR_BGR2RGB)
    results = hands.process(frame_rgb)

    pred_show = "..."
    conf_show = 0.0

    if results.multi_hand_landmarks:
        hand_landmarks = results.multi_hand_landmarks[0]

        # Pintar el esqueleto anatómico sobre el frame
        mp_drawing.draw_landmarks(
            frame,
            hand_landmarks,
            mp_hands.HAND_CONNECTIONS
        )

        # Preprocesamiento y ejecución del modelo
        x, x_list, y_list = extraer_features_android_like(hand_landmarks)
        pred_show, conf_show, raw_output = predecir_tflite(x)

        # Desnormalización de coordenadas para proyectar el cuadro delimitador en píxeles reales
        x1 = int(min(x_list) * W) - 10
        y1 = int(min(y_list) * H) - 10
        x2 = int(max(x_list) * W) + 10
        y2 = int(max(y_list) * H) + 10

        # Ajuste de límites para evitar desbordamiento de memoria fuera de la matriz del frame
        x1 = max(0, x1)
        y1 = max(0, y1)
        x2 = min(W, x2)
        y2 = min(H, y2)

        cv2.rectangle(frame, (x1, y1), (x2, y2), (0, 255, 0), 2)

    # Renderizado de la interfaz de texto en el frame
    cv2.putText(
        frame,
        f"Seña: {pred_show}",
        (20, 50),
        cv2.FONT_HERSHEY_SIMPLEX,
        1.2,
        (0, 255, 0),
        3
    )

    cv2.putText(
        frame,
        f"Conf: {conf_show:.2f}",
        (20, 95),
        cv2.FONT_HERSHEY_SIMPLEX,
        0.8,
        (255, 255, 255),
        2
    )

    cv2.imshow("Reconocimiento LSM - Android Like", frame)

    if cv2.waitKey(1) & 0xFF == ord("q"):
        break

cap.release()
hands.close()
cv2.destroyAllWindows()
