import ExpoAppusageModule from './src/ExpoAppusageModule';

// ==================== TIPOS EXISTENTES ====================

export interface AppUsageStats {
  packageName: string;
  appName: string;
  totalTimeInForeground: number;
  firstTimeStamp: number;
  lastTimeStamp: number;
  lastTimeUsed: number;
}

export type TimeRangeKey = 'TODAY' | 'WEEK' | 'MONTH' | 'YEAR';

export const TIME_RANGE = {
  TODAY: 'today',
  WEEK: 'week',
  MONTH: 'month',
  YEAR: 'year',
} as const;

// ==================== NUEVOS TIPOS ====================

export interface StressEvent {
  pressure: number;
  timestamp: number;
}

export interface BlockEvent {
  message: string;
  timestamp: number;
}

export interface BlockListConfig {
  packages: string[];
  limitMinutes: number;
}

// ==================== FUNCIONES ORIGINALES ====================

export async function hasUsagePermission(): Promise<boolean> {
  return await ExpoAppusageModule.hasUsagePermission();
}

export async function requestUsagePermission(): Promise<void> {
  return await ExpoAppusageModule.requestUsagePermission();
}

export async function getAppUsageStats(
  timeRange: TimeRangeKey = 'TODAY'
): Promise<AppUsageStats[]> {
  return await ExpoAppusageModule.getAppUsageStats(TIME_RANGE[timeRange]);
}

export async function getAppUsage(
  packageName: string,
  timeRange: TimeRangeKey = 'TODAY'
): Promise<AppUsageStats | null> {
  return await ExpoAppusageModule.getAppUsage(packageName, TIME_RANGE[timeRange]);
}

export function formatTime(milliseconds: number): string {
  const seconds = Math.floor(milliseconds / 1000);
  const minutes = Math.floor(seconds / 60);
  const hours = Math.floor(minutes / 60);

  if (hours > 0) {
    return `${hours}h ${minutes % 60}m`;
  } else if (minutes > 0) {
    return `${minutes}m ${seconds % 60}s`;
  } else {
    return `${seconds}s`;
  }
}

// ==================== NUEVAS FUNCIONES - OVERLAY ====================

export async function hasOverlayPermission(): Promise<boolean> {
  return await ExpoAppusageModule.hasOverlayPermission();
}

export async function requestOverlayPermission(): Promise<void> {
  return await ExpoAppusageModule.requestOverlayPermission();
}

export async function forceInstantBlock(message: string): Promise<void> {
  return await ExpoAppusageModule.forceInstantBlock(message);
}

export async function unblockDevice(): Promise<void> {
  return await ExpoAppusageModule.unblockDevice();
}

// ==================== NUEVAS FUNCIONES - FORCE TYPING ====================

export async function enableForceTyping(threshold: number = 0.7): Promise<void> {
  return await ExpoAppusageModule.enableForceTyping(threshold);
}

export async function disableForceTyping(): Promise<void> {
  return await ExpoAppusageModule.disableForceTyping();
}

export async function getForceTypingStatus(): Promise<boolean> {
  return await ExpoAppusageModule.getForceTypingStatus();
}

// ==================== NUEVAS FUNCIONES - APP GUARD ====================

export async function setBlockList(config: BlockListConfig): Promise<void> {
  return await ExpoAppusageModule.setBlockList(config.packages, config.limitMinutes);
}

export async function stopBlockList(): Promise<void> {
  return await ExpoAppusageModule.stopBlockList();
}

export async function isGuardServiceRunning(): Promise<boolean> {
  return await ExpoAppusageModule.isGuardServiceRunning();
}

// ==================== EVENTOS ====================

export function addStressListener(
  callback: (event: StressEvent) => void
): { remove: () => void } {
  const subscription = ExpoAppusageModule.addListener('onStressDetected', callback);
  return {
    remove: () => subscription.remove(),
  };
}

export function addBlockListener(
  callback: (event: BlockEvent) => void
): { remove: () => void } {
  const subscription = ExpoAppusageModule.addListener('onAppBlocked', callback);
  return {
    remove: () => subscription.remove(),
  };
}