
import { HttpClient } from '@angular/common/http';
import { Injectable, inject, signal } from '@angular/core';
import { firstValueFrom } from 'rxjs';
import { HttpClient, HttpHeaders } from '@angular/common/http';
import { computed, inject, Injectable, signal } from '@angular/core';
import { firstValueFrom } from 'rxjs';
import { ApiUser } from './users-api.service';


export interface AuthUser {
  id: number;
  nome: string;
  email: string;
  telefone: string;
  ativo: boolean;
  tipoUsuario: 'Admin' | 'Funcionario' | 'Cliente';
  idEmpresa?: number | null;
}

interface AuthResponse {
  accessToken: string;
  tokenType: string;
  expiresIn: number;
  usuario: AuthUser;
}


@Injectable({ providedIn: 'root' })
export class AuthService {
  private readonly http = inject(HttpClient);
  private readonly userState = signal<AuthUser | null>(null);
  readonly user = this.userState.asReadonly();
  private accessToken: string | null = null;
  private refreshPending: Promise<boolean> | null = null;
  private revision = 0;

  get token(): string | null {
    return this.accessToken;
  }

  async login(email: string, senha: string): Promise<void> {
    await this.csrf();
    const response = await firstValueFrom(this.http.post<AuthResponse>('/api/auth/login', { email, senha }));
    this.save(response);
  }

  async restore(): Promise<boolean> {
    return this.accessToken !== null || this.renew();
  }

  renew(): Promise<boolean> {
    if (!this.refreshPending) {
      this.refreshPending = this.refresh().finally(() => {
        this.refreshPending = null;
      });
    }
    return this.refreshPending;
  }

  async logout(): Promise<void> {
    await this.csrf();
    await firstValueFrom(this.http.post<void>('/api/auth/logout', {}));
    this.clear();
  }

  private async refresh(): Promise<boolean> {
    const revision = this.revision;
    try {
      await this.csrf();
      const response = await firstValueFrom(this.http.post<AuthResponse>('/api/auth/refresh', {}));
      if (revision !== this.revision) return this.accessToken !== null;
      this.save(response);
      return true;
    } catch {
      if (revision === this.revision) this.clear();
      return this.accessToken !== null;
    }
  }

  private async csrf(): Promise<void> {
    await firstValueFrom(this.http.get<void>('/api/auth/csrf'));
  }

  private save(response: AuthResponse): void {
    this.revision++;
    this.accessToken = response.accessToken;
    this.userState.set(response.usuario);
  }

  private clear(): void {
    this.revision++;
    this.accessToken = null;
    this.userState.set(null);
=======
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
