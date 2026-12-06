import { ApplicationConfig, provideAppInitializer, provideZoneChangeDetection } from '@angular/core';
import { provideRouter } from '@angular/router';
import { provideHttpClient, withInterceptors } from '@angular/common/http';
import { routes } from './app.routes';
import { authInterceptor } from './auth/auth.interceptor';
import { pedirRedLocalSiHaceFalta } from './shared/red-local';
import { providePwa } from './shared/pwa';

export const appConfig: ApplicationConfig = {
  providers: [
    provideZoneChangeDetection({ eventCoalescing: true }),
    provideRouter(routes),
    provideHttpClient(withInterceptors([authInterceptor])),
    // App Android con backend en la wifi: pide el permiso de red local antes de la primera llamada a la API.
    provideAppInitializer(() => pedirRedLocalSiHaceFalta()),
    // PWA instalable: service worker solo en el build de producción de la web.
    providePwa()
  ]
};
