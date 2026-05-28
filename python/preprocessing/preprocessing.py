import pickle
import numpy as np
import argparse
import os

# ============================================================================
# AUTOR: Dilan Mackdiel Cuevas Nava
# PROYECTO: Visión LSM (Trabajo Terminal - IPN)
# DESCRIPCIÓN GENERAL: Script utilitario de preprocesamiento para el dataset.
#   Toma una matriz de características geométricas crudas extraídas por MediaPipe,
#   aplica una transformación de traslación al origen y un
#   escalado Min-Max basado en las dimensiones (ancho y alto) de la mano. 
#   Esto otorga al dataset invariabilidad de escala y traslación para asegurar
#   la robustez del modelo TFLite ante cambios de distancia en el dispositivo.
# ============================================================================

def normalizar_sample(features):
    """
    Transforma un vector de entrada de un único frame a un espacio de
    características normalizado de rango [0.0, 1.0].
    
    Parámetros:
    - features: Lista o arreglo con las 42 coordenadas continuas de la mano.
    Rertorna:
    - Lista con las 42 coordenadas normalizadas entrelazadas, o None si es inválida.
    """
    arr = np.asarray(features, dtype=np.float32)

    # Filtrado por integridad dimensional: la mano debe tener los 21 puntos (X e Y = 42)
    if len(arr) != 42:
        return None

    # Separación  de componentes espaciales mediante slicing indexado
    x_coords = arr[0::2]  # Componentes X (posiciones pares)
    y_coords = arr[1::2]  # Componentes Y (posiciones impares)

    # Extracción de los valores mínimos absolutos para la traslación al origen (0,0)
    min_x = np.min(x_coords)
    min_y = np.min(y_coords)

    # Cálculo del tamaño del Bounding Box de la mano en el frame actual
    width = np.max(x_coords) - min_x
    height = np.max(y_coords) - min_y

    # Control de indeterminación matemática: evita divisiones por cero si el vector colapsa
    if width <= 1e-6 or height <= 1e-6:
        return None

    # Algoritmo de Escalado Min-Max local por componente cartesiano
    x_norm = (x_coords - min_x) / width
    y_norm = (y_coords - min_y) / height

    # Reensamblado bidimensional entrelazado [x0, y0, x1, y1...] y aplanamiento a vector de rango 1
    normalized = np.stack((x_norm, y_norm), axis=-1).flatten()

    return normalized.tolist()


def main():
    """
    Punto de entrada principal. Configura la interfaz de línea de comandos,
    carga las matrices binarias serializadas, ejecuta el ciclo de normalización
    por lotes y exporta el nuevo set de datos optimizado.
    """

    parser = argparse.ArgumentParser(
        description="Normaliza un dataset pickle usando width/height."
    )

    parser.add_argument(
        "--input",
        required=True,
        help="Archivo pickle de entrada"
    )

    parser.add_argument(
        "--output",
        default="data_normalizado.pickle",
        help="Archivo pickle de salida"
    )

    args = parser.parse_args()

    if not os.path.exists(args.input):
        raise FileNotFoundError(f"No existe el archivo: {args.input}")


    with open(args.input, "rb") as f:
        data_dict = pickle.load(f)

    if "data" not in data_dict or "labels" not in data_dict:
        raise ValueError(
            "El pickle debe contener 'data' y 'labels'"
        )

    data_original = data_dict["data"]
    labels_original = data_dict["labels"]

    # Contenedores para almacenar las matrices de salida transformadas
    data_normalizada = []
    labels_normalizadas = []
    invalidas = 0


    for features, label in zip(data_original, labels_original):

        normalized = normalizar_sample(features)

        if normalized is None:
            invalidas += 1
            continue

        data_normalizada.append(normalized)
        labels_normalizadas.append(label)

    with open(args.output, "wb") as f:
        pickle.dump(
            {
                "data": data_normalizada,
                "labels": labels_normalizadas
            },
            f
        )

    # Impresión del resumen estadístico y balanceo de clases resultante en consola
    print("\nNormalización completada")
    print("----------------------------------")
    print("Archivo entrada :", args.input)
    print("Archivo salida  :", args.output)
    print("Muestras entrada:", len(data_original))
    print("Muestras válidas:", len(data_normalizada))
    print("Muestras inválidas:", invalidas)
    print("Clases encontradas:")
    print(sorted(set(labels_normalizadas)))


if __name__ == "__main__":
    main()
