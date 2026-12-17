import { Component, OnInit, inject, signal } from '@angular/core';
import { DatePipe } from '@angular/common';
import { RouterLink } from '@angular/router';

import { AdminService } from '../../core/services/admin.service';
import { Page, SellerProfile } from '../../core/models';

@Component({
  selector: 'app-sellers-queue',
  standalone: true,
  imports: [RouterLink, DatePipe],
  template: `
    <div class="section-title" style="margin-top:0;">
      <h1 style="font-size:24px;">Seller verification queue</h1>
      <a class="btn btn-ghost btn-sm" routerLink="/admin/moderation">Product moderation →</a>
    </div>
    <p class="muted">
      Verify identity and distribution rights before granting the SELLER role.
    </p>

    @if (loading()) {
      <div class="loading">Loading queue…</div>
    } @else if (sellers().length === 0) {
      <div class="empty-state">Queue is empty — no pending applications.</div>
    } @else {
      <div class="card" style="padding:6px 12px;">
        <table class="table">
          <thead>
            <tr><th>Seller</th><th>Plan</th><th>Applied</th><th>Status</th><th style="text-align:right;">Decision</th></tr>
          </thead>
          <tbody>
            @for (s of sellers(); track s.id) {
              <tr>
                <td><strong>{{ s.displayName }}</strong></td>
                <td>{{ s.subscriptionPlan }}</td>
                <td>{{ s.createdAt | date: 'short' }}</td>
                <td><span class="badge badge-warning">{{ s.status }}</span></td>
                <td style="text-align:right;">
                  <div class="stack-actions" style="justify-content:flex-end;">
                    <button class="btn btn-primary btn-sm" (click)="approve(s)">Approve</button>
                    <button class="btn btn-danger btn-sm" (click)="reject(s)">Reject</button>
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
export class SellersQueueComponent implements OnInit {

  private admin = inject(AdminService);

  readonly sellers = signal<SellerProfile[]>([]);
  readonly loading = signal(true);
  readonly page = signal(0);
  readonly last = signal(false);

  ngOnInit(): void {
    this.load(0);
  }

  load(page: number): void {
    this.loading.set(true);
    this.admin.sellers('PENDING_REVIEW', page).subscribe({
      next: (res: Page<SellerProfile>) => {
        this.sellers.set(res.content);
        this.page.set(res.number);
        this.last.set(res.last);
        this.loading.set(false);
      },
      error: () => this.loading.set(false),
    });
  }

  approve(seller: SellerProfile): void {
    this.admin.approveSeller(seller.id).subscribe({
      next: () => this.load(this.page()),
      error: () => {},
    });
  }

  reject(seller: SellerProfile): void {
    const reason = window.prompt('Rejection reason (communicated to the seller):', '');
    if (!reason) return;
    this.admin.rejectSeller(seller.id, reason).subscribe({
      next: () => this.load(this.page()),
      error: () => {},
    });
  }
}
