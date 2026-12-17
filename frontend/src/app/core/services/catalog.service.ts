import { Injectable, inject } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable } from 'rxjs';

import { Category, Page, ProductDetail, ProductSummary } from '../models';

@Injectable({ providedIn: 'root' })
export class CatalogService {

  private http = inject(HttpClient);

  categories(): Observable<Category[]> {
    return this.http.get<Category[]>('/api/v1/categories');
  }

  products(params: {
    category?: string;
    q?: string;
    sort?: string;
    page?: number;
    size?: number;
  }): Observable<Page<ProductSummary>> {
    let httpParams = new HttpParams();
    if (params.category) httpParams = httpParams.set('category', params.category);
    if (params.q) httpParams = httpParams.set('q', params.q);
    if (params.sort) httpParams = httpParams.set('sort', params.sort);
    httpParams = httpParams.set('page', String(params.page ?? 0));
    httpParams = httpParams.set('size', String(params.size ?? 12));
    return this.http.get<Page<ProductSummary>>('/api/v1/products', { params: httpParams });
  }

  product(id: string): Observable<ProductDetail> {
    return this.http.get<ProductDetail>(`/api/v1/products/${id}`);
  }
}
