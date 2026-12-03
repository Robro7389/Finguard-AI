import { Injectable, inject, signal } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { tap } from 'rxjs';

export interface AuthResponse {
  token: string;
  username: string;
  role: string;
}

@Injectable({ providedIn: 'root' })
export class AuthService {
  private http = inject(HttpClient);
  private readonly API_URL = 'http://localhost:8080/api/v1/auth';

  currentUser = signal<AuthResponse | null>(this.loadStoredUser());

  login(username: string, password: string) {
    return this.http.post<AuthResponse>(`${this.API_URL}/login`, { username, password }).pipe(
      tap((res) => {
        localStorage.setItem('finguard_auth', JSON.stringify(res));
        this.currentUser.set(res);
      }),
    );
  }

  logout() {
    localStorage.removeItem('finguard_auth');
    this.currentUser.set(null);
  }

  getToken(): string | null {
    return this.currentUser()?.token ?? null;
  }

  private loadStoredUser(): AuthResponse | null {
    const raw = localStorage.getItem('finguard_auth');
    return raw ? JSON.parse(raw) : null;
  }
}
