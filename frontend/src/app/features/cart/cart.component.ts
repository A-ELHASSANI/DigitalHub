import { Component, OnInit, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';

import { CartStoreService } from '../../core/services/cart-store.service';
import { Cart } from '../../core/models';

@Component({
  selector: 'app-cart',
  standalone: true,
  imports: [RouterLink],
  template: `
    <div class="wide-card">
      <div class="section-title" style="margin-top:0;">
        <h1 style="font-size:24px;">Your cart</h1>
        <span class="muted">{{ cart()?.itemCount ?? 0 }} item(s)</span>
      </div>

      @if (loading()) {
        <div class="loading">Loading cart…</div>
      } @else if (!cart() || cart()!.items.length === 0) {
        <div class="empty-state">
          <p><strong>Your cart is empty.</strong></p>
          <p class="muted">Browse the catalog and add your first digital product.</p>
          <a class="btn btn-primary mt" routerLink="/products">Browse products</a>
        </div>
      } @else {
        <div class="card">
          <table class="table">
            <thead>
              <tr>
                <th>Product</th><th>Seller</th><th>Unit</th><th>Qty</th>
                <th style="text-align:right;">Total</th><th></th>
              </tr>
            </thead>
            <tbody>
              @for (item of cart()!.items; track item.itemId) {
                <tr>
                  <td>
                    <a [routerLink]="['/products', item.productId]"><strong>{{ item.title }}</strong></a>
                    <div class="muted" style="font-size:12px;">
                      {{ item.deliveryType === 'LICENSE_KEY' ? 'License key' : 'File' }}
                    </div>
                  </td>
                  <td>{{ item.storeName }}</td>
                  <td>{{ item.unitPrice }} {{ cart()!.currency }}</td>
                  <td>
                    <select class="select" style="width:74px;"
                            [value]="item.quantity"
                            (change)="updateQty(item.itemId, $any($event.target).value)">
                      @for (n of quantities; track n) {
                        <option [value]="n">{{ n }}</option>
                      }
                    </select>
                  </td>
                  <td style="text-align:right;"><strong>{{ item.lineTotal }}</strong></td>
                  <td style="text-align:right;">
                    <button class="btn btn-danger btn-sm" (click)="remove(item.itemId)">✕</button>
                  </td>
                </tr>
              }
            </tbody>
          </table>
        </div>

        <div class="card mt">
          <h3>Order summary</h3>
          <div class="spec-row"><span>Items ({{ cart()!.items.length }})</span>
            <span>{{ cart()!.subtotalAmount }} {{ cart()!.currency }}</span></div>
          @for (g of cart()!.storeGroups; track g.storeSlug) {
            <div class="spec-row">
              <span>{{ g.storeName }}</span><span>{{ g.subtotal }} {{ cart()!.currency }}</span>
            </div>
          }
          <div class="spec-row" style="border-bottom:none;">
            <strong>Total</strong>
            <strong>{{ cart()!.subtotalAmount }} {{ cart()!.currency }}</strong>
          </div>

          <button class="btn btn-primary btn-block mt" disabled
                  title="Checkout arrives in Increment 2 (payment provider integration)">
            Checkout — coming with payment integration (Increment 2)
          </button>
          <p class="hint">
            One payment covers every seller in the cart; each seller's earnings and the
            platform commission are computed independently.
          </p>
        </div>
      }
    </div>
  `,
})
export class CartComponent implements OnInit {

  private cartStore = inject(CartStoreService);

  readonly cart = signal<Cart | null>(null);
  readonly loading = signal(true);
  readonly quantities = [1, 2, 3, 4, 5, 6, 7, 8, 9, 10];

  ngOnInit(): void {
    this.cartStore.view().subscribe({
      next: c => { this.cart.set(c); this.loading.set(false); },
      error: () => this.loading.set(false),
    });
  }

  updateQty(itemId: string, qty: number): void {
    this.cartStore.updateItem(itemId, Number(qty)).subscribe({
      next: c => this.cart.set(c),
      error: () => {},
    });
  }

  remove(itemId: string): void {
    this.cartStore.removeItem(itemId).subscribe({
      next: c => this.cart.set(c),
      error: () => {},
    });
  }
}
