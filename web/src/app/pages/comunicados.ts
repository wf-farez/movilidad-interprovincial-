import { Component, computed, inject, resource, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';

import { ApiService } from '../core/api.service';
import { mensajeError } from '../core/auth.interceptor';
import { AuthService } from '../core/auth.service';
import { fechaHora } from '../core/util';

@Component({
  selector: 'app-comunicados',
  imports: [FormsModule],
  template: `
    <h1>Comunicados</h1>
    <form class="tarjeta" (ngSubmit)="publicar()">
      <div class="campos">
        <label>Título <input name="titulo" [(ngModel)]="titulo" required maxlength="150" /></label>
        <label>Ruta (opcional)
          <select name="ruta" [(ngModel)]="rutaId">
            <option [ngValue]="null">Todas las rutas</option>
            @for (r of rutas.value() ?? []; track r.id) { <option [ngValue]="r.id">{{ r.nombre }}</option> }
          </select>
        </label>
        <label>Vigente hasta (opcional) <input type="datetime-local" name="hasta" [(ngModel)]="hasta" /></label>
      </div>
      <label>Mensaje <textarea name="contenido" rows="3" [(ngModel)]="contenido" required></textarea></label>
      <button type="submit">Publicar</button>
      <span class="nota">Los pasajeros lo ven en la app al instante.</span>
      @if (aviso()) { <p [class.error]="avisoError()">{{ aviso() }}</p> }
    </form>

    @for (c of propios(); track c.id) {
      <article class="tarjeta">
        <div class="fila"><h2>{{ c.titulo }}</h2><button class="peligro" (click)="retirar(c.id)">Retirar</button></div>
        <p>{{ c.contenido }}</p>
        <small>Publicado {{ fechaHora(c.publicadoEn) }}{{ c.vigenteHasta ? ' · hasta ' + fechaHora(c.vigenteHasta) : '' }}</small>
      </article>
    } @empty { <p class="vacio">No hay comunicados vigentes.</p> }
  `,
  styles: `
    form { display: flex; flex-direction: column; gap: 12px; margin-bottom: 16px; }
    form .campos { display: grid; grid-template-columns: 2fr 1fr 1fr; gap: 12px; }
    .nota { color: var(--gris); font-size: 0.85rem; }
    article { margin-bottom: 12px; } article .fila { justify-content: space-between; } article h2 { margin: 0; }
  `,
})
export class Comunicados {
  private readonly api = inject(ApiService);
  private readonly auth = inject(AuthService);
  protected readonly fechaHora = fechaHora;
  readonly comunicados = resource({ loader: () => this.api.comunicados() });
  readonly rutas = resource({ loader: () => this.api.rutas() });
  readonly aviso = signal<string | null>(null);
  readonly avisoError = signal(false);

  readonly propios = computed(() => {
    const coop = this.auth.usuario()?.cooperativaId ?? this.auth.cooperativaElegida();
    return (this.comunicados.value() ?? []).filter((c) => c.cooperativaId === coop);
  });

  titulo = '';
  contenido = '';
  rutaId: number | null = null;
  hasta = '';

  async publicar() {
    try {
      await this.api.publicar({
        titulo: this.titulo, contenido: this.contenido, rutaId: this.rutaId,
        vigenteHasta: this.hasta ? new Date(this.hasta).toISOString() : null,
      });
      this.titulo = this.contenido = this.hasta = '';
      this.rutaId = null;
      this.comunicados.reload();
      this.aviso.set('Comunicado publicado');
      this.avisoError.set(false);
    } catch (e) {
      this.aviso.set(mensajeError(e));
      this.avisoError.set(true);
    }
  }

  async retirar(id: number) {
    await this.api.retirarComunicado(id);
    this.comunicados.reload();
  }
}
