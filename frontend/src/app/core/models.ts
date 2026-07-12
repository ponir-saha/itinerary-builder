export type UserRole = 'SUPER_ADMIN' | 'ADMIN' | 'AGENT';
export type ChangeAction = 'UPDATE' | 'DELETE';
export type ChangeStatus = 'PENDING' | 'APPROVED' | 'REJECTED';
export type ItineraryStatus = 'UNPAID' | 'QUOTED' | 'CONFIRMED' | 'PAID' | 'CANCELLED' | 'REFUNDED';
export type SupplierItemStatus = 'REQUESTED' | 'CONFIRMED' | 'REJECTED' | 'UNAVAILABLE';
export type ItineraryItemType = 'HOTEL' | 'TOUR' | 'TRANSPORT' | 'CUSTOM';
export type EmailStatus = 'SENT' | 'FAILED';
export type ChatStatus = 'OPEN' | 'WAITING_ADMIN' | 'WAITING_AGENT' | 'CLOSED';
export type ChatDeliveryStatus = 'SENT' | 'DELIVERED' | 'READ';

export interface User {
  id: number;
  fullName: string;
  email: string;
  role: UserRole;
  agentMarginPercent: number | null;
  active: boolean;
  businessName: string | null;
  businessAddress: string | null;
  businessPhone: string | null;
  companyLogoUrl: string | null;
}

export interface AuthResponse {
  accessToken: string;
  refreshToken: string;
  user: User;
}

export interface Country {
  id: number;
  name: string;
  isoCode: string | null;
  active: boolean;
}

export interface City {
  id: number;
  countryId: number;
  countryName: string;
  name: string;
  active: boolean;
}

export interface RoomPrice {
  id: number;
  currency: string;
  pricePerNight: number;
  priceType: string;
  label: string | null;
  discountPercent: number | null;
  validFrom: string | null;
  validTo: string | null;
  active: boolean;
}

export interface HotelRoom {
  id: number;
  roomType: string;
  maxPersons: number;
  maxChildren: number;
  extraBedAvailable: boolean;
  active: boolean;
  prices: RoomPrice[];
}

export interface Hotel {
  id: number;
  cityId: number;
  cityName: string;
  name: string;
  location: string | null;
  address: string | null;
  starRating: number;
  breakfastIncluded: boolean;
  childPolicy: string | null;
  extraBedPolicy: string | null;
  cancellationPolicy: string | null;
  active: boolean;
  rooms: HotelRoom[];
}

export interface Tour {
  id: number;
  cityId: number;
  cityName: string;
  name: string;
  description: string | null;
  currency: string;
  adultPrice: number;
  childPrice: number;
  entryTicketPrice: number;
  sharedTransferPrice: number;
  privateCarPrice: number;
  entryTime: string | null;
  exitTime: string | null;
  cancellationPolicy: string | null;
  active: boolean;
}

export interface Transport {
  id: number;
  cityId: number;
  cityName: string;
  routeName: string;
  fromLocation: string;
  toLocation: string;
  vehicleType: string;
  passengerCapacity: number;
  luggageCapacity: number;
  durationOption: string | null;
  currency: string;
  price: number;
  cancellationPolicy: string | null;
  active: boolean;
}

export interface Client {
  id: number;
  fullName: string;
  phone: string | null;
  passportNumber: string | null;
  email: string | null;
  createdByAgentId: number | null;
}

export interface DemoDataStatus {
  restored: boolean;
  users: number;
  clients: number;
  countries: number;
  cities: number;
  hotels: number;
  tours: number;
  transports: number;
}

export interface ChatReplyPreview {
  id: number;
  senderName: string;
  body: string;
  attachmentFileName: string | null;
}

export interface ItineraryItem {
  id: number;
  itemType: ItineraryItemType;
  catalogItemId: number | null;
  serviceDate: string | null;
  cityName: string | null;
  description: string;
  quantity: number;
  supplierCurrency: string;
  supplierUnitPrice: number;
  supplierTotal: number;
  quoteCurrency: string;
  exchangeRateToQuote: number;
  sellingTotal: number;
  roomCount: number | null;
  passengerCount: number | null;
  pickupLocation: string | null;
  dropoffLocation: string | null;
  pickupTime: string | null;
  serviceEndTime: string | null;
  couponCode: string | null;
  discountAmount: number;
  cancellationPolicy: string | null;
  finalConfirmationCode: string | null;
  supplierStatus: SupplierItemStatus;
  supplierConfirmationNote: string | null;
  supplierUpdatedAt: string | null;
}

export interface ItineraryVersion {
  id: number;
  versionNumber: number;
  notes: string | null;
  agentMarginPercent: number;
  exchangeRateToQuote: number;
  supplierTotal: number;
  sellingTotal: number;
  createdBy: User;
  createdAt: string;
  items: ItineraryItem[];
  allItemsConfirmed: boolean;
  pendingItemCount: number;
  problemItemCount: number;
}

export interface ItinerarySummary {
  id: number;
  client: Client;
  agent: User;
  title: string;
  status: ItineraryStatus;
  travelStartDate: string | null;
  travelEndDate: string | null;
  quoteCurrency: string;
  selectedVersionId: number | null;
}

export interface ItineraryDetail extends ItinerarySummary {
  versions: ItineraryVersion[];
}

export interface ChangeRequest {
  id: number;
  requestedBy: User;
  reviewedBy: User | null;
  entityType: string;
  entityId: number;
  action: ChangeAction;
  status: ChangeStatus;
  proposedPayload: string | null;
  reason: string | null;
  reviewNote: string | null;
  createdAt: string;
  reviewedAt: string | null;
}

export interface EmailLog {
  id: number;
  itineraryVersionId: number;
  recipient: string;
  subject: string;
  status: EmailStatus;
  errorMessage: string | null;
  sentAt: string;
}

export interface SalesStatusTotal {
  status: string;
  count: number;
  selectedTotal: number;
}

export interface SalesAgentTotal {
  agentId: number;
  agentName: string;
  count: number;
  selectedTotal: number;
}

export interface SalesMonthTotal {
  month: string;
  count: number;
  selectedTotal: number;
}

export interface SalesReport {
  itineraryCount: number;
  clientCount: number;
  quotedTotal: number;
  confirmedTotal: number;
  paidTotal: number;
  selectedTotal: number;
  byStatus: SalesStatusTotal[];
  byAgent: SalesAgentTotal[];
  byMonth: SalesMonthTotal[];
}

export interface SearchSuggestion {
  type: string;
  id: number;
  title: string;
  subtitle: string | null;
  route: string;
  badge: string | null;
  cityName: string | null;
  price: number | null;
  starRating: number | null;
  source: string;
}

export interface DiscountCoupon {
  id: number;
  code: string;
  description: string | null;
  discountPercent: number | null;
  discountAmount: number | null;
  validFrom: string | null;
  validTo: string | null;
  active: boolean;
}

export interface ChatConversationSummary {
  id: number;
  agent: User;
  assignedAdmin: User | null;
  subject: string;
  status: ChatStatus;
  lastMessage: string | null;
  lastMessageAt: string;
  createdAt: string;
  unreadCount: number;
}

export interface ChatMessage {
  id: number;
  conversationId: number;
  sender: User;
  senderRole: UserRole;
  body: string;
  attachmentFileName: string | null;
  attachmentContentType: string | null;
  attachmentSize: number | null;
  attachmentUrl: string | null;
  imageAttachment: boolean;
  createdAt: string;
  deliveredAt: string | null;
  readAt: string | null;
  deliveryStatus: ChatDeliveryStatus;
  replyTo: ChatReplyPreview | null;
}

export interface ChatThread {
  conversation: ChatConversationSummary;
  messages: ChatMessage[];
}
