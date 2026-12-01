
// Authentication and Provider registration API methods.

import apiClient from "@/lib/axios";
import { refreshAccessToken } from "@/lib/auth/refresh-token";

import type {
  AuthTokenResponse,
  LoginRequest,
  RefreshTokenRequest,
  ProviderRegisterRequest,
  ProviderRegisterResponse,
} from "@/types/auth";

// Send email and password to the Identity API to log in.
async function login(
  credentials: LoginRequest,
): Promise<AuthTokenResponse> {
  const response = await apiClient.post<AuthTokenResponse>(
    "/v1/auth/login",
    credentials,
  );

  return response.data;
}

// Send Provider registration information to the Identity API.
async function registerProvider(
  data: ProviderRegisterRequest,
): Promise<ProviderRegisterResponse> {
  const response = await apiClient.post<ProviderRegisterResponse>(
    "/v1/auth/register/provider",
    data,
  );

  return response.data;
}

// Refresh the token using the shared mechanism.
function refreshToken(
  request: RefreshTokenRequest,
): Promise<AuthTokenResponse> {
  return refreshAccessToken(request);
}

export const authService = {
  login,
  registerProvider,
  refreshToken,
};

export { apiClient };
