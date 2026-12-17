import { Component, inject, signal } from '@angular/core';
import { FormControl, NonNullableFormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';

import { AuthStore } from '../../core/services/auth-store.service';
import { ToastService } from '../../core/services/toast.service';

@Component({
  selector: 'app-register',
  standalone: true,
  imports: [ReactiveFormsModule, RouterLink],
  template: `
    <div class="card form-card">
      <h2>Create your account</h2>
      <p class="muted">Buy digital products, or apply later to become a verified seller.</p>

      @if (serverError()) {
        <div class="alert alert-error">{{ serverError() }}</div>
      }

      <form [formGroup]="form" (ngSubmit)="submit()">
        <label class="field">
          <span class="label">Full name</span>
          <input class="input" formControlName="fullName" autocomplete="name" />
          @if (fullName.touched && fullName.invalid) {
            <span class="error-text">Your name is required.</span>
          }
        </label>

        <label class="field">
          <span class="label">Email</span>
          <input class="input" type="email" formControlName="email" autocomplete="email" />
          @if (email.touched && email.invalid) {
            <span class="error-text">A valid email is required.</span>
          }
        </label>

        <label class="field">
          <span class="label">Password</span>
          <input class="input" type="password" formControlName="password" autocomplete="new-password" />
          <span class="hint">Minimum 10 characters, at least one letter and one digit.</span>
          @if (password.touched && password.invalid) {
            <span class="error-text">{{ passwordError() }}</span>
          }
        </label>

        <button class="btn btn-primary btn-block" type="submit" [disabled]="busy()">
          {{ busy() ? 'Creating…' : 'Create account' }}
        </button>
      </form>

      <p class="auth-alt">
        Already registered? <a routerLink="/login">Sign in</a>
      </p>
    </div>
  `,
})
export class RegisterComponent {

  private fb = inject(NonNullableFormBuilder);
  private auth = inject(AuthStore);
  private router = inject(Router);
  private toast = inject(ToastService);

  readonly busy = signal(false);
  readonly serverError = signal<string | null>(null);

  readonly form = this.fb.group({
    fullName: this.fb.control('', [Validators.required, Validators.minLength(2)]),
    email: this.fb.control('', [Validators.required, Validators.email]),
    password: this.fb.control('', [
      Validators.required, Validators.minLength(10),
      Validators.pattern(/^(?=.*[A-Za-z])(?=.*\d).+$/),
    ]),
  });

  get fullName() { return this.form.controls.fullName; }
  get email() { return this.form.controls.email; }
  get password() { return this.form.controls.password; }

  passwordError(): string {
    if (this.password.hasError('required')) return 'Password is required.';
    if (this.password.hasError('minlength')) return 'At least 10 characters.';
    if (this.password.hasError('pattern')) return 'At least one letter and one digit.';
    return '';
  }

  submit(): void {
    this.serverError.set(null);
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }
    const { fullName, email, password } = this.form.getRawValue();
    this.busy.set(true);
    this.auth.register(email, password, fullName).subscribe({
      next: () => {
        this.toast.success('Account created — welcome to DigitalHub!');
        this.router.navigate(['/']);
      },
      error: err => {
        this.busy.set(false);
        this.serverError.set(err?.error?.message ?? 'Registration failed.');
      },
    });
  }
}
