import { Injectable } from '@angular/core';
import { environment } from '../environments/environment';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable } from 'rxjs';
import { AdminStats, UserPage } from '../models/admin';
import { User } from '../models/user';

@Injectable({
  providedIn: 'root'
})
export class AdminService {
  private readonly apiUrl = `${environment.apiUrl}/api/admin`;

  constructor(private http: HttpClient) {}

  getUsers(search: string, role: string, page: number, size: number): Observable<UserPage> {
    let params = new HttpParams()
      .set('search', search)
      .set('page', page)
      .set('size', size);

    if (role) {
      params = params.set('role', role);
    }

    return this.http.get<UserPage>(`${this.apiUrl}/users`, { params },);
  }

  getStats(): Observable<AdminStats> {
    return this.http.get<AdminStats>(`${this.apiUrl}/stats`);
  }

  updateRole(userId: number, role: string): Observable<User> {
    return this.http.put<User>(
      `${this.apiUrl}/users/${userId}/role`,
      {},
      { params: { role } },
    );
  }

  deleteUser(userId: number, confirmEmail: string): Observable<void> {
    return this.http.delete<void>(`${this.apiUrl}/users/${userId}`, { params: { confirmEmail } },);
  }
}

