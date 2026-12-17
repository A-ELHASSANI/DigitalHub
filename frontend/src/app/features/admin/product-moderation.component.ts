import { Component, OnInit, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';

import { AdminService } from '../../core/services/admin.service';
import { Page, ProductSummary } from '../../core/models';

@Component({
  selector: 'app-product-moderation',
  standalone: true,
  imports: [RouterLink],
  template: `
    <div class="section-title" style="margin-top:0;">
      <h1 style="font-size:24px;">Product moderation</h1>
      <a class="btn btn-ghost btn-sm" routerLink="/admin">Seller queue →</a>
    </div>
    <p class="muted">
      Check distribution rights before approval. Rejecting always requires a reason.
    </p>

    @if (loading()) {
      <div class="loading">Loading submissions…</div>
    } @else if (products().length === 0) {
      <div class="empty-state">Nothing to review.</div>
    } @else {
      <div class="card" style="padding:6px 12px;">
        <table class="table">
          <thead>
            <tr><th>Product</th><th>Store</th><th>Price</th><th>Type</th><th style="text-align:right;">Decision</th></tr>
          </thead>
          <tbody>
            @for (p of products(); track p.id) {
              <tr>
                <td><strong>{{ p.title }}</strong></td>
                <td>{{ p.storeName }}</td>
                <td>{{ p.priceAmount }} {{ p.currency }}</td>
                <td>{{ p.deliveryType === 'LICENSE_KEY' ? 'Key' : 'File' }}</td>
                <td style="text-align:right;">
                  <div class="stack-actions" style="justify-content:flex-end;">
                    <a class="btn btn-ghost btn-sm" [routerLink]="['/products', p.id]">Preview</a>
                    <button class="btn btn-primary btn-sm" (click)="approve(p)">Approve</button>
                    <button class="btn btn-danger btn-sm" (click)="reject(p)">Reject</button>
                  </div>
                </td>
              </tr>
            }
          </tbody>
        </table>
      </div>
      <div class="pagination">
        <button class="btn btn-ghost btn-sm" (click)="load(page() - 1)" [disabled]="page() === 0">← Previous</button>
        <span>Page {{ page() + 1 }}</span>
        <button class="btn btn-ghost btn-sm" (click)="load(page() + 1)" [disabled]="last()">Next →</button>
      </div>
    }
  `,
})
export class ProductModerationComponent implements OnInit {

  private admin = inject(AdminService);

  readonly products = signal<ProductSummary[]>([]);
  readonly loading = signal(true);
  readonly page = signal(0);
  readonly last = signal(false);

  ngOnInit(): void {
    this.load(0);
  }

  load(page: number): void {
    this.loading.set(true);
    this.admin.productQueue('PENDING_REVIEW', page).subscribe({
      next: (res: Page<ProductSummary>) => {
        this.products.set(res.content);
        this.page.set(res.number);
        this.last.set(res.last);
        this.loading.set(false);
      },
      error: () => this.loading.set(false),
    });
  }

  approve(product: ProductSummary): void {
    this.admin.approveProduct(product.id).subscribe({
      next: () => this.load(this.page()),
      error: () => {},
    });
  }

  reject(product: ProductSummary): void {
    const reason = window.prompt('Rejection reason:', '');
    if (!reason) return;
    this.admin.rejectProduct(product.id, reason).subscribe({
      next: () => this.load(this.page()),
      error: () => {},
    });
  }
}
