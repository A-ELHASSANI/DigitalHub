import { Injectable, computed, inject, signal } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable, tap } from 'rxjs';

import { Cart } from '../models';

/** Cart state: server is the source of truth; this store caches the latest view. */
@Injectable({ providedIn: 'root' })
export class CartStoreService {

  private http = inject(HttpClient);

  private readonly cartSignal = signal<Cart | null>(null);
  readonly cart = computed(() => this.cartSignal());
  readonly itemCount = computed(() => this.cartSignal()?.itemCount ?? 0);

  view(): Observable<Cart> {
    return this.http.get<Cart>('/api/v1/cart').pipe(tap(c => this.cartSignal.set(c)));
  }

  addItem(productId: string, quantity = 1): Observable<Cart> {
    return this.http.post<Cart>('/api/v1/cart/items', { productId, quantity })
      .pipe(tap(c => this.cartSignal.set(c)));
  }

  updateItem(itemId: string, quantity: number): Observable<Cart> {
    return this.http.patch<Cart>(`/api/v1/cart/items/${itemId}`, { quantity })
      .pipe(tap(c => this.cartSignal.set(c)));
  }

  removeItem(itemId: string): Observable<Cart> {
    return this.http.delete<Cart>(`/api/v1/cart/items/${itemId}`)
      .pipe(tap(c => this.cartSignal.set(c)));
  }

  clear(): void {
    this.cartSignal.set(null);
  }
}
