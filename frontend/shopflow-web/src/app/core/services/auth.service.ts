import { Injectable, computed, inject, signal } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable, catchError, of, tap } from 'rxjs';

import { ApiConfigService } from './api-config.service';
import {
  AuthTokens,
  LoginRequest,
  RefreshTokenRequest,
  RegisterRequest,
  User,
} from '../models/user.model';

const ACCESS_TOKEN_KEY = 'shopflow_access_token';
const REFRESH_TOKEN_KEY = 'shopflow_refresh_token';

/**
 * Handles authentication against user-service: register, login, token
 * refresh, and the current-user profile. Tokens are persisted in
 * localStorage; the auth interceptor (core/interceptors/auth.interceptor.ts)
 * attaches the access token as a Bearer header on outgoing requests.
 */
@Injectable({ providedIn: 'root' })
export class AuthService {
  private readonly http = inject(HttpClient);
  private readonly apiConfig = inject(ApiConfigService);

  private readonly currentUserSignal = signal<User | null>(null);
  readonly currentUser = this.currentUserSignal.asReadonly();

  /** True once we have a profile, OR optimistically if a token exists but /me hasn't resolved yet. */
  readonly isAuthenticated = computed(
    () => this.currentUserSignal() !== null || this.hasStoredAccessToken()
  );

  constructor() {
    if (this.getAccessToken()) {
      this.fetchCurrentUser().subscribe();
    }
  }

  register(request: RegisterRequest): Observable<User> {
    return this.http.post<User>(`${this.apiConfig.userServiceUrl}/api/v1/auth/register`, request);
  }

  login(request: LoginRequest): Observable<AuthTokens> {
    return this.http
      .post<AuthTokens>(`${this.apiConfig.userServiceUrl}/api/v1/auth/login`, request)
      .pipe(
        tap((tokens) => this.storeTokens(tokens)),
        tap(() => this.fetchCurrentUser().subscribe())
      );
  }

  refreshAccessToken(): Observable<AuthTokens> {
    const refreshToken = this.getRefreshToken();
    const body: RefreshTokenRequest = { refreshToken: refreshToken ?? '' };
    return this.http
      .post<AuthTokens>(`${this.apiConfig.userServiceUrl}/api/v1/auth/refresh`, body)
      .pipe(tap((tokens) => this.storeTokens(tokens)));
  }

  fetchCurrentUser(): Observable<User | null> {
    return this.http.get<User>(`${this.apiConfig.userServiceUrl}/api/v1/users/me`).pipe(
      tap((user) => this.currentUserSignal.set(user)),
      catchError(() => {
        this.currentUserSignal.set(null);
        return of(null);
      })
    );
  }

  logout(): void {
    localStorage.removeItem(ACCESS_TOKEN_KEY);
    localStorage.removeItem(REFRESH_TOKEN_KEY);
    this.currentUserSignal.set(null);
  }

  getAccessToken(): string | null {
    return localStorage.getItem(ACCESS_TOKEN_KEY);
  }

  getRefreshToken(): string | null {
    return localStorage.getItem(REFRESH_TOKEN_KEY);
  }

  private storeTokens(tokens: AuthTokens): void {
    localStorage.setItem(ACCESS_TOKEN_KEY, tokens.accessToken);
    localStorage.setItem(REFRESH_TOKEN_KEY, tokens.refreshToken);
  }

  private hasStoredAccessToken(): boolean {
    return !!this.getAccessToken();
  }
}
