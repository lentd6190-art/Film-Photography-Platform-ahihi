
import 'package:dio/dio.dart';

import '../../../core/network/api_client.dart';
import '../models/creative_space_model.dart';

class CreativeSpacePage {
  final List<CreativeSpaceModel> content;
  final int totalElements;
  final int totalPages;
  final int page;
  final int size;

  const CreativeSpacePage({
    required this.content,
    required this.totalElements,
    required this.totalPages,
    required this.page,
    required this.size,
  });

  factory CreativeSpacePage.fromJson(Map<String, dynamic> json) {
    final items = json['content'] as List<dynamic>? ?? [];

    return CreativeSpacePage(
      content: items
          .map(
            (item) => CreativeSpaceModel.fromJson(
              Map<String, dynamic>.from(item as Map),
            ),
          )
          .toList(),
      totalElements: (json['totalElements'] as num?)?.toInt() ?? 0,
      totalPages: (json['totalPages'] as num?)?.toInt() ?? 0,
      page: (json['number'] as num?)?.toInt() ?? 0,
      size: (json['size'] as num?)?.toInt() ?? 10,
    );
  }
}

class CreativeSpaceService {
  CreativeSpaceService({required ApiClient apiClient})
      : _dio = apiClient.dio;

  final Dio _dio;

  static const String _endpoint = '/api/creative-spaces';

  // GET: Danh sách Creative Space của Provider
  Future<CreativeSpacePage> getMyCreativeSpaces({
    int page = 0,
    int size = 10,
  }) async {
    final response = await _dio.get(
      _endpoint,
      queryParameters: {
        'page': page,
        'size': size,
      },
    );

    return CreativeSpacePage.fromJson(
      Map<String, dynamic>.from(response.data as Map),
    );
  }

  // GET: Chi tiết Creative Space
  Future<CreativeSpaceModel> getCreativeSpaceById(
    String id,
  ) async {
    final response = await _dio.get('$_endpoint/$id');

    return CreativeSpaceModel.fromJson(
      Map<String, dynamic>.from(response.data as Map),
    );
  }

  // POST: Tạo Creative Space
  Future<CreativeSpaceModel> createCreativeSpace({
    required String name,
    String? description,
    required String address,
    double? latitude,
    double? longitude,
    required int capacity,
    double? areaSqm,
    required double hourlyPrice,
    required String spaceType,
    required String dimensions,
    String? artisticStyle,
    String? lighting,
    String? ventilation,
    String? acoustics,
    List<String> amenities = const [],
    Map<String, dynamic>? operatingHours,
    String? policies,
    List<String> images = const [],
    String? availabilityStatus,
  }) async {
    final data = {
      'name': name,
      'description': description,
      'address': address,
      'latitude': latitude,
      'longitude': longitude,
      'capacity': capacity,
      'areaSqm': areaSqm,
      'hourlyPrice': hourlyPrice,
      'spaceType': spaceType,
      'dimensions': dimensions,
      'artisticStyle': artisticStyle,
      'lighting': lighting,
      'ventilation': ventilation,
      'acoustics': acoustics,
      'amenities': amenities,
      'operatingHours': operatingHours,
      'policies': policies,
      'images': images,
      'availabilityStatus': availabilityStatus,
    };

    final response = await _dio.post(
      _endpoint,
      data: data,
    );

    return CreativeSpaceModel.fromJson(
      Map<String, dynamic>.from(response.data as Map),
    );
  }

  // PUT: Cập nhật Creative Space
  Future<CreativeSpaceModel> updateCreativeSpace({
    required String id,
    required String name,
    String? description,
    required String address,
    double? latitude,
    double? longitude,
    required int capacity,
    double? areaSqm,
    required double hourlyPrice,
    required String spaceType,
    required String dimensions,
    String? artisticStyle,
    String? lighting,
    String? ventilation,
    String? acoustics,
    List<String> amenities = const [],
    Map<String, dynamic>? operatingHours,
    String? policies,
    List<String> images = const [],
    String? availabilityStatus,
  }) async {
    final data = {
      'name': name,
      'description': description,
      'address': address,
      'latitude': latitude,
      'longitude': longitude,
      'capacity': capacity,
      'areaSqm': areaSqm,
      'hourlyPrice': hourlyPrice,
      'spaceType': spaceType,
      'dimensions': dimensions,
      'artisticStyle': artisticStyle,
      'lighting': lighting,
      'ventilation': ventilation,
      'acoustics': acoustics,
      'amenities': amenities,
      'operatingHours': operatingHours,
      'policies': policies,
      'images': images,
      'availabilityStatus': availabilityStatus,
    };

    final response = await _dio.put(
      '$_endpoint/$id',
      data: data,
    );

    return CreativeSpaceModel.fromJson(
      Map<String, dynamic>.from(response.data as Map),
    );
  }

  // DELETE: Xóa Creative Space
  Future<void> deleteCreativeSpace(String id) async {
    await _dio.delete('$_endpoint/$id');
  }
}
