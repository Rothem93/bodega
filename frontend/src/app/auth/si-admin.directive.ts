import { Directive, TemplateRef, ViewContainerRef, effect, inject } from '@angular/core';
import { AuthService } from './auth.service';

/**
 * {@code <button *siAdmin ...>}: el elemento solo aparece para administradores. Es comodidad de interfaz: el backend
 * rechaza igualmente con 403 lo que un operario no puede hacer.
 */
@Directive({ selector: '[siAdmin]', standalone: true })
export class SiAdminDirective {
  private readonly auth = inject(AuthService);
  private readonly plantilla = inject(TemplateRef<unknown>);
  private readonly contenedor = inject(ViewContainerRef);
  private visible = false;

  constructor() {
    effect(() => {
      const admin = this.auth.esAdmin();
      if (admin && !this.visible) { this.contenedor.createEmbeddedView(this.plantilla); this.visible = true; }
      if (!admin && this.visible) { this.contenedor.clear(); this.visible = false; }
    });
  }
}
