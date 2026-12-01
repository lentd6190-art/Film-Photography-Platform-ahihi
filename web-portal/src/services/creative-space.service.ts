import apiClient from "@/lib/axios";
import type {
  CreativeSpace,
  CreativeSpaceFormData,
  CreativeSpacePage,
} from "@/types/creative-space";

const RESOURCE_API = "/api/resource/creative-spaces";
const RESOURCE_CONFIG = { baseURL: "/" };

export const creativeSpaceService = {
  // Lấy danh sách Creative Space của Provider đang đăng nhập.
  async getAll(): Promise<CreativeSpace[]> {
    const response = await apiClient.get<CreativeSpacePage>(
      `${RESOURCE_API}?page=0&size=100`,
      RESOURCE_CONFIG,
    );

    return response.data.content;
  },

  // Lấy chi tiết Creative Space theo ID.
  async getById(id: string): Promise<CreativeSpace> {
    const response = await apiClient.get<CreativeSpace>(
      `${RESOURCE_API}/${encodeURIComponent(id)}`,
      RESOURCE_CONFIG,
    );

    return response.data;
  },

  // Tạo Creative Space mới.
  async create(data: CreativeSpaceFormData): Promise<CreativeSpace> {
    const response = await apiClient.post<CreativeSpace>(
      RESOURCE_API,
      data,
      RESOURCE_CONFIG,
    );

    return response.data;
  },

  // Cập nhật Creative Space.
  async update(
    id: string,
    data: CreativeSpaceFormData,
  ): Promise<CreativeSpace> {
    const response = await apiClient.put<CreativeSpace>(
      `${RESOURCE_API}/${encodeURIComponent(id)}`,
      data,
      RESOURCE_CONFIG,
    );

    return response.data;
  },

  // Backend hiện chưa có API deactivate riêng.
  async deactivate(): Promise<never> {
    throw new Error(
      "Backend chưa hỗ trợ deactivate Creative Space. Không thể thực hiện thao tác này.",
    );
  },
};
