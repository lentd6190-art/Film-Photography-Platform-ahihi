
class ResourceModel {
  const ResourceModel({
    required this.id,
    required this.resourceType,
    required this.providerId,
    required this.name,
    this.description,
    this.status,
    this.attributes = const {},
    this.createdAt,
    this.updatedAt,
  });

  final String id;
  final String resourceType;
  final String providerId;
  final String name;
  final String? description;
  final String? status;
  final Map<String, dynamic> attributes;
  final DateTime? createdAt;
  final DateTime? updatedAt;

  factory ResourceModel.fromJson(Map<String, dynamic> json) {
    return ResourceModel(
      id: json['id']?.toString() ?? '',
      resourceType: json['resourceType']?.toString() ?? '',
      providerId: json['providerId']?.toString() ?? '',
      name: json['name']?.toString() ?? '',
      description: json['description']?.toString(),
      status: json['status']?.toString(),
      attributes: json['attributes'] is Map
          ? Map<String, dynamic>.from(json['attributes'] as Map)
          : const {},
      createdAt: json['createdAt'] == null
          ? null
          : DateTime.tryParse(json['createdAt'].toString()),
      updatedAt: json['updatedAt'] == null
          ? null
          : DateTime.tryParse(json['updatedAt'].toString()),
    );
  }
}
