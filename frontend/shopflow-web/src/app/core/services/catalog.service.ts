import { Injectable, inject } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable } from 'rxjs';

import { ApiConfigService } from './api-config.service';
import { Category } from '../models/category.model';
import { Product } from '../models/product.model';
import { PageRequestParams, PageResponse } from '../models/pagination.model';

/** Talks to catalog-service: product listing/detail and categories. */
@Injectable({ providedIn: 'root' })
export class CatalogService {
  private readonly http = inject(HttpClient);
  private readonly apiConfig = inject(ApiConfigService);

  getProducts(params: PageRequestParams = {}): Observable<PageResponse<Product>> {
    let httpParams = new HttpParams();
    if (params.page != null) {
      httpParams = httpParams.set('page', params.page);
    }
    if (params.size != null) {
      httpParams = httpParams.set('size', params.size);
    }
    if (params.categoryId) {
      httpParams = httpParams.set('categoryId', params.categoryId);
    }
    return this.http.get<PageResponse<Product>>(
      `${this.apiConfig.catalogServiceUrl}/api/v1/products`,
      { params: httpParams }
    );
  }

  getProduct(id: string): Observable<Product> {
    return this.http.get<Product>(`${this.apiConfig.catalogServiceUrl}/api/v1/products/${id}`);
  }

  getCategories(): Observable<Category[]> {
    return this.http.get<Category[]>(`${this.apiConfig.catalogServiceUrl}/api/v1/categories`);
  }
}
