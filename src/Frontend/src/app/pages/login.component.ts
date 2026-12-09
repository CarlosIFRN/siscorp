import { HttpErrorResponse } from '@angular/common/http';
import { Component, inject, OnInit, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { AuthService } from '../core/auth.service';
import { ApiUser } from '../core/users-api.service';
import { IconComponent } from '../shared/icon.component';

@Component({
  selector: 'app-login', standalone: true,
  imports: [FormsModule, RouterLink, IconComponent],
  templateUrl: './login.component.html'
})
export class LoginComponent implements OnInit {
  private readonly auth = inject(AuthService);
  private readonly router = inject(Router);
  private readonly route = inject(ActivatedRoute);
  readonly submitting = signal(false);
  readonly error = signal('');
  email = '';
  password = '';

  ngOnInit(): void {
    const user = this.auth.user();
    if (user) void this.router.navigateByUrl(this.destination(user));
  }

  async submit(): Promise<void> {
    if (this.submitting() || !this.email.trim() || !this.password) return;
    this.error.set('');
    this.submitting.set(true);
    try {
      const user = await this.auth.login(this.email, this.password);
      this.password = '';
      await this.router.navigateByUrl(this.destination(user));
    } catch (error) {
      if (error instanceof HttpErrorResponse && error.status === 401) {
        this.error.set('E-mail ou senha incorretos, ou conta desativada.');
      } else if (error instanceof HttpErrorResponse && error.status === 0) {
        this.error.set('Não foi possível acessar a API. Confirme que o backend está em execução no computador servidor.');
      } else {
        this.error.set('Não foi possível entrar. Tente novamente.');
      }
    } finally {
      this.submitting.set(false);
    }
  }

  private destination(user: ApiUser): string {
    if (user.tipoUsuario === 'Cliente') return '/agendar';
    const requested = this.route.snapshot.queryParamMap.get('returnUrl');
    if (!requested || !requested.startsWith('/') || requested.startsWith('//') || requested.startsWith('/entrar')) return '/dashboard';
    if (requested.startsWith('/usuarios') && user.tipoUsuario !== 'Admin') return '/dashboard';
    return requested;
  }
}
