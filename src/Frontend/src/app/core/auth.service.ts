import { HttpClient, HttpHeaders } from '@angular/common/http';
import { computed, inject, Injectable, signal } from '@angular/core';
import { firstValueFrom } from 'rxjs';
import { ApiUser } from './users-api.service';

@Injectable({ providedIn: 'root' })
export class AuthService {
  private readonly http = inject(HttpClient);
  private basicAuthorization: string | null = null;

  readonly user = signal<ApiUser | null>(null);
  readonly isStaff = computed(() => {
    const role = this.user()?.tipoUsuario;
    return role === 'Admin' || role === 'Funcionario';
  });

  async login(email: string, password: string): Promise<ApiUser> {
    this.logout();
    const normalizedEmail = email.trim().toLowerCase();
    const bytes = new TextEncoder().encode(`${normalizedEmail}:${password}`);
    const basic = `Basic ${btoa(String.fromCharCode(...bytes))}`;
    const user = await firstValueFrom(this.http.get<ApiUser>('/api/auth/me', {
      headers: new HttpHeaders({ Authorization: basic })
    }));
    this.basicAuthorization = basic;
    this.user.set(user);
    return user;
  }

  authorization(): string | null { return this.basicAuthorization; }

  logout(): void {
    this.basicAuthorization = null;
    this.user.set(null);
  }
}
