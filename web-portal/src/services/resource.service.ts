
import apiClient from "@/lib/axios";
import type {
  PageResponse,
  ResourceRequest,
  ResourceResponse,
  ResourceType,
} from "@/types/resource";

const RESOURCE_BASE_URL = "/api/resource/resources";
const RESOURCE_CONFIG = { baseURL: "" };

export const resourceService = {
  async getAll(
    type: ResourceType,
    page = 0,
    size = 100,
  ): Promise<PageResponse<ResourceResponse>> {
    const response = await apiClient.get<PageResponse<ResourceResponse>>(
      `${RESOURCE_BASE_URL}/${type}`,
      {
        ...RESOURCE_CONFIG,
        params: { page, size },
      },
    );
    return response.data;
  },

  async getById(
    type: ResourceType,
    id: string,
  ): Promise<ResourceResponse> {
    const response = await apiClient.get<ResourceResponse>(
      `${RESOURCE_BASE_URL}/${type}/${encodeURIComponent(id)}`,
      RESOURCE_CONFIG,
    );
    return response.data;
  },

  async create(data: ResourceRequest): Promise<ResourceResponse> {
    const response = await apiClient.post<ResourceResponse>(
      RESOURCE_BASE_URL,
      data,
      RESOURCE_CONFIG,
    );
    return response.data;
  },

  async update(
    type: ResourceType,
    id: string,
    data: ResourceRequest,
  ): Promise<ResourceResponse> {
    const response = await apiClient.put<ResourceResponse>(
      `${RESOURCE_BASE_URL}/${type}/${encodeURIComponent(id)}`,
      data,
      RESOURCE_CONFIG,
    );
    return response.data;
  },

  async delete(type: ResourceType, id: string): Promise<void> {
    await apiClient.delete(
      `${RESOURCE_BASE_URL}/${type}/${encodeURIComponent(id)}`,
      RESOURCE_CONFIG,
    );
  },
};
