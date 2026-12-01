export type CreativeSpaceType = "DARKROOM" | "STUDIO";

export type AvailabilityStatus =
  | "AVAILABLE"
  | "UNAVAILABLE"
  | "MAINTENANCE";

export type CreativeSpaceStatus = string;

export interface CreativeSpaceFormData {
  name: string;
  description?: string | null;
  address: string;
  latitude?: number | null;
  longitude?: number | null;
  capacity: number;
  areaSqm?: number | null;
  hourlyPrice: number;
  spaceType: CreativeSpaceType;
  dimensions: string;
  artisticStyle?: string | null;
  lighting?: string | null;
  ventilation?: string | null;
  acoustics?: string | null;
  amenities?: string[];
  operatingHours?: Record<string, unknown> | null;
  policies?: string | null;
  images?: string[];
  availabilityStatus?: AvailabilityStatus | null;
}

export interface CreativeSpace extends CreativeSpaceFormData {
  id: string;
  providerId: string;
  status: CreativeSpaceStatus;
  createdAt: string;
  updatedAt: string;
}

export interface CreativeSpacePage {
  content: CreativeSpace[];
  totalElements: number;
  totalPages: number;
  number: number;
  size: number;
}
