import { Injectable, computed, inject, signal } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Router } from '@angular/router';
import { Observable, tap } from 'rxjs';

import { AuthResponse, User } from '../models';

const TOKEN_KEY = 'dh_access_token';
const REFRESH_KEY = 'dh_refresh_token';

/**
 * Session state with signals.
 *
 * Security note (ARCHITECTURE.md §9): the access token lives in memory and is
 * mirrored to localStorage only to survive page reloads during Increment 1;
 * hardening target is httpOnly refresh cookie + in-memory-only access token.
 */
@Injectable({ providedIn: 'root' })
export class AuthStore {

  private http = inject(HttpClient);
  private router = inject(Router);

  private readonly currentUser = signal<User | null>(this.restoreUser());
  private readonly accessToken = signal<string | null>(localStorage.getItem(TOKEN_KEY));
  private readonly refreshToken = signal<string | null>(localStorage.getItem(REFRESH_KEY));

  readonly user = this.currentUser.asReadonly();
  readonly isAuthenticated = computed(() => this.currentUser() !== null);
  readonly isSeller = computed(() => this.hasRole('SELLER'));
  readonly isAdmin = computed(() => this.hasRole('ADMIN'));

  hasRole(role: string): boolean {
    return this.currentUser()?.roles?.includes(role) ?? false;
  }

  token(): string | null {
    return this.accessToken();
  }

  login(email: string, password: string): Observable<AuthResponse> {
    return this.http.post<AuthResponse>('/api/v1/auth/login', { email, password })
      .pipe(tap(res => this.storeSession(res)));
  }

  register(email: string, password: string, fullName: string, phone?: string): Observable<AuthResponse> {
    return this.http.post<AuthResponse>('/api/v1/auth/register',
      { email, password, fullName, phone: phone || null })
      .pipe(tap(res => this.storeSession(res)));
  }

  logout(): void {
    // Stateless JWTs: Increment 1 invalidates locally; a refresh-token
    // revocation endpoint arrives with the session hardening in Increment 2.
    this.clearSession();
    this.router.navigate(['/']);
  }

  /** Hard logout on 401 from the interceptor. */
  forceLogout(): void {
    this.clearSession();
    this.router.navigate(['/login']);
  }

  clearSession(): void {
    this.currentUser.set(null);
    this.accessToken.set(null);
    this.refreshToken.set(null);
    localStorage.removeItem(TOKEN_KEY);
    localStorage.removeItem(REFRESH_KEY);
  }

  private storeSession(res: AuthResponse): void {
    this.accessToken.set(res.accessToken);
    this.refreshToken.set(res.refreshToken);
    this.currentUser.set(res.user);
    localStorage.setItem(TOKEN_KEY, res.accessToken);
    localStorage.setItem(REFRESH_KEY, res.refreshToken);
  }

  private restoreUser(): User | null {
    // user info is re-fetched on boot if a token exists
    return null;
  }
}
