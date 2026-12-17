import { Component, OnInit, inject, signal } from '@angular/core';
import { DatePipe } from '@angular/common';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';

import { CatalogService } from '../../core/services/catalog.service';
import { CartStoreService } from '../../core/services/cart-store.service';
import { AuthStore } from '../../core/services/auth-store.service';
import { ToastService } from '../../core/services/toast.service';
import { CATEGORY_ICONS, ProductDetail } from '../../core/models';

@Component({
  selector: 'app-product-detail',
  standalone: true,
  imports: [RouterLink, DatePipe],
  template: `
    @if (loading()) {
      <div class="loading">Loading product…</div>
    } @else if (product(); as p) {
      <a routerLink="/products" class="muted" style="font-size:13px;">← Back to catalog</a>

      <div class="detail-grid mt">
        <div class="card">
          <div class="product-thumb" style="height:220px;">{{ icon(p.categorySlug) }}</div>
          <h1 class="mt" style="font-size:26px;">{{ p.title }}</h1>
          @if (p.summary) { <p class="muted">{{ p.summary }}</p> }
          <div class="stack-actions mt">
            <span class="badge badge-accent">{{ p.categoryName }}</span>
            <span class="badge badge-neutral">{{ p.deliveryType === 'LICENSE_KEY' ? 'License key' : 'Instant file' }}</span>
            @if (p.deliveryType === 'LICENSE_KEY') {
              <span class="badge" [class]="p.availableLicenseCount > 0 ? 'badge-success' : 'badge-danger'">
                {{ p.availableLicenseCount > 0 ? p.availableLicenseCount + ' in stock' : 'Out of stock' }}
              </span>
            }
          </div>
          <h3 class="mt">Description</h3>
          <p class="break-word" style="white-space: pre-wrap;">{{ p.description }}</p>
        </div>

        <div>
          <div class="card detail-side">
            <div class="price">{{ p.priceAmount }} {{ p.currency }}</div>
            <div class="spec-row"><span>Seller</span><span>{{ p.storeName }}</span></div>
            <div class="spec-row"><span>Delivery</span>
              <span>{{ p.deliveryType === 'LICENSE_KEY' ? 'License key on payment' : 'Signed download link' }}</span></div>
            <div class="spec-row"><span>Published</span><span>{{ p.createdAt | date: 'mediumDate' }}</span></div>

            <button class="btn btn-primary btn-block mt" (click)="addToCart()"
                    [disabled]="busy() || p.deliveryType === 'LICENSE_KEY' && p.availableLicenseCount === 0">
              {{ busy() ? 'Adding…' : 'Add to cart' }}
            </button>
            <p class="hint mt">
              Keys and files are delivered automatically once payment is confirmed.
            </p>
          </div>

          <div class="card mt">
            <h3>Seller</h3>
            <p><strong>{{ p.storeName }}</strong></p>
            @if (p.storeTagline) { <p class="muted">{{ p.storeTagline }}</p> }
            <a [routerLink]="['/products']" [queryParams]="{ q: p.storeName }">More from this store →</a>
          </div>
        </div>
      </div>

      <div class="card mt">
        <h3>Reviews</h3>
        <p class="muted">
          Reviews unlock with the first verified purchases (purchase-verified reviews
          arrive with the delivery module in Increment 2).
        </p>
      </div>
    } @else {
      <div class="empty-state">Product not found — it may have been delisted.</div>
    }
  `,
})
export class ProductDetailComponent implements OnInit {

  private route = inject(ActivatedRoute);
  private router = inject(Router);
  private catalog = inject(CatalogService);
  private cart = inject(CartStoreService);
  private auth = inject(AuthStore);
  private toast = inject(ToastService);

  readonly product = signal<ProductDetail | null>(null);
  readonly loading = signal(true);
  readonly busy = signal(false);

  ngOnInit(): void {
    const id = this.route.snapshot.paramMap.get('id');
    if (!id) { this.loading.set(false); return; }
    this.catalog.product(id).subscribe({
      next: p => { this.product.set(p); this.loading.set(false); },
      error: () => this.loading.set(false),
    });
  }

  icon(slug: string): string {
    return CATEGORY_ICONS[slug] ?? '📦';
  }

  addToCart(): void {
    if (!this.auth.isAuthenticated()) {
      this.router.navigate(['/login']);
      return;
    }
    const p = this.product();
    if (!p) return;
    this.busy.set(true);
    this.cart.addItem(p.id).subscribe({
      next: () => {
        this.busy.set(false);
        this.toast.success('Added to cart.');
      },
      error: () => this.busy.set(false),
    });
  }
}
