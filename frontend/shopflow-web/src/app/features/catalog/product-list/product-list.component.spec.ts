import { TestBed } from '@angular/core/testing';
import { provideZonelessChangeDetection } from '@angular/core';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { provideRouter } from '@angular/router';
import { provideAnimationsAsync } from '@angular/platform-browser/animations/async';

import { ProductListComponent } from './product-list.component';
import { PageResponse } from '../../../core/models/pagination.model';
import { Product } from '../../../core/models/product.model';

describe('ProductListComponent', () => {
  let httpMock: HttpTestingController;

  beforeEach(async () => {
    localStorage.clear();
    await TestBed.configureTestingModule({
      imports: [ProductListComponent],
      providers: [
        provideZonelessChangeDetection(),
        provideRouter([]),
        provideHttpClient(),
        provideHttpClientTesting(),
        provideAnimationsAsync(),
      ],
    }).compileComponents();
    httpMock = TestBed.inject(HttpTestingController);
  });

  afterEach(() => {
    httpMock.verify();
    localStorage.clear();
  });

  it('should create', () => {
    const fixture = TestBed.createComponent(ProductListComponent);
    expect(fixture.componentInstance).toBeTruthy();
  });

  it('should load categories and the first page of products on init', () => {
    const fixture = TestBed.createComponent(ProductListComponent);
    fixture.detectChanges();

    const categoriesReq = httpMock.expectOne((req) => req.url.endsWith('/api/v1/categories'));
    categoriesReq.flush([{ id: 'c1', name: 'Electronics', slug: 'electronics' }]);

    const productsReq = httpMock.expectOne((req) => req.url.includes('/api/v1/products'));
    expect(productsReq.request.params.get('page')).toBe('0');
    expect(productsReq.request.params.get('size')).toBe('12');

    const mockProduct: Product = {
      id: 'p1',
      sku: 'SKU1',
      name: 'Widget',
      description: 'A fine widget',
      price: 9.99,
      currency: 'USD',
      categoryId: 'c1',
      stockQuantity: 5,
      active: true,
    };
    const page: PageResponse<Product> = {
      content: [mockProduct],
      page: 0,
      size: 12,
      totalElements: 1,
      totalPages: 1,
      first: true,
      last: true,
    };
    productsReq.flush(page);

    expect(fixture.componentInstance.products().length).toBe(1);
    expect(fixture.componentInstance.categories().length).toBe(1);
    expect(fixture.componentInstance.totalElements()).toBe(1);
    expect(fixture.componentInstance.isLoading()).toBeFalse();
  });

  it('should reset to page 0 and reload when the category filter changes', () => {
    const fixture = TestBed.createComponent(ProductListComponent);
    fixture.detectChanges();

    httpMock.expectOne((req) => req.url.endsWith('/api/v1/categories')).flush([]);
    httpMock
      .expectOne((req) => req.url.includes('/api/v1/products'))
      .flush({ content: [], page: 0, size: 12, totalElements: 0, totalPages: 0, first: true, last: true });

    fixture.componentInstance.page.set(2);
    fixture.componentInstance.onCategoryChange('c2');

    expect(fixture.componentInstance.page()).toBe(0);
    expect(fixture.componentInstance.selectedCategoryId()).toBe('c2');

    const reloadReq = httpMock.expectOne((req) => req.url.includes('/api/v1/products'));
    expect(reloadReq.request.params.get('categoryId')).toBe('c2');
    reloadReq.flush({ content: [], page: 0, size: 12, totalElements: 0, totalPages: 0, first: true, last: true });
  });
});
