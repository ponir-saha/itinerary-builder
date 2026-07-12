import { CommonModule } from '@angular/common';
import { Component, OnInit, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { forkJoin } from 'rxjs';
import { ApiService } from '../core/api.service';
import { AuthService } from '../core/auth.service';
import { City, Country, DiscountCoupon, Hotel, Tour, Transport } from '../core/models';

type CatalogSection = 'HOTELS' | 'TOURS' | 'TRANSPORT' | 'SETUP';

interface RoomDraft {
  roomType: string;
  maxPersons: number;
  maxChildren: number;
  seasonalPrice: number;
  seasonalFrom: string | null;
  seasonalTo: string | null;
  promotionalPrice: number;
  specialPrice: number;
  discountPercent: number;
}

@Component({
  selector: 'app-catalog',
  standalone: true,
  imports: [CommonModule, ReactiveFormsModule],
  template: `
    <main class="page">
      <section class="page-heading">
        <div>
          <p class="eyebrow">Admin contract desk</p>
          <h1>Supplier services and contract rates</h1>
        </div>
        <button class="secondary-action" type="button" (click)="load()">Refresh</button>
      </section>

      <p class="notice" *ngIf="message()">{{ message() }}</p>
      <div class="action-toast" [class.error]="actionToastType() === 'error'" *ngIf="actionToast()">
        <span>{{ actionToastType() === 'error' ? 'Needs attention' : 'Done' }}</span>
        <strong>{{ actionToast() }}</strong>
      </div>

      <section class="metric-grid compact-metrics">
        <div class="metric-card">
          <span>Contracted hotels</span>
          <strong>{{ hotels().length }}</strong>
          <small>Rooms with net supplier price</small>
        </div>
        <div class="metric-card">
          <span>Contracted tours</span>
          <strong>{{ tours().length }}</strong>
          <small>Adult and child rates</small>
        </div>
        <div class="metric-card">
          <span>Transport options</span>
          <strong>{{ transports().length }}</strong>
          <small>Fixed and hourly services</small>
        </div>
        <div class="metric-card">
          <span>Active cities</span>
          <strong>{{ cities().length }}</strong>
          <small>Agent searchable inventory</small>
        </div>
      </section>

      <nav class="workspace-tabs" aria-label="Catalog workspaces">
        <button type="button" [class.active]="catalogSection() === 'HOTELS'" (click)="setCatalogSection('HOTELS')">Hotel contracts</button>
        <button type="button" [class.active]="catalogSection() === 'TOURS'" (click)="setCatalogSection('TOURS')">Tour contracts</button>
        <button type="button" [class.active]="catalogSection() === 'TRANSPORT'" (click)="setCatalogSection('TRANSPORT')">Transport contracts</button>
        <button type="button" [class.active]="catalogSection() === 'SETUP'" (click)="setCatalogSection('SETUP')">Cities & coupons</button>
      </nav>

      <section class="catalog-layout" *ngIf="catalogSection() === 'SETUP'">
        <div class="panel">
          <h2>Countries</h2>
          <form [formGroup]="countryForm" (ngSubmit)="createCountry()" class="inline-form labeled-inline">
            <label>Country<input placeholder="Thailand" formControlName="name"></label>
            <label>ISO code<input placeholder="TH" formControlName="isoCode" maxlength="3"></label>
            <button type="submit" class="primary-action" [disabled]="countryForm.invalid">Add</button>
          </form>
          <div class="compact-table">
            <div *ngFor="let country of countries()">
              <span>{{ country.name }}</span>
              <small>{{ country.isoCode || 'No code' }}</small>
              <button *ngIf="isSuperAdmin()" class="icon-action danger" type="button" title="Delete country" (click)="deleteCountry(country)">Delete</button>
            </div>
          </div>
        </div>

        <div class="panel">
          <h2>Cities</h2>
          <form [formGroup]="cityForm" (ngSubmit)="createCity()" class="inline-form labeled-inline">
            <label>Country<select formControlName="countryId">
                <option [ngValue]="0">Country</option>
                <option *ngFor="let country of countries()" [ngValue]="country.id">{{ country.name }}</option>
              </select></label>
            <label>City name<input placeholder="Bangkok" formControlName="name"></label>
            <button type="submit" class="primary-action" [disabled]="cityForm.invalid">Add</button>
          </form>
          <div class="compact-table">
            <div *ngFor="let city of cities()">
              <span>{{ city.name }}</span>
              <small>{{ city.countryName }}</small>
              <button *ngIf="isSuperAdmin()" class="icon-action danger" type="button" title="Delete city" (click)="deleteCity(city)">Delete</button>
            </div>
          </div>
        </div>
      </section>

      <section class="panel" *ngIf="catalogSection() === 'SETUP'">
        <div class="section-title-row">
          <div>
            <p class="eyebrow">Discount coupons</p>
            <h2>Generate agent discount codes</h2>
            <p class="muted">Agents can apply these codes to reduce the final client selling price.</p>
          </div>
        </div>
        <form [formGroup]="couponForm" (ngSubmit)="createCoupon()" class="form-stack labeled-form">
          <label>Coupon code<input placeholder="BKK-SUMMER-500" formControlName="code"></label>
          <label>Description<input placeholder="Campaign or agent note" formControlName="description"></label>
          <div class="field-pair">
            <label>Discount amount (THB)<input type="number" min="0" step="0.01" formControlName="discountAmount"></label>
            <label>Discount percent<input type="number" min="0" max="100" step="0.01" formControlName="discountPercent"></label>
          </div>
          <div class="field-pair">
            <label>Valid from<input type="date" formControlName="validFrom"></label>
            <label>Valid to<input type="date" formControlName="validTo"></label>
          </div>
          <button class="primary-action" type="submit" [disabled]="couponForm.invalid">Create coupon</button>
        </form>
        <div class="compact-table">
          <div *ngFor="let coupon of coupons()">
            <span>{{ coupon.code }}</span>
            <small>{{ coupon.discountAmount ? 'THB ' + coupon.discountAmount : coupon.discountPercent + '%' }} · {{ coupon.description || 'No note' }}</small>
          </div>
        </div>
      </section>

      <section class="panel workspace-page" *ngIf="catalogSection() === 'HOTELS'">
        <div class="section-title-row">
          <div>
            <p class="eyebrow">Hotels</p>
            <h2>{{ editingHotelId() ? 'Edit hotel contract' : 'Add hotel contract' }}</h2>
            <p class="muted">Store supplier contract rates. Agents see the calculated client selling rate.</p>
          </div>
          <button *ngIf="editingHotelId()" class="secondary-action" type="button" (click)="cancelHotelEdit()">Cancel edit</button>
        </div>
        <p class="edit-banner" *ngIf="editingHotelId()">Editing mode is active. Review the form below, then save or cancel.</p>
        <form [formGroup]="hotelForm" (ngSubmit)="saveHotel()" class="form-stack labeled-form">
          <label>City<select formControlName="cityId">
              <option [ngValue]="0">City</option>
              <option *ngFor="let city of cities()" [ngValue]="city.id">{{ city.name }}</option>
            </select></label>
          <label>Hotel name<input placeholder="Hotel name" formControlName="name"></label>
          <label>Location<input placeholder="Area or beach" formControlName="location"></label>
          <label>Address<input placeholder="Full address" formControlName="address"></label>
          <div class="field-pair">
            <label>Star rating<select formControlName="starRating">
                <option *ngFor="let star of stars" [ngValue]="star">{{ star }} star</option>
              </select></label>
            <label class="check-line">
              <input type="checkbox" formControlName="breakfastIncluded"> Breakfast
            </label>
          </div>
          <label>Child policy<input placeholder="Child policy" formControlName="childPolicy"></label>
          <label>Extra bed policy<input placeholder="Extra bed policy" formControlName="extraBedPolicy"></label>
          <label>Cancellation policy<input placeholder="Cancellation policy" formControlName="cancellationPolicy"></label>
          <label>Room type<input placeholder="Standard, Deluxe, Family Suite" formControlName="roomType"></label>
          <div class="field-pair">
            <label>Max persons<input type="number" min="1" placeholder="2" formControlName="maxPersons"></label>
            <label>Max children<input type="number" min="0" placeholder="0" formControlName="maxChildren"></label>
          </div>
          <div class="contract-price-grid">
            <label>Seasonal price (THB)<input type="number" min="0" step="0.01" placeholder="Nov-Mar" formControlName="seasonalPrice"></label>
            <label>Season from<input type="date" formControlName="seasonalFrom"></label>
            <label>Season to<input type="date" formControlName="seasonalTo"></label>
            <label>Promotional price (THB)<input type="number" min="0" step="0.01" placeholder="Campaign rate" formControlName="promotionalPrice"></label>
            <label>Special price (THB)<input type="number" min="0" step="0.01" placeholder="Discounted rate" formControlName="specialPrice"></label>
            <label>Discount percent<input type="number" min="0" max="100" step="0.01" formControlName="discountPercent"></label>
          </div>
          <div class="room-draft-panel">
            <div class="section-title-row compact-title">
              <div>
                <p class="eyebrow">Room types</p>
                <h3>Build hotel room rates</h3>
              </div>
              <button type="button" class="secondary-action" (click)="addRoomDraft()" [disabled]="hotelForm.controls.roomType.invalid">Add room row</button>
            </div>
            <div class="compact-table" *ngIf="roomDrafts().length; else noRoomDrafts">
              <div *ngFor="let room of roomDrafts(); let index = index">
                <span>{{ room.roomType }} · {{ room.maxPersons }} pax · {{ room.maxChildren }} child</span>
                <small>Seasonal THB {{ room.seasonalPrice }} · Promo THB {{ room.promotionalPrice }} · Special THB {{ room.specialPrice }}</small>
                <button type="button" class="icon-action danger" (click)="removeRoomDraft(index)">Remove</button>
              </div>
            </div>
            <ng-template #noRoomDrafts>
              <p class="empty-state">Add each room type here before saving, for example Standard, Deluxe, and Family Suite.</p>
            </ng-template>
          </div>
          <button type="submit" class="primary-action" [disabled]="hotelForm.invalid">
            {{ editingHotelId() ? 'Save contract' : 'Add hotel contract' }}
          </button>
        </form>

        <form [formGroup]="hotelSearchForm" class="toolbar-grid labeled-form">
          <label>Hotel search<input placeholder="Search hotel/location" formControlName="query"></label>
          <label>City<select formControlName="cityId">
              <option [ngValue]="0">All cities</option>
              <option *ngFor="let city of cities()" [ngValue]="city.id">{{ city.name }}</option>
            </select></label>
          <label>Star<select formControlName="starRating">
              <option [ngValue]="0">All stars</option>
              <option *ngFor="let star of stars" [ngValue]="star">{{ star }} star</option>
            </select></label>
        </form>

        <div class="data-table inventory-table">
          <div class="table-row table-head hotel-row">
            <span>Hotel contract</span><span>City</span><span>Net room rate</span><span>Inclusions</span><span>Actions</span>
          </div>
          <div class="table-row hotel-row clickable-row" *ngFor="let hotel of pagedHotels()" [class.selected-row]="selectedCatalogHotel()?.id === hotel.id" (click)="selectCatalogHotel(hotel)">
            <span>
              <strong>{{ hotel.name }}</strong>
              <small>{{ hotel.starRating }} star · {{ hotel.location || 'No location' }}</small>
              <small *ngIf="selectedCatalogHotel()?.id === hotel.id">Address: {{ hotel.address || 'On request' }} · Policy: {{ hotel.cancellationPolicy || 'On request' }}</small>
              <small *ngIf="selectedCatalogHotel()?.id === hotel.id">Rooms: {{ roomSummary(hotel) }}</small>
            </span>
            <span>{{ hotel.cityName }}</span>
            <span>{{ hotelPriceLabel(hotel) }}</span>
            <span>{{ hotel.breakfastIncluded ? 'Breakfast' : 'No breakfast' }}</span>
            <span class="row-actions">
              <button *ngIf="isSuperAdmin()" class="icon-action edit-action" type="button" title="Edit hotel" [class.active-action]="editingHotelId() === hotel.id" (click)="$event.stopPropagation(); editHotel(hotel)">
                {{ editingHotelId() === hotel.id ? 'Editing' : 'Edit' }}
              </button>
              <button *ngIf="isSuperAdmin()" class="icon-action danger" type="button" title="Delete hotel" (click)="$event.stopPropagation(); deleteHotel(hotel)">Delete</button>
            </span>
          </div>
        </div>
        <div class="pagination-row">
          <button type="button" class="secondary-action" (click)="changeHotelPage(-1)" [disabled]="hotelPage() === 1">Prev</button>
          <span>Page {{ hotelPage() }} of {{ hotelPageCount() }}</span>
          <button type="button" class="secondary-action" (click)="changeHotelPage(1)" [disabled]="hotelPage() >= hotelPageCount()">Next</button>
        </div>
      </section>

      <section class="panel workspace-page" *ngIf="catalogSection() === 'TOURS'">
        <div class="section-title-row">
          <div>
            <p class="eyebrow">Tours</p>
            <h2>{{ editingTourId() ? 'Edit tour contract' : 'Add tour contract' }}</h2>
            <p class="muted">Keep supplier adult and child rates here; agent margin is applied during quote building.</p>
          </div>
          <button *ngIf="editingTourId()" class="secondary-action" type="button" (click)="cancelTourEdit()">Cancel edit</button>
        </div>
        <p class="edit-banner" *ngIf="editingTourId()">Editing mode is active. Update the contract details, then save or cancel.</p>
        <form [formGroup]="tourForm" (ngSubmit)="saveTour()" class="form-stack labeled-form">
          <label>City<select formControlName="cityId">
              <option [ngValue]="0">City</option>
              <option *ngFor="let city of cities()" [ngValue]="city.id">{{ city.name }}</option>
            </select></label>
          <label>Tour name<input placeholder="Tour name" formControlName="name"></label>
          <label>Description<input placeholder="Short itinerary or inclusion" formControlName="description"></label>
          <div class="field-pair">
            <label>Adult contract price (THB)<input type="number" min="0" step="0.01" placeholder="0.00" formControlName="adultPrice"></label>
            <label>Child contract price (THB)<input type="number" min="0" step="0.01" placeholder="0.00" formControlName="childPrice"></label>
          </div>
          <div class="field-pair">
            <label>Entry ticket only (THB)<input type="number" min="0" step="0.01" formControlName="entryTicketPrice"></label>
            <label>Ticket with shared pickup/drop (THB)<input type="number" min="0" step="0.01" formControlName="sharedTransferPrice"></label>
          </div>
          <div class="field-pair">
            <label>Ticket with private car (THB)<input type="number" min="0" step="0.01" formControlName="privateCarPrice"></label>
            <label>Entry time<input type="time" formControlName="entryTime"></label>
          </div>
          <label>Exit time<input type="time" formControlName="exitTime"></label>
          <label>Cancellation policy<input placeholder="Cancellation policy" formControlName="cancellationPolicy"></label>
          <button type="submit" class="primary-action" [disabled]="tourForm.invalid">
            {{ editingTourId() ? 'Save contract' : 'Add tour contract' }}
          </button>
        </form>

        <form [formGroup]="tourSearchForm" class="toolbar-grid labeled-form">
          <label>Tour search<input placeholder="Search tour" formControlName="query"></label>
          <label>City<select formControlName="cityId">
              <option [ngValue]="0">All cities</option>
              <option *ngFor="let city of cities()" [ngValue]="city.id">{{ city.name }}</option>
            </select></label>
        </form>

        <div class="data-table inventory-table">
          <div class="table-row table-head tour-row">
            <span>Tour contract</span><span>City</span><span>Adult net</span><span>Child net</span><span>Actions</span>
          </div>
          <div class="table-row tour-row clickable-row" *ngFor="let tour of pagedTours()" [class.selected-row]="selectedCatalogTour()?.id === tour.id" (click)="selectCatalogTour(tour)">
            <span>
              <strong>{{ tour.name }}</strong>
              <small>{{ tour.description || 'No description' }}</small>
              <small *ngIf="selectedCatalogTour()?.id === tour.id">Policy: {{ tour.cancellationPolicy || 'On request' }}</small>
            </span>
            <span>{{ tour.cityName }}</span>
            <span>Ticket THB {{ tour.entryTicketPrice }}</span>
            <span>Shared THB {{ tour.sharedTransferPrice }} · Private THB {{ tour.privateCarPrice }}</span>
            <span class="row-actions">
              <button *ngIf="isSuperAdmin()" class="icon-action edit-action" type="button" title="Edit tour" [class.active-action]="editingTourId() === tour.id" (click)="$event.stopPropagation(); editTour(tour)">
                {{ editingTourId() === tour.id ? 'Editing' : 'Edit' }}
              </button>
              <button *ngIf="isSuperAdmin()" class="icon-action danger" type="button" title="Delete tour" (click)="$event.stopPropagation(); deleteTour(tour)">Delete</button>
            </span>
          </div>
        </div>
        <div class="pagination-row">
          <button type="button" class="secondary-action" (click)="changeTourPage(-1)" [disabled]="tourPage() === 1">Prev</button>
          <span>Page {{ tourPage() }} of {{ tourPageCount() }}</span>
          <button type="button" class="secondary-action" (click)="changeTourPage(1)" [disabled]="tourPage() >= tourPageCount()">Next</button>
        </div>
      </section>

      <section class="panel workspace-page" *ngIf="catalogSection() === 'TRANSPORT'">
        <div class="section-title-row">
          <div>
            <p class="eyebrow">Transport</p>
            <h2>{{ editingTransportId() ? 'Edit transport contract' : 'Add transport contract' }}</h2>
            <p class="muted">Fixed transfers and hourly car contracts become searchable services for agents.</p>
          </div>
          <button *ngIf="editingTransportId()" class="secondary-action" type="button" (click)="cancelTransportEdit()">Cancel edit</button>
        </div>
        <p class="edit-banner" *ngIf="editingTransportId()">Editing mode is active. Update the service option, then save or cancel.</p>
        <form [formGroup]="transportForm" (ngSubmit)="saveTransport()" class="form-stack labeled-form">
          <label>City<select formControlName="cityId">
              <option [ngValue]="0">City</option>
              <option *ngFor="let city of cities()" [ngValue]="city.id">{{ city.name }}</option>
            </select></label>
          <label>Route name<input placeholder="Airport to hotel" formControlName="routeName"></label>
          <div class="field-pair">
            <label>From<input placeholder="Pickup point" formControlName="fromLocation"></label>
            <label>To<input placeholder="Drop-off point" formControlName="toLocation"></label>
          </div>
          <label>Vehicle type<input placeholder="Sedan, SUV, Van" formControlName="vehicleType"></label>
          <div class="field-pair">
            <label>Passengers<input type="number" min="1" placeholder="2" formControlName="passengerCapacity"></label>
            <label>Luggage<input type="number" min="0" placeholder="2" formControlName="luggageCapacity"></label>
          </div>
          <label>Duration option<input placeholder="One way, 3 hours, full day" formControlName="durationOption"></label>
          <label>Contract price (THB)<input type="number" min="0" step="0.01" placeholder="0.00" formControlName="price"></label>
          <label>Cancellation policy<input placeholder="Cancellation policy" formControlName="cancellationPolicy"></label>
          <button type="submit" class="primary-action" [disabled]="transportForm.invalid">
            {{ editingTransportId() ? 'Save contract' : 'Add transport contract' }}
          </button>
        </form>

        <form [formGroup]="transportSearchForm" class="toolbar-grid labeled-form">
          <label>Transport search<input placeholder="Search route/from/to" formControlName="query"></label>
          <label>City<select formControlName="cityId">
              <option [ngValue]="0">All cities</option>
              <option *ngFor="let city of cities()" [ngValue]="city.id">{{ city.name }}</option>
            </select></label>
        </form>

        <div class="data-table inventory-table">
          <div class="table-row table-head transport-row">
            <span>Transport contract</span><span>City</span><span>Vehicle</span><span>Net price</span><span>Actions</span>
          </div>
          <div class="table-row transport-row clickable-row" *ngFor="let transport of pagedTransports()" [class.selected-row]="selectedCatalogTransport()?.id === transport.id" (click)="selectCatalogTransport(transport)">
            <span>
              <strong>{{ transport.routeName }}</strong>
              <small>{{ transport.fromLocation }} to {{ transport.toLocation }}</small>
              <small *ngIf="selectedCatalogTransport()?.id === transport.id">Duration: {{ transport.durationOption || 'Transfer' }} · Policy: {{ transport.cancellationPolicy || 'On request' }}</small>
            </span>
            <span>{{ transport.cityName }}</span>
            <span>{{ transport.vehicleType }} · {{ transport.passengerCapacity }} pax · {{ transport.luggageCapacity }} bags</span>
            <span>THB {{ transport.price }}</span>
            <span class="row-actions">
              <button *ngIf="isSuperAdmin()" class="icon-action edit-action" type="button" title="Edit transport" [class.active-action]="editingTransportId() === transport.id" (click)="$event.stopPropagation(); editTransport(transport)">
                {{ editingTransportId() === transport.id ? 'Editing' : 'Edit' }}
              </button>
              <button *ngIf="isSuperAdmin()" class="icon-action danger" type="button" title="Delete transport" (click)="$event.stopPropagation(); deleteTransport(transport)">Delete</button>
            </span>
          </div>
        </div>
        <div class="pagination-row">
          <button type="button" class="secondary-action" (click)="changeTransportPage(-1)" [disabled]="transportPage() === 1">Prev</button>
          <span>Page {{ transportPage() }} of {{ transportPageCount() }}</span>
          <button type="button" class="secondary-action" (click)="changeTransportPage(1)" [disabled]="transportPage() >= transportPageCount()">Next</button>
        </div>
      </section>
    </main>
  `
})
export class CatalogComponent implements OnInit {
  private readonly fb = inject(FormBuilder);
  private readonly api = inject(ApiService);
  private readonly auth = inject(AuthService);

  readonly countries = signal<Country[]>([]);
  readonly cities = signal<City[]>([]);
  readonly hotels = signal<Hotel[]>([]);
  readonly tours = signal<Tour[]>([]);
  readonly transports = signal<Transport[]>([]);
  readonly coupons = signal<DiscountCoupon[]>([]);
  readonly message = signal('');
  readonly actionToast = signal('');
  readonly actionToastType = signal<'success' | 'error'>('success');
  readonly catalogSection = signal<CatalogSection>('HOTELS');
  readonly roomDrafts = signal<RoomDraft[]>([]);
  readonly stars = [3, 4, 5];
  readonly pageSize = 8;
  readonly hotelPage = signal(1);
  readonly tourPage = signal(1);
  readonly transportPage = signal(1);
  readonly editingHotelId = signal<number | null>(null);
  readonly editingTourId = signal<number | null>(null);
  readonly editingTransportId = signal<number | null>(null);
  readonly selectedCatalogHotel = signal<Hotel | null>(null);
  readonly selectedCatalogTour = signal<Tour | null>(null);
  readonly selectedCatalogTransport = signal<Transport | null>(null);
  private toastTimer: ReturnType<typeof setTimeout> | null = null;

  readonly countryForm = this.fb.nonNullable.group({
    name: ['', Validators.required],
    isoCode: ['']
  });

  readonly cityForm = this.fb.nonNullable.group({
    countryId: [0, Validators.min(1)],
    name: ['', Validators.required]
  });

  readonly hotelSearchForm = this.fb.nonNullable.group({
    query: [''],
    cityId: [0],
    starRating: [0]
  });

  readonly tourSearchForm = this.fb.nonNullable.group({
    query: [''],
    cityId: [0]
  });

  readonly transportSearchForm = this.fb.nonNullable.group({
    query: [''],
    cityId: [0]
  });

  readonly couponForm = this.fb.nonNullable.group({
    code: ['', Validators.required],
    description: [''],
    discountAmount: [0, Validators.min(0)],
    discountPercent: [0, Validators.min(0)],
    validFrom: [''],
    validTo: [''],
    active: [true]
  });

  readonly hotelForm = this.fb.nonNullable.group({
    cityId: [0, Validators.min(1)],
    name: ['', Validators.required],
    location: [''],
    address: [''],
    starRating: [4, [Validators.min(1), Validators.max(5)]],
    breakfastIncluded: [true],
    childPolicy: [''],
    extraBedPolicy: [''],
    cancellationPolicy: [''],
    roomType: ['Standard', Validators.required],
    maxPersons: [2, Validators.min(1)],
    maxChildren: [0, Validators.min(0)],
    currency: ['THB', Validators.required],
    seasonalPrice: [0, Validators.min(0)],
    seasonalFrom: [''],
    seasonalTo: [''],
    promotionalPrice: [0, Validators.min(0)],
    specialPrice: [0, Validators.min(0)],
    discountPercent: [0, Validators.min(0)]
  });

  readonly tourForm = this.fb.nonNullable.group({
    cityId: [0, Validators.min(1)],
    name: ['', Validators.required],
    description: [''],
    currency: ['THB', Validators.required],
    adultPrice: [0, Validators.min(0)],
    childPrice: [0, Validators.min(0)],
    entryTicketPrice: [0, Validators.min(0)],
    sharedTransferPrice: [0, Validators.min(0)],
    privateCarPrice: [0, Validators.min(0)],
    entryTime: [''],
    exitTime: [''],
    cancellationPolicy: ['']
  });

  readonly transportForm = this.fb.nonNullable.group({
    cityId: [0, Validators.min(1)],
    routeName: ['', Validators.required],
    fromLocation: ['', Validators.required],
    toLocation: ['', Validators.required],
    vehicleType: ['Sedan', Validators.required],
    passengerCapacity: [2, Validators.min(1)],
    luggageCapacity: [2, Validators.min(0)],
    durationOption: ['One way'],
    currency: ['THB', Validators.required],
    price: [0, Validators.min(0)],
    cancellationPolicy: ['']
  });

  ngOnInit(): void {
    this.load();
    this.hotelSearchForm.valueChanges.subscribe(() => this.hotelPage.set(1));
    this.tourSearchForm.valueChanges.subscribe(() => this.tourPage.set(1));
    this.transportSearchForm.valueChanges.subscribe(() => this.transportPage.set(1));
  }

  setCatalogSection(section: CatalogSection): void {
    this.catalogSection.set(section);
    this.showToast(`${section.toLowerCase().replace('_', ' ')} workspace opened.`, 'success');
  }

  load(): void {
    forkJoin({
      countries: this.api.countries(),
      cities: this.api.cities(),
      hotels: this.api.hotels(),
      tours: this.api.tours(),
      transports: this.api.transports(),
      coupons: this.api.coupons(true)
    }).subscribe((data) => {
      this.countries.set(data.countries);
      this.cities.set(data.cities);
      this.hotels.set(data.hotels);
      this.tours.set(data.tours);
      this.transports.set(data.transports);
      this.coupons.set(data.coupons);
    });
  }

  createCountry(): void {
    this.api.createCountry(this.countryForm.getRawValue()).subscribe(() => {
      this.countryForm.reset({ name: '', isoCode: '' });
      this.done('Country added.');
    });
  }

  createCity(): void {
    this.api.createCity(this.cityForm.getRawValue()).subscribe(() => {
      this.cityForm.patchValue({ name: '' });
      this.done('City added.');
    });
  }

  createCoupon(): void {
    this.api.createCoupon(this.couponForm.getRawValue()).subscribe(() => {
      this.couponForm.reset({ code: '', description: '', discountAmount: 0, discountPercent: 0, validFrom: '', validTo: '', active: true });
      this.done('Coupon created.');
    });
  }

  addRoomDraft(): void {
    const value = this.hotelForm.getRawValue();
    const draft: RoomDraft = {
      roomType: value.roomType,
      maxPersons: value.maxPersons,
      maxChildren: value.maxChildren,
      seasonalPrice: value.seasonalPrice,
      seasonalFrom: value.seasonalFrom || null,
      seasonalTo: value.seasonalTo || null,
      promotionalPrice: value.promotionalPrice,
      specialPrice: value.specialPrice,
      discountPercent: value.discountPercent
    };
    this.roomDrafts.update((rooms) => [...rooms, draft]);
    this.hotelForm.patchValue({
      roomType: 'Standard',
      maxPersons: 2,
      maxChildren: 0,
      seasonalPrice: 0,
      seasonalFrom: '',
      seasonalTo: '',
      promotionalPrice: 0,
      specialPrice: 0,
      discountPercent: 0
    });
    this.showToast(`${draft.roomType} room row added. Save the hotel contract when all rooms are ready.`, 'success');
  }

  removeRoomDraft(index: number): void {
    this.roomDrafts.update((rooms) => rooms.filter((_, roomIndex) => roomIndex !== index));
    this.showToast('Room row removed.', 'success');
  }

  saveHotel(): void {
    const request = this.hotelRequest();
    const editingId = this.editingHotelId();
    const action = editingId ? this.api.updateHotel(editingId, request) : this.api.createHotel(request);
    action.subscribe(() => {
      this.cancelHotelEdit();
      this.done(editingId ? 'Hotel updated.' : 'Hotel added.');
    });
  }

  saveTour(): void {
    const request = this.tourForm.getRawValue();
    const editingId = this.editingTourId();
    const action = editingId ? this.api.updateTour(editingId, request) : this.api.createTour(request);
    action.subscribe(() => {
      this.cancelTourEdit();
      this.done(editingId ? 'Tour updated.' : 'Tour added.');
    });
  }

  saveTransport(): void {
    const request = this.transportForm.getRawValue();
    const editingId = this.editingTransportId();
    const action = editingId ? this.api.updateTransport(editingId, request) : this.api.createTransport(request);
    action.subscribe(() => {
      this.cancelTransportEdit();
      this.done(editingId ? 'Transport updated.' : 'Transport added.');
    });
  }

  editHotel(hotel: Hotel): void {
    const room = hotel.rooms[0];
    const price = room?.prices[0];
    this.editingHotelId.set(hotel.id);
    this.selectedCatalogHotel.set(hotel);
    this.catalogSection.set('HOTELS');
    this.roomDrafts.set(hotel.rooms.map((hotelRoom) => {
      const seasonal = hotelRoom.prices.find((candidate) => candidate.priceType === 'SEASONAL') || hotelRoom.prices[0];
      return {
        roomType: hotelRoom.roomType,
        maxPersons: hotelRoom.maxPersons,
        maxChildren: hotelRoom.maxChildren,
        seasonalPrice: Number(seasonal?.pricePerNight || 0),
        seasonalFrom: seasonal?.validFrom || null,
        seasonalTo: seasonal?.validTo || null,
        promotionalPrice: Number(hotelRoom.prices.find((candidate) => candidate.priceType === 'PROMOTIONAL')?.pricePerNight || 0),
        specialPrice: Number(hotelRoom.prices.find((candidate) => candidate.priceType === 'SPECIAL')?.pricePerNight || 0),
        discountPercent: Number(seasonal?.discountPercent || 0)
      };
    }));
    this.hotelForm.patchValue({
      cityId: hotel.cityId,
      name: hotel.name,
      location: hotel.location || '',
      address: hotel.address || '',
      starRating: hotel.starRating,
      breakfastIncluded: hotel.breakfastIncluded,
      childPolicy: hotel.childPolicy || '',
      extraBedPolicy: hotel.extraBedPolicy || '',
      cancellationPolicy: hotel.cancellationPolicy || '',
      roomType: room?.roomType || 'Standard',
      maxPersons: room?.maxPersons || 2,
      maxChildren: room?.maxChildren || 0,
      currency: 'THB',
      seasonalPrice: Number(price?.pricePerNight || 0),
      seasonalFrom: price?.validFrom || '',
      seasonalTo: price?.validTo || '',
      promotionalPrice: Number(room?.prices.find((candidate) => candidate.priceType === 'PROMOTIONAL')?.pricePerNight || 0),
      specialPrice: Number(room?.prices.find((candidate) => candidate.priceType === 'SPECIAL')?.pricePerNight || 0),
      discountPercent: Number(price?.discountPercent || 0)
    });
    this.showToast(`Editing ${hotel.name}. The contract form is ready above.`, 'success');
  }

  selectCatalogHotel(hotel: Hotel): void {
    this.selectedCatalogHotel.set(this.selectedCatalogHotel()?.id === hotel.id ? null : hotel);
  }

  selectCatalogTour(tour: Tour): void {
    this.selectedCatalogTour.set(this.selectedCatalogTour()?.id === tour.id ? null : tour);
  }

  selectCatalogTransport(transport: Transport): void {
    this.selectedCatalogTransport.set(this.selectedCatalogTransport()?.id === transport.id ? null : transport);
  }

  editTour(tour: Tour): void {
    this.editingTourId.set(tour.id);
    this.selectedCatalogTour.set(tour);
    this.tourForm.patchValue({
      cityId: tour.cityId,
      name: tour.name,
      description: tour.description || '',
      currency: 'THB',
      adultPrice: Number(tour.adultPrice),
      childPrice: Number(tour.childPrice),
      entryTicketPrice: Number(tour.entryTicketPrice || tour.adultPrice),
      sharedTransferPrice: Number(tour.sharedTransferPrice || tour.adultPrice),
      privateCarPrice: Number(tour.privateCarPrice || tour.adultPrice),
      entryTime: tour.entryTime || '',
      exitTime: tour.exitTime || '',
      cancellationPolicy: tour.cancellationPolicy || ''
    });
    this.showToast(`Editing ${tour.name}. The contract form is ready above.`, 'success');
  }

  editTransport(transport: Transport): void {
    this.editingTransportId.set(transport.id);
    this.selectedCatalogTransport.set(transport);
    this.transportForm.patchValue({
      cityId: transport.cityId,
      routeName: transport.routeName,
      fromLocation: transport.fromLocation,
      toLocation: transport.toLocation,
      vehicleType: transport.vehicleType,
      passengerCapacity: transport.passengerCapacity,
      luggageCapacity: transport.luggageCapacity,
      durationOption: transport.durationOption || '',
      currency: 'THB',
      price: Number(transport.price),
      cancellationPolicy: transport.cancellationPolicy || ''
    });
    this.showToast(`Editing ${transport.routeName}. The contract form is ready above.`, 'success');
  }

  cancelHotelEdit(): void {
    this.editingHotelId.set(null);
    this.roomDrafts.set([]);
    this.hotelForm.reset({
      cityId: 0,
      name: '',
      location: '',
      address: '',
      starRating: 4,
      breakfastIncluded: true,
      childPolicy: '',
      extraBedPolicy: '',
      cancellationPolicy: '',
      roomType: 'Standard',
      maxPersons: 2,
      maxChildren: 0,
      currency: 'THB',
      seasonalPrice: 0,
      seasonalFrom: '',
      seasonalTo: '',
      promotionalPrice: 0,
      specialPrice: 0,
      discountPercent: 0
    });
  }

  cancelTourEdit(): void {
    this.editingTourId.set(null);
    this.tourForm.reset({
      cityId: 0,
      name: '',
      description: '',
      currency: 'THB',
      adultPrice: 0,
      childPrice: 0,
      entryTicketPrice: 0,
      sharedTransferPrice: 0,
      privateCarPrice: 0,
      entryTime: '',
      exitTime: '',
      cancellationPolicy: ''
    });
  }

  cancelTransportEdit(): void {
    this.editingTransportId.set(null);
    this.transportForm.reset({
      cityId: 0,
      routeName: '',
      fromLocation: '',
      toLocation: '',
      vehicleType: 'Sedan',
      passengerCapacity: 2,
      luggageCapacity: 2,
      durationOption: 'One way',
      currency: 'THB',
      price: 0,
      cancellationPolicy: ''
    });
  }

  deleteCountry(country: Country): void {
    this.api.deleteCountry(country.id).subscribe(() => this.done('Country deleted.'));
  }

  deleteCity(city: City): void {
    this.api.deleteCity(city.id).subscribe(() => this.done('City deleted.'));
  }

  deleteHotel(hotel: Hotel): void {
    this.api.deleteHotel(hotel.id).subscribe(() => this.done('Hotel deleted.'));
  }

  deleteTour(tour: Tour): void {
    this.api.deleteTour(tour.id).subscribe(() => this.done('Tour deleted.'));
  }

  deleteTransport(transport: Transport): void {
    this.api.deleteTransport(transport.id).subscribe(() => this.done('Transport deleted.'));
  }

  pagedHotels(): Hotel[] {
    return this.page(this.filteredHotels(), this.hotelPage());
  }

  pagedTours(): Tour[] {
    return this.page(this.filteredTours(), this.tourPage());
  }

  pagedTransports(): Transport[] {
    return this.page(this.filteredTransports(), this.transportPage());
  }

  hotelPageCount(): number {
    return this.pageCount(this.filteredHotels().length);
  }

  tourPageCount(): number {
    return this.pageCount(this.filteredTours().length);
  }

  transportPageCount(): number {
    return this.pageCount(this.filteredTransports().length);
  }

  changeHotelPage(delta: number): void {
    this.hotelPage.set(Math.min(Math.max(this.hotelPage() + delta, 1), this.hotelPageCount()));
  }

  changeTourPage(delta: number): void {
    this.tourPage.set(Math.min(Math.max(this.tourPage() + delta, 1), this.tourPageCount()));
  }

  changeTransportPage(delta: number): void {
    this.transportPage.set(Math.min(Math.max(this.transportPage() + delta, 1), this.transportPageCount()));
  }

  hotelPriceLabel(hotel: Hotel): string {
    const room = hotel.rooms[0];
    const price = room?.prices[0];
    return room && price ? `${room.roomType} - THB ${price.pricePerNight}/night` : 'No room price';
  }

  roomSummary(hotel: Hotel): string {
    return hotel.rooms.map((room) => `${room.roomType} THB ${room.prices[0]?.pricePerNight || 0}`).join(' · ') || 'No room types';
  }

  isSuperAdmin(): boolean {
    return this.auth.hasAnyRole(['SUPER_ADMIN']);
  }

  private filteredHotels(): Hotel[] {
    const value = this.hotelSearchForm.getRawValue();
    const query = value.query.trim().toLowerCase();
    return this.hotels().filter((hotel) =>
      (!value.cityId || hotel.cityId === value.cityId) &&
      (!value.starRating || hotel.starRating === value.starRating) &&
      (!query || [hotel.name, hotel.cityName, hotel.location || '', hotel.address || ''].join(' ').toLowerCase().includes(query))
    );
  }

  private filteredTours(): Tour[] {
    const value = this.tourSearchForm.getRawValue();
    const query = value.query.trim().toLowerCase();
    return this.tours().filter((tour) =>
      (!value.cityId || tour.cityId === value.cityId) &&
      (!query || [tour.name, tour.cityName, tour.description || ''].join(' ').toLowerCase().includes(query))
    );
  }

  private filteredTransports(): Transport[] {
    const value = this.transportSearchForm.getRawValue();
    const query = value.query.trim().toLowerCase();
    return this.transports().filter((transport) =>
      (!value.cityId || transport.cityId === value.cityId) &&
      (!query || [transport.routeName, transport.cityName, transport.fromLocation, transport.toLocation, transport.vehicleType].join(' ').toLowerCase().includes(query))
    );
  }

  private page<T>(items: T[], currentPage: number): T[] {
    const safePage = Math.min(Math.max(currentPage, 1), this.pageCount(items.length));
    const start = (safePage - 1) * this.pageSize;
    return items.slice(start, start + this.pageSize);
  }

  private pageCount(total: number): number {
    return Math.max(1, Math.ceil(total / this.pageSize));
  }

  private hotelRequest(): unknown {
    const value = this.hotelForm.getRawValue();
    const rooms = this.roomDrafts().length ? this.roomDrafts() : [{
      roomType: value.roomType,
      maxPersons: value.maxPersons,
      maxChildren: value.maxChildren,
      seasonalPrice: value.seasonalPrice,
      seasonalFrom: value.seasonalFrom || null,
      seasonalTo: value.seasonalTo || null,
      promotionalPrice: value.promotionalPrice,
      specialPrice: value.specialPrice,
      discountPercent: value.discountPercent
    }];
    return {
      cityId: value.cityId,
      name: value.name,
      location: value.location,
      address: value.address,
      starRating: value.starRating,
      breakfastIncluded: value.breakfastIncluded,
      childPolicy: value.childPolicy,
      extraBedPolicy: value.extraBedPolicy,
      cancellationPolicy: value.cancellationPolicy,
      rooms: rooms.map((room) => ({
        roomType: room.roomType,
        maxPersons: room.maxPersons,
        maxChildren: room.maxChildren,
        extraBedAvailable: true,
        prices: [
          {
            currency: 'THB',
            pricePerNight: room.seasonalPrice,
            priceType: 'SEASONAL',
            label: 'Seasonal',
            discountPercent: room.discountPercent,
            validFrom: room.seasonalFrom,
            validTo: room.seasonalTo
          },
          {
            currency: 'THB',
            pricePerNight: room.promotionalPrice,
            priceType: 'PROMOTIONAL',
            label: 'Promotional',
            discountPercent: room.discountPercent,
            validFrom: null,
            validTo: null
          },
          {
            currency: 'THB',
            pricePerNight: room.specialPrice,
            priceType: 'SPECIAL',
            label: 'Special',
            discountPercent: room.discountPercent,
            validFrom: null,
            validTo: null
          }
        ].filter((price) => Number(price.pricePerNight) > 0)
      }))
    };
  }

  private done(message: string): void {
    this.showToast(message, 'success');
    this.load();
  }

  private showToast(message: string, type: 'success' | 'error'): void {
    this.message.set(message);
    this.actionToastType.set(type);
    this.actionToast.set(message);
    if (this.toastTimer) {
      clearTimeout(this.toastTimer);
    }
    this.toastTimer = setTimeout(() => this.actionToast.set(''), 2600);
  }
}
