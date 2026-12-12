
import 'package:flutter/material.dart';
import '../models/creative_space.dart';

class CreativeSpaceDetailScreen extends StatelessWidget {
  final CreativeSpace space;

  const CreativeSpaceDetailScreen({
    super.key,
    required this.space,
  });

  String _formatPrice(double price) {
    return '${price.toStringAsFixed(0).replaceAllMapped(
      RegExp(r'\B(?=(\d{3})+(?!\d))'),
      (match) => '.',
    )} VNĐ';
  }

  @override
  Widget build(BuildContext context) {
    const brown = Color(0xFF49352B);
    const lightBrown = Color(0xFF8A7565);
    const background = Color(0xFFF7F1E9);

    return Scaffold(
      backgroundColor: background,
      appBar: AppBar(
        backgroundColor: background,
        elevation: 0,
        title: const Text(
          'Chi tiết không gian',
          style: TextStyle(
            color: brown,
            fontWeight: FontWeight.bold,
          ),
        ),
        iconTheme: const IconThemeData(color: brown),
      ),
      body: SingleChildScrollView(
        child: Column(
          crossAxisAlignment: CrossAxisAlignment.start,
          children: [
            if (space.images.isNotEmpty)
              SizedBox(
                height: 240,
                width: double.infinity,
                child: PageView.builder(
                  itemCount: space.images.length,
                  itemBuilder: (context, index) {
                    return Image.network(
                      space.images[index],
                      fit: BoxFit.cover,
                      errorBuilder: (_, __, ___) =>
                          _imagePlaceholder(),
                    );
                  },
                ),
              )
            else
              _imagePlaceholder(),

            Padding(
              padding: const EdgeInsets.all(20),
              child: Column(
                crossAxisAlignment: CrossAxisAlignment.start,
                children: [
                  Text(
                    space.name,
                    style: const TextStyle(
                      fontSize: 24,
                      fontWeight: FontWeight.bold,
                      color: brown,
                    ),
                  ),

                  const SizedBox(height: 12),

                  Row(
                    children: [
                      const Icon(
                        Icons.location_on_outlined,
                        color: lightBrown,
                      ),
                      const SizedBox(width: 8),
                      Expanded(
                        child: Text(
                          space.address,
                          style: const TextStyle(color: lightBrown),
                        ),
                      ),
                    ],
                  ),

                  const SizedBox(height: 20),

                  _sectionTitle('Giá thuê'),
                  Text(
                    '${_formatPrice(space.hourlyPrice)} / giờ',
                    style: const TextStyle(
                      fontSize: 20,
                      color: Color(0xFFB45F32),
                      fontWeight: FontWeight.bold,
                    ),
                  ),

                  const SizedBox(height: 20),

                  _sectionTitle('Thông tin không gian'),
                  _infoRow('Loại không gian', space.spaceType ?? 'Chưa cập nhật'),
                  _infoRow('Sức chứa', '${space.capacity} người'),
                  _infoRow(
                    'Diện tích',
                    space.areaSqm == null
                        ? 'Chưa cập nhật'
                        : '${space.areaSqm} m²',
                  ),
                  _infoRow('Phong cách', space.artisticStyle ?? 'Chưa cập nhật'),
                  _infoRow('Ánh sáng', space.lighting ?? 'Chưa cập nhật'),

                  if (space.description?.isNotEmpty == true) ...[
                    const SizedBox(height: 20),
                    _sectionTitle('Mô tả'),
                    Text(
                      space.description!,
                      style: const TextStyle(
                        color: lightBrown,
                        height: 1.6,
                      ),
                    ),
                  ],

                  if (space.amenities.isNotEmpty) ...[
                    const SizedBox(height: 20),
                    _sectionTitle('Tiện ích'),
                    Wrap(
                      spacing: 8,
                      runSpacing: 8,
                      children: space.amenities.map((amenity) {
                        return Chip(
                          label: Text(amenity),
                          backgroundColor: Colors.white,
                        );
                      }).toList(),
                    ),
                  ],

                  if (space.policies?.isNotEmpty == true) ...[
                    const SizedBox(height: 20),
                    _sectionTitle('Quy định'),
                    Text(
                      space.policies!,
                      style: const TextStyle(
                        color: lightBrown,
                        height: 1.6,
                      ),
                    ),
                  ],

                  const SizedBox(height: 28),

                  SizedBox(
                    width: double.infinity,
                    height: 52,
                    child: ElevatedButton(
                      onPressed: () {
                        ScaffoldMessenger.of(context).showSnackBar(
                          const SnackBar(
                            content: Text(
                              'Màn hình đặt phòng sẽ được tích hợp ở bước tiếp theo.',
                            ),
                          ),
                        );
                      },
                      style: ElevatedButton.styleFrom(
                        backgroundColor: const Color(0xFF795548),
                        foregroundColor: Colors.white,
                        shape: RoundedRectangleBorder(
                          borderRadius: BorderRadius.circular(14),
                        ),
                      ),
                      child: const Text(
                        'Đặt phòng ngay',
                        style: TextStyle(
                          fontSize: 16,
                          fontWeight: FontWeight.bold,
                        ),
                      ),
                    ),
                  ),
                ],
              ),
            ),
          ],
        ),
      ),
    );
  }

  Widget _imagePlaceholder() {
    return Container(
      height: 240,
      width: double.infinity,
      color: const Color(0xFFE8DCD2),
      child: const Icon(
        Icons.camera_alt_outlined,
        size: 64,
        color: Color(0xFF795548),
      ),
    );
  }

  Widget _sectionTitle(String title) {
    return Padding(
      padding: const EdgeInsets.only(bottom: 10),
      child: Text(
        title,
        style: const TextStyle(
          fontSize: 18,
          fontWeight: FontWeight.bold,
          color: Color(0xFF49352B),
        ),
      ),
    );
  }

  Widget _infoRow(String label, String value) {
    return Padding(
      padding: const EdgeInsets.only(bottom: 10),
      child: Row(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          SizedBox(
            width: 130,
            child: Text(
              label,
              style: const TextStyle(
                color: Color(0xFF8A7565),
              ),
            ),
          ),
          Expanded(
            child: Text(
              value,
              style: const TextStyle(
                color: Color(0xFF49352B),
                fontWeight: FontWeight.w500,
              ),
            ),
          ),
        ],
      ),
    );
  }
}
