
import 'package:flutter/material.dart';

import '../models/resource_model.dart';
import '../services/resource_service.dart';

class ProviderConsumablesScreen extends StatefulWidget {
  const ProviderConsumablesScreen({
    super.key,
    required this.service,
  });

  final ResourceService service;

  @override
  State<ProviderConsumablesScreen> createState() =>
      _ProviderConsumablesScreenState();
}

class _ProviderConsumablesScreenState
    extends State<ProviderConsumablesScreen> {
  static const Color darkBrown = Color(0xFF49352B);
  static const Color beige = Color(0xFFF7F3EE);
  static const Color orange = Color(0xFFFF6500);

  List<ResourceModel> _items = [];
  bool _loading = true;
  String? _error;

  @override
  void initState() {
    super.initState();
    _loadItems();
  }

  Future<void> _loadItems() async {
    setState(() {
      _loading = true;
      _error = null;
    });

    try {
      final result = await widget.service.getResources(
        type: 'CONSUMABLE',
        page: 0,
        size: 100,
      );

      if (!mounted) return;

      setState(() {
        _items = result;
        _loading = false;
      });
    } catch (e) {
      if (!mounted) return;

      setState(() {
        _error = e.toString();
        _loading = false;
      });
    }
  }

  Future<void> _showForm({ResourceModel? item}) async {
    final formKey = GlobalKey<FormState>();

    final name = TextEditingController(text: item?.name ?? '');
    final description =
        TextEditingController(text: item?.description ?? '');
    final category = TextEditingController(
      text: item?.attributes['category']?.toString() ?? '',
    );
    final stock = TextEditingController(
      text: item?.attributes['stockQuantity']?.toString() ?? '0',
    );
    final reorder = TextEditingController(
      text: item?.attributes['reorderLevel']?.toString() ?? '0',
    );
    final price = TextEditingController(
      text: item?.attributes['unitPrice']?.toString() ?? '0',
    );
    final unit = TextEditingController(
      text: item?.attributes['unit']?.toString() ?? 'unit',
    );
    final expiry = TextEditingController(
      text: item?.attributes['expiryDate']?.toString() ?? '',
    );

    String status = item?.status ?? 'ACTIVE';
    bool saving = false;
    String? formError;

    final saved = await showDialog<bool>(
      context: context,
      builder: (dialogContext) {
        return StatefulBuilder(
          builder: (context, setDialogState) {
            Future<void> save() async {
              if (!formKey.currentState!.validate()) return;

              setDialogState(() {
                saving = true;
                formError = null;
              });

              try {
                final attributes = <String, dynamic>{
                  'category': category.text.trim(),
                  'stockQuantity': int.parse(stock.text.trim()),
                  'reorderLevel': int.parse(reorder.text.trim()),
                  'unitPrice': double.parse(price.text.trim()),
                  'unit': unit.text.trim(),
                  'expiryDate': expiry.text.trim().isEmpty
                      ? null
                      : expiry.text.trim(),
                  'status': status,
                };

                if (item == null) {
                  await widget.service.createResource(
                    type: 'CONSUMABLE',
                    name: name.text.trim(),
                    description: description.text.trim(),
                    attributes: attributes,
                  );
                } else {
                  await widget.service.updateResource(
                    type: 'CONSUMABLE',
                    id: item.id,
                    name: name.text.trim(),
                    description: description.text.trim(),
                    attributes: attributes,
                  );
                }

                if (dialogContext.mounted) {
                  Navigator.pop(dialogContext, true);
                }
              } catch (e) {
                setDialogState(() {
                  saving = false;
                  formError = e.toString();
                });
              }
            }

            return AlertDialog(
              title: Text(
                item == null ? 'Thêm vật tư' : 'Cập nhật vật tư',
              ),
              content: SizedBox(
                width: 450,
                child: SingleChildScrollView(
                  child: Form(
                    key: formKey,
                    child: Column(
                      mainAxisSize: MainAxisSize.min,
                      children: [
                        _field(name, 'Tên vật tư', required: true),
                        _field(
                          description,
                          'Mô tả',
                          maxLines: 2,
                        ),
                        _field(category, 'Danh mục', required: true),
                        _field(
                          stock,
                          'Số lượng tồn kho',
                          required: true,
                          integer: true,
                        ),
                        _field(
                          reorder,
                          'Ngưỡng nhập thêm',
                          required: true,
                          integer: true,
                        ),
                        _field(
                          price,
                          'Giá mỗi đơn vị',
                          required: true,
                          number: true,
                        ),
                        _field(unit, 'Đơn vị tính', required: true),
                        _field(
                          expiry,
                          'Hạn sử dụng (YYYY-MM-DD)',
                        ),
                        const SizedBox(height: 12),
                        DropdownButtonFormField<String>(
                          initialValue: status,
                          decoration: const InputDecoration(
                            labelText: 'Trạng thái',
                            border: OutlineInputBorder(),
                          ),
                          items: const [
                            DropdownMenuItem(
                              value: 'ACTIVE',
                              child: Text('Đang hoạt động'),
                            ),
                            DropdownMenuItem(
                              value: 'INACTIVE',
                              child: Text('Ngừng hoạt động'),
                            ),
                          ],
                          onChanged: (value) {
                            if (value != null) {
                              setDialogState(() => status = value);
                            }
                          },
                        ),
                        if (formError != null) ...[
                          const SizedBox(height: 12),
                          Text(
                            formError!,
                            style: const TextStyle(color: Colors.red),
                          ),
                        ],
                      ],
                    ),
                  ),
                ),
              ),
              actions: [
                TextButton(
                  onPressed: saving
                      ? null
                      : () => Navigator.pop(dialogContext, false),
                  child: const Text('Hủy'),
                ),
                FilledButton(
                  onPressed: saving ? null : save,
                  child: saving
                      ? const SizedBox(
                          width: 18,
                          height: 18,
                          child: CircularProgressIndicator(
                            strokeWidth: 2,
                          ),
                        )
                      : const Text('Lưu'),
                ),
              ],
            );
          },
        );
      },
    );

    name.dispose();
    description.dispose();
    category.dispose();
    stock.dispose();
    reorder.dispose();
    price.dispose();
    unit.dispose();
    expiry.dispose();

    if (saved == true && mounted) {
      await _loadItems();

      if (!mounted) return;

      ScaffoldMessenger.of(context).showSnackBar(
        SnackBar(
          content: Text(
            item == null
                ? 'Đã thêm vật tư thành công'
                : 'Đã cập nhật vật tư',
          ),
        ),
      );
    }
  }

  Widget _field(
    TextEditingController controller,
    String label, {
    bool required = false,
    bool number = false,
    bool integer = false,
    int maxLines = 1,
  }) {
    return Padding(
      padding: const EdgeInsets.only(bottom: 12),
      child: TextFormField(
        controller: controller,
        maxLines: maxLines,
        keyboardType: number || integer
            ? const TextInputType.numberWithOptions(decimal: true)
            : TextInputType.text,
        decoration: InputDecoration(
          labelText: label,
          border: const OutlineInputBorder(),
        ),
        validator: (value) {
          final text = value?.trim() ?? '';

          if (required && text.isEmpty) {
            return 'Vui lòng nhập $label';
          }

          if (integer && text.isNotEmpty) {
            final parsed = int.tryParse(text);
            if (parsed == null || parsed < 0) {
              return '$label phải là số nguyên không âm';
            }
          }

          if (number && text.isNotEmpty) {
            final parsed = double.tryParse(text);
            if (parsed == null || parsed < 0) {
              return '$label không hợp lệ';
            }
          }

          return null;
        },
      ),
    );
  }

  Future<void> _deleteItem(ResourceModel item) async {
    final confirmed = await showDialog<bool>(
      context: context,
      builder: (dialogContext) => AlertDialog(
        title: const Text('Xóa vật tư'),
        content: Text('Bạn có chắc muốn xóa "${item.name}" không?'),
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
      await widget.service.deleteResource(
        type: 'CONSUMABLE',
        id: item.id,
      );

      if (!mounted) return;

      await _loadItems();

      if (!mounted) return;

      ScaffoldMessenger.of(context).showSnackBar(
        const SnackBar(content: Text('Đã xóa vật tư')),
      );
    } catch (e) {
      if (!mounted) return;

      ScaffoldMessenger.of(context).showSnackBar(
        SnackBar(content: Text('Không thể xóa vật tư: $e')),
      );
    }
  }

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      backgroundColor: beige,
      appBar: AppBar(
        backgroundColor: beige,
        title: const Text(
          'Quản lý vật tư tiêu hao',
          style: TextStyle(
            color: darkBrown,
            fontWeight: FontWeight.bold,
          ),
        ),
      ),
      floatingActionButton: FloatingActionButton.extended(
        onPressed: () => _showForm(),
        backgroundColor: orange,
        foregroundColor: Colors.white,
        icon: const Icon(Icons.add),
        label: const Text('Thêm vật tư'),
      ),
      body: _loading
          ? const Center(child: CircularProgressIndicator())
          : _error != null
              ? Center(
                  child: Padding(
                    padding: const EdgeInsets.all(24),
                    child: Column(
                      mainAxisSize: MainAxisSize.min,
                      children: [
                        const Icon(
                          Icons.error_outline,
                          color: Colors.red,
                          size: 45,
                        ),
                        const SizedBox(height: 12),
                        const Text('Không thể tải danh sách vật tư'),
                        const SizedBox(height: 8),
                        Text(
                          _error!,
                          textAlign: TextAlign.center,
                        ),
                        const SizedBox(height: 16),
                        FilledButton(
                          onPressed: _loadItems,
                          child: const Text('Thử lại'),
                        ),
                      ],
                    ),
                  ),
                )
              : RefreshIndicator(
                  onRefresh: _loadItems,
                  child: _items.isEmpty
                      ? ListView(
                          physics: const AlwaysScrollableScrollPhysics(),
                          children: const [
                            SizedBox(height: 150),
                            Icon(
                              Icons.inventory_2_outlined,
                              size: 60,
                              color: Colors.grey,
                            ),
                            SizedBox(height: 16),
                            Center(
                              child: Text('Bạn chưa có vật tư nào'),
                            ),
                            SizedBox(height: 100),
                          ],
                        )
                      : ListView.builder(
                          padding: const EdgeInsets.fromLTRB(
                            16, 16, 16, 90,
                          ),
                          itemCount: _items.length,
                          itemBuilder: (context, index) {
                            final item = _items[index];
                            final attributes = item.attributes;

                            return Card(
                              color: Colors.white,
                              margin: const EdgeInsets.only(bottom: 12),
                              child: ListTile(
                                contentPadding: const EdgeInsets.all(16),
                                leading: const CircleAvatar(
                                  backgroundColor: beige,
                                  child: Icon(
                                    Icons.inventory_2,
                                    color: darkBrown,
                                  ),
                                ),
                                title: Text(
                                  item.name,
                                  style: const TextStyle(
                                    fontWeight: FontWeight.bold,
                                  ),
                                ),
                                subtitle: Padding(
                                  padding: const EdgeInsets.only(top: 8),
                                  child: Text(
                                    'Danh mục: ${attributes['category'] ?? '-'}\n'
                                    'Tồn kho: ${attributes['stockQuantity'] ?? 0} ${attributes['unit'] ?? ''}\n'
                                    'Ngưỡng nhập thêm: ${attributes['reorderLevel'] ?? 0}\n'
                                    'Đơn giá: ${attributes['unitPrice'] ?? 0}\n'
                                    'Trạng thái: ${item.status ?? '-'}',
                                  ),
                                ),
                                isThreeLine: true,
                                trailing: PopupMenuButton<String>(
                                  onSelected: (value) {
                                    if (value == 'edit') {
                                      _showForm(item: item);
                                    } else if (value == 'delete') {
                                      _deleteItem(item);
                                    }
                                  },
                                  itemBuilder: (context) => const [
                                    PopupMenuItem(
                                      value: 'edit',
                                      child: Text('Chỉnh sửa'),
                                    ),
                                    PopupMenuItem(
                                      value: 'delete',
                                      child: Text('Xóa'),
                                    ),
                                  ],
                                ),
                              ),
                            );
                          },
                        ),
                ),
    );
  }
}
