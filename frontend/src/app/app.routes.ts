import { Routes } from '@angular/router';
import { inject } from '@angular/core';
import { Router } from '@angular/router';

import { AuthStore } from './core/services/auth-store.service';
import { ToastService } from './core/services/toast.service';

/** Any authenticated user. */
export const userGuard = () => {
  const auth = inject(AuthStore);
  const router = inject(Router);
  if (auth.isAuthenticated()) return true;
  return router.createUrlTree(['/login']);
};

/** Verified seller (or admin). */
export const sellerGuard = () => {
  const auth = inject(AuthStore);
  const router = inject(Router);
  const toast = inject(ToastService);
  if (!auth.isAuthenticated()) return router.createUrlTree(['/login']);
  if (auth.hasRole('SELLER') || auth.hasRole('ADMIN')) return true;
  toast.show('Seller verification pending — your account is not a seller yet.', 'error');
  return router.createUrlTree(['/']);
};

/** Platform administrator only. */
export const adminGuard = () => {
  const auth = inject(AuthStore);
  const router = inject(Router);
  if (!auth.isAuthenticated()) return router.createUrlTree(['/login']);
  if (auth.hasRole('ADMIN')) return true;
  return router.createUrlTree(['/']);
};

export const routes: Routes = [
  {
    path: '',
    loadComponent: () => import('./features/home/home.component').then(m => m.HomeComponent),
  },
  {
    path: 'login',
    loadComponent: () => import('./features/auth/login.component').then(m => m.LoginComponent),
  },
  {
    path: 'register',
    loadComponent: () => import('./features/auth/register.component').then(m => m.RegisterComponent),
  },
  {
    path: 'products',
    loadComponent: () => import('./features/catalog/product-list.component').then(m => m.ProductListComponent),
  },
  {
    path: 'products/:id',
    loadComponent: () => import('./features/catalog/product-detail.component').then(m => m.ProductDetailComponent),
  },
  {
    path: 'cart',
    canActivate: [userGuard],
    loadComponent: () => import('./features/cart/cart.component').then(m => m.CartComponent),
  },
  {
    path: 'seller',
    canActivate: [sellerGuard],
    loadChildren: () => import('./features/seller/seller.routes').then(m => m.SELLER_ROUTES),
  },
  {
    path: 'admin',
    canActivate: [adminGuard],
    loadChildren: () => import('./features/admin/admin.routes').then(m => m.ADMIN_ROUTES),
  },
  { path: '**', redirectTo: '' },
];
