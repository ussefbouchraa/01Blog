// Purpose: Login page component.
// Handles user authentication form, validation, and calls AuthService to login.
import { Component } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormBuilder, FormGroup, Validators, ReactiveFormsModule } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { AuthService } from '../../../core/services/auth.service';

@Component({
  selector: 'app-login',
  standalone: true,
  imports: [CommonModule, ReactiveFormsModule, RouterLink],
  template: `
    <div class="card auth-card">
      <div class="card-body p-4 p-sm-5">
        <div class="text-center mb-4">
          <span class="auth-brand-mark"><i class="bi bi-chat-square-heart-fill"></i></span>
          <h2 class="auth-title">Welcome back</h2>
          <p class="auth-subtitle">Sign in to continue to 01Blog</p>
        </div>

        @if (errorMessage) {
          <div class="alert alert-danger py-2" role="alert">{{ errorMessage }}</div>
        }

        <form [formGroup]="form" (ngSubmit)="submit()">
          <div class="mb-3">
            <label for="usernameOrEmail" class="form-label auth-label">Username or Email</label>
            <div class="input-group auth-input-group">
              <span class="input-group-text"><i class="bi bi-person"></i></span>
              <input
                id="usernameOrEmail"
                type="text"
                class="form-control"
                formControlName="usernameOrEmail"
                placeholder="Enter your username or email"
                autocomplete="username" />
            </div>
            @if (form.get('usernameOrEmail')?.invalid && form.get('usernameOrEmail')?.touched) {
              <div class="text-danger small mt-1">Username or email is required.</div>
            }
          </div>

          <div class="mb-3">
            <label for="password" class="form-label auth-label">Password</label>
            <div class="input-group auth-input-group">
              <span class="input-group-text"><i class="bi bi-lock"></i></span>
              <input
                id="password"
                [type]="showPassword ? 'text' : 'password'"
                class="form-control"
                formControlName="password"
                placeholder="Enter your password"
                autocomplete="current-password" />
              <button
                type="button"
                class="btn auth-toggle"
                (click)="showPassword = !showPassword"
                [attr.aria-label]="showPassword ? 'Hide password' : 'Show password'">
                <i class="bi" [ngClass]="showPassword ? 'bi-eye-slash' : 'bi-eye'"></i>
              </button>
            </div>
            @if (form.get('password')?.invalid && form.get('password')?.touched) {
              <div class="text-danger small mt-1">Password is required.</div>
            }
          </div>

          <button type="submit" class="btn btn-primary w-100 auth-submit mt-2" [disabled]="form.invalid || loading">
            @if (loading) {
              <span class="spinner-border spinner-border-sm me-2" role="status" aria-hidden="true"></span>
            }
            Sign in
          </button>
        </form>

        <p class="auth-alt">
          Don't have an account? <a routerLink="/register">Create one</a>
        </p>
      </div>
    </div>
  `,
  styles: [`
    :host {
      display: flex;
      align-items: center;
      justify-content: center;
      flex: 1;
      width: 100%;
    }
  `]
})
export class LoginComponent {
  form: FormGroup;
  loading = false;
  errorMessage = '';
  showPassword = false;

  constructor(
    private fb: FormBuilder,
    private auth: AuthService,
    private router: Router
  ) {
    this.form = this.fb.group({
      usernameOrEmail: ['', [Validators.required]],
      password: ['', [Validators.required]]
    });
  }

  submit(): void {
    if (this.form.invalid || this.loading) return;
    this.loading = true;
    this.errorMessage = '';

    const { usernameOrEmail, password } = this.form.value;
    // Backend LoginRequest field is `username` (it also accepts an email value)
    this.auth.login({ username: usernameOrEmail, password }).subscribe({
      next: () => {
        this.router.navigate(['/home']);
      },
      error: (err) => {
        this.loading = false;
        this.errorMessage = err.status === 401 || err.status === 400
          ? 'Invalid username/email or password.'
          : err.error?.message || 'Login failed. Please try again.';
      }
    });
  }
}
