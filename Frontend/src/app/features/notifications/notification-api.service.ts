// Purpose: API access for the authenticated user's notifications.
// This is separate from core/services/notification.service.ts, which displays toast alerts.
import { Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import { environment } from '../../../environments/environment';
import { NotificationResponse } from '../../core/models';
import { ApiService } from '../../core/services/api.service';
import { AuthService } from '../../core/services/auth.service';

@Injectable({
  providedIn: 'root'
})
export class NotificationApiService {
  constructor(private api: ApiService, private auth: AuthService) {}

  getAll(): Observable<NotificationResponse[]> {
    return this.api.get<NotificationResponse[]>('/notifications');
  }

  getUnread(): Observable<NotificationResponse[]> {
    return this.api.get<NotificationResponse[]>('/notifications/unread');
  }

  getUnreadCount(): Observable<number> {
    return this.api.get<number>('/notifications/unread-count');
  }

  markAsRead(id: number): Observable<void> {
    return this.api.patch<void>(`/notifications/${id}/read`, {});
  }

  markAllAsRead(): Observable<void> {
    return this.api.patch<void>('/notifications/read-all', {});
  }

  // EventSource cannot set an Authorization header, so the token is sent as a query param.
  connect(): EventSource {
    const token = encodeURIComponent(this.auth.getToken() ?? '');
    return new EventSource(`${environment.apiUrl}/notifications/stream?token=${token}`);
  }
}
