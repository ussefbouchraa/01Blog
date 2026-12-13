// Purpose: Authentication and authorization models.
// Matches backend AuthController, LoginRequest.java, RegisterRequest.java and JwtUtil.java claims.

export interface LoginRequest {
  username?: string;
  password: string;
}

export interface RegisterRequest {
  username: string;
  email: string;
  password: string;
}

export interface ChangePasswordRequest {
  currentPassword: string;
  newPassword: string;
  confirmNewPassword: string;
}

export interface AuthResponse {
  token: string;
  type?: string;
  username?: string;
  role?: string;
  userId?: number;
}
