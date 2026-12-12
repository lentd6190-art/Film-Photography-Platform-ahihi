
import { resourceService } from "@/services/resource.service";
import type {
  ResourceRequest,
  ResourceResponse,
  ResourceType,
} from "@/types/resource";
import type {
  Consumable,
  ConsumableFormData,
  Equipment,
  EquipmentFormData,
  StockMovement,
  StockMovementType,
} from "@/types/provider-inventory";

const EQUIPMENT_METADATA_KEY = "fpp70-equipment-metadata";
const CONSUMABLE_METADATA_KEY = "fpp70-consumable-metadata";

type EquipmentMetadata = Partial<
  Pick<
    Equipment,
    | "maintenanceStatus"
    | "maintenanceNote"
    | "lastMaintenanceDate"
    | "nextMaintenanceDate"
    | "relatedCreativeSpaceId"
    | "images"
    | "packageCompatibility"
  >
>;

type ConsumableMetadata = Partial<
  Pick<
    Consumable,
    "relatedServiceIds" | "packageCompatibility" | "stockMovements"
  >
>;

type ApiError = {
  response?: {
    status?: number;
  };
};

function readMetadata<T>(key: string): Record<string, T> {
  if (typeof window === "undefined") return {};

  try {
    const raw = localStorage.getItem(key);
    if (!raw) return {};

    const parsed: unknown = JSON.parse(raw);

    if (
      parsed !== null &&
      typeof parsed === "object" &&
      !Array.isArray(parsed)
    ) {
      return parsed as Record<string, T>;
    }
  } catch {
    // Bỏ qua metadata lỗi định dạng.
  }

  return {};
}

function saveMetadata<T>(key: string, id: string, metadata: T): void {
  if (typeof window === "undefined") return;

  const items = readMetadata<T>(key);
  items[id] = metadata;
  localStorage.setItem(key, JSON.stringify(items));
}

function removeMetadata(key: string, id: string): void {
  if (typeof window === "undefined") return;

  const items = readMetadata<unknown>(key);
  delete items[id];
  localStorage.setItem(key, JSON.stringify(items));
}

function createId(): string {
  return crypto.randomUUID();
}

function asString(value: unknown, fallback = ""): string {
  return typeof value === "string" ? value : fallback;
}

function asNumber(value: unknown, fallback = 0): number {
  const result = Number(value);
  return Number.isFinite(result) ? result : fallback;
}

function isEquipmentCondition(
  value: unknown,
): Equipment["condition"] {
  const allowed: Equipment["condition"][] = [
    "NEW",
    "EXCELLENT",
    "GOOD",
    "FAIR",
    "POOR",
    "DAMAGED",
  ];

  return allowed.includes(value as Equipment["condition"])
    ? (value as Equipment["condition"])
    : "GOOD";
}

function isEquipmentStatus(
  value: unknown,
): Equipment["status"] {
  const allowed: Equipment["status"][] = [
    "AVAILABLE",
    "RENTED",
    "MAINTENANCE",
    "INACTIVE",
  ];

  return allowed.includes(value as Equipment["status"])
    ? (value as Equipment["status"])
    : "AVAILABLE";
}

function isConsumableStatus(
  value: unknown,
): Consumable["status"] {
  return value === "INACTIVE" ? "INACTIVE" : "ACTIVE";
}

function getAttributes(
  resource: ResourceResponse,
): Record<string, unknown> {
  return resource.attributes ?? {};
}

function validateName(name: string, label: string): string {
  const value = name.trim();

  if (!value) {
    throw new Error(`Vui lòng nhập ${label}.`);
  }

  return value;
}

function validateNonNegativeNumber(
  value: number,
  label: string,
): void {
  if (!Number.isFinite(value) || value < 0) {
    throw new Error(`${label} phải là số hợp lệ và không âm.`);
  }
}

function validateNonNegativeInteger(
  value: number,
  label: string,
): void {
  if (!Number.isSafeInteger(value) || value < 0) {
    throw new Error(`${label} phải là số nguyên không âm.`);
  }
}

function mapEquipment(resource: ResourceResponse): Equipment {
  const attributes = getAttributes(resource);
  const metadata =
    readMetadata<EquipmentMetadata>(EQUIPMENT_METADATA_KEY)[resource.id] ??
    {};

  return {
    id: resource.id,
    name: resource.name,
    category: asString(attributes.category),
    description: resource.description ?? "",
    brand: asString(attributes.brand),
    model: asString(attributes.model),
    condition: isEquipmentCondition(attributes.equipmentCondition),
    status: isEquipmentStatus(resource.status || attributes.status),
    rentalPrice: asNumber(attributes.rentalPrice),
    maintenanceStatus: metadata.maintenanceStatus ?? "NOT_REQUIRED",
    maintenanceNote: metadata.maintenanceNote ?? "",
    lastMaintenanceDate: metadata.lastMaintenanceDate ?? "",
    nextMaintenanceDate: metadata.nextMaintenanceDate ?? "",
    relatedCreativeSpaceId: metadata.relatedCreativeSpaceId ?? "",
    images: metadata.images ?? [],
    packageCompatibility: metadata.packageCompatibility ?? [],
    createdAt: resource.createdAt,
    updatedAt: resource.updatedAt,
  };
}

function mapConsumable(resource: ResourceResponse): Consumable {
  const attributes = getAttributes(resource);
  const metadata =
    readMetadata<ConsumableMetadata>(CONSUMABLE_METADATA_KEY)[resource.id] ??
    {};

  return {
    id: resource.id,
    name: resource.name,
    category: asString(attributes.category),
    description: resource.description ?? "",
    stockQuantity: asNumber(attributes.stockQuantity),
    reorderLevel: asNumber(attributes.reorderLevel),
    unitPrice: asNumber(attributes.unitPrice),
    unit: asString(attributes.unit, "unit"),
    expiryDate: asString(attributes.expiryDate),
    status: isConsumableStatus(resource.status || attributes.status),
    relatedServiceIds: metadata.relatedServiceIds ?? [],
    packageCompatibility: metadata.packageCompatibility ?? [],
    stockMovements: metadata.stockMovements ?? [],
    createdAt: resource.createdAt,
    updatedAt: resource.updatedAt,
  };
}

function equipmentRequest(data: EquipmentFormData): ResourceRequest {
  const name = validateName(data.name, "tên thiết bị");
  const category = validateName(data.category, "danh mục thiết bị");

  validateNonNegativeNumber(data.rentalPrice, "Giá thuê");

  return {
    resourceType: "EQUIPMENT",
    name,
    description: data.description ?? "",
    attributes: {
      category,
      brand: data.brand ?? "",
      model: data.model ?? "",
      equipmentCondition: data.condition,
      status: data.status,
      rentalPrice: data.rentalPrice,
      totalQuantity: 1,
    },
  };
}

function consumableRequest(data: ConsumableFormData): ResourceRequest {
  const name = validateName(data.name, "tên vật tư tiêu hao");
  const category = validateName(
    data.category ?? "",
    "danh mục vật tư tiêu hao",
  );

  validateNonNegativeInteger(data.stockQuantity, "Số lượng tồn kho");
  validateNonNegativeInteger(data.reorderLevel, "Mức tồn kho tối thiểu");
  validateNonNegativeNumber(data.unitPrice, "Đơn giá");

  const unit = validateName(data.unit, "đơn vị tính");

  return {
    resourceType: "CONSUMABLE",
    name,
    description: data.description ?? "",
    attributes: {
      category,
      stockQuantity: data.stockQuantity,
      reorderLevel: data.reorderLevel,
      unitPrice: data.unitPrice,
      unit,
      expiryDate: data.expiryDate || null,
      status: data.status,
    },
  };
}

function equipmentMetadata(data: EquipmentFormData): EquipmentMetadata {
  return {
    maintenanceStatus: data.maintenanceStatus,
    maintenanceNote: data.maintenanceNote,
    lastMaintenanceDate: data.lastMaintenanceDate,
    nextMaintenanceDate: data.nextMaintenanceDate,
    relatedCreativeSpaceId: data.relatedCreativeSpaceId,
    images: data.images ?? [],
    packageCompatibility: data.packageCompatibility ?? [],
  };
}

function consumableMetadata(
  data: ConsumableFormData,
): ConsumableMetadata {
  return {
    relatedServiceIds: data.relatedServiceIds ?? [],
    packageCompatibility: data.packageCompatibility ?? [],
    stockMovements: data.stockMovements ?? [],
  };
}

async function getAllResources(
  type: ResourceType,
): Promise<ResourceResponse[]> {
  const results: ResourceResponse[] = [];
  let page = 0;
  let hasNext = true;

  while (hasNext) {
    const response = await resourceService.getAll(type, page, 100);

    if (!Array.isArray(response.data)) {
      throw new Error("Dữ liệu tài nguyên từ máy chủ không hợp lệ.");
    }

    results.push(...response.data);
    hasNext = response.pagination?.hasNext ?? false;
    page += 1;

    if (page > 1000) {
      throw new Error("Dữ liệu có quá nhiều trang, đã dừng tải.");
    }
  }

  return results;
}

function isNotFound(error: unknown): boolean {
  return (error as ApiError)?.response?.status === 404;
}

export const providerInventoryLocalService = {
  // EQUIPMENT

  async getEquipment(): Promise<Equipment[]> {
    const resources = await getAllResources("EQUIPMENT");
    return resources.map(mapEquipment);
  },

  async getEquipmentById(id: string): Promise<Equipment | null> {
    try {
      const resource = await resourceService.getById("EQUIPMENT", id);
      return mapEquipment(resource);
    } catch (error) {
      if (isNotFound(error)) return null;
      throw error;
    }
  },

  async createEquipment(data: EquipmentFormData): Promise<Equipment> {
    const resource = await resourceService.create(equipmentRequest(data));

    saveMetadata(
      EQUIPMENT_METADATA_KEY,
      resource.id,
      equipmentMetadata(data),
    );

    return mapEquipment(resource);
  },

  async updateEquipment(
    id: string,
    data: EquipmentFormData,
  ): Promise<Equipment> {
    const resource = await resourceService.update(
      "EQUIPMENT",
      id,
      equipmentRequest(data),
    );

    saveMetadata(
      EQUIPMENT_METADATA_KEY,
      resource.id,
      equipmentMetadata(data),
    );

    return mapEquipment(resource);
  },

  async deleteEquipment(id: string): Promise<void> {
    await resourceService.delete("EQUIPMENT", id);
    removeMetadata(EQUIPMENT_METADATA_KEY, id);
  },

  // CONSUMABLES

  async getConsumables(): Promise<Consumable[]> {
    const resources = await getAllResources("CONSUMABLE");
    return resources.map(mapConsumable);
  },

  async getConsumableById(id: string): Promise<Consumable | null> {
    try {
      const resource = await resourceService.getById("CONSUMABLE", id);
      return mapConsumable(resource);
    } catch (error) {
      if (isNotFound(error)) return null;
      throw error;
    }
  },

  async createConsumable(data: ConsumableFormData): Promise<Consumable> {
    const resource = await resourceService.create(consumableRequest(data));

    saveMetadata(
      CONSUMABLE_METADATA_KEY,
      resource.id,
      consumableMetadata(data),
    );

    return mapConsumable(resource);
  },

  async updateConsumable(
    id: string,
    data: ConsumableFormData,
  ): Promise<Consumable> {
    const resource = await resourceService.update(
      "CONSUMABLE",
      id,
      consumableRequest(data),
    );

    saveMetadata(
      CONSUMABLE_METADATA_KEY,
      resource.id,
      consumableMetadata(data),
    );

    return mapConsumable(resource);
  },

  async deleteConsumable(id: string): Promise<void> {
    await resourceService.delete("CONSUMABLE", id);
    removeMetadata(CONSUMABLE_METADATA_KEY, id);
  },

  async adjustConsumableStock(
    id: string,
    type: StockMovementType,
    quantity: number,
    note = "",
  ): Promise<Consumable> {
    if (!Number.isSafeInteger(quantity)) {
      throw new Error("Số lượng phải là số nguyên hợp lệ.");
    }

    if (type === "IN" || type === "OUT") {
      if (quantity <= 0) {
        throw new Error("Số lượng nhập hoặc xuất phải lớn hơn 0.");
      }
    } else if (type === "ADJUSTMENT") {
      if (quantity === 0) {
        throw new Error("Số điều chỉnh không được bằng 0.");
      }
    } else {
      throw new Error("Loại biến động kho không hợp lệ.");
    }

    const current = await this.getConsumableById(id);

    if (!current) {
      throw new Error("Không tìm thấy vật tư tiêu hao.");
    }

    const previousQuantity = current.stockQuantity;
    let newQuantity: number;

    switch (type) {
      case "IN":
        newQuantity = previousQuantity + quantity;
        break;

      case "OUT":
        newQuantity = previousQuantity - quantity;
        break;

      case "ADJUSTMENT":
        newQuantity = previousQuantity + quantity;
        break;
    }

    if (!Number.isSafeInteger(newQuantity) || newQuantity < 0) {
      throw new Error("Số lượng tồn kho sau thay đổi không hợp lệ.");
    }

    const movement: StockMovement = {
      id: createId(),
      type,
      quantity,
      previousQuantity,
      newQuantity,
      note: note.trim(),
      createdAt: new Date().toISOString(),
    };

    const updatedData: ConsumableFormData = {
      name: current.name,
      category: current.category ?? "",
      description: current.description,
      stockQuantity: newQuantity,
      reorderLevel: current.reorderLevel,
      unitPrice: current.unitPrice,
      unit: current.unit,
      expiryDate: current.expiryDate,
      status: current.status,
      relatedServiceIds: current.relatedServiceIds ?? [],
      packageCompatibility: current.packageCompatibility ?? [],
      stockMovements: [
        ...(current.stockMovements ?? []),
        movement,
      ],
    };

    return this.updateConsumable(id, updatedData);
  },
};
