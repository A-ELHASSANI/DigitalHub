import { Component, inject, signal, OnInit } from '@angular/core';
import { RouterLink } from '@angular/router';

import { CatalogService } from '../../core/services/catalog.service';
import { CATEGORY_ICONS, Category, Page, ProductSummary } from '../../core/models';

@Component({
  selector: 'app-home',
  standalone: true,
  imports: [RouterLink],
  template: `
    <section class="hero">
      <h1>Morocco's marketplace for digital products</h1>
      <p>
        Software licenses, game keys, e-books, online courses and AI tools —
        from verified sellers, delivered instantly after payment.
      </p>
      <div class="stack-actions" style="justify-content: center;">
        <a class="btn btn-primary" routerLink="/products">Browse the catalog</a>
        <a class="btn btn-ghost" routerLink="/register">Become a seller</a>
      </div>
    </section>

    <div class="section-title">
      <h2>Categories</h2>
    </div>
    @if (loading()) {
      <div class="loading">Loading categories…</div>
    } @else {
      <div class="category-grid">
        @for (c of categories(); track c.id) {
          <a class="category-tile" [routerLink]="['/products']" [queryParams]="{ category: c.slug }">
            <div class="icon">{{ icon(c.slug) }}</div>
            <div class="name">{{ c.name }}</div>
          </a>
        }
      </div>
    }

    <div class="section-title">
      <h2>Latest products</h2>
      <a routerLink="/products">View all →</a>
    </div>
    @if (productsLoading()) {
      <div class="loading">Loading products…</div>
    } @else if (latest().length === 0) {
      <div class="empty-state">
        No products published yet. The first verified sellers are being onboarded.
      </div>
    } @else {
      <div class="grid-products">
        @for (p of latest(); track p.id) {
          <a class="product-card" [routerLink]="['/products', p.id]">
            <div class="product-thumb">{{ icon(p.categorySlug) }}</div>
            <div class="product-title">{{ p.title }}</div>
            <div class="product-meta">
              <span class="product-price">{{ p.priceAmount }} {{ p.currency }}</span>
              <span class="badge badge-neutral">{{ p.deliveryType === 'LICENSE_KEY' ? 'Key' : 'File' }}</span>
            </div>
            <div class="product-seller">by {{ p.storeName }}</div>
          </a>
        }
      </div>
    }
  `,
})
export class HomeComponent implements OnInit {

  private catalog = inject(CatalogService);

  readonly categories = signal<Category[]>([]);
  readonly latest = signal<ProductSummary[]>([]);
  readonly loading = signal(true);
  readonly productsLoading = signal(true);

  ngOnInit(): void {
    this.catalog.categories().subscribe({
      next: list => { this.categories.set(list); this.loading.set(false); },
      error: () => this.loading.set(false),
    });
    this.catalog.products({ sort: 'NEWEST', size: 8 }).subscribe({
      next: (page: Page<ProductSummary>) => {
        this.latest.set(page.content);
        this.productsLoading.set(false);
      },
      error: () => this.productsLoading.set(false),
    });
  }

  icon(slug: string): string {
    return CATEGORY_ICONS[slug] ?? '📦';
  }
}
