
import 'package:flutter/material.dart';

import '../models/creative_space_model.dart';
import '../services/creative_space_service.dart';

class ProviderCreativeSpacesScreen extends StatefulWidget {
  const ProviderCreativeSpacesScreen({
    super.key,
    required this.service,
  });

  final CreativeSpaceService service;

  @override
  State<ProviderCreativeSpacesScreen> createState() =>
      _ProviderCreativeSpacesScreenState();
}

class _ProviderCreativeSpacesScreenState
    extends State<ProviderCreativeSpacesScreen> {
  late Future<CreativeSpacePage> _spacesFuture;

  @override
  void initState() {
    super.initState();
    _loadSpaces();
  }

  void _loadSpaces() {
    _spacesFuture = widget.service.getMyCreativeSpaces();
  }

  Future<void> _refresh() async {
    setState(_loadSpaces);
    await _spacesFuture;
  }

  void _showMessage(String message) {
    if (!mounted) return;

    ScaffoldMessenger.of(context).showSnackBar(
      SnackBar(content: Text(message)),
    );
  }

  Future<void> _openForm({CreativeSpaceModel? space}) async {
    final result = await showDialog<Map<String, dynamic>>(
      context: context,
      builder: (_) => _CreativeSpaceFormDialog(space: space),
    );

    if (result == null) return;

    try {
      if (space == null) {
        await widget.service.createCreativeSpace(
          name: result['name'],
          description: result['description'],
          address: result['address'],
          capacity: result['capacity'],
          hourlyPrice: result['hourlyPrice'],
          spaceType: result['spaceType'],
          dimensions: result['dimensions'],
          areaSqm: result['areaSqm'],
          artisticStyle: result['artisticStyle'],
          lighting: result['lighting'],
          ventilation: result['ventilation'],
          acoustics: result['acoustics'],
          amenities: result['amenities'],
          policies: result['policies'],
        );

        _showMessage('Thêm phòng chụp thành công!');
      } else {
        await widget.service.updateCreativeSpace(
          id: space.id,
          name: result['name'],
          description: result['description'],
          address: result['address'],
          capacity: result['capacity'],
          hourlyPrice: result['hourlyPrice'],
          spaceType: result['spaceType'],
          dimensions: result['dimensions'],
          areaSqm: result['areaSqm'],
          artisticStyle: result['artisticStyle'],
          lighting: result['lighting'],
          ventilation: result['ventilation'],
          acoustics: result['acoustics'],
          amenities: result['amenities'],
          policies: result['policies'],
        );

        _showMessage('Cập nhật phòng chụp thành công!');
      }

      if (!mounted) return;
      setState(_loadSpaces);
    } catch (e) {
      _showMessage('Không thể lưu phòng: $e');
    }
  }

  Future<void> _deleteSpace(CreativeSpaceModel space) async {
    final confirmed = await showDialog<bool>(
      context: context,
      builder: (dialogContext) => AlertDialog(
        title: const Text('Xóa phòng chụp?'),
        content: Text(
          'Bạn có chắc muốn xóa "${space.name}" không?',
        ),
        actions: [
          TextButton(
            onPressed: () => Navigator.pop(dialogContext, false),
            child: const Text('Hủy'),
          ),
          FilledButton(
            style: FilledButton.styleFrom(
              backgroundColor: Colors.red,
            ),
            onPressed: () => Navigator.pop(dialogContext, true),
            child: const Text('Xóa'),
          ),
        ],
      ),
    );

    if (confirmed != true) return;

    try {
      await widget.service.deleteCreativeSpace(space.id);

      if (!mounted) return;
      setState(_loadSpaces);
      _showMessage('Đã xóa phòng chụp.');
    } catch (e) {
      _showMessage('Không thể xóa phòng: $e');
    }
  }

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      backgroundColor: const Color(0xFFF9F8F6),
      appBar: AppBar(
        title: const Text('Phòng chụp & Studio'),
        backgroundColor: Colors.white,
        foregroundColor: const Color(0xFF49352B),
        elevation: 0,
      ),
      floatingActionButton: FloatingActionButton.extended(
        onPressed: () => _openForm(),
        backgroundColor: const Color(0xFF49352B),
        foregroundColor: Colors.white,
        icon: const Icon(Icons.add),
        label: const Text('Thêm phòng'),
      ),
      body: FutureBuilder<CreativeSpacePage>(
        future: _spacesFuture,
        builder: (context, snapshot) {
          if (snapshot.connectionState == ConnectionState.waiting) {
            return const Center(
              child: CircularProgressIndicator(),
            );
          }

          if (snapshot.hasError) {
            return Center(
              child: Padding(
                padding: const EdgeInsets.all(24),
                child: Column(
                  mainAxisSize: MainAxisSize.min,
                  children: [
                    const Icon(
                      Icons.error_outline,
                      size: 48,
                      color: Colors.red,
                    ),
                    const SizedBox(height: 12),
                    const Text('Không thể tải danh sách phòng chụp.'),
                    const SizedBox(height: 12),
                    ElevatedButton(
                      onPressed: () => setState(_loadSpaces),
                      child: const Text('Thử lại'),
                    ),
                  ],
                ),
              ),
            );
          }

          final spaces = snapshot.data?.content ?? [];

          if (spaces.isEmpty) {
            return RefreshIndicator(
              onRefresh: _refresh,
              child: ListView(
                children: const [
                  SizedBox(height: 130),
                  Icon(
                    Icons.home_work_outlined,
                    size: 64,
                    color: Colors.grey,
                  ),
                  SizedBox(height: 16),
                  Center(
                    child: Text('Bạn chưa có phòng chụp nào.'),
                  ),
                  SizedBox(height: 8),
                  Center(
                    child: Text('Nhấn "Thêm phòng" để đăng phòng đầu tiên.'),
                  ),
                ],
              ),
            );
          }

          return RefreshIndicator(
            onRefresh: _refresh,
            child: ListView.builder(
              padding: const EdgeInsets.fromLTRB(16, 16, 16, 90),
              itemCount: spaces.length,
              itemBuilder: (context, index) {
                final space = spaces[index];

                return Card(
                  color: Colors.white,
                  margin: const EdgeInsets.only(bottom: 14),
                  child: Padding(
                    padding: const EdgeInsets.all(12),
                    child: Column(
                      children: [
                        ListTile(
                          contentPadding: EdgeInsets.zero,
                          leading: const CircleAvatar(
                            backgroundColor: Color(0xFFF7F3EE),
                            child: Icon(
                              Icons.home_work_outlined,
                              color: Color(0xFF49352B),
                            ),
                          ),
                          title: Text(
                            space.name,
                            style: const TextStyle(
                              fontWeight: FontWeight.bold,
                            ),
                          ),
                          subtitle: Padding(
                            padding: const EdgeInsets.only(top: 8),
                            child: Text(
                              '${space.address}\n'
                              '${space.spaceType} • '
                              '${space.hourlyPrice.toStringAsFixed(0)} VNĐ/giờ\n'
                              'Sức chứa: ${space.capacity} người',
                            ),
                          ),
                          isThreeLine: true,
                        ),
                        const Divider(),
                        Row(
                          mainAxisAlignment: MainAxisAlignment.end,
                          children: [
                            TextButton.icon(
                              onPressed: () => _openForm(space: space),
                              icon: const Icon(Icons.edit_outlined),
                              label: const Text('Sửa'),
                            ),
                            const SizedBox(width: 8),
                            TextButton.icon(
                              onPressed: () => _deleteSpace(space),
                              style: TextButton.styleFrom(
                                foregroundColor: Colors.red,
                              ),
                              icon: const Icon(Icons.delete_outline),
                              label: const Text('Xóa'),
                            ),
                          ],
                        ),
                      ],
                    ),
                  ),
                );
              },
            ),
          );
        },
      ),
    );
  }
}

class _CreativeSpaceFormDialog extends StatefulWidget {
  const _CreativeSpaceFormDialog({this.space});

  final CreativeSpaceModel? space;

  @override
  State<_CreativeSpaceFormDialog> createState() =>
      _CreativeSpaceFormDialogState();
}

class _CreativeSpaceFormDialogState
    extends State<_CreativeSpaceFormDialog> {
  final _formKey = GlobalKey<FormState>();

  late final TextEditingController _name;
  late final TextEditingController _description;
  late final TextEditingController _address;
  late final TextEditingController _capacity;
  late final TextEditingController _hourlyPrice;
  late final TextEditingController _spaceType;
  late final TextEditingController _dimensions;
  late final TextEditingController _areaSqm;
  late final TextEditingController _artisticStyle;
  late final TextEditingController _lighting;
  late final TextEditingController _ventilation;
  late final TextEditingController _acoustics;
  late final TextEditingController _amenities;
  late final TextEditingController _policies;

  @override
  void initState() {
    super.initState();

    final s = widget.space;

    _name = TextEditingController(text: s?.name ?? '');
    _description = TextEditingController(text: s?.description ?? '');
    _address = TextEditingController(text: s?.address ?? '');
    _capacity = TextEditingController(
      text: s == null ? '' : s.capacity.toString(),
    );
    _hourlyPrice = TextEditingController(
      text: s == null ? '' : s.hourlyPrice.toString(),
    );
    _spaceType = TextEditingController(text: s?.spaceType ?? 'STUDIO');
    _dimensions = TextEditingController(text: s?.dimensions ?? '');
    _areaSqm = TextEditingController(
      text: s?.areaSqm?.toString() ?? '',
    );
    _artisticStyle = TextEditingController(text: s?.artisticStyle ?? '');
    _lighting = TextEditingController(text: s?.lighting ?? '');
    _ventilation = TextEditingController(text: s?.ventilation ?? '');
    _acoustics = TextEditingController(text: s?.acoustics ?? '');
    _amenities = TextEditingController(
      text: s?.amenities.join(', ') ?? '',
    );
    _policies = TextEditingController(text: s?.policies ?? '');
  }

  @override
  void dispose() {
    _name.dispose();
    _description.dispose();
    _address.dispose();
    _capacity.dispose();
    _hourlyPrice.dispose();
    _spaceType.dispose();
    _dimensions.dispose();
    _areaSqm.dispose();
    _artisticStyle.dispose();
    _lighting.dispose();
    _ventilation.dispose();
    _acoustics.dispose();
    _amenities.dispose();
    _policies.dispose();
    super.dispose();
  }

  String? _required(String? value) {
    if (value == null || value.trim().isEmpty) {
      return 'Trường này không được để trống';
    }
    return null;
  }

  Widget _field(
    String label,
    TextEditingController controller, {
    bool required = false,
    TextInputType keyboardType = TextInputType.text,
    int maxLines = 1,
    String? hint,
  }) {
    return Padding(
      padding: const EdgeInsets.only(bottom: 14),
      child: TextFormField(
        controller: controller,
        keyboardType: keyboardType,
        maxLines: maxLines,
        decoration: InputDecoration(
          labelText: required ? '$label *' : label,
          hintText: hint,
          border: const OutlineInputBorder(),
        ),
        validator: required ? _required : null,
      ),
    );
  }

  void _submit() {
    if (!_formKey.currentState!.validate()) return;

    final capacity = int.tryParse(_capacity.text.trim());
    final price = double.tryParse(_hourlyPrice.text.trim());
    final area = double.tryParse(_areaSqm.text.trim());

    if (capacity == null || capacity <= 0) {
      ScaffoldMessenger.of(context).showSnackBar(
        const SnackBar(content: Text('Sức chứa phải lớn hơn 0.')),
      );
      return;
    }

    if (price == null || price < 0) {
      ScaffoldMessenger.of(context).showSnackBar(
        const SnackBar(content: Text('Giá thuê không hợp lệ.')),
      );
      return;
    }

    if (_areaSqm.text.trim().isNotEmpty &&
        (area == null || area <= 0)) {
      ScaffoldMessenger.of(context).showSnackBar(
        const SnackBar(content: Text('Diện tích không hợp lệ.')),
      );
      return;
    }

    Navigator.pop(context, {
      'name': _name.text.trim(),
      'description': _description.text.trim().isEmpty
          ? null
          : _description.text.trim(),
      'address': _address.text.trim(),
      'capacity': capacity,
      'hourlyPrice': price,
      'spaceType': _spaceType.text.trim(),
      'dimensions': _dimensions.text.trim(),
      'areaSqm': area,
      'artisticStyle': _artisticStyle.text.trim().isEmpty
          ? null
          : _artisticStyle.text.trim(),
      'lighting': _lighting.text.trim().isEmpty
          ? null
          : _lighting.text.trim(),
      'ventilation': _ventilation.text.trim().isEmpty
          ? null
          : _ventilation.text.trim(),
      'acoustics': _acoustics.text.trim().isEmpty
          ? null
          : _acoustics.text.trim(),
      'amenities': _amenities.text
          .split(',')
          .map((e) => e.trim())
          .where((e) => e.isNotEmpty)
          .toList(),
      'policies': _policies.text.trim().isEmpty
          ? null
          : _policies.text.trim(),
    });
  }

  @override
  Widget build(BuildContext context) {
    final isEditing = widget.space != null;

    return AlertDialog(
      title: Text(isEditing ? 'Chỉnh sửa phòng' : 'Thêm phòng chụp'),
      content: SizedBox(
        width: 500,
        child: SingleChildScrollView(
          child: Form(
            key: _formKey,
            child: Column(
              mainAxisSize: MainAxisSize.min,
              children: [
                _field('Tên phòng', _name, required: true),
                _field(
                  'Mô tả',
                  _description,
                  maxLines: 3,
                ),
                _field('Địa chỉ', _address, required: true),
                _field(
                  'Loại phòng',
                  _spaceType,
                  required: true,
                  hint: 'Nhập giá trị backend hỗ trợ, ví dụ STUDIO',
                ),
                _field(
                  'Kích thước',
                  _dimensions,
                  required: true,
                  hint: 'Ví dụ: 5m x 6m',
                ),
                _field(
                  'Sức chứa',
                  _capacity,
                  required: true,
                  keyboardType: TextInputType.number,
                ),
                _field(
                  'Giá thuê mỗi giờ (VNĐ)',
                  _hourlyPrice,
                  required: true,
                  keyboardType: const TextInputType.numberWithOptions(
                    decimal: true,
                  ),
                ),
                _field(
                  'Diện tích (m²)',
                  _areaSqm,
                  keyboardType: const TextInputType.numberWithOptions(
                    decimal: true,
                  ),
                ),
                _field('Phong cách nghệ thuật', _artisticStyle),
                _field('Ánh sáng', _lighting),
                _field('Thông gió', _ventilation),
                _field('Cách âm', _acoustics),
                _field(
                  'Tiện ích',
                  _amenities,
                  hint: 'Ví dụ: Wi-Fi, Máy lạnh, Phông nền',
                ),
                _field(
                  'Chính sách',
                  _policies,
                  maxLines: 3,
                ),
              ],
            ),
          ),
        ),
      ),
      actions: [
        TextButton(
          onPressed: () => Navigator.pop(context),
          child: const Text('Hủy'),
        ),
        FilledButton(
          onPressed: _submit,
          style: FilledButton.styleFrom(
            backgroundColor: const Color(0xFF49352B),
          ),
          child: Text(isEditing ? 'Lưu thay đổi' : 'Tạo phòng'),
        ),
      ],
    );
  }
}
