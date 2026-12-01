import 'package:flutter/material.dart';

import '../core/network/api_client.dart';
import '../core/storage/token_storage.dart';
import '../features/auth/services/auth_service.dart';
import '../features/auth/screens/forgot_password_screen.dart';
import '../features/auth/screens/login_screen.dart';
import '../features/auth/screens/register_screen.dart';
import '../features/auth/screens/splash_screen.dart';
import '../features/discovery/screens/discovery_screen.dart';

class FilmPhotographyApp extends StatelessWidget {
  const FilmPhotographyApp({super.key});

  static final TokenStorage _tokenStorage = TokenStorage();

  static final ApiClient _apiClient = ApiClient(
    baseUrl: 'http://localhost:5000',
    tokenStorage: _tokenStorage,
  );

  static final AuthService _authService = AuthService(
    apiClient: _apiClient,
    tokenStorage: _tokenStorage,
  );

  @override
  Widget build(BuildContext context) {
    return MaterialApp(
      title: 'Film Photography Platform',
      debugShowCheckedModeBanner: false,
      theme: ThemeData(
        colorScheme: ColorScheme.fromSeed(
          seedColor: const Color(0xFF795548),
        ),
        scaffoldBackgroundColor: const Color(0xFFF7F3EE),
        useMaterial3: true,
      ),
      initialRoute: '/',
      routes: {
        '/': (context) => const SplashScreen(),
        '/login': (context) => LoginScreen(authService: _authService),
        '/register': (context) => RegisterScreen(authService: _authService),
        '/forgot-password': (context) => const ForgotPasswordScreen(),
        '/discovery': (context) => const DiscoveryScreen(),
      },
    );
  }
}