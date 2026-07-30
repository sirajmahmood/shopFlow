import { TestBed } from '@angular/core/testing';
import { provideZonelessChangeDetection } from '@angular/core';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';

import { AuthService } from './auth.service';

describe('AuthService', () => {
  let service: AuthService;
  let httpMock: HttpTestingController;

  beforeEach(() => {
    localStorage.clear();
    TestBed.configureTestingModule({
      providers: [provideZonelessChangeDetection(), provideHttpClient(), provideHttpClientTesting()],
    });
    httpMock = TestBed.inject(HttpTestingController);
    service = TestBed.inject(AuthService);
  });

  afterEach(() => {
    httpMock.verify();
    localStorage.clear();
  });

  it('should not be authenticated when no token is stored', () => {
    expect(service.isAuthenticated()).toBeFalse();
    expect(service.currentUser()).toBeNull();
  });

  it('should store tokens and populate the current user on successful login', () => {
    service.login({ email: 'shopper@shopflow.example.com', password: 'S3curePass!' }).subscribe();

    const loginReq = httpMock.expectOne((req) => req.url.endsWith('/api/v1/auth/login'));
    expect(loginReq.request.method).toBe('POST');
    loginReq.flush({ accessToken: 'access-token-123', refreshToken: 'refresh-token-456' });

    expect(localStorage.getItem('shopflow_access_token')).toBe('access-token-123');
    expect(localStorage.getItem('shopflow_refresh_token')).toBe('refresh-token-456');

    const meReq = httpMock.expectOne((req) => req.url.endsWith('/api/v1/users/me'));
    meReq.flush({
      id: 'user-1',
      email: 'shopper@shopflow.example.com',
      firstName: 'Ada',
      lastName: 'Lovelace',
    });

    expect(service.currentUser()?.email).toBe('shopper@shopflow.example.com');
    expect(service.isAuthenticated()).toBeTrue();
  });

  it('should send a registration request to user-service', () => {
    service
      .register({
        email: 'new@shopflow.example.com',
        password: 'S3curePass!',
        firstName: 'Grace',
        lastName: 'Hopper',
      })
      .subscribe();

    const req = httpMock.expectOne((r) => r.url.endsWith('/api/v1/auth/register'));
    expect(req.request.method).toBe('POST');
    req.flush({ id: 'user-2', email: 'new@shopflow.example.com', firstName: 'Grace', lastName: 'Hopper' });
  });

  it('should clear tokens and the current user on logout', () => {
    localStorage.setItem('shopflow_access_token', 'token');
    localStorage.setItem('shopflow_refresh_token', 'refresh');

    service.logout();

    expect(localStorage.getItem('shopflow_access_token')).toBeNull();
    expect(localStorage.getItem('shopflow_refresh_token')).toBeNull();
    expect(service.currentUser()).toBeNull();
    expect(service.isAuthenticated()).toBeFalse();
  });
});
