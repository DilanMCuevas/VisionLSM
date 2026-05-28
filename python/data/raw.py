import os
import pickle
import cv2
import mediapipe as mp
from collections import Counter

"""
Módulo de Extracción Automática de Landmarks y Construcción de Dataset Crudo.
Este script escanea un directorio estructurado de imágenes de la Lengua de Señas Mexicana (LSM),
extrae las coordenadas normalizadas de los 21 puntos anatómicos de la mano mediante el pipeline 
de MediaPipe Hands y serializa los datos en un formato binario estructurado (Pickle).
@author: Dilan Cuevas
"""

# Inicialización de la solución de visión computacional de MediaPipe
mp_hands = mp.solutions.hands

# Configuración del objeto extractor optimizado para imágenes estáticas asíncronas
hands = mp_hands.Hands(
    static_image_mode=True,       # Fuerza a MediaPipe a tratar cada imagen como independiente (sin tracking de video)
    max_num_hands=1,              # Restringe la detección a un máximo de 1 mano para evitar ruido si hay rostros o personas atrás
    min_detection_confidence=0.3  # Umbral de tolerancia de detección inicial bajo para rescatar la mayor cantidad de fotos posibles
)

DATA_DIR = "./dataset"
OUTPUT_FILE = "data_lsm_crudo_puro.pickle"

# Estructuras de datos lineales donde se acumularán las características (features) y sus objetivos (targets)
data = []
labels = []


def procesar_imagen_cruda(img, label, full_path):
    """
    Procesa un frame matricial de imagen, extrae los landmarks geométricos de la mano 
    y mapea el resultado en un vector unidimensional plano de 42 dimensiones.
    """
    if img is None:
        print("No se pudo leer:", full_path)
        return

    # CRÍTICO: Conversión de espacio de color. OpenCV lee en formato BGR de forma nativa,
    # pero MediaPipe exigen la codificacion RGB estándar.
    img_rgb = cv2.cvtColor(img, cv2.COLOR_BGR2RGB)
    results = hands.process(img_rgb)

    # Si el pipeline no logra segmentar o hallar una mano en la imagen, el frame se descarta 
    if not results.multi_hand_landmarks:
        print("No se detectó mano en:", full_path)
        return

    # Extraemos el primer y único esqueleto de la mano detectada
    hand_landmarks = results.multi_hand_landmarks[0]

    data_aux = []

    # Se extraen las posiciones x, y relativas al tamaño del frame.
    # Se almacenan de forma consecutiva e intercalada en formato lineal.
    for landmark in hand_landmarks.landmark:
        data_aux.append(landmark.x)
        data_aux.append(landmark.y)

    #El vector resultante debe medir exactamente 42 dimensiones 
    # (21 landmarks multiplicados por los 2 ejes espaciales X e Y).
    if len(data_aux) == 42:
        data.append(data_aux)
        labels.append(label)
    else:
        print("Features incompletas en:", full_path, "len =", len(data_aux))


# Recorre la carpeta principal buscando subcarpetas (una subcarpeta por cada letra del abecedario)
for class_dir in sorted(os.listdir(DATA_DIR)):
    class_path = os.path.join(DATA_DIR, class_dir)

    # Ignora archivos sueltos en la raíz del dataset que no sean directorios de clases
    if not os.path.isdir(class_path):
        continue

    print("Procesando clase:", class_dir)

    for img_name in sorted(os.listdir(class_path)):
        full_path = os.path.join(class_path, img_name)

        img = cv2.imread(full_path)

        if img is None:
            print("No se pudo leer:", full_path)
            continue

        # Inyección de la matriz en el pipeline de MediaPipe sin aplicar modificaciones o Data Augmentation
        procesar_imagen_cruda(img, class_dir, full_path + " [original]")



# Guarda las matrices resultantes de 'data' y 'labels' en un archivo serializado Pickle
with open(OUTPUT_FILE, "wb") as f:
    pickle.dump({
        "data": data,
        "labels": labels
    }, f)

hands.close()

print("\nDataset crudo creado correctamente")
print("Archivo:", OUTPUT_FILE)
print("Total muestras:", len(data))
print("Clases encontradas:", sorted(set(labels)))
print("Distribución por clase:", Counter(labels))
