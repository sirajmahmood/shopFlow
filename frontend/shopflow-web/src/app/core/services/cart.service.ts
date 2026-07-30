import { Injectable, computed, inject, signal } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable, tap } from 'rxjs';

import { ApiConfigService } from './api-config.service';
import { AddCartItemRequest, Cart, UpdateCartItemRequest } from '../models/cart.model';

const CART_ID_KEY = 'shopflow_cart_id';

/**
 * Cart state store backed by cart-service. Exposes the current cart as a
 * Signal (`cart`) plus derived signals for the header badge / totals, and
 * every mutating call keeps that signal in sync with the server response so
 * all consumers (header badge, cart page, checkout) stay reactive without a
 * manual refresh.
 *
 * ShopFlow does not require login to shop, so the cart is keyed by a
 * client-generated id persisted in localStorage (a simple stand-in for a
 * server-issued guest cart id / cookie in a fuller implementation).
 */
@Injectable({ providedIn: 'root' })
export class CartService {
  private readonly http = inject(HttpClient);
  private readonly apiConfig = inject(ApiConfigService);

  private readonly cartSignal = signal<Cart | null>(null);
  readonly cart = this.cartSignal.asReadonly();

  readonly itemCount = computed(() => this.cartSignal()?.totalItems ?? 0);
  readonly totalPrice = computed(() => this.cartSignal()?.totalPrice ?? 0);

  private readonly cartId = this.getOrCreateCartId();

  getCartId(): string {
    return this.cartId;
  }

  loadCart(): Observable<Cart> {
    return this.http
      .get<Cart>(`${this.apiConfig.cartServiceUrl}/api/v1/carts/${this.cartId}`)
      .pipe(tap((cart) => this.cartSignal.set(cart)));
  }

  addItem(productId: string, quantity: number): Observable<Cart> {
    const body: AddCartItemRequest = { productId, quantity };
    return this.http
      .post<Cart>(`${this.apiConfig.cartServiceUrl}/api/v1/carts/${this.cartId}/items`, body)
      .pipe(tap((cart) => this.cartSignal.set(cart)));
  }

  updateItemQuantity(productId: string, quantity: number): Observable<Cart> {
    const body: UpdateCartItemRequest = { quantity };
    return this.http
      .patch<Cart>(
        `${this.apiConfig.cartServiceUrl}/api/v1/carts/${this.cartId}/items/${productId}`,
        body
      )
      .pipe(tap((cart) => this.cartSignal.set(cart)));
  }

  removeItem(productId: string): Observable<Cart> {
    return this.http
      .delete<Cart>(
        `${this.apiConfig.cartServiceUrl}/api/v1/carts/${this.cartId}/items/${productId}`
      )
      .pipe(tap((cart) => this.cartSignal.set(cart)));
  }

  /** Clears local cart state, e.g. after an order has been placed. */
  clearLocalState(): void {
    this.cartSignal.set(null);
  }

  private getOrCreateCartId(): string {
    let id = localStorage.getItem(CART_ID_KEY);
    if (!id) {
      id = crypto.randomUUID();
      localStorage.setItem(CART_ID_KEY, id);
    }
    return id;
  }
}
