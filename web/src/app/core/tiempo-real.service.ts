import { Injectable, OnDestroy } from '@angular/core';
import { Client, StompSubscription } from '@stomp/stompjs';

import { wsUrl } from './config';
import { EventoViaje } from './modelos';

/** Conexión STOMP compartida. Las suscripciones se reanudan solas al reconectar. */
@Injectable({ providedIn: 'root' })
export class TiempoRealService implements OnDestroy {
  private readonly cliente = new Client({ brokerURL: wsUrl(), reconnectDelay: 5000 });
  private readonly activas = new Map<string, { cb: (cuerpo: string) => void; sub?: StompSubscription }>();

  constructor() {
    this.cliente.onConnect = () => {
      for (const [destino, s] of this.activas) s.sub = this.cliente.subscribe(destino, (m) => s.cb(m.body));
    };
    this.cliente.activate();
  }

  viaje(viajeId: number, cb: (e: EventoViaje) => void): () => void {
    return this.suscribir(`/topic/viajes/${viajeId}`, (b) => cb(JSON.parse(b)));
  }

  private suscribir(destino: string, cb: (cuerpo: string) => void): () => void {
    const s: { cb: (c: string) => void; sub?: StompSubscription } = { cb };
    this.activas.set(destino, s);
    if (this.cliente.connected) s.sub = this.cliente.subscribe(destino, (m) => cb(m.body));
    return () => {
      s.sub?.unsubscribe();
      this.activas.delete(destino);
    };
  }

  ngOnDestroy(): void {
    void this.cliente.deactivate();
  }
}
