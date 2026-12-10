
import 'package:flutter/material.dart';
import '../services/auth_service.dart';
import '../../../core/network/api_client.dart';
import '../../../core/storage/token_storage.dart';
import 'package:dio/dio.dart';

class LoginFormPanel extends StatefulWidget {
  const LoginFormPanel({super.key});

  @override
  State<LoginFormPanel> createState() => _LoginFormPanelState();
}

class _LoginFormPanelState extends State<LoginFormPanel> {
  static const Color darkBrown = Color(0xFF49352B);
  static const Color orange = Color(0xFFFF6500);
  static const Color muted = Color(0xFF8A8178);

  final _emailController = TextEditingController();
  final _passwordController = TextEditingController();

  final _tokenStorage = TokenStorage();

  late final AuthService _authService = AuthService(
    apiClient: ApiClient(
      baseUrl: 'http://localhost:5000',
      tokenStorage: _tokenStorage,
    ),
    tokenStorage: _tokenStorage,
  );

  bool _isLoading = false;
  bool _obscurePassword = true;

  @override
  void dispose() {
    _emailController.dispose();
    _passwordController.dispose();
    super.dispose();
  }

  
Future<void> _login() async {
    final email = _emailController.text.trim();
    final password = _passwordController.text;

    if (email.isEmpty || password.isEmpty) {
      _showMessage('Vui lòng nhập email và mật khẩu.');
      return;
    }

    setState(() => _isLoading = true);

    try {
      // 1. Đăng nhập và nhận response từ Backend
      final loginData = await _authService.login(
        email: email,
        password: password,
      );

      // 2. Lấy access token
      final accessToken = loginData['accessToken'] as String;

      // 3. Đọc Role từ JWT
      final roles = _authService.getRolesFromAccessToken(
        accessToken,
      );

      if (!mounted) return;

      // 4. Kiểm tra quyền Photographer
      if (roles.contains('PHOTOGRAPHER')) {
        _showMessage('Đăng nhập thành công!');

        Navigator.pushNamedAndRemoveUntil(
          context,
          '/discovery',
          (route) => false,
        );

        return;
      }

      // 5. Các Role chưa được hỗ trợ trên mobile
      await _authService.logout();

      if (!mounted) return;

      if (roles.isEmpty) {
        _showMessage('Tài khoản chưa được cấp Role.');
      } else {
        _showMessage(
          'Ứng dụng mobile hiện chưa hỗ trợ Role: ${roles.join(', ')}',
        );
      }
    } catch (e) {
      if (!mounted) return;

      String message = 'Đăng nhập thất bại. Vui lòng thử lại.';

      if (e is DioException) {
        final data = e.response?.data;

        if (data is String && data.isNotEmpty) {
          message = data;
        } else if (data is Map) {
          message = data['message']?.toString() ??
              data['error']?.toString() ??
              message;
        } else if (e.response == null) {
          message = 'Không thể kết nối đến Gateway.';
        }
      } else if (e is FormatException) {
        message = 'Không thể xác định quyền tài khoản.';
        await _authService.logout();
      }

      _showMessage(message);
    } finally {
      if (mounted) {
        setState(() => _isLoading = false);
      }
    }
  }


  void _showMessage(String message) {
    ScaffoldMessenger.of(context).showSnackBar(
      SnackBar(content: Text(message)),
    );
  }

  InputDecoration _inputDecoration(String hint) {
    return InputDecoration(
      hintText: hint,
      hintStyle: const TextStyle(
        fontSize: 13,
        color: Color(0xFFAAA39B),
      ),
      filled: true,
      fillColor: Colors.white,
      contentPadding: const EdgeInsets.symmetric(
        horizontal: 14,
        vertical: 14,
      ),
      border: OutlineInputBorder(
        borderRadius: BorderRadius.circular(10),
        borderSide: const BorderSide(color: Color(0xFFE3DED8)),
      ),
      enabledBorder: OutlineInputBorder(
        borderRadius: BorderRadius.circular(10),
        borderSide: const BorderSide(color: Color(0xFFE3DED8)),
      ),
      focusedBorder: OutlineInputBorder(
        borderRadius: BorderRadius.circular(10),
        borderSide: const BorderSide(color: orange, width: 1.3),
      ),
    );
  }

  @override
  Widget build(BuildContext context) {
    return Column(
      crossAxisAlignment: CrossAxisAlignment.stretch,
      mainAxisSize: MainAxisSize.min,
      children: [
        Align(
          alignment: Alignment.centerLeft,
          child: Container(
            padding: const EdgeInsets.symmetric(
              horizontal: 12,
              vertical: 5,
            ),
            decoration: BoxDecoration(
              color: const Color(0xFFFFF1E8),
              borderRadius: BorderRadius.circular(20),
            ),
            child: const Text(
              'WELCOME BACK',
              style: TextStyle(
                color: Color(0xFFD97745),
                fontSize: 10,
                fontWeight: FontWeight.bold,
                letterSpacing: 0.5,
              ),
            ),
          ),
        ),

        const SizedBox(height: 16),

        const Text(
          'Đăng nhập',
          style: TextStyle(
            fontSize: 28,
            fontWeight: FontWeight.bold,
            color: darkBrown,
          ),
        ),

        const SizedBox(height: 10),

        const Text(
          'Đăng nhập để tiếp tục khám phá Film Photography Platform.',
          style: TextStyle(
            fontSize: 12,
            color: muted,
            height: 1.6,
          ),
        ),

        const SizedBox(height: 30),

        const Text(
          'Email',
          style: TextStyle(
            fontSize: 12,
            fontWeight: FontWeight.w600,
            color: darkBrown,
          ),
        ),

        const SizedBox(height: 8),

        TextField(
          controller: _emailController,
          keyboardType: TextInputType.emailAddress,
          decoration: _inputDecoration('Nhập email của bạn'),
        ),

        const SizedBox(height: 20),

        const Text(
          'Mật khẩu',
          style: TextStyle(
            fontSize: 12,
            fontWeight: FontWeight.w600,
            color: darkBrown,
          ),
        ),

        const SizedBox(height: 8),

        TextField(
          controller: _passwordController,
          obscureText: _obscurePassword,
          decoration: _inputDecoration('Nhập mật khẩu').copyWith(
            suffixIcon: IconButton(
              icon: Icon(
                _obscurePassword
                    ? Icons.visibility_off
                    : Icons.visibility,
              ),
              onPressed: () {
                setState(() {
                  _obscurePassword = !_obscurePassword;
                });
              },
            ),
          ),
          onSubmitted: (_) => _login(),
        ),

        const SizedBox(height: 24),

        SizedBox(
          height: 48,
          child: FilledButton(
            onPressed: _isLoading ? null : _login,
            style: FilledButton.styleFrom(
              backgroundColor: orange,
              foregroundColor: Colors.white,
              elevation: 0,
              shape: RoundedRectangleBorder(
                borderRadius: BorderRadius.circular(10),
              ),
            ),
            child: _isLoading
                ? const SizedBox(
                    width: 22,
                    height: 22,
                    child: CircularProgressIndicator(
                      strokeWidth: 2,
                      color: Colors.white,
                    ),
                  )
                : const Text(
                    'Đăng nhập',
                    style: TextStyle(
                      fontSize: 14,
                      fontWeight: FontWeight.bold,
                    ),
                  ),
          ),
        ),

        const SizedBox(height: 18),

        SizedBox(
          height: 46,
          child: OutlinedButton(
            onPressed: () {
              Navigator.pushNamed(context, '/discovery');
            },
            style: OutlinedButton.styleFrom(
              foregroundColor: darkBrown,
              side: const BorderSide(color: Color(0xFFE6DED5)),
              shape: RoundedRectangleBorder(
                borderRadius: BorderRadius.circular(10),
              ),
            ),
            child: const Text(
              'Khám phá với tư cách khách',
              style: TextStyle(
                fontSize: 13,
                fontWeight: FontWeight.w600,
              ),
            ),
          ),
        ),

        const SizedBox(height: 22),

        Row(
          mainAxisAlignment: MainAxisAlignment.center,
          children: [
            Flexible(
              child: TextButton(
                onPressed: () {
                  Navigator.pushNamed(context, '/forgot-password');
                },
                style: TextButton.styleFrom(
                  foregroundColor: orange,
                  padding: const EdgeInsets.symmetric(horizontal: 8),
                ),
                child: const Text(
                  'Quên mật khẩu?',
                  style: TextStyle(fontSize: 12),
                ),
              ),
            ),
            const Text(
              '|',
              style: TextStyle(color: Color(0xFFE6DED5)),
            ),
            Flexible(
              child: TextButton(
                onPressed: () {
                  Navigator.pushNamed(context, '/register');
                },
                style: TextButton.styleFrom(
                  foregroundColor: orange,
                  padding: const EdgeInsets.symmetric(horizontal: 8),
                ),
                child: const Text(
                  'Đăng ký',
                  style: TextStyle(fontSize: 12),
                ),
              ),
            ),
          ],
        ),

        const SizedBox(height: 20),

        const Center(
          child: Text(
            'Film Photography Platform · Capture moments, keep stories.',
            textAlign: TextAlign.center,
            style: TextStyle(
              fontSize: 10,
              color: Color(0xFFAAA39B),
            ),
          ),
        ),
      ],
    );
  }
}
