
export type ResourceType = "EQUIPMENT" | "CONSUMABLE";

export interface EquipmentAttributes {
  category: string;
  brand?: string;
  model?: string;
  equipmentCondition?: "NEW" | "EXCELLENT" | "GOOD" | "FAIR" | "POOR" | "DAMAGED";
  status?: "AVAILABLE" | "RENTED" | "MAINTENANCE" | "INACTIVE";
  rentalPrice?: number;
  totalQuantity?: number;
}

export interface ConsumableAttributes {
  category: string;
  stockQuantity?: number;
  reorderLevel?: number;
  unitPrice?: number;
  unit?: string;
  expiryDate?: string;
  status?: "ACTIVE" | "INACTIVE";
}

export interface ResourceResponse {
  id: string;
  resourceType: ResourceType;
  providerId: string;
  name: string;
  description: string;
  status: string;
  attributes: Record<string, unknown>;
  createdAt: string;
  updatedAt: string;
}

export interface ResourceRequest {
  resourceType: ResourceType;
  name: string;
  description?: string;
  attributes: Record<string, unknown>;
}

export interface PaginationMetadata {
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
  hasNext: boolean;
  hasPrevious: boolean;
}

export interface PageResponse<T> {
  data: T[];
  pagination: PaginationMetadata;
}
