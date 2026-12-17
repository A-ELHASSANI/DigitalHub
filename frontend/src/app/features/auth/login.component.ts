import { Component, inject, signal } from '@angular/core';
import { FormControl, NonNullableFormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';

import { AuthStore } from '../../core/services/auth-store.service';
import { ToastService } from '../../core/services/toast.service';

@Component({
  selector: 'app-login',
  standalone: true,
  imports: [ReactiveFormsModule, RouterLink],
  template: `
    <div class="card form-card">
      <h2>Sign in</h2>
      <p class="muted">Welcome back to DigitalHub.</p>

      @if (serverError()) {
        <div class="alert alert-error">{{ serverError() }}</div>
      }

      <form [formGroup]="form" (ngSubmit)="submit()">
        <label class="field">
          <span class="label">Email</span>
          <input class="input" type="email" formControlName="email" autocomplete="email" />
          @if (email.touched && email.invalid) {
            <span class="error-text">A valid email is required.</span>
          }
        </label>

        <label class="field">
          <span class="label">Password</span>
          <input class="input" type="password" formControlName="password" autocomplete="current-password" />
          @if (password.touched && password.invalid) {
            <span class="error-text">Password is required.</span>
          }
        </label>

        <button class="btn btn-primary btn-block" type="submit" [disabled]="busy()">
          {{ busy() ? 'Signing in…' : 'Sign in' }}
        </button>
      </form>

      <p class="auth-alt">
        New here? <a routerLink="/register">Create an account</a>
      </p>
    </div>
  `,
})
export class LoginComponent {

  private fb = inject(NonNullableFormBuilder);
  private auth = inject(AuthStore);
  private router = inject(Router);
  private toast = inject(ToastService);

  readonly busy = signal(false);
  readonly serverError = signal<string | null>(null);

  readonly form = this.fb.group({
    email: this.fb.control('', [Validators.required, Validators.email]),
    password: this.fb.control('', [Validators.required]),
  });

  get email() { return this.form.controls.email; }
  get password() { return this.form.controls.password; }

  submit(): void {
    this.serverError.set(null);
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }
    const { email, password } = this.form.getRawValue();
    this.busy.set(true);
    this.auth.login(email, password).subscribe({
      next: () => {
        this.toast.success('Signed in. Welcome back!');
        this.router.navigate(['/']);
      },
      error: err => {
        this.busy.set(false);
        this.serverError.set(err?.error?.message ?? 'Sign in failed — check your credentials.');
      },
    });
  }
}
