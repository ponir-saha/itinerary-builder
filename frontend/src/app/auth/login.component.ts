import { CommonModule } from '@angular/common';
import { Component, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { Router } from '@angular/router';
import { AuthService } from '../core/auth.service';

@Component({
  selector: 'app-login',
  standalone: true,
  imports: [CommonModule, ReactiveFormsModule],
  template: `
    <main class="login-page">
      <section class="login-media" aria-hidden="true">
        <div class="route-map">
          <span></span><span></span><span></span><span></span>
        </div>
      </section>
      <section class="login-panel">
        <div class="brand-block">
          <p class="eyebrow">Itinerary Builder</p>
          <h1>Sign in</h1>
        </div>

        <form [formGroup]="form" (ngSubmit)="submit()" class="form-stack">
          <label>
            Email
            <input type="email" formControlName="email" autocomplete="email">
          </label>
          <label>
            Password
            <input type="password" formControlName="password" autocomplete="current-password">
          </label>
          <p class="error" *ngIf="error()">{{ error() }}</p>
          <button type="submit" class="primary-action" [disabled]="form.invalid || loading()">
            {{ loading() ? 'Signing in' : 'Sign in' }}
          </button>
        </form>

        <p class="hint">Default super admin: superadmin&#64;itinerary.local / ChangeMe123!</p>
      </section>
    </main>
  `
})
export class LoginComponent {
  private readonly fb = inject(FormBuilder);
  private readonly auth = inject(AuthService);
  private readonly router = inject(Router);

  readonly loading = signal(false);
  readonly error = signal('');

  readonly form = this.fb.nonNullable.group({
    email: ['superadmin@itinerary.local', [Validators.required, Validators.email]],
    password: ['ChangeMe123!', Validators.required]
  });

  submit(): void {
    if (this.form.invalid) {
      return;
    }
    this.loading.set(true);
    this.error.set('');
    this.auth.login(this.form.controls.email.value, this.form.controls.password.value).subscribe({
      next: () => this.router.navigateByUrl('/dashboard'),
      error: () => {
        this.error.set('Email or password is not valid.');
        this.loading.set(false);
      }
    });
  }
}
