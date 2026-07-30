import { TestBed } from '@angular/core/testing';
import { provideZonelessChangeDetection } from '@angular/core';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';

import { CartService } from './cart.service';
import { Cart } from '../models/cart.model';

describe('CartService', () => {
  let service: CartService;
  let httpMock: HttpTestingController;

  beforeEach(() => {
    localStorage.clear();
    TestBed.configureTestingModule({
      providers: [provideZonelessChangeDetection(), provideHttpClient(), provideHttpClientTesting()],
    });
    httpMock = TestBed.inject(HttpTestingController);
    service = TestBed.inject(CartService);
  });

  afterEach(() => {
    httpMock.verify();
    localStorage.clear();
  });

  it('should generate and persist a cart id in localStorage', () => {
    const id = service.getCartId();
    expect(id).toBeTruthy();
    expect(localStorage.getItem('shopflow_cart_id')).toBe(id);
  });

  it('should load the cart and expose derived totals as signals', () => {
    const mockCart: Cart = {
      id: service.getCartId(),
      items: [
        { productId: 'p1', productName: 'Widget', unitPrice: 10, quantity: 2, lineTotal: 20 },
      ],
      totalItems: 2,
      totalPrice: 20,
    };

    service.loadCart().subscribe();

    const req = httpMock.expectOne((r) => r.url.endsWith(`/api/v1/carts/${service.getCartId()}`));
    expect(req.request.method).toBe('GET');
    req.flush(mockCart);

    expect(service.cart()).toEqual(mockCart);
    expect(service.itemCount()).toBe(2);
    expect(service.totalPrice()).toBe(20);
  });

  it('should add an item and update the cart signal from the response', () => {
    const mockCart: Cart = {
      id: service.getCartId(),
      items: [
        { productId: 'p1', productName: 'Widget', unitPrice: 10, quantity: 1, lineTotal: 10 },
      ],
      totalItems: 1,
      totalPrice: 10,
    };

    service.addItem('p1', 1).subscribe();

    const req = httpMock.expectOne(
      (r) => r.url.endsWith(`/api/v1/carts/${service.getCartId()}/items`) && r.method === 'POST'
    );
    expect(req.request.body).toEqual({ productId: 'p1', quantity: 1 });
    req.flush(mockCart);

    expect(service.itemCount()).toBe(1);
  });

  it('should remove an item and update the cart signal', () => {
    const emptyCart: Cart = { id: service.getCartId(), items: [], totalItems: 0, totalPrice: 0 };

    service.removeItem('p1').subscribe();

    const req = httpMock.expectOne(
      (r) =>
        r.url.endsWith(`/api/v1/carts/${service.getCartId()}/items/p1`) && r.method === 'DELETE'
    );
    req.flush(emptyCart);

    expect(service.itemCount()).toBe(0);
    expect(service.cart()?.items.length).toBe(0);
  });

  it('should clear local cart state without an HTTP call', () => {
    service.clearLocalState();
    expect(service.cart()).toBeNull();
  });
});
