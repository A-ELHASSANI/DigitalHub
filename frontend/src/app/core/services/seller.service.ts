import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable, map } from 'rxjs';

import { AssetDto, Inventory, Page, ProductSummary, SellerProfile, Store } from '../models';

/** Seller self-service API. */
@Injectable({ providedIn: 'root' })
export class SellerService {

  private http = inject(HttpClient);

  /** 204 No Content means "no seller profile yet". */
  myProfile(): Observable<SellerProfile | null> {
    return this.http.get<SellerProfile>('/api/v1/seller/me', { observe: 'response' }).pipe(
      map(res => (res.status === 204 ? null : res.body ?? null)),
    );
  }

  apply(payload: {
    displayName: string; legalName?: string; idType: string; idNumber: string;
    country?: string; taxId?: string; phone?: string;
  }): Observable<SellerProfile> {
    return this.http.post<SellerProfile>('/api/v1/seller/apply', payload);
  }

  myStores(): Observable<Store[]> {
    return this.http.get<Store[]>('/api/v1/seller/stores');
  }

  createStore(payload: { name: string; slug: string; tagline?: string; description?: string }): Observable<Store> {
    return this.http.post<Store>('/api/v1/seller/stores', payload);
  }

  myProducts(page = 0, size = 20): Observable<Page<ProductSummary>> {
    return this.http.get<Page<ProductSummary>>(`/api/v1/seller/products?page=${page}&size=${size}`);
  }

  createProduct(payload: {
    title: string; categoryId: string; priceAmount: number; currency?: string;
    deliveryType: 'FILE' | 'LICENSE_KEY'; summary?: string; description: string;
  }): Observable<ProductSummary> {
    return this.http.post<ProductSummary>('/api/v1/seller/products', payload);
  }

  updateProduct(id: string, payload: Partial<{
    title: string; categoryId: string; priceAmount: number; summary: string; description: string;
  }>): Observable<ProductSummary> {
    return this.http.patch<ProductSummary>(`/api/v1/seller/products/${id}`, payload);
  }

  submitProduct(id: string): Observable<ProductSummary> {
    return this.http.post<ProductSummary>(`/api/v1/seller/products/${id}/submit`, {});
  }

  importLicenseKeys(productId: string, keys: string[]): Observable<{ imported: number; duplicates: number }> {
    return this.http.post<{ imported: number; duplicates: number }>(
      `/api/v1/seller/products/${productId}/license-keys`, { keys });
  }

  inventory(productId: string): Observable<Inventory> {
    return this.http.get<Inventory>(`/api/v1/seller/products/${productId}/inventory`);
  }

  uploadAsset(productId: string, file: File, type: 'DELIVERABLE' | 'PREVIEW' = 'DELIVERABLE'): Observable<AssetDto> {
    const form = new FormData();
    form.append('file', file);
    form.append('type', type);
    return this.http.post<AssetDto>(`/api/v1/seller/products/${productId}/assets`, form);
  }

  assets(productId: string): Observable<AssetDto[]> {
    return this.http.get<AssetDto[]>(`/api/v1/seller/products/${productId}/assets`);
  }
}
