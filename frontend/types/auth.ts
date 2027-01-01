export interface LoginRequest {
  phone: string;
  password: string;
}

export interface LoginResponse {
  access_token: string;
}

export interface ChangePasswordRequest {
  current_password: string;
  new_password: string;
}

export interface CurrentUser {
  id: string;
  name: string;
  phone: string;
  isAdmin: boolean;
}
