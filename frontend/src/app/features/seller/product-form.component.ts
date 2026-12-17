import { Component, inject, signal } from '@angular/core';
import { FormControl, NonNullableFormBuilder, ReactiveFormsModule, Validators, FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';

import { SellerService } from '../../core/services/seller.service';
import { CatalogService } from '../../core/services/catalog.service';
import { ToastService } from '../../core/services/toast.service';
import { Category, ProductSummary } from '../../core/models';

/**
 * Product creation: type FILE (upload deliverable) or LICENSE_KEY
 * (bulk-import encrypted keys), then submit for moderation.
 */
@Component({
  selector: 'app-product-form',
  standalone: true,
  imports: [ReactiveFormsModule, FormsModule, RouterLink],
  template: `
    <div class="wide-card" style="max-width:720px;">
      <a routerLink="/seller" class="muted" style="font-size:13px;">← Back to dashboard</a>
      <h2 class="mt" style="margin-top:18px;">Create a product</h2>

      <div class="card mt">
        <form [formGroup]="form" (ngSubmit)="save()">
          <label class="field">
            <span class="label">Title</span>
            <input class="input" formControlName="title" maxlength="160" />
          </label>

          <label class="field">
            <span class="label">Category</span>
            <select class="select" formControlName="categoryId">
              <option value="" disabled>Choose a category…</option>
              @for (c of categories(); track c.id) {
                <option [value]="c.id">{{ c.name }} (commission {{ c.commissionRatePct }}%)</option>
              }
            </select>
          </label>

          <div style="display:flex; gap:14px;">
            <label class="field" style="flex:1;">
              <span class="label">Price ({{ form.getRawValue().currency || 'MAD' }})</span>
              <input class="input" type="number" formControlName="priceAmount" min="0" step="0.01" />
            </label>
            <label class="field" style="width:130px;">
              <span class="label">Currency</span>
              <select class="select" formControlName="currency">
                <option value="MAD">MAD</option>
                <option value="USD">USD</option>
                <option value="EUR">EUR</option>
              </select>
            </label>
          </div>

          <label class="field">
            <span class="label">Delivery type</span>
            <select class="select" formControlName="deliveryType">
              <option value="FILE">File download (PDF, ZIP, MP4…)</option>
              <option value="LICENSE_KEY">License key (one key per sale)</option>
            </select>
          </label>

          <label class="field">
            <span class="label">Short summary</span>
            <input class="input" formControlName="summary" maxlength="300" />
          </label>

          <label class="field">
            <span class="label">Description</span>
            <textarea class="textarea" formControlName="description" rows="7"
                      placeholder="What exactly does the buyer get? Distribution rights, supported versions, delivery details…"></textarea>
          </label>

          <button class="btn btn-primary" type="submit" [disabled]="busy()">
            {{ busy() ? 'Saving…' : 'Save draft' }}
          </button>
        </form>
      </div>

      @if (product(); as p) {
        <div class="card mt">
          <h3>Inventory — {{ p.title }}</h3>

          @if (p.deliveryType === 'LICENSE_KEY') {
            <p class="muted">Paste license keys (one per line). They are encrypted before storage.</p>
            <textarea class="textarea" rows="5" [(ngModel)]="keysText"
                      placeholder="AAAA-BBBB-CCCC&#10;DDDD-EEEE-FFFF"></textarea>
            <div class="stack-actions mt">
              <button class="btn btn-ghost" (click)="importKeys()" [disabled]="keysBusy()">
                {{ keysBusy() ? 'Importing…' : 'Import keys' }}
              </button>
              @if (inventory()) {
                <span class="badge badge-success">{{ inventory()!.available }} available</span>
                <span class="badge badge-neutral">{{ inventory()!.sold }} sold</span>
              }
            </div>
          } @else {
            <p class="muted">Upload the deliverable file the buyer will receive.</p>
            <input class="input" type="file"
                   (change)="onFile($any($event.target).files?.[0])" />
            @if (uploadBusy()) { <p class="muted">Uploading…</p> }
          }
          <p class="hint">
            A product can only be submitted for review once it has stock
            (a key) or a deliverable file.
          </p>
        </div>
      }
    </div>
  `,
})
export class ProductFormComponent {

  private fb = inject(NonNullableFormBuilder);
  private seller = inject(SellerService);
  private catalog = inject(CatalogService);
  private toast = inject(ToastService);

  readonly categories = signal<Category[]>([]);
  readonly product = signal<ProductSummary | null>(null);
  readonly busy = signal(false);
  readonly keysBusy = signal(false);
  readonly uploadBusy = signal(false);
  readonly inventory = signal<{ available: number; sold: number } | null>(null);
  keysText = '';

  readonly form = this.fb.group({
    title: this.fb.control('', [Validators.required, Validators.minLength(3)]),
    categoryId: this.fb.control<string | null>(null, Validators.required),
    priceAmount: this.fb.control(0, [Validators.required, Validators.min(0)]),
    currency: this.fb.control('MAD'),
    deliveryType: this.fb.control<'FILE' | 'LICENSE_KEY'>('FILE', Validators.required),
    summary: this.fb.control(''),
    description: this.fb.control('', [Validators.required, Validators.minLength(10)]),
  });

  constructor() {
    this.catalog.categories().subscribe(list => this.categories.set(list));
  }

  save(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      this.toast.show('Please fill in all required fields.', 'error');
      return;
    }
    const value = this.form.getRawValue();
    this.busy.set(true);
    this.seller.createProduct({
      title: value.title,
      categoryId: value.categoryId!,
      priceAmount: value.priceAmount,
      currency: value.currency,
      deliveryType: value.deliveryType,
      summary: value.summary || undefined,
      description: value.description,
    }).subscribe({
      next: p => {
        this.busy.set(false);
        this.product.set(p);
        this.toast.success('Draft saved — now add your inventory, then submit.');
        this.refreshInventory();
      },
      error: () => this.busy.set(false),
    });
  }

  importKeys(): void {
    const p = this.product();
    if (!p || !this.keysText.trim()) {
      this.toast.show('Paste at least one key.', 'error');
      return;
    }
    this.keysBusy.set(true);
    const keys = this.keysText.split(/\r?\n/).map(k => k.trim()).filter(Boolean);
    this.seller.importLicenseKeys(p.id, keys).subscribe({
      next: result => {
        this.keysBusy.set(false);
        this.toast.success(`Imported ${result.imported} key(s)${result.duplicates ? `, ${result.duplicates} duplicate(s) skipped` : ''}.`);
        this.refreshInventory();
      },
      error: () => this.keysBusy.set(false),
    });
  }

  onFile(file: File | undefined): void {
    const p = this.product();
    if (!p || !file) return;
    this.uploadBusy.set(true);
    this.seller.uploadAsset(p.id, file).subscribe({
      next: () => {
        this.uploadBusy.set(false);
        this.toast.success('Deliverable uploaded (antivirus scan pending).');
      },
      error: () => this.uploadBusy.set(false),
    });
  }

  private refreshInventory(): void {
    const p = this.product();
    if (!p || p.deliveryType !== 'LICENSE_KEY') return;
    this.seller.inventory(p.id).subscribe(inv => this.inventory.set(inv));
  }
}
