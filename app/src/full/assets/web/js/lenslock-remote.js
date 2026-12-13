/*
 * LensLock local-only web dashboard bridge.
 *
 * The upstream cloud/relay integration has been removed. These stubs keep the
 * existing dashboard scripts working while forcing every caller into local mode.
 */
window.LensLockRemote = {
  streamContext: null,
  isCloudMode: function () { return false; },
  isWebAccess: function () { return false; },
  getE2EVerifyTag: function () { return null; },
  getRelayHlsUrl: function () { return null; },
  getStreamDeviceId: function () { return null; },
  getStreamToken: function () { return null; },
  getViewerStats: function () { return null; },
  showE2EUnlockModal: function () {}
};
