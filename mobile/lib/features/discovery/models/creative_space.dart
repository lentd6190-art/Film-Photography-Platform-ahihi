
class CreativeSpace {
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
  final String? spaceType;
  final String? dimensions;
  final String? artisticStyle;
  final String? lighting;
  final String? ventilation;
  final String? acoustics;
  final List<String> amenities;
  final Map<String, dynamic> operatingHours;
  final String? policies;
  final List<String> images;
  final String? availabilityStatus;
  final DateTime? createdAt;
  final DateTime? updatedAt;

  const CreativeSpace({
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
    this.spaceType,
    this.dimensions,
    this.artisticStyle,
    this.lighting,
    this.ventilation,
    this.acoustics,
    this.amenities = const [],
    this.operatingHours = const {},
    this.policies,
    this.images = const [],
    this.availabilityStatus,
    this.createdAt,
    this.updatedAt,
  });

  factory CreativeSpace.fromJson(Map<String, dynamic> json) {
    double? toDouble(dynamic value) {
      if (value == null) return null;
      if (value is num) return value.toDouble();
      return double.tryParse(value.toString());
    }

    int toInt(dynamic value) {
      if (value == null) return 0;
      if (value is num) return value.toInt();
      return int.tryParse(value.toString()) ?? 0;
    }

    List<String> toStringList(dynamic value) {
      if (value is! List) return [];
      return value.map((item) => item.toString()).toList();
    }

    Map<String, dynamic> toMap(dynamic value) {
      if (value is Map) {
        return Map<String, dynamic>.from(value);
      }
      return {};
    }

    return CreativeSpace(
      id: json['id']?.toString() ?? '',
      providerId: json['providerId']?.toString(),
      name: json['name']?.toString() ?? 'Unnamed space',
      description: json['description']?.toString(),
      address: json['address']?.toString() ?? '',
      latitude: toDouble(json['latitude']),
      longitude: toDouble(json['longitude']),
      capacity: toInt(json['capacity']),
      areaSqm: toDouble(json['areaSqm']),
      hourlyPrice: toDouble(json['hourlyPrice']) ?? 0,
      status: json['status']?.toString() ?? '',
      spaceType: json['spaceType']?.toString(),
      dimensions: json['dimensions']?.toString(),
      artisticStyle: json['artisticStyle']?.toString(),
      lighting: json['lighting']?.toString(),
      ventilation: json['ventilation']?.toString(),
      acoustics: json['acoustics']?.toString(),
      amenities: toStringList(json['amenities']),
      operatingHours: toMap(json['operatingHours']),
      policies: json['policies']?.toString(),
      images: toStringList(json['images']),
      availabilityStatus: json['availabilityStatus']?.toString(),
      createdAt: DateTime.tryParse(json['createdAt']?.toString() ?? ''),
      updatedAt: DateTime.tryParse(json['updatedAt']?.toString() ?? ''),
    );
  }

  Map<String, dynamic> toJson() {
    return {
      'id': id,
      'providerId': providerId,
      'name': name,
      'description': description,
      'address': address,
      'latitude': latitude,
      'longitude': longitude,
      'capacity': capacity,
      'areaSqm': areaSqm,
      'hourlyPrice': hourlyPrice,
      'status': status,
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
      'createdAt': createdAt?.toIso8601String(),
      'updatedAt': updatedAt?.toIso8601String(),
    };
  }
}
