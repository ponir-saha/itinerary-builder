import { Injectable } from '@angular/core';
import { HttpErrorResponse, HttpEvent, HttpHandler, HttpInterceptor, HttpRequest } from '@angular/common/http';
import { Observable, catchError, finalize, shareReplay, switchMap, throwError } from 'rxjs';
import { AuthService } from './auth.service';

@Injectable()
export class AuthInterceptor implements HttpInterceptor {
  private refreshRequest$: Observable<unknown> | null = null;

  constructor(private readonly auth: AuthService) {}

  intercept(request: HttpRequest<unknown>, next: HttpHandler): Observable<HttpEvent<unknown>> {
    if (this.isAuthRequest(request)) {
      return next.handle(request);
    }

    const token = this.auth.accessToken;
    if (!token) {
      return next.handle(request);
    }
    return next.handle(this.withToken(request, token)).pipe(
      catchError((error: HttpErrorResponse) => {
        if (error.status !== 401 || !this.auth.refreshToken) {
          return throwError(() => error);
        }
        return this.refreshSession().pipe(
          switchMap(() => {
            const refreshedToken = this.auth.accessToken;
            return next.handle(refreshedToken ? this.withToken(request, refreshedToken) : request);
          }),
          catchError((refreshError: HttpErrorResponse) => {
            this.auth.clearSession();
            return throwError(() => refreshError);
          })
        );
      })
    );
  }

  private withToken(request: HttpRequest<unknown>, token: string): HttpRequest<unknown> {
    return request.clone({ setHeaders: { Authorization: `Bearer ${token}` } });
  }

  private isAuthRequest(request: HttpRequest<unknown>): boolean {
    return request.url.includes('/auth/');
  }

  private refreshSession(): Observable<unknown> {
    if (!this.refreshRequest$) {
      this.refreshRequest$ = this.auth.refresh().pipe(
        finalize(() => {
          this.refreshRequest$ = null;
        }),
        shareReplay(1)
      );
    }
    return this.refreshRequest$;
  }
}
