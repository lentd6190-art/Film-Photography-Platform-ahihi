
import 'package:flutter/material.dart';

import '../models/resource_model.dart';
import '../services/resource_service.dart';

class ProviderEquipmentScreen extends StatefulWidget {
  const ProviderEquipmentScreen({
    super.key,
    required this.service,
  });

  final ResourceService service;

  @override
  State<ProviderEquipmentScreen> createState() =>
      _ProviderEquipmentScreenState();
}

class _ProviderEquipmentScreenState
    extends State<ProviderEquipmentScreen> {
  static const Color darkBrown = Color(0xFF49352B);
  static const Color beige = Color(0xFFF7F3EE);
  static const Color orange = Color(0xFFFF6500);

  List<ResourceModel> _equipment = [];
  bool _loading = true;
  String? _error;

  @override
  void initState() {
    super.initState();
    _loadEquipment();
  }

  Future<void> _loadEquipment() async {
    setState(() {
      _loading = true;
      _error = null;
    });

    try {
      final result = await widget.service.getResources(
        type: 'EQUIPMENT',
        page: 0,
        size: 100,
      );

      if (!mounted) return;

      setState(() {
        _equipment = result;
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

    final nameController =
        TextEditingController(text: item?.name ?? '');
    final descriptionController =
        TextEditingController(text: item?.description ?? '');
    final categoryController = TextEditingController(
      text: item?.attributes['category']?.toString() ?? '',
    );
    final brandController = TextEditingController(
      text: item?.attributes['brand']?.toString() ?? '',
    );
    final modelController = TextEditingController(
      text: item?.attributes['model']?.toString() ?? '',
    );
    final priceController = TextEditingController(
      text: item?.attributes['rentalPrice']?.toString() ?? '0',
    );
    final quantityController = TextEditingController(
      text: item?.attributes['totalQuantity']?.toString() ?? '1',
    );

    String condition =
        item?.attributes['equipmentCondition']?.toString() ?? 'GOOD';
    String status =
        item?.status ?? 'AVAILABLE';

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
                  'category': categoryController.text.trim(),
                  'brand': brandController.text.trim().isEmpty
                      ? null
                      : brandController.text.trim(),
                  'model': modelController.text.trim().isEmpty
                      ? null
                      : modelController.text.trim(),
                  'equipmentCondition': condition,
                  'rentalPrice':
                      double.parse(priceController.text.trim()),
                  'totalQuantity':
                      int.parse(quantityController.text.trim()),
                  'status': status,
                };

                if (item == null) {
                  await widget.service.createResource(
                    type: 'EQUIPMENT',
                    name: nameController.text.trim(),
                    description: descriptionController.text.trim(),
                    attributes: attributes,
                  );
                } else {
                  await widget.service.updateResource(
                    type: 'EQUIPMENT',
                    id: item.id,
                    name: nameController.text.trim(),
                    description: descriptionController.text.trim(),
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
                item == null ? 'ThÃªm thiáº¿t bá»‹' : 'Cáº­p nháº­t thiáº¿t bá»‹',
              ),
              content: SizedBox(
                width: 450,
                child: SingleChildScrollView(
                  child: Form(
                    key: formKey,
                    child: Column(
                      mainAxisSize: MainAxisSize.min,
                      children: [
                        _field(
                          nameController,
                          'TÃªn thiáº¿t bá»‹',
                          required: true,
                        ),
                        _field(
                          descriptionController,
                          'MÃ´ táº£',
                          maxLines: 2,
                        ),
                        _field(
                          categoryController,
                          'Danh má»¥c',
                          required: true,
                        ),
                        _field(brandController, 'ThÆ°Æ¡ng hiá»‡u'),
                        _field(modelController, 'Model'),
                        _field(
                          priceController,
                          'GiÃ¡ thuÃª',
                          number: true,
                          required: true,
                        ),
                        _field(
                          quantityController,
                          'Sá»‘ lÆ°á»£ng',
                          number: true,
                          required: true,
                          integer: true,
                        ),
                        const SizedBox(height: 12),
                        DropdownButtonFormField<String>(
                          initialValue: condition,
                          decoration: const InputDecoration(
                            labelText: 'TÃ¬nh tráº¡ng thiáº¿t bá»‹',
                            border: OutlineInputBorder(),
                          ),
                          items: const [
                            DropdownMenuItem(
                              value: 'NEW',
                              child: Text('Má»›i'),
                            ),
                            DropdownMenuItem(
                              value: 'EXCELLENT',
                              child: Text('Xuáº¥t sáº¯c'),
                            ),
                            DropdownMenuItem(
                              value: 'GOOD',
                              child: Text('Tá»‘t'),
                            ),
                            DropdownMenuItem(
                              value: 'FAIR',
                              child: Text('KhÃ¡'),
                            ),
                            DropdownMenuItem(
                              value: 'POOR',
                              child: Text('KÃ©m'),
                            ),
                            DropdownMenuItem(
                              value: 'DAMAGED',
                              child: Text('HÆ° há»ng'),
                            ),
                          ],
                          onChanged: (value) {
                            if (value != null) {
                              setDialogState(() => condition = value);
                            }
                          },
                        ),
                        const SizedBox(height: 12),
                        DropdownButtonFormField<String>(
                          initialValue: status,
                          decoration: const InputDecoration(
                            labelText: 'Tráº¡ng thÃ¡i',
                            border: OutlineInputBorder(),
                          ),
                          items: const [
                            DropdownMenuItem(
                              value: 'AVAILABLE',
                              child: Text('CÃ³ sáºµn'),
                            ),
                            DropdownMenuItem(
                              value: 'RENTED',
                              child: Text('Äang Ä‘Æ°á»£c thuÃª'),
                            ),
                            DropdownMenuItem(
                              value: 'MAINTENANCE',
                              child: Text('Äang báº£o trÃ¬'),
                            ),
                            DropdownMenuItem(
                              value: 'INACTIVE',
                              child: Text('Ngá»«ng hoáº¡t Ä‘á»™ng'),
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
                  child: const Text('Há»§y'),
                ),
                FilledButton(
                  onPressed: saving ? null : save,
                  child: saving
                      ? const SizedBox(
                          height: 18,
                          width: 18,
                          child: CircularProgressIndicator(
                            strokeWidth: 2,
                          ),
                        )
                      : const Text('LÆ°u'),
                ),
              ],
            );
          },
        );
      },
    );

    nameController.dispose();
    descriptionController.dispose();
    categoryController.dispose();
    brandController.dispose();
    modelController.dispose();
    priceController.dispose();
    quantityController.dispose();

    if (saved == true && mounted) {
      await _loadEquipment();
       if (!mounted) return;
      ScaffoldMessenger.of(context).showSnackBar(
        SnackBar(
          content: Text(
            item == null
                ? 'ÄÃ£ thÃªm thiáº¿t bá»‹ thÃ nh cÃ´ng'
                : 'ÄÃ£ cáº­p nháº­t thiáº¿t bá»‹',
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
        keyboardType: number
            ? const TextInputType.numberWithOptions(decimal: true)
            : TextInputType.text,
        decoration: InputDecoration(
          labelText: label,
          border: const OutlineInputBorder(),
        ),
        validator: (value) {
          final text = value?.trim() ?? '';

          if (required && text.isEmpty) {
            return 'Vui lÃ²ng nháº­p $label';
          }

          if (number && text.isNotEmpty) {
            final parsed = double.tryParse(text);

            if (parsed == null || parsed < 0) {
              return '$label khÃ´ng há»£p lá»‡';
            }

            if (integer && parsed != parsed.roundToDouble()) {
              return '$label pháº£i lÃ  sá»‘ nguyÃªn';
            }

            if (label == 'Sá»‘ lÆ°á»£ng' && parsed < 1) {
              return 'Sá»‘ lÆ°á»£ng pháº£i Ã­t nháº¥t lÃ  1';
            }
          }

          return null;
        },
      ),
    );
  }

  Future<void> _deleteEquipment(ResourceModel item) async {
    final confirmed = await showDialog<bool>(
      context: context,
      builder: (dialogContext) => AlertDialog(
        title: const Text('XÃ³a thiáº¿t bá»‹'),
        content: Text('Báº¡n cÃ³ cháº¯c muá»‘n xÃ³a "${item.name}" khÃ´ng?'),
        actions: [
          TextButton(
            onPressed: () => Navigator.pop(dialogContext, false),
            child: const Text('Há»§y'),
          ),
          FilledButton(
            style: FilledButton.styleFrom(
              backgroundColor: Colors.red,
            ),
            onPressed: () => Navigator.pop(dialogContext, true),
            child: const Text('XÃ³a'),
          ),
        ],
      ),
    );

    if (confirmed != true) return;

    try {
      await widget.service.deleteResource(
        type: 'EQUIPMENT',
        id: item.id,
      );

      if (!mounted) return;

      await _loadEquipment();

      if (!mounted) return;

      ScaffoldMessenger.of(context).showSnackBar(
        const SnackBar(content: Text('ÄÃ£ xÃ³a thiáº¿t bá»‹')),
      );
    } catch (e) {
      if (!mounted) return;

      ScaffoldMessenger.of(context).showSnackBar(
        SnackBar(content: Text('KhÃ´ng thá»ƒ xÃ³a thiáº¿t bá»‹: $e')),
      );
    }
  }

  String _conditionLabel(String? value) {
    switch (value) {
      case 'NEW':
        return 'Má»›i';
      case 'EXCELLENT':
        return 'Xuáº¥t sáº¯c';
      case 'GOOD':
        return 'Tá»‘t';
      case 'FAIR':
        return 'KhÃ¡';
      case 'POOR':
        return 'KÃ©m';
      case 'DAMAGED':
        return 'HÆ° há»ng';
      default:
        return value ?? 'ChÆ°a xÃ¡c Ä‘á»‹nh';
    }
  }

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      backgroundColor: beige,
      appBar: AppBar(
        title: const Text(
          'Quáº£n lÃ½ thiáº¿t bá»‹',
          style: TextStyle(
            color: darkBrown,
            fontWeight: FontWeight.bold,
          ),
        ),
        backgroundColor: beige,
      ),
      floatingActionButton: FloatingActionButton.extended(
        onPressed: () => _showForm(),
        backgroundColor: orange,
        foregroundColor: Colors.white,
        icon: const Icon(Icons.add),
        label: const Text('ThÃªm thiáº¿t bá»‹'),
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
                        const Text('KhÃ´ng thá»ƒ táº£i danh sÃ¡ch thiáº¿t bá»‹'),
                        const SizedBox(height: 8),
                        Text(
                          _error!,
                          textAlign: TextAlign.center,
                        ),
                        const SizedBox(height: 16),
                        FilledButton(
                          onPressed: _loadEquipment,
                          child: const Text('Thá»­ láº¡i'),
                        ),
                      ],
                    ),
                  ),
                )
              : RefreshIndicator(
                  onRefresh: _loadEquipment,
                  child: _equipment.isEmpty
                      ? ListView(
                          physics: const AlwaysScrollableScrollPhysics(),
                          children: const [
                            SizedBox(height: 150),
                            Icon(
                              Icons.camera_alt_outlined,
                              size: 60,
                              color: Colors.grey,
                            ),
                            SizedBox(height: 16),
                            Center(
                              child: Text('Báº¡n chÆ°a cÃ³ thiáº¿t bá»‹ nÃ o'),
                            ),
                            SizedBox(height: 100),
                          ],
                        )
                      : ListView.builder(
                          padding: const EdgeInsets.fromLTRB(
                            16, 16, 16, 90,
                          ),
                          itemCount: _equipment.length,
                          itemBuilder: (context, index) {
                            final item = _equipment[index];
                            final attributes = item.attributes;

                            return Card(
                              color: Colors.white,
                              margin: const EdgeInsets.only(bottom: 12),
                              child: ListTile(
                                contentPadding: const EdgeInsets.all(16),
                                leading: const CircleAvatar(
                                  backgroundColor: beige,
                                  child: Icon(
                                    Icons.camera_alt,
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
                                    'Danh má»¥c: ${attributes['category'] ?? '-'}\n'
                                    'ThÆ°Æ¡ng hiá»‡u: ${attributes['brand'] ?? '-'}\n'
                                    'GiÃ¡ thuÃª: ${attributes['rentalPrice'] ?? 0}\n'
                                    'Sá»‘ lÆ°á»£ng: ${attributes['totalQuantity'] ?? 1}\n'
                                    'TÃ¬nh tráº¡ng: ${_conditionLabel(attributes['equipmentCondition']?.toString())}',
                                  ),
                                ),
                                isThreeLine: true,
                                trailing: PopupMenuButton<String>(
                                  onSelected: (value) {
                                    if (value == 'edit') {
                                      _showForm(item: item);
                                    } else if (value == 'delete') {
                                      _deleteEquipment(item);
                                    }
                                  },
                                  itemBuilder: (context) => const [
                                    PopupMenuItem(
                                      value: 'edit',
                                      child: Text('Chá»‰nh sá»­a'),
                                    ),
                                    PopupMenuItem(
                                      value: 'delete',
                                      child: Text('XÃ³a'),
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
