import { Component, inject, signal } from '@angular/core';
import { RouterLink, RouterOutlet } from '@angular/router';

import { AuthStore } from './core/services/auth-store.service';
import { CartStoreService } from './core/services/cart-store.service';
import { ToastService } from './core/services/toast.service';

@Component({
  selector: 'app-root',
  standalone: true,
  imports: [RouterOutlet, RouterLink],
  template: `
    <nav class="nav">
      <a class="brand" routerLink="/">
        <img src="assets/logo.svg" alt="" width="30" height="30" />
        <span>Digital<b>Hub</b></span>
      </a>

      <form class="nav-search" (submit)="search($event)">
        <input class="input" type="search" placeholder="Search products, sellers, categories…"
               [value]="term()" (input)="term.set($any($event.target).value)" />
      </form>

      <div class="nav-links">
        <a routerLink="/products" class="nav-link">Browse</a>
        @if (auth.isAdmin()) {
          <a routerLink="/admin" class="nav-link">Admin</a>
        }
        @if (auth.isSeller() || auth.isAdmin()) {
          <a routerLink="/seller" class="nav-link">Seller</a>
        }
        @if (!auth.isAuthenticated()) {
          <a routerLink="/login" class="nav-link">Sign in</a>
          <a routerLink="/register" class="btn btn-primary btn-sm">Start selling</a>
        } @else {
          <a routerLink="/cart" class="nav-link">
            Cart<span class="cart-count">{{ cart.itemCount() }}</span>
          </a>
          <span class="nav-user">{{ auth.user()?.email }}</span>
          <button class="btn btn-ghost btn-sm" (click)="auth.logout()">Sign out</button>
        }
      </div>
    </nav>

    <main class="shell-main">
      <router-outlet />
    </main>

    <footer class="footer">
      <div>
        <strong>DigitalHub</strong> — digital products marketplace (working name).
      </div>
      <div class="muted">
        Increment 1 · Spring Boot 3 + Angular 20 · © {{ year }}
      </div>
    </footer>

    <div class="toast-stack">
      @for (t of toastService.toasts(); track t.id) {
        <div class="toast toast-{{ t.kind }}" (click)="toastService.dismiss(t.id)">{{ t.message }}</div>
      }
    </div>
  `,
  styles: [`
    .nav {
      display: flex; align-items: center; gap: 18px; flex-wrap: wrap;
      max-width: 1180px; margin: 0 auto; padding: 14px 20px;
    }
    .brand { display: flex; align-items: center; gap: 9px; color: var(--text); font-size: 18px; text-decoration: none; }
    .brand b { color: var(--accent); }
    .nav-search { flex: 1; min-width: 200px; }
    .nav-search .input { max-width: 460px; }
    .nav-links { display: flex; align-items: center; gap: 14px; margin-left: auto; }
    .nav-link { color: var(--muted); font-weight: 500; font-size: 14px; text-decoration: none; }
    .nav-link:hover { color: var(--text); text-decoration: none; }
    .nav-user { color: var(--muted); font-size: 12.5px; max-width: 180px; overflow: hidden; text-overflow: ellipsis; }
    .cart-count {
      display: inline-flex; min-width: 18px; height: 18px; align-items: center; justify-content: center;
      background: var(--gradient); color: #071021; border-radius: 999px;
      font-size: 11px; font-weight: 700; margin-left: 6px; padding: 0 5px;
    }
    .footer {
      max-width: 1180px; margin: 40px auto 0; padding: 22px 20px;
      border-top: 1px solid var(--border); display: flex; justify-content: space-between; gap: 12px; flex-wrap: wrap;
      font-size: 13px;
    }
    @media (max-width: 760px) {
      .nav-search { order: 3; flex-basis: 100%; }
      .nav-user { display: none; }
    }
  `],
})
export class AppComponent {

  readonly auth = inject(AuthStore);
  readonly cart = inject(CartStoreService);
  readonly toastService = inject(ToastService);
  readonly year = new Date().getFullYear();
  readonly term = signal('');

  constructor() {
    // refresh the cart badge when a session exists
    if (this.auth.isAuthenticated()) {
      this.cart.view().subscribe({ next: () => {}, error: () => {} });
    }
  }

  search(event: Event): void {
    event.preventDefault();
    window.location.href = `/products?q=${encodeURIComponent(this.term())}`;
  }
}
