import { ItineraryItemType } from '../core/models';

export interface ItineraryItemDraft {
  itemType: ItineraryItemType;
  catalogItemId: number | null;
  serviceDate: string | null;
  cityName: string;
  description: string;
  quantity: number;
  supplierCurrency: string;
  supplierUnitPrice: number;
  roomCount?: number | null;
  passengerCount?: number | null;
  pickupLocation?: string | null;
  dropoffLocation?: string | null;
  pickupTime?: string | null;
  serviceEndTime?: string | null;
  couponCode?: string | null;
  discountAmount?: number | null;
  cancellationPolicy: string;
  sourceItemId?: number | null;
}
