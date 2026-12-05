// Purpose: Register page component.
// Handles new user registration form, validation, and calls AuthService to register.
import { Component } from '@angular/core';
import { CommonModule } from '@angular/common';
import {
  AbstractControl,
  FormBuilder,
  FormGroup,
  ReactiveFormsModule,
  ValidationErrors,
  ValidatorFn,
  Validators
} from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { AuthService } from '../../../core/services/auth.service';
import { RegisterRequest } from '../../../core/models/auth.model';

// Cross-field validator ensuring password and confirmPassword match
export const passwordMatchValidator: ValidatorFn = (
  control: AbstractControl
): ValidationErrors | null => {
  const password = control.get('password')?.value;
  const confirmPassword = control.get('confirmPassword')?.value;

  if (password && confirmPassword && password !== confirmPassword) {
    return { passwordMismatch: true };
  }
  return null;
};

@Component({
  selector: 'app-register',
  standalone: true,
  imports: [CommonModule, ReactiveFormsModule, RouterLink],
  template: `
    <div class="card auth-card">
      <div class="card-body p-4 p-sm-5">
        <div class="text-center mb-4">
          <span class="auth-brand-mark"><i class="bi bi-chat-square-heart-fill"></i></span>
          <h2 class="auth-title">Create your account</h2>
          <p class="auth-subtitle">Join 01Blog and start sharing</p>
        </div>

        @if (errorMessage) {
          <div class="alert alert-danger py-2" role="alert">{{ errorMessage }}</div>
        }
        @if (successMessage) {
          <div class="alert alert-success py-2" role="alert">{{ successMessage }}</div>
        }

        <form [formGroup]="form" (ngSubmit)="submit()">
          <div class="mb-3">
            <label for="username" class="form-label auth-label">Username</label>
            <div class="input-group auth-input-group">
              <span class="input-group-text"><i class="bi bi-person"></i></span>
              <input
                id="username"
                type="text"
                class="form-control"
                formControlName="username"
                placeholder="Choose a username"
                autocomplete="username" />
            </div>
            @if (form.get('username')?.touched) {
              @if (form.get('username')?.hasError('required')) {
                <div class="text-danger small mt-1">Username is required.</div>
              } @else if (form.get('username')?.hasError('minlength')) {
                <div class="text-danger small mt-1">Username must be at least 3 characters.</div>
              }
            }
          </div>

          <div class="mb-3">
            <label for="email" class="form-label auth-label">Email</label>
            <div class="input-group auth-input-group">
              <span class="input-group-text"><i class="bi bi-envelope"></i></span>
              <input
                id="email"
                type="email"
                class="form-control"
                formControlName="email"
                placeholder="you@example.com"
                autocomplete="email" />
            </div>
            @if (form.get('email')?.invalid && form.get('email')?.touched) {
              <div class="text-danger small mt-1">A valid email is required.</div>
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
                placeholder="Choose a password"
                autocomplete="new-password" />
              <button
                type="button"
                class="btn auth-toggle"
                (click)="showPassword = !showPassword"
                [attr.aria-label]="showPassword ? 'Hide password' : 'Show password'">
                <i class="bi" [ngClass]="showPassword ? 'bi-eye-slash' : 'bi-eye'"></i>
              </button>
            </div>
            @if (form.get('password')?.touched) {
              @if (form.get('password')?.hasError('required')) {
                <div class="text-danger small mt-1">Password is required.</div>
              } @else if (form.get('password')?.hasError('minlength')) {
                <div class="text-danger small mt-1">Password must be at least 6 characters.</div>
              }
            }
          </div>

          <div class="mb-3">
            <label for="confirmPassword" class="form-label auth-label">Confirm Password</label>
            <div class="input-group auth-input-group">
              <span class="input-group-text"><i class="bi bi-shield-lock"></i></span>
              <input
                id="confirmPassword"
                [type]="showConfirmPassword ? 'text' : 'password'"
                class="form-control"
                formControlName="confirmPassword"
                placeholder="Re-enter your password"
                autocomplete="new-password" />
              <button
                type="button"
                class="btn auth-toggle"
                (click)="showConfirmPassword = !showConfirmPassword"
                [attr.aria-label]="showConfirmPassword ? 'Hide password' : 'Show password'">
                <i class="bi" [ngClass]="showConfirmPassword ? 'bi-eye-slash' : 'bi-eye'"></i>
              </button>
            </div>
            @if (form.get('confirmPassword')?.touched) {
              @if (form.get('confirmPassword')?.hasError('required')) {
                <div class="text-danger small mt-1">Please confirm your password.</div>
              } @else if (form.hasError('passwordMismatch')) {
                <div class="text-danger small mt-1">Passwords do not match.</div>
              }
            }
          </div>

          <button type="submit" class="btn btn-primary w-100 auth-submit mt-2" [disabled]="form.invalid || loading">
            @if (loading) {
              <span class="spinner-border spinner-border-sm me-2" role="status" aria-hidden="true"></span>
            }
            Create account
          </button>
        </form>

        <p class="auth-alt">
          Already have an account? <a routerLink="/login">Sign in</a>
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
export class RegisterComponent {
  form: FormGroup;
  loading = false;
  errorMessage = '';
  successMessage = '';
  showPassword = false;
  showConfirmPassword = false;

  constructor(
    private fb: FormBuilder,
    private auth: AuthService,
    private router: Router
  ) {
    this.form = this.fb.group(
      {
        username: ['', [Validators.required, Validators.minLength(3)]],
        email: ['', [Validators.required, Validators.email]],
        password: ['', [Validators.required, Validators.minLength(6)]],
        confirmPassword: ['', [Validators.required]]
      },
      { validators: passwordMatchValidator }
    );
  }

  submit(): void {
    if (this.form.invalid || this.loading) return;
    this.loading = true;
    this.errorMessage = '';
    this.successMessage = '';

    // Frontend-only validation passes; send only the backend RegisterRequest fields
    const payload: RegisterRequest = {
      username: this.form.value.username,
      email: this.form.value.email,
      password: this.form.value.password
    };

    this.auth.register(payload).subscribe({
      next: (responseMessage: string) => {
        this.loading = false;
        this.successMessage = responseMessage || 'Registration successful! Redirecting to login...';
        setTimeout(() => this.router.navigate(['/login']), 1200);
      },
      error: (err) => {
        this.loading = false;
        // Parse backend error messages (e.g. "Username is already taken.", "Email is already taken.")
        const backendMessage =
          err.error?.message ||
          (typeof err.error === 'string' ? err.error : null) ||
          err.message;

        if (err.status === 409 || err.status === 400) {
          this.errorMessage = backendMessage || 'Username or email already taken.';
        } else {
          this.errorMessage = backendMessage || 'Registration failed. Please try again.';
        }
      }
    });
  }
}
