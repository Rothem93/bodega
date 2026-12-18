import { nombreDeFichero } from './descarga';

describe('nombreDeFichero', () => {
  it('lee filename entre comillas, filename* codificado y usa el de por defecto si no hay cabecera', () => {
    expect(nombreDeFichero('attachment; filename="ventas_2026-01-01_2026-12-18.csv"', 'x.csv')).toBe('ventas_2026-01-01_2026-12-18.csv');
    expect(nombreDeFichero("attachment; filename*=UTF-8''existencias%20d%C3%ADa.csv", 'x.csv')).toBe('existencias día.csv');
    expect(nombreDeFichero(null, 'x.csv')).toBe('x.csv');
  });
});
