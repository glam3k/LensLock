# Standard streaming publisher (planned)

**Status:** proposed / not implemented. The upstream `fadseclab.com` cloud relay
and its Supabase account/E2E stack have been removed. LensLock currently ships
**LAN-only HLS**: the phone runs a local HTTP server and viewers pull
`http://<phone-ip>:<port>/`.

This page describes the replacement for remote/cloud streaming: a standard
publisher that pushes to a self-hosted **MediaMTX** server.

## Why MediaMTX + RTMP

MediaMTX (formerly rtsp-simple-server) speaks standard protocols and can serve
viewers over RTSP, HLS and WebRTC from one ingest:

| Ingest | Notes |
|--------|-------|
| **RTMP / RTMPS** | De facto push standard (Twitch, YouTube, MediaMTX). Best Android library support. |
| SRT | Open, reliable UDP; better on poor networks; native libs needed. |
| RTSP (ANNOUNCE) | Camera-style push; less common from mobile. |
| WebRTC WHIP | Lowest latency; most implementation work. |

**Decision: RTMP first.** It is the most compatible/portable choice, works with
MediaMTX, Twitch and YouTube, and has mature Android publishers. SRT/WHIP can be
added later behind the same interface.

## Architecture

```
MediaCodec (H.264 + AAC)
        │
        ▼
  StreamPublisher (interface)
   ├── LocalHlsPublisher   (existing LiveM3U8Server, LAN pull)
   └── RtmpPublisher       (new; RTMP/RTMPS push)
```

Suggested interface (full flavor, `com.fadcam.streaming.publish`):

```java
interface StreamPublisher {
    void start(PublisherConfig config, Callback cb);
    void stop();
    void onVideo(byte[] nalu, long ptsUs, boolean keyFrame);
    void onAudio(byte[] aac, long ptsUs);
    boolean isRunning();
}
```

- The existing encoder already produces H.264/AAC for the HLS pipeline; the RTMP
  publisher should consume the same encoder output (or use a library such as
  RootEncoder/pedroSG94 that owns encoders if that is simpler).
- `PublisherConfig`: protocol, host, port, stream path/key, TLS on/off, optional
  username/password.

## MediaMTX setup (reference)

```yaml
# mediamtx.yml
paths:
  lenslock:
    # optional auth
    # publishUser: lens
    # publishPass: change-me
    # publishIPs: [ "100.64.0.0/10" ]   # e.g. Tailscale range
```

Phone publishes to: `rtmp://<server>:1935/lenslock` (or `rtmps://` with TLS).
Viewers use MediaMTX’s outputs:

- HLS: `http://<server>:8888/lenslock/index.m3u8`
- WebRTC: `http://<server>:8889/lenslock`
- RTSP: `rtsp://<server>:8554/lenslock`

For remote access, prefer **Tailscale/WireGuard** over exposing ports publicly.

## TODO

- [ ] Add `StreamPublisher` abstraction; make the current LAN HLS server implement it.
- [ ] Add an RTMP publisher (library or direct RTMP muxer) and wire encoder output.
- [ ] Add Settings UI (Remote section): server URL, stream key/path, TLS toggle,
      connect/disconnect, live status + error surface.
- [ ] Persist config in `SharedPreferencesManager`; never log the stream key.
- [ ] Integrate with `RemoteStreamService` lifecycle (foreground service, wake lock,
      stop on recording end).
- [ ] Test against MediaMTX on LAN and over Tailscale; verify HLS/WebRTC playback.
- [ ] Optional: SRT publisher, then WHIP/WebRTC publisher.
- [ ] Never ship hardcoded endpoints or keys; everything is user-configured.

## Non-goals

- No ONVIF/NVR discovery and no RTSP server on the phone (different, pull-based
  model; can be a separate project).
- No account system, relay, Supabase, JWT or app-level E2E encryption. Transport
  security is RTMPS/TLS (or SRT/WebRTC encryption when added), plus MediaMTX auth.

## Removed pieces (for reference)

Cloud streaming previously consisted of `CloudAuthManager`,
`CloudStreamUploader`, `CloudStatusManager`, `CloudAccountActivity`,
`StreamKeyManager`, `SegmentEncryptor`, the cloud UI in `RemoteFragment`, and
cloud JS in the web dashboard. All removed; the web dashboard is now local-only.
