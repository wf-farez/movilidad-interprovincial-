import { Component, inject, resource } from '@angular/core';
import { FormsModule } from '@angular/forms';

import { ApiService } from '../core/api.service';
import { EstadoReporte, Reporte } from '../core/modelos';
import { fechaHora } from '../core/util';

const TIPOS: Record<string, string> = {
  RETRASO: 'Retraso', CONDUCCION_PELIGROSA: 'Conducción peligrosa', SOBRECUPO: 'Sobrecupo',
  LIMPIEZA: 'Limpieza', OBJETO_PERDIDO: 'Objeto perdido', OTRO: 'Otro',
};

@Component({
  selector: 'app-reportes',
  imports: [FormsModule],
  template: `
    <h1>Reportes de pasajeros</h1>
    <table class="tarjeta">
      <thead><tr><th>Fecha</th><th>Tipo</th><th>Viaje</th><th>Pasajero</th><th>Detalle</th><th>Estado</th></tr></thead>
      <tbody>
        @for (r of reportes.value() ?? []; track r.id) {
          <tr>
            <td>{{ fechaHora(r.creadoEn) }}</td>
            <td>{{ tipos[r.tipo] ?? r.tipo }}</td>
            <td>#{{ r.viajeId }} · {{ r.ruta }}</td>
            <td>{{ r.pasajero }}</td>
            <td>{{ r.descripcion ?? '–' }}</td>
            <td>
              <select [ngModel]="r.estado" (ngModelChange)="cambiar(r, $event)">
                <option value="ABIERTO">Abierto</option><option value="EN_REVISION">En revisión</option><option value="CERRADO">Cerrado</option>
              </select>
            </td>
          </tr>
        } @empty {
          <tr><td colspan="6" class="vacio">No hay reportes. ¡Buen trabajo!</td></tr>
        }
      </tbody>
    </table>
  `,
})
export class Reportes {
  private readonly api = inject(ApiService);
  protected readonly fechaHora = fechaHora;
  protected readonly tipos = TIPOS;
  readonly reportes = resource({ loader: () => this.api.reportes() });

  async cambiar(r: Reporte, estado: EstadoReporte) {
    await this.api.estadoReporte(r.id, estado);
    this.reportes.reload();
  }
}
