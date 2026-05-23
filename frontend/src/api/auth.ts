import request from './request';
import type { AuthResponse } from '../utils/authStorage';

export interface SendCodeRequest {
  email: string;
  purpose: 'REGISTER';
}

export interface RegisterRequest {
  email: string;
  password: string;
  code: string;
}

export interface LoginRequest {
  email: string;
  password: string;
}

export const authApi = {
  sendCode(data: SendCodeRequest): Promise<void> {
    return request.post('/api/auth/send-code', data);
  },

  register(data: RegisterRequest): Promise<AuthResponse> {
    return request.post('/api/auth/register', data);
  },

  login(data: LoginRequest): Promise<AuthResponse> {
    return request.post('/api/auth/login', data);
  },

  me(): Promise<{ id: number; email: string }> {
    return request.get('/api/auth/me');
  },
};
