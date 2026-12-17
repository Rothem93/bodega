import { Component } from '@angular/core';
import { RouterOutlet } from '@angular/router';
import { ConfirmacionComponent } from './shared/confirmacion.component';

@Component({
  selector: 'app-root',
  standalone: true,
  imports: [RouterOutlet, ConfirmacionComponent],
  template: `<router-outlet /><app-confirmacion />`
})
export class AppComponent {}
