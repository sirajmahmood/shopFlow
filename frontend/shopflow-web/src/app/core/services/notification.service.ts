import { Injectable, signal } from '@angular/core';

export type ToastType = 'success' | 'error' | 'info';

export interface ToastMessage {
  id: number;
  message: string;
  type: ToastType;
}

const AUTO_DISMISS_MS = 5000;

/** Lightweight app-wide toast/notification service backed by a Signal. */
@Injectable({ providedIn: 'root' })
export class NotificationService {
  private readonly messagesSignal = signal<ToastMessage[]>([]);
  readonly messages = this.messagesSignal.asReadonly();

  private nextId = 0;

  success(message: string): void {
    this.push(message, 'success');
  }

  error(message: string): void {
    this.push(message, 'error');
  }

  info(message: string): void {
    this.push(message, 'info');
  }

  dismiss(id: number): void {
    this.messagesSignal.update((messages) => messages.filter((m) => m.id !== id));
  }

  private push(message: string, type: ToastType): void {
    const id = this.nextId++;
    this.messagesSignal.update((messages) => [...messages, { id, message, type }]);
    setTimeout(() => this.dismiss(id), AUTO_DISMISS_MS);
  }
}
