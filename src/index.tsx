import { NativeModules, Platform } from 'react-native';

const LINKING_ERROR =
  `The package '@logicwind/react-native-matomo-tracker' doesn't seem to be linked. Make sure: \n\n` +
  Platform.select({ ios: "- You have run 'pod install'\n", default: '' }) +
  '- You rebuilt the app after installing the package\n' +
  '- You are not using Expo Go\n';

const ReactNativeMatomoTracker = NativeModules.ReactNativeMatomoTracker
  ? NativeModules.ReactNativeMatomoTracker
  : new Proxy(
    {},
    {
      get() {
        throw new Error(LINKING_ERROR);
      },
    }
  );

export function createTracker(uri: String = "", siteId: Number = 0, token: String = "") {
  return ReactNativeMatomoTracker.createTracker(uri, Platform.OS == "ios" ? siteId?.toString() : siteId, token);
}

export function trackScreen(screenName: String, title: String, actionDimensions?: Array<Object>) {
  return ReactNativeMatomoTracker.trackScreen(screenName, title, actionDimensions);
}

export function trackEvent(category: String, action: String, name: String = "", value: Number = 0, actionDimensions?: Array<Object>) {
  return ReactNativeMatomoTracker.trackEvent(category, action, name, value, actionDimensions);
}

export function trackDispatch() {
  return ReactNativeMatomoTracker.trackDispatch();
}

export function trackOutlink(url: String, actionDimensions?: Array<Object>) {
  return ReactNativeMatomoTracker.trackOutlink(url, actionDimensions);
}

export function trackSearch(keyword: String, actionDimensions?: Array<Object>) {
  return ReactNativeMatomoTracker.trackSearch(keyword, actionDimensions);
}

export function trackImpression(contentName: String, actionDimensions?: Array<Object>) {
  return ReactNativeMatomoTracker.trackImpression(contentName, actionDimensions);
}

export function trackInteraction(contentName: String, contentInteraction: String, actionDimensions?: Array<Object>) {
  return ReactNativeMatomoTracker.trackInteraction(contentName, contentInteraction, actionDimensions);
}

export function trackDownload(category: String, action: String, url: String, actionDimensions?: Array<Object>) {
  return ReactNativeMatomoTracker.trackDownload(category, action, url, actionDimensions);
}

export function setUserId(id: String) {
  return ReactNativeMatomoTracker.setUserId(id);
}

export function setVisitorId(visitorId: String) {
  return ReactNativeMatomoTracker.setVisitorId(visitorId);
}

export function disableTracking() {
  return ReactNativeMatomoTracker.disableTracking();
}

export function enableTracking() {
  return ReactNativeMatomoTracker.enableTracking();
}


/**
 * Max age (ms) of events queued while offline or waiting to be sent. Older events are dropped
 * instead of being sent. If never called, each SDK keeps its own behavior
 * (Android: 24h, iOS: no limit).
 * Positive = max age, 0 = no limit. -1 = disable the offline cache on Android, no limit on iOS.
 * Invalid values (NaN, infinite, below -1) are ignored.
 * Call before createTracker. On Android a later call applies from the next launch.
 */
export function setOfflineCacheAge(ageMs: number) {
  if (!Number.isFinite(ageMs) || ageMs < -1) {
    return;
  }
  return ReactNativeMatomoTracker.setOfflineCacheAge(ageMs);
}

/**
 * Android only. Max size (bytes) of the offline event cache. When it is full, the oldest cached
 * events are deleted first. If never called, the SDK default (4 MB) is kept. 0 = no limit.
 * Invalid values (NaN, infinite, negative) are ignored. No-op on iOS.
 * Call before createTracker to apply on this launch; later calls apply from the next launch.
 */
export function setOfflineCacheSize(sizeBytes: number) {
  if (Platform.OS !== 'android' || !Number.isFinite(sizeBytes) || sizeBytes < 0) {
    return;
  }
  return ReactNativeMatomoTracker.setOfflineCacheSize(sizeBytes);
}

export function setLogger() {
  return ReactNativeMatomoTracker.setLogger();
}

export function startSession() {
  return ReactNativeMatomoTracker.startSession();
}

export function trackCampaign(title: String, campaignUrl: String, actionDimensions?: Array<Object>) {
  return ReactNativeMatomoTracker.trackCampaign(title, campaignUrl, actionDimensions);
}

export function trackMediaEvent(
  { siteId, mediaId, mediaTitle, playerName, mediaType, mediaResource, mediaStatus, mediaLength = "", mediaProgress = "", mediaTTP = "", mediaWidth = "", mediaHeight = "", mediaSE = "", mediaFullScreen = "", dimension = [] }: {
    siteId: String,
    mediaId: String,
    mediaTitle: String,
    playerName: String,
    mediaType: String,
    mediaResource: String,
    mediaStatus: String,
    mediaLength?: String,
    mediaProgress?: String,
    mediaTTP?: String,
    mediaWidth?: String,
    mediaHeight?: String,
    mediaSE?: String,
    mediaFullScreen?: String,
    customVariable?: String,
    dimension?: Array<Object>
  }): Promise<number> {
  return ReactNativeMatomoTracker.trackMedia(siteId, mediaId, mediaTitle, playerName, mediaType, mediaResource, mediaStatus, mediaLength, mediaProgress, mediaTTP, mediaWidth, mediaHeight, mediaSE, mediaFullScreen, dimension);
}

export function trackCustomDimension(
  { dimensions }: {
    dimensions?: Array<Object>
  }): Promise<number> {
  return ReactNativeMatomoTracker.trackCustomDimension(dimensions);
}

export function trackGoal(goalId: number, revenue: number, actionDimensions?: Array<Object>) {
  return ReactNativeMatomoTracker.trackGoal(goalId, revenue, actionDimensions);
}

export const MediaType = { VIDEO: 'video', AUDIO: "audio" };



