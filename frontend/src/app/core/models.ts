/** API contract (matches backend DTOs — Jackson camelCase). */

export interface User {
  id: string;
  email: string;
  fullName: string;
  roles: string[];
  createdAt: string;
}

export interface AuthResponse {
  accessToken: string;
  refreshToken: string;
  accessTokenTtlSeconds: number;
  user: User;
}

export interface Category {
  id: string;
  slug: string;
  name: string;
  description: string | null;
  commissionRatePct: number;
  position: number;
}

export type DeliveryType = 'FILE' | 'LICENSE_KEY';
export type ProductStatus =
  | 'DRAFT' | 'PENDING_REVIEW' | 'ACTIVE' | 'REJECTED' | 'DELISTED' | 'ARCHIVED';

export interface ProductSummary {
  id: string;
  title: string;
  slug: string;
  summary: string | null;
  priceAmount: number;
  currency: string;
  deliveryType: DeliveryType;
  categorySlug: string;
  categoryName: string;
  storeName: string;
  storeSlug: string;
  status: ProductStatus;
  createdAt: string;
}

export interface ProductDetail extends ProductSummary {
  description: string;
  storeTagline: string | null;
  rejectionReason: string | null;
  availableLicenseCount: number;
  hasDeliverableFile: boolean;
}

export interface Page<T> {
  content: T[];
  totalElements: number;
  totalPages: number;
  number: number;
  size: number;
  first: boolean;
  last: boolean;
}

export interface CartItem {
  itemId: string;
  productId: string;
  title: string;
  unitPrice: number;
  quantity: number;
  lineTotal: number;
  storeName: string;
  storeSlug: string;
  deliveryType: DeliveryType;
}

export interface CartStoreGroup {
  storeName: string;
  storeSlug: string;
  subtotal: number;
}

export interface Cart {
  cartId: string;
  items: CartItem[];
  subtotalAmount: number;
  currency: string;
  storeGroups: CartStoreGroup[];
  itemCount: number;
}

export interface SellerProfile {
  id: string;
  displayName: string;
  status: 'PENDING_REVIEW' | 'VERIFIED' | 'REJECTED' | 'SUSPENDED';
  rejectionReason: string | null;
  subscriptionPlan: 'STARTER' | 'PRO' | 'BUSINESS';
  verifiedAt: string | null;
  createdAt: string;
}

export interface Store {
  id: string;
  name: string;
  slug: string;
  tagline: string | null;
  description: string | null;
  status: 'ACTIVE' | 'SUSPENDED';
  createdAt: string;
}

export interface Inventory {
  available: number;
  reserved: number;
  sold: number;
  disabled: number;
}

export interface AssetDto {
  id: string;
  assetType: 'DELIVERABLE' | 'PREVIEW';
  originalFilename: string;
  mimeType: string;
  bytesSize: number;
  checksumSha256: string;
  antivirusStatus: 'PENDING' | 'CLEAN' | 'INFECTED';
}

export interface ApiError {
  timestamp: string;
  status: number;
  code: string;
  message: string;
  fieldErrors?: Record<string, string>;
}

export const CATEGORY_ICONS: Record<string, string> = {
  'software-licenses': '🔐',
  'gaming': '🎮',
  'ebooks-templates': '📘',
  'online-courses': '🎓',
  'ai-tools': '🤖',
  'digital-subscriptions': '💳',
};
