import pickle
import numpy as np
import tensorflow as tf
from sklearn.model_selection import train_test_split
from sklearn.preprocessing import LabelEncoder
from sklearn.metrics import classification_report, accuracy_score

# ============================================================================
# AUTOR: Dilan Mackdiel Cuevas Nava
# PROYECTO: Visión LSM (Trabajo Terminal - IPN)
# DESCRIPCIÓN GENERAL: Script de entrenamiento para el modelo clasificador.
#   Carga el archivo .pickle previamente normalizado(preprocesado), realiza la
#   separación de conjuntos de datos y entrena una red neuronal densa (MLP)
#   en Keras, exportando el archivo final en formato optimizado .tflite.
# ============================================================================

# Semillas para garantizar la reproducibilidad de los pesos sinápticos
np.random.seed(42)
tf.random.set_seed(42)

# Carga del dataset ya preprocesado e invariante a la escala
with open("data_android_norm.pickle", "rb") as f:
    data_dict = pickle.load(f)

data = np.asarray(data_dict["data"], dtype=np.float32)
labels = np.asarray(data_dict["labels"])

print(f"Muestras listas para entrenamiento: {len(data)}")

# Codificación de etiquetas de texto a índices enteros (0, 1, 2...)
label_encoder = LabelEncoder()
labels_encoded = label_encoder.fit_transform(labels)
num_classes = len(label_encoder.classes_)

# Separación equilibrada de datos: 70% Train, 15% Validación y 15% Testeo
x_train, x_temp, y_train, y_temp = train_test_split(
    data, labels_encoded, test_size=0.3, stratify=labels_encoded, random_state=42
)
x_val, x_test, y_val, y_test = train_test_split(
    x_temp, y_temp, test_size=0.5, stratify=y_temp, random_state=42
)

# Definición de la topología de la red densa (Perceptrón Multicapa)
model = tf.keras.Sequential([
    tf.keras.layers.Input(shape=(42,")),  # Entrada mapeada a los 21 landmarks (X, Y)
    tf.keras.layers.Dense(128, activation="relu"),
    tf.keras.layers.Dropout(0.3),         # Dropout para mitigar sobreajuste (Overfitting)
    tf.keras.layers.Dense(64, activation="relu"),
    tf.keras.layers.Dense(32, activation="relu"),
    tf.keras.layers.Dense(num_classes, activation="softmax")  # Distribución probabilística multiclase
])

model.compile(optimizer="adam", loss="sparse_categorical_crossentropy", metrics=["accuracy"])

# Parada temprana si la pérdida de validación no mejora en 15 épocas
callbacks = [
    tf.keras.callbacks.EarlyStopping(monitor="val_loss", patience=15, restore_best_weights=True)
]

# Ajuste del modelo sobre los tensores de entrenamiento
history = model.fit(
    x_train, y_train, epochs=150, batch_size=32,
    validation_data=(x_val, y_val), callbacks=callbacks, verbose=1
)

# Conversión del grafo de Keras a formato serializado FlatBuffer para móviles
converter = tf.lite.TFLiteConverter.from_keras_model(model)
tflite_model = converter.convert()

with open("model_lsm_v3_datav2.tflite", "wb") as f:
    f.write(tflite_model)

# Guardar la lista ordenada de clases para el mapeo inverso en la app de Android
with open("labels.txt", "w", encoding="utf-8") as f:
    for label in label_encoder.classes_:
        f.write(f"{label}\n")

print("¡Modelo TFLite listo para el celular!")
