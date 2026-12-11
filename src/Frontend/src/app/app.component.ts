import { Component, HostListener, inject, signal } from '@angular/core';
import { NavigationEnd, Router, RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { filter } from 'rxjs';
import { IconComponent } from './shared/icon.component';
import { AuthService } from './core/auth.service';

@Component({ selector: 'app-root', standalone: true, imports: [RouterOutlet, RouterLink, RouterLinkActive, IconComponent], templateUrl: './app.component.html' })
export class AppComponent {
  readonly router = inject(Router);
  readonly auth = inject(AuthService);
  readonly layout = signal<'admin' | 'public'>('admin');
  readonly collapsed = signal(this.restoreSidebar());
  readonly mobileOpen = signal(false);
  readonly accountMenuOpen = signal(false);
  readonly accountPanel = signal<'menu' | 'profile' | 'settings'>('menu');
  readonly logoutError = signal('');
  constructor() {
    this.router.events.pipe(filter(event => event instanceof NavigationEnd), takeUntilDestroyed()).subscribe(() => {
      const data = this.router.routerState.root.firstChild?.snapshot.data;
      this.layout.set(data?.['layout'] || 'admin');
      this.mobileOpen.set(false);
      this.accountMenuOpen.set(false);
      this.accountPanel.set('menu');
      requestAnimationFrame(() => document.querySelector<HTMLElement>('h1')?.focus());
    });
  }
  toggleSidebar(): void {
    if (window.innerWidth <= 760) { this.mobileOpen.update(value => !value); return; }
    this.accountMenuOpen.set(false);
    this.collapsed.update(value => !value);
    try { localStorage.setItem('cwos.sidebar.collapsed', this.collapsed() ? '1' : '0'); } catch {}
  }
  async logout(): Promise<void> {
    this.logoutError.set('');
    try {
      await this.auth.logout();
      await this.router.navigateByUrl('/login');
    } catch {
      this.logoutError.set('Não foi possível encerrar a sessão. Tente novamente.');
    }
  }
  toggleAccountMenu(): void { this.accountMenuOpen.update(value => !value); this.accountPanel.set('menu'); }
  logout(): void {
    this.auth.logout();
    this.accountMenuOpen.set(false);
    void this.router.navigateByUrl('/entrar');
  }
  @HostListener('document:click', ['$event']) onDocumentClick(event: MouseEvent): void {
    if (event.target instanceof Element && !event.target.closest('.admin-account')) this.accountMenuOpen.set(false);
  }
  @HostListener('document:keydown.escape') onEscape(): void { this.mobileOpen.set(false); this.accountMenuOpen.set(false); }
  @HostListener('window:resize') onResize(): void { if (window.innerWidth > 760) this.mobileOpen.set(false); this.accountMenuOpen.set(false); }
  private restoreSidebar(): boolean { try { return localStorage.getItem('cwos.sidebar.collapsed') === '1'; } catch { return false; } }
}
