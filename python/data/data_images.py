import cv2
import argparse
import os
import shutil
import time

# ============================================================================
# AUTOR: Dilan Mackdiel Cuevas Nava
# PROYECTO: Visión LSM (Trabajo Terminal - IPN)
# DESCRIPCIÓN GENERAL: Script de automatización para la captura y construcción 
#   del dataset de imágenes. Utiliza OpenCV para abrir el flujo de video de la 
#   cámara y controlar una interfaz por teclado que permite recolectar muestras 
#   de imágenes estáticas para el abecedario de la LSM de manera secuencial.
# ============================================================================

# Alfabeto de señas estáticas de la LSM que usará el prototipo
LETRAS_ESTATICAS = [
    "A", "B", "C", "D", "E", "F", "G", "H", "I",
    "L", "M", "N", "O", "P", "R", "S", "T",
    "U", "V", "W", "Y"
]

# Configuración del muestreo: guarda una imagen cada 15 frames para evitar ráfagas idénticas
FRAME_SKIP = 15

# Paleta de colores en formato BGR para los textos de la interfaz gráfica
COLOR_OK = (0, 200, 80)
COLOR_WARN = (0, 140, 255)
COLOR_ERR = (0, 0, 220)
COLOR_INFO = (220, 220, 220)


def txt(frame, msg, pos, esc=0.6, color=COLOR_INFO, g=1):
    """Encapsula la configuración de putText para pintar texto en la interfaz."""
    cv2.putText(frame, msg, pos, cv2.FONT_HERSHEY_SIMPLEX, esc, color, g, cv2.LINE_AA)


def limpiar_directorio_letra(base_dir, persona, letra):
    """
    Crea o limpia la estructura de carpetas para almacenar las imágenes.
    Organiza el dataset en la ruta: base_dir/frames/persona/letra/
    """
    dir_fr = os.path.join(base_dir, "frames", persona, letra)
    if os.path.exists(dir_fr):
        shutil.rmtree(dir_fr)
    os.makedirs(dir_fr, exist_ok=True)
    return dir_fr


def pantalla_espera(cap, letra, persona, idx, total):
    """
    Muestra un menú interactivo antes de iniciar la captura de cada letra.
    Permite al usuario prepararse o acomodar la postura de la mano.
    """
    while True:
        ret, frame = cap.read()
        if not ret:
            return "q"

        # Efecto espejo para comodidad del usuario al posicionar la mano
        show = cv2.flip(frame, 1)

        txt(show, f"Letra {idx}/{total}: {letra}", (20, 40), 1, COLOR_OK, 2)
        txt(show, "SPACE iniciar", (20, 100), 0.7, COLOR_WARN, 2)
        txt(show, "N saltar", (20, 130), 0.7, COLOR_INFO, 2)
        txt(show, "Q salir", (20, 160), 0.7, COLOR_ERR, 2)

        cv2.imshow("LSM Captura", show)

        k = cv2.waitKey(1) & 0xFF
        if k == ord(" "):
            return "space"
        if k == ord("n"):
            return "n"
        if k == ord("q"):
            return "q"


def capturar_letra(cap, letra, persona, n_muestras, base_dir):
    """
    Ejecuta el bucle de captura automática guardando archivos JPEG en el disco
    de forma espaciada según la constante FRAME_SKIP.
    """
    dir_fr = limpiar_directorio_letra(base_dir, persona, letra)
    frame_global = 0
    muestra_idx = 0

    while True:
        ret, frame = cap.read()
        if not ret:
            return muestra_idx, "q"

        frame_global += 1
        show = cv2.flip(frame, 1)

        txt(show, f"{letra} {muestra_idx}/{n_muestras}", (10, 40), 0.8, COLOR_OK, 2)

        # Guarda la imagen original sin efecto espejo cuando se cumple el intervalo del salto
        if frame_global % FRAME_SKIP == 0 and muestra_idx < n_muestras:
            out_path = os.path.join(
                dir_fr,
                f"{persona}_{letra}_{muestra_idx:04d}.jpg"
            )
            cv2.imwrite(out_path, frame)
            muestra_idx += 1

        # Control visual al completar la cuota de imágenes solicitada
        if muestra_idx >= n_muestras:
            txt(show, "SPACE siguiente", (200, 100), 0.7, COLOR_WARN, 2)

        cv2.imshow("LSM Captura", show)

        k = cv2.waitKey(1) & 0xFF
        if k == ord(" "):
            return muestra_idx, "next"
        if k == ord("r"):  # Reinicia la captura actual borrando la carpeta local
            dir_fr = limpiar_directorio_letra(base_dir, persona, letra)
            muestra_idx = 0
            frame_global = 0
        if k == ord("n"):
            return muestra_idx, "skip"
        if k == ord("q"):
            return muestra_idx, "q"


def sesion(persona, n_muestras, base_dir, letras):
    """Inicializa la captura de video y gestiona el paso secuencial por el abecedario."""
    cap = cv2.VideoCapture(0)
    if not cap.isOpened():
        raise RuntimeError("No se pudo abrir la cámara")

    total = len(letras)

    for idx, letra in enumerate(letras, start=1):
        accion = pantalla_espera(cap, letra, persona, idx, total)

        if accion == "q":
            break
        if accion == "n":
            continue

        n, estado = capturar_letra(cap, letra, persona, n_muestras, base_dir)
        if estado == "q":
            break

    cap.release()
    cv2.destroyAllWindows()


if __name__ == "__main__":
    # Configuración de los parámetros recibidos por la consola
    parser = argparse.ArgumentParser()
    parser.add_argument("--persona", required=True)
    parser.add_argument("--muestras", type=int, default=120)
    parser.add_argument("--dir", default="dataset")
    parser.add_argument("--sesion", action="store_true")
    parser.add_argument("--letra", type=str)

    args = parser.parse_args()

    if args.sesion:
        # Ejecución del abecedario completo de forma secuencial
        sesion(args.persona, args.muestras, args.dir, LETRAS_ESTATICAS)
    elif args.letra:
        # Ejecución selectiva para entrenar o rellenar una sola letra específica
        sesion(args.persona, args.muestras, args.dir, [args.letra.upper()])
