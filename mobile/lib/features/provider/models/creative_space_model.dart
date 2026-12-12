
class CreativeSpaceModel {
  final String id;
  final String? providerId;
  final String name;
  final String? description;
  final String address;
  final double? latitude;
  final double? longitude;
  final int capacity;
  final double? areaSqm;
  final double hourlyPrice;
  final String status;
  final String spaceType;
  final String dimensions;
  final String? artisticStyle;
  final String? lighting;
  final String? ventilation;
  final String? acoustics;
  final List<String> amenities;
  final Map<String, dynamic>? operatingHours;
  final String? policies;
  final List<String> images;
  final String? availabilityStatus;
  final DateTime? createdAt;
  final DateTime? updatedAt;

  const CreativeSpaceModel({
    required this.id,
    this.providerId,
    required this.name,
    this.description,
    required this.address,
    this.latitude,
    this.longitude,
    required this.capacity,
    this.areaSqm,
    required this.hourlyPrice,
    required this.status,
    required this.spaceType,
    required this.dimensions,
    this.artisticStyle,
    this.lighting,
    this.ventilation,
    this.acoustics,
    this.amenities = const [],
    this.operatingHours,
    this.policies,
    this.images = const [],
    this.availabilityStatus,
    this.createdAt,
    this.updatedAt,
  });

  factory CreativeSpaceModel.fromJson(Map<String, dynamic> json) {
    double? parseDouble(dynamic value) {
      if (value == null) return null;
      if (value is num) return value.toDouble();
      return double.tryParse(value.toString());
    }

    DateTime? parseDate(dynamic value) {
      if (value == null) return null;
      return DateTime.tryParse(value.toString());
    }

    return CreativeSpaceModel(
      id: json['id']?.toString() ?? '',
      providerId: json['providerId']?.toString(),
      name: json['name']?.toString() ?? '',
      description: json['description']?.toString(),
      address: json['address']?.toString() ?? '',
      latitude: parseDouble(json['latitude']),
      longitude: parseDouble(json['longitude']),
      capacity: (json['capacity'] as num?)?.toInt() ?? 0,
      areaSqm: parseDouble(json['areaSqm']),
      hourlyPrice: parseDouble(json['hourlyPrice']) ?? 0,
      status: json['status']?.toString() ?? '',
      spaceType: json['spaceType']?.toString() ?? 'STUDIO',
      dimensions: json['dimensions']?.toString() ?? '',
      artisticStyle: json['artisticStyle']?.toString(),
      lighting: json['lighting']?.toString(),
      ventilation: json['ventilation']?.toString(),
      acoustics: json['acoustics']?.toString(),
      amenities: (json['amenities'] as List<dynamic>?)
              ?.map((item) => item.toString())
              .toList() ??
          [],
      operatingHours: json['operatingHours'] is Map
          ? Map<String, dynamic>.from(json['operatingHours'] as Map)
          : null,
      policies: json['policies']?.toString(),
      images: (json['images'] as List<dynamic>?)
              ?.map((item) => item.toString())
              .toList() ??
          [],
      availabilityStatus: json['availabilityStatus']?.toString(),
      createdAt: parseDate(json['createdAt']),
      updatedAt: parseDate(json['updatedAt']),
    );
  }
}
