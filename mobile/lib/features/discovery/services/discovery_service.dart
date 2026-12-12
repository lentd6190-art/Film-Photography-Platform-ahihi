
import '../../../core/network/api_client.dart';
import '../models/creative_space.dart';

class DiscoveryService {
  DiscoveryService({required ApiClient apiClient})
      : _apiClient = apiClient;

  final ApiClient _apiClient;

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
        '/api/creative-spaces/discover',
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
      isUsingMockData = false;
      print('Discovery API error: $e');
      rethrow;
    }
  }
}
