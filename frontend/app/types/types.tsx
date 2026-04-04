export type FormStatus =
  | { type: "idle" }
  | { type: "loading" }
  | { type: "success"; message: string }
  | { type: "error"; message: string };

export type Product = {
  id: number;
  name: string;
  categoryName: string;
  brandName: string;
  typeNames: string[];
  description: string;
  price: number;
  imageUrl: string;
};

export type FilterOption = {
  id: string;
  label: string;
  values: FilterValue[];
  type: "select" | "range" | "checkbox";
  min?: number;
  max?: number;
};

export type FilterValue = {
  value: string;
  label: string;
  count: number;
};

export type ProductImageDTO = {
  id: number;
  imageUrl: string;
  displayOrder: number;
  isPrimary: boolean;
};

export type WeightDTO = {
  grams: number;
  kilograms: number;
  pounds: number;
  ounces: number;
};

export type DimensionsDTO = {
  lengthMm: number;
  widthMm: number;
  heightMm: number;
  lengthCm: number;
  widthCm: number;
  heightCm: number;
  lengthInches: number;
  widthInches: number;
  heightInches: number;
};

export type FetchProductDTO = {
  id: number;
  name: string;
  brandName: string;
  categoryName: string;
  productTypeNames: string[];
  price: number;
  images: ProductImageDTO[];
  description: string;
  rating?: number;
  reviewCount?: number;
  inStock?: boolean;
  weight?: WeightDTO;
  dimensions?: DimensionsDTO;
  // Backwards-compatible optional fields used by some pages/tests
  originalPrice?: number;
  longDescription?: string;
  specifications?: Record<string, any>;
};

export type Page<T> = {
  content: T[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
  first: boolean;
  last: boolean;
  empty?: boolean;
};

export type ProductCategoryDTO = {
  id: number;
  name: string;
  slug: string;
  createdAt?: string;
};

export type ProductSearchParams = {
  query?: string;
  categoryId?: string;
  brandId?: string;
  typeIds?: string;
  minPrice?: string;
  maxPrice?: string;
  minWeight?: string;
  maxWeight?: string;
  inStock?: string;
  sort?: string;
  page?: string;
  pageSize?: string;
  [key: string]: string | string[] | undefined;
};

export type Order = {
  id: number;
  orderNumber: string;
  user?: {
    id: number;
  };
  guestEmail?: string;
  items: OrderItem[];
  status: OrderStatus;
  subtotal: number;
  shippingCost: number;
  taxAmount: number;
  totalAmount: number;
  shippingFirstName: string;
  shippingLastName: string;
  shippingAddress1: string;
  shippingAddress2?: string;
  shippingCity: string;
  shippingState?: string;
  shippingPostalCode: string;
  shippingCountry: string;
  shippingPhone?: string;
  billingFirstName?: string;
  billingLastName?: string;
  billingAddress1?: string;
  billingAddress2?: string;
  billingCity?: string;
  billingState?: string;
  billingPostalCode?: string;
  billingCountry?: string;
  paymentIntentId?: string;
  paymentMethod?: string;
  paidAt?: string; // ISO date string
  trackingNumber?: string;
  shippingCarrier?: string;
  shippedAt?: string;
  deliveredAt?: string;
  createdAt: string;
  updatedAt: string;
  customerNotes?: string;
  adminNotes?: string;
  paymentTransactions?: PaymentTransaction[];
};

export enum OrderStatus {
  PENDING, // Order created, awaiting payment
  PAID,
  PROCESSING,
  SHIPPED,
  DELIVERED,
  FAILED,
  CANCELLED,
  REFUNDED
}

export type OrderItem = {
  id: string;
  order?: Order;
  product?: Product;
  productName?: string;
  productSku?: string;
  quantity?: number;
  unitPrice?: number;
  lineTotal?: number;
}

export type PaymentTransaction = {
  id: number;
  orderId?: number;
  transactionId: string;
  amount: number;
  currency: string;
  status: PaymentStatus;
  paymentMethod: string;
  createdAt: string;
}

export enum PaymentStatus {
  PENDING,
  COMPLETED,
  FAILED,
  REFUNDED,
  PARTIALLY_REFUNDED
}

export interface ShippingAddress {
  firstName: string;
  lastName: string;
  street: string;
  houseNumber: string;
  buildingUnit?: string;
  municipality: string;
  county: string;
  postalCode: string;
  country: string;
  phone?: string;
}

export interface User {
  id: number;
  email: string;
  authType?: "PASSWORD" | "OAUTH";
  name?: string;
  shippingAddress?: ShippingAddress;
  billingAddress?: ShippingAddress;
  twoFactorStatus?: TwoFactorStatus;
  emailVerified?: boolean;
}

export type TwoFactorStatus = "DISABLED" | "ENABLED" | "PENDING";
