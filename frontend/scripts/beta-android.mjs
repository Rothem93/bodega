#!/usr/bin/env node
/**
 * Genera la beta de Android: build `movil` de Angular, `cap sync` y APK (o AAB) de release firmado en
 * `dist/beta/`.
 *
 *   npm run beta:android -- --api-url https://bodega.example.com/api [--aab]
 *
 * La URL de la API queda fija en la app. Se toma de --api-url, de BODEGA_API_URL o, si no hay ninguna, de
 * src/environments/api-movil.json tal como está. Cuando se pasa una URL, ese fichero se cambia solo durante el
 * build y se restaura al terminar. La firma la lee Gradle (android/keystore.properties o variables BODEGA_KEY*).
 */
import { execFileSync } from 'node:child_process';
import { copyFileSync, existsSync, mkdirSync, readFileSync, readdirSync, writeFileSync } from 'node:fs';
import { join } from 'node:path';

const args = process.argv.slice(2);
const valor = nombre => {
  const i = args.indexOf(nombre);
  return i >= 0 ? args[i + 1] : undefined;
};
const aab = args.includes('--aab');
const apiUrl = valor('--api-url') ?? process.env.BODEGA_API_URL;

const FICHERO_API = 'src/environments/api-movil.json';
const original = readFileSync(FICHERO_API, 'utf8');

if (apiUrl && !/^https?:\/\/[^/]+/.test(apiUrl)) {
  console.error(`URL de la API no válida: ${apiUrl}`);
  process.exit(1);
}
const urlFinal = apiUrl ?? JSON.parse(original).apiUrl;
if (/\/\/(10\.0\.2\.2|localhost|127\.)/.test(urlFinal)) {
  console.warn(`Aviso: la API es ${urlFinal}, que solo funciona en el emulador o en el propio equipo.`);
}

const ejecutar = (comando, argumentos, cwd = '.') =>
  execFileSync(comando, argumentos, { cwd, stdio: 'inherit', shell: process.platform === 'win32' });

try {
  if (apiUrl) writeFileSync(FICHERO_API, JSON.stringify({ apiUrl }, null, 2) + '\n');
  console.log(`API de la beta: ${urlFinal}`);

  ejecutar('npx', ['ng', 'build', '-c', 'movil']);
  ejecutar('npx', ['cap', 'sync', 'android']);
  const gradlew = process.platform === 'win32' ? 'gradlew.bat' : './gradlew';
  ejecutar(gradlew, [aab ? 'bundleRelease' : 'assembleRelease'], 'android');
} finally {
  if (apiUrl) writeFileSync(FICHERO_API, original);
}

const salida = aab ? 'android/app/build/outputs/bundle/release' : 'android/app/build/outputs/apk/release';
const generado = readdirSync(salida).find(f => f.endsWith(aab ? '.aab' : '.apk'));
if (!generado) {
  console.error(`No se encontró el fichero generado en ${salida}`);
  process.exit(1);
}
if (generado.includes('unsigned')) {
  console.warn('Aviso: el APK no está firmado y no se podrá instalar. Configura android/keystore.properties.');
}

const version = JSON.parse(readFileSync('package.json', 'utf8')).version;
const codigo = process.env.BODEGA_VERSION_CODE
  ?? execFileSync('git', ['rev-list', '--count', 'HEAD'], { encoding: 'utf8' }).trim();
mkdirSync('dist/beta', { recursive: true });
const destino = join('dist/beta', `bodega-${version}-beta.${codigo}${generado.includes('unsigned') ? '-sin-firmar' : ''}.${aab ? 'aab' : 'apk'}`);
copyFileSync(join(salida, generado), destino);
console.log(`Beta generada: ${destino}${existsSync(destino) ? '' : ' (no encontrada)'}`);
