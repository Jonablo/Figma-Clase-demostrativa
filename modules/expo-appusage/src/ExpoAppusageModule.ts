import { requireNativeModule } from 'expo-modules-core';

// Tipo de suscripción de eventos
interface EventSubscription {
  remove(): void;
}

// Definir el tipo del módulo nativo con TODAS las funciones
interface ExpoAppusageModuleType {
  // Funciones originales
  hasUsagePermission(): Promise<boolean>;
  requestUsagePermission(): Promise<void>;
  getAppUsageStats(timeRange: string): Promise<any[]>;
  getAppUsage(packageName: string, timeRange: string): Promise<any | null>;
  
  // Nuevas funciones - Overlay
  hasOverlayPermission(): Promise<boolean>;
  requestOverlayPermission(): Promise<void>;
  forceInstantBlock(message: string): Promise<void>;
  unblockDevice(): Promise<void>;
  
  // Nuevas funciones - Force Typing
  enableForceTyping(threshold: number): Promise<void>;
  disableForceTyping(): Promise<void>;
  getForceTypingStatus(): Promise<boolean>;
  
  // Nuevas funciones - App Guard
  setBlockList(packages: string[], limitMinutes: number): Promise<void>;
  stopBlockList(): Promise<void>;
  isGuardServiceRunning(): Promise<boolean>;
  
  // Eventos
  addListener(eventName: string, listener: (event: any) => void): EventSubscription;
}

// Importar el módulo nativo
const ExpoAppusageModule: ExpoAppusageModuleType = requireNativeModule('ExpoAppusage');

export default ExpoAppusageModule;