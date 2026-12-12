
import '../../../core/network/api_client.dart';
import '../models/resource_model.dart';

class ResourceService {
  ResourceService({required this.apiClient});

  final ApiClient apiClient;

  // Lấy danh sách thiết bị hoặc vật tư tiêu hao
  Future<List<ResourceModel>> getResources({
    required String type,
    int page = 0,
    int size = 100,
  }) async {
    final response = await apiClient.dio.get(
      '/api/resources/$type',
      queryParameters: {
        'page': page,
        'size': size,
      },
    );

    final data = response.data;

    final List<dynamic> items;

    if (data is List) {
      items = data;
    } else if (data is Map && data['data'] is List) {
      items = data['data'] as List;
    } else if (data is Map && data['content'] is List) {
      items = data['content'] as List;
    } else {
      throw Exception(
        'Response danh sách tài nguyên không hợp lệ',
      );
    }

    return items
        .whereType<Map>()
        .map(
          (item) => ResourceModel.fromJson(
            Map<String, dynamic>.from(item),
          ),
        )
        .toList();
  }

  // Tạo thiết bị hoặc vật tư
  Future<ResourceModel> createResource({
    required String type,
    required String name,
    String? description,
    required Map<String, dynamic> attributes,
  }) async {
    final response = await apiClient.dio.post(
      '/api/resources',
      data: {
        'resourceType': type,
        'name': name,
        'description': description,
        'attributes': attributes,
      },
    );

    return ResourceModel.fromJson(
      Map<String, dynamic>.from(response.data as Map),
    );
  }

  // Cập nhật thiết bị hoặc vật tư
  Future<ResourceModel> updateResource({
    required String type,
    required String id,
    required String name,
    String? description,
    required Map<String, dynamic> attributes,
  }) async {
    final response = await apiClient.dio.put(
      '/api/resources/$type/$id',
      data: {
        'resourceType': type,
        'name': name,
        'description': description,
        'attributes': attributes,
      },
    );

    return ResourceModel.fromJson(
      Map<String, dynamic>.from(response.data as Map),
    );
  }

  // Xóa thiết bị hoặc vật tư
  Future<void> deleteResource({
    required String type,
    required String id,
  }) async {
    await apiClient.dio.delete(
      '/api/resources/$type/$id',
    );
  }
}
