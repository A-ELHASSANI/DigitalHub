import { Component, OnInit, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';

import { SellerService } from '../../core/services/seller.service';
import { AuthStore } from '../../core/services/auth-store.service';
import { ToastService } from '../../core/services/toast.service';
import { Page, ProductSummary, SellerProfile, Store } from '../../core/models';

/**
 * Seller area entry point. Handles the whole onboarding funnel:
 * apply -> (admin verification) -> create store -> dashboard.
 */
@Component({
  selector: 'app-seller-dashboard',
  standalone: true,
  imports: [RouterLink, FormsModule],
  template: `
    @if (loading()) {
      <div class="loading">Loading your seller space…</div>
    } @else if (!profile()) {
      <div class="card form-card">
        <h2>Become a seller</h2>
        <p class="muted">
          Applications are reviewed by the platform team. Only authorized
          distribution is accepted — stolen accounts, cracked keys or
          unauthorized subscriptions are permanently banned.
        </p>
        <form (submit)="apply($event)">
          <label class="field">
            <span class="label">Display name</span>
            <input class="input" [(ngModel)]="applyForm.displayName" name="displayName" required minlength="3" />
          </label>
          <div style="display:flex; gap:12px;">
            <label class="field" style="flex:1;">
              <span class="label">ID type</span>
              <select class="select" [(ngModel)]="applyForm.idType" name="idType" required>
                <option value="CIN">CIN</option>
                <option value="PASSPORT">Passport</option>
                <option value="ICE">ICE (business)</option>
                <option value="TAX_ID">Tax ID</option>
                <option value="OTHER">Other</option>
              </select>
            </label>
            <label class="field" style="flex:1;">
              <span class="label">ID number</span>
              <input class="input" [(ngModel)]="applyForm.idNumber" name="idNumber" required minlength="4" />
            </label>
          </div>
          <label class="field">
            <span class="label">Legal name (optional)</span>
            <input class="input" [(ngModel)]="applyForm.legalName" name="legalName" />
          </label>
          <label class="field">
            <span class="label">Phone (optional)</span>
            <input class="input" [(ngModel)]="applyForm.phone" name="phone" />
          </label>
          <button class="btn btn-primary btn-block" type="submit" [disabled]="busy()">
            {{ busy() ? 'Sending…' : 'Submit application' }}
          </button>
        </form>
      </div>
    } @else if (profile()?.status === 'PENDING_REVIEW') {
      <div class="card form-card" style="text-align:center;">
        <h2>Verification in progress</h2>
        <p class="muted">
          Your seller application is being reviewed by the platform team.
          You will be able to create your store once verified.
        </p>
        <span class="badge badge-warning">PENDING REVIEW</span>
      </div>
    } @else if (profile()?.status === 'REJECTED') {
      <div class="card form-card" style="text-align:center;">
        <h2>Application rejected</h2>
        <p class="alert alert-error">{{ profile()?.rejectionReason }}</p>
        <p class="muted">You may re-apply with corrected information.</p>
        <button class="btn btn-primary" (click)="reapply()">Apply again</button>
      </div>
    } @else if (stores().length === 0) {
      <div class="card form-card">
        <h2>Create your store</h2>
        <p class="muted">Your public storefront on DigitalHub.</p>
        <form (submit)="createStore($event)">
          <label class="field">
            <span class="label">Store name</span>
            <input class="input" [(ngModel)]="storeName" required minlength="3" />
          </label>
          <label class="field">
            <span class="label">Store URL (slug)</span>
            <input class="input" [(ngModel)]="storeSlug" required pattern="^[a-z0-9]+(?:-[a-z0-9]+)*$" />
            <span class="hint">digitalhub.ma/stores/{{ storeSlug || 'your-store' }}</span>
          </label>
          <label class="field">
            <span class="label">Tagline</span>
            <input class="input" [(ngModel)]="storeTagline" maxlength="160" />
          </label>
          <button class="btn btn-primary btn-block" type="submit" [disabled]="busy()">
            {{ busy() ? 'Creating…' : 'Create store' }}
          </button>
        </form>
      </div>
    } @else {
      <div class="section-title" style="margin-top:0;">
        <h1 style="font-size:24px;">{{ stores()[0].name }} — dashboard</h1>
        <a class="btn btn-primary btn-sm" routerLink="/seller/new">+ New product</a>
      </div>
      <p class="muted">
        Plan <span class="badge badge-violet">{{ profile()?.subscriptionPlan }}</span>
        · Store status
        <span class="badge badge-success">{{ stores()[0].status }}</span>
      </p>

      @if (loadingProducts()) {
        <div class="loading">Loading products…</div>
      } @else if (products().length === 0) {
        <div class="empty-state">
          <p><strong>No products yet.</strong></p>
          <p class="muted">Create your first product — file or license-key delivery.</p>
          <a class="btn btn-primary mt" routerLink="/seller/new">Create a product</a>
        </div>
      } @else {
        <div class="card" style="padding:6px 12px;">
          <table class="table">
            <thead>
              <tr><th>Product</th><th>Category</th><th>Price</th><th>Status</th><th></th></tr>
            </thead>
            <tbody>
              @for (p of products(); track p.id) {
                <tr>
                  <td><strong>{{ p.title }}</strong></td>
                  <td>{{ p.categoryName }}</td>
                  <td>{{ p.priceAmount }} {{ p.currency }}</td>
                  <td><span [class]="statusBadge(p.status)">{{ statusLabel(p.status) }}</span></td>
                  <td style="text-align:right;">
                    @if (p.status === 'DRAFT' || p.status === 'REJECTED') {
                      <button class="btn btn-ghost btn-sm" (click)="submit(p)">Submit for review</button>
                    }
                  </td>
                </tr>
              }
            </tbody>
          </table>
        </div>
      }
    }
  `,
})
export class SellerDashboardComponent implements OnInit {

  private seller = inject(SellerService);
  private auth = inject(AuthStore);
  private toast = inject(ToastService);
  private router = inject(Router);

  readonly profile = signal<SellerProfile | null>(null);
  readonly stores = signal<Store[]>([]);
  readonly products = signal<ProductSummary[]>([]);
  readonly loading = signal(true);
  readonly loadingProducts = signal(false);
  readonly busy = signal(false);

  storeName = '';
  storeSlug = '';
  storeTagline = '';

  applyForm = {
    displayName: '',
    idType: 'CIN',
    idNumber: '',
    legalName: '',
    phone: '',
  };

  ngOnInit(): void {
    this.seller.myProfile().subscribe({
      next: profile => {
        this.profile.set(profile);
        if (profile?.status === 'VERIFIED') {
          this.loadStores();
        } else {
          this.loading.set(false);
        }
      },
      error: () => this.loading.set(false),
    });
  }

  loadStores(): void {
    this.seller.myStores().subscribe(stores => {
      this.stores.set(stores);
      if (stores.length > 0) {
        this.loadProducts();
      } else {
        this.loading.set(false);
      }
    });
  }

  loadProducts(): void {
    this.loadingProducts.set(true);
    this.seller.myProducts().subscribe({
      next: (page: Page<ProductSummary>) => {
        this.products.set(page.content);
        this.loadingProducts.set(false);
        this.loading.set(false);
      },
      error: () => this.loadingProducts.set(false),
    });
  }

  apply(event: Event): void {
    event.preventDefault();
    this.busy.set(true);
    this.seller.apply({
      displayName: this.applyForm.displayName,
      idType: this.applyForm.idType,
      idNumber: this.applyForm.idNumber,
      legalName: this.applyForm.legalName || undefined,
      phone: this.applyForm.phone || undefined,
    }).subscribe({
      next: () => {
        this.toast.success('Application sent — the team will review it shortly.');
        this.ngOnInit();
      },
      error: () => this.busy.set(false),
    });
  }

  createStore(event: Event): void {
    event.preventDefault();
    this.busy.set(true);
    this.seller.createStore({
      name: this.storeName,
      slug: this.storeSlug,
      tagline: this.storeTagline || undefined,
    }).subscribe({
      next: () => {
        this.toast.success('Store created!');
        this.loadStores();
      },
      error: () => this.busy.set(false),
    });
  }

  submit(product: ProductSummary): void {
    this.seller.submitProduct(product.id).subscribe({
      next: () => {
        this.toast.success(`"${product.title}" submitted for review.`);
        this.loadProducts();
      },
      error: () => {},
    });
  }

  reapply(): void {
    this.router.navigate(['/'], {});
  }

  statusLabel(status: string): string {
    return status.replace('_', ' ').toLowerCase();
  }

  statusBadge(status: string): string {
    switch (status) {
      case 'ACTIVE': return 'badge badge-success';
      case 'PENDING_REVIEW': return 'badge badge-warning';
      case 'REJECTED': return 'badge badge-danger';
      default: return 'badge badge-neutral';
    }
  }
}
