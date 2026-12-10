import 'package:flutter/foundation.dart';
import '../../../core/network/api_client.dart';
import '../../../core/storage/token_storage.dart';
import '../models/creative_space.dart';

class DiscoveryService {
  DiscoveryService()
      : _apiClient = ApiClient(
          baseUrl: 'http://localhost:5000/api/resource',
          tokenStorage: TokenStorage(),
        );

  final ApiClient _apiClient;

  // Cho màn hình biết dữ liệu hiện tại là dữ liệu mẫu hay dữ liệu API.
  bool isUsingMockData = false;

  Future<List<CreativeSpace>> getCreativeSpaces({
    int page = 0,
    int size = 20,
    String? keyword,
    String? location,
    String? spaceType,
    String? artisticStyle,
    double? minPrice,
    double? maxPrice,
    int? minCapacity,
  }) async {
    try {
      final response = await _apiClient.dio.get(
        '/creative-spaces/discover',
        queryParameters: {
          'page': page,
          'size': size,
          if (keyword != null && keyword.trim().isNotEmpty)
            'keyword': keyword.trim(),
          if (location != null && location.trim().isNotEmpty)
            'location': location.trim(),
          if (spaceType != null && spaceType.trim().isNotEmpty)
            'spaceType': spaceType.trim(),
          if (artisticStyle != null && artisticStyle.trim().isNotEmpty)
            'artisticStyle': artisticStyle.trim(),
          if (minPrice != null) 'minPrice': minPrice,
          if (maxPrice != null) 'maxPrice': maxPrice,
          if (minCapacity != null) 'minCapacity': minCapacity,
        },
      );

      final responseData = response.data;

      if (responseData is! Map) {
        throw Exception('Invalid API response format');
      }

      final dynamic data =
          responseData['content'] ?? responseData['data'];

      if (data is! List) {
        throw Exception('Invalid creative spaces data');
      }

      isUsingMockData = false;

      return data
          .whereType<Map>()
          .map(
            (item) => CreativeSpace.fromJson(
              Map<String, dynamic>.from(item),
            ),
          )
          .toList();
    } catch (e) {
      // API chưa sẵn sàng: dùng dữ liệu mẫu để kiểm thử giao diện.
      isUsingMockData = true;
      return _mockCreativeSpaces;
    }
  }

  static final List<CreativeSpace> _mockCreativeSpaces = [
    const CreativeSpace(
      id: 'demo-001',
      name: 'Saigon Film Lab',
      description: 'Darkroom dành cho cộng đồng nhiếp ảnh film.',
      address: 'District 1, Ho Chi Minh City',
      capacity: 5,
      hourlyPrice: 150000,
      status: 'ACTIVE',
      spaceType: 'Darkroom',
      artisticStyle: 'Vintage',
      amenities: ['Wi-Fi', 'Air conditioning'],
      images: [],
    ),
    const CreativeSpace(
      id: 'demo-002',
      name: 'The Vintage Studio',
      description: 'Studio phong cách vintage dành cho chụp chân dung.',
      address: 'District 3, Ho Chi Minh City',
      capacity: 10,
      hourlyPrice: 200000,
      status: 'ACTIVE',
      spaceType: 'Studio',
      artisticStyle: 'Vintage',
      amenities: ['Lighting', 'Wi-Fi'],
      images: [],
    ),
    const CreativeSpace(
      id: 'demo-003',
      name: 'Minimal Creative Space',
      description: 'Không gian tối giản cho các buổi chụp sáng tạo.',
      address: 'Binh Thanh, Ho Chi Minh City',
      capacity: 3,
      hourlyPrice: 100000,
      status: 'ACTIVE',
      spaceType: 'Studio',
      artisticStyle: 'Minimalist',
      amenities: ['Air conditioning'],
      images: [],
    ),
    const CreativeSpace(
      id: 'demo-004',
      name: 'Analog Photography Room',
      description: 'Không gian thực hành nhiếp ảnh analog.',
      address: 'District 7, Ho Chi Minh City',
      capacity: 5,
      hourlyPrice: 300000,
      status: 'ACTIVE',
      spaceType: 'Darkroom',
      artisticStyle: 'Classic',
      amenities: ['Film scanner', 'Darkroom enlarger'],
      images: [],
    ),
  ];
}
