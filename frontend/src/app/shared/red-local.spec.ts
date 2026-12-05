import { esRedLocal, pedirRedLocalSiHaceFalta } from './red-local';

describe('esRedLocal', () => {
  it.each([
    'http://10.0.2.2:8080/api', 'http://192.168.1.20:8080/api', 'http://172.16.0.5/api', 'http://172.31.255.1/api',
    'http://127.0.0.1:8080/api', 'http://localhost:8080/api', 'http://bodega.local/api', 'http://169.254.1.1/api'
  ])('%s es red local', url => expect(esRedLocal(url)).toBe(true));

  it.each([
    'https://bodega.example.com/api', 'http://172.32.0.1/api', 'http://8.8.8.8/api', '/api', 'http://10.example.com/api'
  ])('%s no es red local', url => expect(esRedLocal(url)).toBe(false));
});

describe('pedirRedLocalSiHaceFalta', () => {
  it('en la web no pide nada y deja seguir', async () => {
    await expect(pedirRedLocalSiHaceFalta('http://10.0.2.2:8080/api')).resolves.toBe(true);
  });
});
