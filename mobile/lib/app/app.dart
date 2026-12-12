
import 'package:flutter/material.dart';

import '../core/network/api_client.dart';
import '../core/storage/token_storage.dart';

import '../features/auth/services/auth_service.dart';
import '../features/auth/screens/forgot_password_screen.dart';
import '../features/auth/screens/login_screen.dart';
import '../features/auth/screens/register_screen.dart';
import '../features/auth/screens/splash_screen.dart';

import '../features/discovery/screens/discovery_screen.dart';

import '../features/provider/screens/provider_home_screen.dart';
import '../features/provider/screens/provider_creative_spaces_screen.dart';
import '../features/provider/screens/provider_equipment_screen.dart';
import '../features/provider/screens/provider_consumables_screen.dart';

import '../features/provider/services/creative_space_service.dart';
import '../features/provider/services/resource_service.dart';
import '../features/discovery/services/discovery_service.dart';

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

  static final ResourceService _resourceService =
      ResourceService(apiClient: _apiClient);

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

        '/login': (context) => LoginScreen(
              authService: _authService,
            ),

        '/register': (context) => RegisterScreen(
              authService: _authService,
            ),

        '/forgot-password': (context) =>
            const ForgotPasswordScreen(),

        '/discovery': (context) => DiscoveryScreen(
              service: DiscoveryService(
                apiClient: _apiClient,
              ),
            ),

        '/provider': (context) => ProviderHomeScreen(
              authService: _authService,
              apiClient: _apiClient,
            ),

        '/provider/creative-spaces': (context) =>
            ProviderCreativeSpacesScreen(
              service: CreativeSpaceService(
                apiClient: _apiClient,
              ),
            ),

        '/provider/equipment': (context) =>
            ProviderEquipmentScreen(
              service: _resourceService,
            ),

        '/provider/consumables': (context) =>
            ProviderConsumablesScreen(
              service: _resourceService,
            ),
      },
    );
  }
}
