// Proxy de `ng serve`: reenvía /api al backend, así el frontend usa rutas relativas y no hace falta CORS en desarrollo.
// Por defecto el backend está en http://localhost:8080; para otro puerto: BODEGA_API_URL=http://localhost:18080 npx ng serve
module.exports = {
  '/api': {
    target: process.env.BODEGA_API_URL || 'http://localhost:8080',
    secure: false
  }
};
