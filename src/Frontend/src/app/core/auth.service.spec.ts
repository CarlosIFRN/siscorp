import { provideHttpClient, withInterceptors } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { AuthService } from './auth.service';
import { authInterceptor } from './auth.interceptor';
import { ApiUser, UsersApiService } from './users-api.service';

describe('autenticação da API', () => {
  let http: HttpTestingController;
  const admin: ApiUser = { id: 1, nome: 'Ana', email: 'ana@example.com', telefone: '84999990000',
    ativo: true, tipoUsuario: 'Admin' };

  beforeEach(() => {
    TestBed.configureTestingModule({ providers: [
      provideHttpClient(withInterceptors([authInterceptor])),
      provideHttpClientTesting(),
      provideRouter([])
    ] });
    http = TestBed.inject(HttpTestingController);
  });
  afterEach(() => http.verify());

  it('valida credenciais em /api/auth/me e as envia nas próximas chamadas à API', async () => {
    const auth = TestBed.inject(AuthService);
    const login = auth.login(' ANA@EXAMPLE.COM ', 'senha1234');
    const check = http.expectOne('/api/auth/me');
    expect(check.request.headers.get('Authorization')).toBe(`Basic ${btoa('ana@example.com:senha1234')}`);
    check.flush(admin);
    expect((await login).email).toBe(admin.email);

    const list = TestBed.inject(UsersApiService).list();
    const request = http.expectOne('/api/usuarios');
    expect(request.request.headers.get('Authorization')).toBe(check.request.headers.get('Authorization'));
    request.flush([admin]);
    await list;

    auth.logout();
    expect(auth.user()).toBeNull();
    expect(auth.authorization()).toBeNull();
  });

  it('não guarda credenciais quando a API rejeita o login', async () => {
    const auth = TestBed.inject(AuthService);
    const login = auth.login('ana@example.com', 'errada');
    http.expectOne('/api/auth/me').flush(null, { status: 401, statusText: 'Unauthorized' });
    await expectAsync(login).toBeRejected();
    expect(auth.user()).toBeNull();
    expect(auth.authorization()).toBeNull();
  });
});
