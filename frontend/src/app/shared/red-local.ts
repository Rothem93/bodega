import { Capacitor, registerPlugin } from '@capacitor/core';
import { environment } from '../../environments/environment';

/** Plugin nativo de la app Android (android/app/.../RedLocalPlugin.java). */
interface RedLocalPlugin {
  solicitar(): Promise<{ concedido: boolean }>;
}
const RedLocal = registerPlugin<RedLocalPlugin>('RedLocal');

/**
 * Direcciones que Android 17 trata como red local: privadas IPv4 (10/8, 172.16/12, 192.168/16), enlace local,
 * nombres .local y el localhost. Un backend público (https://bodega.example.com) no necesita el permiso.
 */
export function esRedLocal(url: string): boolean {
  let host: string;
  try {
    host = new URL(url).hostname.toLowerCase();
  } catch {
    return false; // ruta relativa (/api): mismo origen, nunca en la app
  }
  if (host === 'localhost' || host.endsWith('.local')) return true;
  const ip = host.split('.').map(Number);
  if (ip.length !== 4 || ip.some(n => !Number.isInteger(n) || n < 0 || n > 255)) return false;
  const [a, b] = ip;
  return a === 10 || a === 127 || (a === 172 && b >= 16 && b <= 31) || (a === 192 && b === 168) || (a === 169 && b === 254);
}

/**
 * Al arrancar la app Android con un backend en la red local, pide el permiso de red local una vez (Android solo
 * muestra el diálogo si aún no se ha concedido ni denegado para siempre). En la web no hace nada.
 */
export async function pedirRedLocalSiHaceFalta(apiUrl = environment.apiUrl): Promise<boolean> {
  if (Capacitor.getPlatform() !== 'android' || !esRedLocal(apiUrl)) return true;
  try {
    return (await RedLocal.solicitar()).concedido;
  } catch {
    return false; // un build sin el plugin: el error de red lo explicará el login
  }
}
