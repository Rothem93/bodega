/** Guarda un fichero recibido de la API (las descargas necesitan el token, así que no valen enlaces directos). */
export function guardarFichero(contenido: Blob, nombre: string): void {
  const url = URL.createObjectURL(contenido);
  const enlace = document.createElement('a');
  enlace.href = url;
  enlace.download = nombre;
  enlace.style.display = 'none';
  document.body.appendChild(enlace);
  enlace.click();
  enlace.remove();
  // Tras el clic el navegador ya tiene el fichero; se libera en la siguiente vuelta.
  setTimeout(() => URL.revokeObjectURL(url));
}

/** Nombre del fichero de una cabecera Content-Disposition (filename="…" o filename*=UTF-8''…). */
export function nombreDeFichero(cabecera: string | null, porDefecto: string): string {
  if (!cabecera) return porDefecto;
  const codificado = /filename\*=UTF-8''([^;]+)/i.exec(cabecera);
  if (codificado) return decodeURIComponent(codificado[1]);
  const simple = /filename="?([^";]+)"?/i.exec(cabecera);
  return simple ? simple[1] : porDefecto;
}
