import { Injectable } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable } from 'rxjs';
import { environment } from '../../environments/environment';
import {
  ChangeRequest,
  ChatConversationSummary,
  ChatThread,
  City,
  Client,
  Country,
  DiscountCoupon,
  DemoDataStatus,
  EmailLog,
  Hotel,
  ItineraryDetail,
  ItineraryStatus,
  ItinerarySummary,
  SalesReport,
  SearchSuggestion,
  Tour,
  Transport,
  User
} from './models';

@Injectable({ providedIn: 'root' })
export class ApiService {
  private readonly apiUrl = environment.apiUrl;

  constructor(private readonly http: HttpClient) {}

  me(): Observable<User> {
    return this.http.get<User>(`${this.apiUrl}/users/me`);
  }

  updateBusinessProfile(payload: unknown): Observable<User> {
    return this.http.patch<User>(`${this.apiUrl}/users/me/business-profile`, payload);
  }

  uploadBusinessLogo(file: File): Observable<User> {
    const formData = new FormData();
    formData.append('file', file);
    return this.http.post<User>(`${this.apiUrl}/users/me/logo`, formData);
  }

  countries(): Observable<Country[]> {
    return this.http.get<Country[]>(`${this.apiUrl}/catalog/countries`);
  }

  createCountry(payload: unknown): Observable<Country> {
    return this.http.post<Country>(`${this.apiUrl}/catalog/countries`, payload);
  }

  deleteCountry(id: number): Observable<unknown> {
    return this.http.delete(`${this.apiUrl}/catalog/countries/${id}`);
  }

  cities(countryId?: number): Observable<City[]> {
    let params = new HttpParams();
    if (countryId) {
      params = params.set('countryId', countryId);
    }
    return this.http.get<City[]>(`${this.apiUrl}/catalog/cities`, { params });
  }

  createCity(payload: unknown): Observable<City> {
    return this.http.post<City>(`${this.apiUrl}/catalog/cities`, payload);
  }

  deleteCity(id: number): Observable<unknown> {
    return this.http.delete(`${this.apiUrl}/catalog/cities/${id}`);
  }

  hotels(cityId?: number, starRating?: number): Observable<Hotel[]> {
    let params = this.cityParams(cityId);
    if (starRating) {
      params = params.set('starRating', starRating);
    }
    return this.http.get<Hotel[]>(`${this.apiUrl}/catalog/hotels`, { params });
  }

  createHotel(payload: unknown): Observable<Hotel> {
    return this.http.post<Hotel>(`${this.apiUrl}/catalog/hotels`, payload);
  }

  updateHotel(id: number, payload: unknown): Observable<Hotel> {
    return this.http.put<Hotel>(`${this.apiUrl}/catalog/hotels/${id}`, payload);
  }

  deleteHotel(id: number): Observable<unknown> {
    return this.http.delete(`${this.apiUrl}/catalog/hotels/${id}`);
  }

  tours(cityId?: number): Observable<Tour[]> {
    return this.http.get<Tour[]>(`${this.apiUrl}/catalog/tours`, { params: this.cityParams(cityId) });
  }

  createTour(payload: unknown): Observable<Tour> {
    return this.http.post<Tour>(`${this.apiUrl}/catalog/tours`, payload);
  }

  updateTour(id: number, payload: unknown): Observable<Tour> {
    return this.http.put<Tour>(`${this.apiUrl}/catalog/tours/${id}`, payload);
  }

  deleteTour(id: number): Observable<unknown> {
    return this.http.delete(`${this.apiUrl}/catalog/tours/${id}`);
  }

  transports(cityId?: number): Observable<Transport[]> {
    return this.http.get<Transport[]>(`${this.apiUrl}/catalog/transports`, { params: this.cityParams(cityId) });
  }

  createTransport(payload: unknown): Observable<Transport> {
    return this.http.post<Transport>(`${this.apiUrl}/catalog/transports`, payload);
  }

  updateTransport(id: number, payload: unknown): Observable<Transport> {
    return this.http.put<Transport>(`${this.apiUrl}/catalog/transports/${id}`, payload);
  }

  deleteTransport(id: number): Observable<unknown> {
    return this.http.delete(`${this.apiUrl}/catalog/transports/${id}`);
  }

  agents(): Observable<User[]> {
    return this.http.get<User[]>(`${this.apiUrl}/agents`);
  }

  createAgent(payload: unknown): Observable<User> {
    return this.http.post<User>(`${this.apiUrl}/agents`, payload);
  }

  updateAgentMargin(agentId: number, agentMarginPercent: number): Observable<User> {
    return this.http.patch<User>(`${this.apiUrl}/agents/${agentId}/margin`, { agentMarginPercent });
  }

  updateAgentActive(agentId: number, active: boolean): Observable<User> {
    return this.http.patch<User>(`${this.apiUrl}/agents/${agentId}/active`, { active });
  }

  admins(): Observable<User[]> {
    return this.http.get<User[]>(`${this.apiUrl}/users/admins`);
  }

  createAdmin(payload: unknown): Observable<User> {
    return this.http.post<User>(`${this.apiUrl}/users/admins`, payload);
  }

  changeRequests(all = false): Observable<ChangeRequest[]> {
    return this.http.get<ChangeRequest[]>(`${this.apiUrl}/change-requests`, { params: { all } });
  }

  approveChangeRequest(id: number, reviewNote = ''): Observable<ChangeRequest> {
    return this.http.post<ChangeRequest>(`${this.apiUrl}/change-requests/${id}/approve`, { reviewNote });
  }

  rejectChangeRequest(id: number, reviewNote = ''): Observable<ChangeRequest> {
    return this.http.post<ChangeRequest>(`${this.apiUrl}/change-requests/${id}/reject`, { reviewNote });
  }

  clients(query = ''): Observable<Client[]> {
    return this.http.get<Client[]>(`${this.apiUrl}/clients`, { params: { q: query } });
  }

  createClient(payload: unknown): Observable<Client> {
    return this.http.post<Client>(`${this.apiUrl}/clients`, payload);
  }

  itineraries(): Observable<ItinerarySummary[]> {
    return this.http.get<ItinerarySummary[]>(`${this.apiUrl}/itineraries`);
  }

  itinerary(id: number): Observable<ItineraryDetail> {
    return this.http.get<ItineraryDetail>(`${this.apiUrl}/itineraries/${id}`);
  }

  createItinerary(payload: unknown): Observable<ItineraryDetail> {
    return this.http.post<ItineraryDetail>(`${this.apiUrl}/itineraries`, payload);
  }

  addItineraryVersion(id: number, payload: unknown): Observable<ItineraryDetail> {
    return this.http.post<ItineraryDetail>(`${this.apiUrl}/itineraries/${id}/versions`, payload);
  }

  selectItineraryVersion(id: number, versionId: number): Observable<ItineraryDetail> {
    return this.http.patch<ItineraryDetail>(`${this.apiUrl}/itineraries/${id}/selected-version`, { versionId });
  }

  updatePaymentStatus(id: number, status: ItineraryStatus): Observable<ItineraryDetail> {
    return this.http.patch<ItineraryDetail>(`${this.apiUrl}/payments/itineraries/${id}/status`, { status });
  }

  updateItineraryItemConfirmationCode(itemId: number, finalConfirmationCode: string): Observable<ItineraryDetail> {
    return this.http.patch<ItineraryDetail>(`${this.apiUrl}/itineraries/items/${itemId}/confirmation-code`, { finalConfirmationCode });
  }

  updateItineraryItemSupplierStatus(itemId: number, payload: { status: string; confirmationCode?: string | null; note?: string | null }): Observable<ItineraryDetail> {
    return this.http.patch<ItineraryDetail>(`${this.apiUrl}/itineraries/items/${itemId}/supplier-status`, payload);
  }

  salesReport(): Observable<SalesReport> {
    return this.http.get<SalesReport>(`${this.apiUrl}/reports/sales`);
  }

  coupons(all = false): Observable<DiscountCoupon[]> {
    return this.http.get<DiscountCoupon[]>(`${this.apiUrl}/coupons`, { params: { all } });
  }

  createCoupon(payload: unknown): Observable<DiscountCoupon> {
    return this.http.post<DiscountCoupon>(`${this.apiUrl}/coupons`, payload);
  }

  chatConversations(): Observable<ChatConversationSummary[]> {
    return this.http.get<ChatConversationSummary[]>(`${this.apiUrl}/chat/conversations`);
  }

  searchChatConversations(query: string): Observable<ChatConversationSummary[]> {
    return this.http.get<ChatConversationSummary[]>(`${this.apiUrl}/chat/conversations/search`, { params: { q: query } });
  }

  createChatConversation(payload: unknown): Observable<ChatThread> {
    return this.http.post<ChatThread>(`${this.apiUrl}/chat/conversations`, payload);
  }

  adminChatThread(): Observable<ChatThread> {
    return this.http.get<ChatThread>(`${this.apiUrl}/chat/admin-thread`);
  }

  chatThread(conversationId: number): Observable<ChatThread> {
    return this.http.get<ChatThread>(`${this.apiUrl}/chat/conversations/${conversationId}`);
  }

  sendChatMessage(conversationId: number, message: string, replyToMessageId: number | null = null): Observable<ChatThread> {
    return this.http.post<ChatThread>(`${this.apiUrl}/chat/conversations/${conversationId}/messages`, { message, replyToMessageId });
  }

  markChatRead(conversationId: number): Observable<ChatThread> {
    return this.http.post<ChatThread>(`${this.apiUrl}/chat/conversations/${conversationId}/read`, {});
  }

  uploadChatAttachment(conversationId: number, file: File): Observable<ChatThread> {
    const formData = new FormData();
    formData.append('file', file);
    return this.http.post<ChatThread>(`${this.apiUrl}/chat/conversations/${conversationId}/attachments`, formData);
  }

  demoDataStatus(): Observable<DemoDataStatus> {
    return this.http.get<DemoDataStatus>(`${this.apiUrl}/system/demo-data/status`);
  }

  restoreDemoData(): Observable<DemoDataStatus> {
    return this.http.post<DemoDataStatus>(`${this.apiUrl}/system/demo-data/restore`, {});
  }

  searchSuggestions(query: string, types = '', limit = 10): Observable<SearchSuggestion[]> {
    let params = new HttpParams().set('q', query).set('limit', limit);
    if (types) {
      params = params.set('types', types);
    }
    return this.http.get<SearchSuggestion[]>(`${this.apiUrl}/search/suggestions`, { params });
  }

  emailLogs(id: number): Observable<EmailLog[]> {
    return this.http.get<EmailLog[]>(`${this.apiUrl}/itineraries/${id}/emails`);
  }

  emailVersion(itineraryId: number, versionId: number, payload: unknown): Observable<EmailLog[]> {
    return this.http.post<EmailLog[]>(`${this.apiUrl}/itineraries/${itineraryId}/versions/${versionId}/email`, payload);
  }

  pdfUrl(itineraryId: number, versionId: number): string {
    return `${this.apiUrl}/itineraries/${itineraryId}/versions/${versionId}/pdf`;
  }

  downloadPdf(itineraryId: number, versionId: number): Observable<Blob> {
    return this.http.get(this.pdfUrl(itineraryId, versionId), { responseType: 'blob' });
  }

  downloadDocument(itineraryId: number, versionId: number, documentType: 'itinerary' | 'voucher' | 'invoice'): Observable<Blob> {
    const path = documentType === 'itinerary' ? 'pdf' : documentType;
    return this.http.get(`${this.apiUrl}/itineraries/${itineraryId}/versions/${versionId}/${path}`, { responseType: 'blob' });
  }

  private cityParams(cityId?: number): HttpParams {
    let params = new HttpParams();
    if (cityId) {
      params = params.set('cityId', cityId);
    }
    return params;
  }
}
