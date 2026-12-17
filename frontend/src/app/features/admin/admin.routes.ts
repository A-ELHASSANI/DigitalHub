import { Routes } from '@angular/router';

export const ADMIN_ROUTES: Routes = [
  { path: '', pathMatch: 'full', loadComponent: () => import('./sellers-queue.component').then(m => m.SellersQueueComponent) },
  { path: 'moderation', loadComponent: () => import('./product-moderation.component').then(m => m.ProductModerationComponent) },
];
