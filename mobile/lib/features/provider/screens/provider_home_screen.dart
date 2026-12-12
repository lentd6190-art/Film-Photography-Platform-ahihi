
import 'package:flutter/material.dart';

import '../../../core/network/api_client.dart';
import '../../auth/services/auth_service.dart';

class ProviderHomeScreen extends StatefulWidget {
  const ProviderHomeScreen({
    super.key,
    required this.authService,
    required this.apiClient,
  });

  final AuthService authService;
  final ApiClient apiClient;

  @override
  State<ProviderHomeScreen> createState() => _ProviderHomeScreenState();
}

class _ProviderHomeScreenState extends State<ProviderHomeScreen> {
  static const Color darkBrown = Color(0xFF49352B);
  static const Color beige = Color(0xFFF7F3EE);
  static const Color orange = Color(0xFFFF6500);

  int? _spaceCount;
  int? _equipmentCount;
  int? _consumableCount;

  bool _loadingStats = true;
  bool _loggingOut = false;

  @override
  void initState() {
    super.initState();
    _loadStats();
  }

  Future<int?> _getCount(String path) async {
    try {
      final response = await widget.apiClient.dio.get(
        path,
        queryParameters: {'page': 0, 'size': 100},
      );

      final data = response.data;

      if (data is Map) {
        final metadata = data['metadata'];

        if (metadata is Map) {
          final total = metadata['totalElements'];
          if (total is num) return total.toInt();
        }

        final total = data['totalElements'];
        if (total is num) return total.toInt();

        final content = data['content'] ?? data['items'];
        if (content is List) return content.length;
      }

      if (data is List) return data.length;

      return null;
    } catch (_) {
      return null;
    }
  }

  Future<void> _loadStats() async {
    if (mounted) {
      setState(() => _loadingStats = true);
    }

    final results = await Future.wait([
      _getCount('/api/creative-spaces'),
      _getCount('/api/resources/EQUIPMENT'),
      _getCount('/api/resources/CONSUMABLE'),
    ]);

    if (!mounted) return;

    setState(() {
      _spaceCount = results[0];
      _equipmentCount = results[1];
      _consumableCount = results[2];
      _loadingStats = false;
    });
  }

  Future<void> _openManagement(String route) async {
    await Navigator.pushNamed(context, route);

    if (mounted) {
      _loadStats();
    }
  }

  Future<void> _logout() async {
    final confirmed = await showDialog<bool>(
      context: context,
      builder: (dialogContext) => AlertDialog(
        title: const Text('Đăng xuất'),
        content: const Text('Bạn có chắc chắn muốn đăng xuất không?'),
        actions: [
          TextButton(
            onPressed: () => Navigator.pop(dialogContext, false),
            child: const Text('Hủy'),
          ),
          FilledButton(
            onPressed: () => Navigator.pop(dialogContext, true),
            child: const Text('Đăng xuất'),
          ),
        ],
      ),
    );

    if (confirmed != true || !mounted) return;

    setState(() => _loggingOut = true);

    try {
      await widget.authService.logout();

      if (!mounted) return;

      Navigator.pushNamedAndRemoveUntil(
        context,
        '/login',
        (route) => false,
      );
    } catch (e) {
      if (!mounted) return;

      setState(() => _loggingOut = false);

      ScaffoldMessenger.of(context).showSnackBar(
        SnackBar(content: Text('Không thể đăng xuất: $e')),
      );
    }
  }

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      backgroundColor: beige,
      appBar: AppBar(
        backgroundColor: beige,
        elevation: 0,
        title: const Text(
          'Provider Dashboard',
          style: TextStyle(
            color: darkBrown,
            fontWeight: FontWeight.bold,
          ),
        ),
        actions: [
          IconButton(
            tooltip: 'Đăng xuất',
            onPressed: _loggingOut ? null : _logout,
            icon: _loggingOut
                ? const SizedBox(
                    width: 20,
                    height: 20,
                    child: CircularProgressIndicator(strokeWidth: 2),
                  )
                : const Icon(Icons.logout, color: darkBrown),
          ),
        ],
      ),
      body: RefreshIndicator(
        onRefresh: _loadStats,
        child: SingleChildScrollView(
          physics: const AlwaysScrollableScrollPhysics(),
          padding: const EdgeInsets.all(20),
          child: Column(
            crossAxisAlignment: CrossAxisAlignment.start,
            children: [
              const Text(
                'Xin chào, Provider!',
                style: TextStyle(
                  fontSize: 25,
                  fontWeight: FontWeight.bold,
                  color: darkBrown,
                ),
              ),
              const SizedBox(height: 8),
              const Text(
                'Quản lý phòng chụp, thiết bị và vật tư của bạn.',
                style: TextStyle(color: Colors.black54),
              ),
              const SizedBox(height: 25),

              Row(
                children: [
                  Expanded(
                    child: _buildStatCard(
                      icon: Icons.business,
                      title: 'Phòng chụp',
                      value: _loadingStats
                          ? '...'
                          : '${_spaceCount ?? '-'}',
                    ),
                  ),
                  const SizedBox(width: 14),
                  Expanded(
                    child: _buildStatCard(
                      icon: Icons.camera_alt,
                      title: 'Thiết bị',
                      value: _loadingStats
                          ? '...'
                          : '${_equipmentCount ?? '-'}',
                    ),
                  ),
                ],
              ),

              const SizedBox(height: 14),

              _buildStatCard(
                icon: Icons.inventory_2,
                title: 'Vật tư tiêu hao',
                value: _loadingStats
                    ? '...'
                    : '${_consumableCount ?? '-'}',
              ),

              const SizedBox(height: 30),

              const Text(
                'Quản lý tài nguyên',
                style: TextStyle(
                  fontSize: 19,
                  fontWeight: FontWeight.bold,
                  color: darkBrown,
                ),
              ),
              const SizedBox(height: 16),

              _buildManagementCard(
                icon: Icons.home_work_outlined,
                title: 'Phòng chụp & Studio',
                description:
                    'Thêm và quản lý phòng chụp, darkroom và studio.',
                onTap: () => _openManagement(
                  '/provider/creative-spaces',
                ),
              ),

              const SizedBox(height: 14),

              _buildManagementCard(
                icon: Icons.camera_alt_outlined,
                title: 'Thiết bị',
                description:
                    'Quản lý máy ảnh, ống kính và thiết bị cho thuê.',
                onTap: () => _openManagement(
                  '/provider/equipment',
                ),
              ),

              const SizedBox(height: 14),

              _buildManagementCard(
                icon: Icons.inventory_2_outlined,
                title: 'Vật tư tiêu hao',
                description:
                    'Quản lý film, giấy ảnh và hóa chất.',
                onTap: () => _openManagement(
                  '/provider/consumables',
                ),
              ),
            ],
          ),
        ),
      ),
    );
  }

  Widget _buildStatCard({
    required IconData icon,
    required String title,
    required String value,
  }) {
    return Container(
      width: double.infinity,
      padding: const EdgeInsets.all(18),
      decoration: BoxDecoration(
        color: Colors.white,
        borderRadius: BorderRadius.circular(16),
      ),
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          Icon(icon, color: orange, size: 28),
          const SizedBox(height: 15),
          Text(
            value,
            style: const TextStyle(
              fontSize: 27,
              fontWeight: FontWeight.bold,
              color: darkBrown,
            ),
          ),
          Text(title, style: const TextStyle(color: Colors.black54)),
        ],
      ),
    );
  }

  Widget _buildManagementCard({
    required IconData icon,
    required String title,
    required String description,
    required VoidCallback onTap,
  }) {
    return Card(
      color: Colors.white,
      elevation: 0,
      shape: RoundedRectangleBorder(
        borderRadius: BorderRadius.circular(16),
      ),
      child: ListTile(
        contentPadding: const EdgeInsets.all(16),
        leading: CircleAvatar(
          backgroundColor: beige,
          child: Icon(icon, color: darkBrown),
        ),
        title: Text(
          title,
          style: const TextStyle(
            fontWeight: FontWeight.bold,
            color: darkBrown,
          ),
        ),
        subtitle: Padding(
          padding: const EdgeInsets.only(top: 6),
          child: Text(description),
        ),
        trailing: const Icon(Icons.arrow_forward_ios, size: 16),
        onTap: onTap,
      ),
    );
  }
}
