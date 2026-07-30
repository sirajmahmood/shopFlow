import { HttpErrorResponse, HttpInterceptorFn } from '@angular/common/http';
import { inject } from '@angular/core';
import { catchError, throwError } from 'rxjs';

import { NotificationService } from '../services/notification.service';

/**
 * Centralized HTTP error handling: surfaces a user-facing toast for every
 * failed request (network failure, 4xx, 5xx) while still letting the
 * originating call's own `error` handler run (e.g. to stop a loading spinner).
 */
export const errorInterceptor: HttpInterceptorFn = (req, next) => {
  const notification = inject(NotificationService);

  return next(req).pipe(
    catchError((error: HttpErrorResponse) => {
      notification.error(extractMessage(error));
      return throwError(() => error);
    })
  );
};

function extractMessage(error: HttpErrorResponse): string {
  if (error.status === 0) {
    return 'Unable to reach the server. Please check your connection and try again.';
  }
  const backendMessage = (error.error as { message?: string } | null)?.message;
  if (backendMessage) {
    return backendMessage;
  }
  switch (error.status) {
    case 400:
      return 'The request was invalid. Please check the form and try again.';
    case 401:
      return 'You need to sign in to continue.';
    case 403:
      return 'You do not have permission to perform this action.';
    case 404:
      return 'The requested resource was not found.';
    case 409:
      return 'This action could not be completed due to a conflict. Please refresh and try again.';
    case 500:
    case 502:
    case 503:
      return 'A server error occurred. Please try again later.';
    default:
      return `Request failed (${error.status}).`;
  }
}
