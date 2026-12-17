import { Component, OnInit, inject, signal } from '@angular/core';
import { ActivatedRoute, RouterLink } from '@angular/router';

import { CatalogService } from '../../core/services/catalog.service';
import { CATEGORY_ICONS, Category, DeliveryType, Page, ProductSummary } from '../../core/models';

@Component({
  selector: 'app-product-list',
  standalone: true,
  imports: [RouterLink],
  template: `
    <div class="toolbar">
      <input class="input" type="search" placeholder="Search products…"
             [value]="query()" (input)="onQuery($any($event.target).value)" />
      <select class="select" [value]="category()" (change)="onCategory($any($event.target).value)">
        <option value="">All categories</option>
        @for (c of categories(); track c.id) {
          <option [value]="c.slug">{{ c.name }}</option>
        }
      </select>
      <select class="select" [value]="sort()" (change)="onSort($any($event.target).value)">
        <option value="NEWEST">Newest</option>
        <option value="PRICE_ASC">Price ↑</option>
        <option value="PRICE_DESC">Price ↓</option>
      </select>
    </div>

    @if (loading()) {
      <div class="loading">Loading products…</div>
    } @else if (page()?.content?.length === 0) {
      <div class="empty-state">
        <p><strong>No products found.</strong></p>
        <p class="muted">Try a different search or category.</p>
      </div>
    } @else {
      <div class="grid-products">
        @for (p of page()!.content; track p.id) {
          <a class="product-card" [routerLink]="['/products', p.id]">
            <div class="product-thumb">{{ icon(p.categorySlug) }}</div>
            <div class="product-title">{{ p.title }}</div>
            @if (p.summary) {
              <div class="muted" style="font-size:12.5px;">{{ p.summary }}</div>
            }
            <div class="product-meta">
              <span class="product-price">{{ p.priceAmount }} {{ p.currency }}</span>
              <span class="badge badge-neutral">{{ p.deliveryType === 'LICENSE_KEY' ? 'Key' : 'File' }}</span>
            </div>
            <div class="product-seller">by {{ p.storeName }}</div>
          </a>
        }
      </div>

      <div class="pagination">
        <button class="btn btn-ghost btn-sm" (click)="goTo(page()!.number - 1)"
                [disabled]="page()!.first">← Previous</button>
        <span>Page {{ page()!.number + 1 }} of {{ page()!.totalPages }}</span>
        <button class="btn btn-ghost btn-sm" (click)="goTo(page()!.number + 1)"
                [disabled]="page()!.last">Next →</button>
      </div>
    }
  `,
})
export class ProductListComponent implements OnInit {

  private route = inject(ActivatedRoute);
  private catalog = inject(CatalogService);

  readonly categories = signal<Category[]>([]);
  readonly page = signal<Page<ProductSummary> | null>(null);
  readonly loading = signal(true);

  readonly query = signal('');
  readonly category = signal('');
  readonly sort = signal('NEWEST');

  ngOnInit(): void {
    this.route.queryParamMap.subscribe(params => {
      this.query.set(params.get('q') ?? '');
      this.category.set(params.get('category') ?? '');
      this.fetch(0);
    });
    this.catalog.categories().subscribe(list => this.categories.set(list));
  }

  onQuery(value: string): void {
    this.query.set(value);
    this.fetchDebounced();
  }

  onCategory(value: string): void {
    this.category.set(value);
    this.fetch(0);
  }

  onSort(value: string): void {
    this.sort.set(value);
    this.fetch(0);
  }

  goTo(pageIndex: number): void {
    this.fetch(pageIndex);
  }

  icon(slug: string): string {
    return CATEGORY_ICONS[slug] ?? '📦';
  }

  private debounce: ReturnType<typeof setTimeout> | null = null;

  private fetchDebounced(): void {
    if (this.debounce) clearTimeout(this.debounce);
    this.debounce = setTimeout(() => this.fetch(0), 320);
  }

  private fetch(page: number): void {
    this.loading.set(true);
    this.catalog.products({
      q: this.query() || undefined,
      category: this.category() || undefined,
      sort: this.sort(),
      page,
      size: 12,
    }).subscribe({
      next: p => { this.page.set(p); this.loading.set(false); },
      error: () => this.loading.set(false),
    });
  }
}
