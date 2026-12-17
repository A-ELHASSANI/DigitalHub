import { Injectable, inject } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable } from 'rxjs';

import { Page, ProductSummary, SellerProfile } from '../models';

/** Admin console API. */
@Injectable({ providedIn: 'root' })
export class AdminService {

  private http = inject(HttpClient);

  sellers(status = 'PENDING_REVIEW', page = 0): Observable<Page<SellerProfile>> {
    const params = new HttpParams().set('status', status).set('page', String(page));
    return this.http.get<Page<SellerProfile>>('/api/v1/admin/sellers', { params });
  }

  approveSeller(id: string): Observable<SellerProfile> {
    return this.http.post<SellerProfile>(`/api/v1/admin/sellers/${id}/approve`, {});
  }

  rejectSeller(id: string, reason: string): Observable<SellerProfile> {
    return this.http.post<SellerProfile>(`/api/v1/admin/sellers/${id}/reject`, { reason });
  }

  productQueue(status = 'PENDING_REVIEW', page = 0): Observable<Page<ProductSummary>> {
    const params = new HttpParams().set('status', status).set('page', String(page));
    return this.http.get<Page<ProductSummary>>('/api/v1/admin/products', { params });
  }

  approveProduct(id: string): Observable<ProductSummary> {
    return this.http.post<ProductSummary>(`/api/v1/admin/products/${id}/approve`, {});
  }

  rejectProduct(id: string, reason: string): Observable<ProductSummary> {
    return this.http.post<ProductSummary>(`/api/v1/admin/products/${id}/reject`, { reason });
  }
}
